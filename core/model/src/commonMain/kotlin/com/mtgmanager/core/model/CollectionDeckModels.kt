package com.mtgmanager.core.model

/**
 * ManaBox-style 4-bucket classification when building or updating a physical Collection Deck
 * (`BinderType.DECK_BINDER`) from an abstract decklist (`decks` + `deck_cards`).
 */
enum class DeckCardSourceBucket(val labelIt: String, val labelEn: String) {
    ALREADY_IN_DECK("Già nel mazzo fisico", "Already in physical deck"),
    MOVE_FROM_BINDER("Da spostare da un raccoglitore", "Move from a binder"),
    MOVE_FROM_OTHER_DECK("Impegnata in un altro mazzo", "Committed to another deck"),
    CREATE_NEW_MISSING("Mancante dalla collezione", "Missing from collection");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class BuildDeckCardAllocation(
    val scryfallId: String,
    val oracleId: String,
    val cardName: String,
    val finish: CardFinish,
    val isProxy: Boolean,
    val quantity: Int,
    val bucket: DeckCardSourceBucket,
    val sourceEntryId: String? = null,
    val sourceBinderId: String? = null,
    val sourceBinderName: String? = null,
    val exactPrintingMatch: Boolean = true,
)

data class BuildCollectionDeckPlan(
    val deckId: String,
    val deckName: String,
    val existingDeckBinderId: String? = null,
    val allocations: List<BuildDeckCardAllocation> = emptyList(),
) {
    val alreadyInDeckCount: Int
        get() = allocations.filter { it.bucket == DeckCardSourceBucket.ALREADY_IN_DECK }.sumOf { it.quantity }

    val fromBindersCount: Int
        get() = allocations.filter { it.bucket == DeckCardSourceBucket.MOVE_FROM_BINDER }.sumOf { it.quantity }

    val fromOtherDecksCount: Int
        get() = allocations.filter { it.bucket == DeckCardSourceBucket.MOVE_FROM_OTHER_DECK }.sumOf { it.quantity }

    val missingCount: Int
        get() = allocations.filter { it.bucket == DeckCardSourceBucket.CREATE_NEW_MISSING }.sumOf { it.quantity }

    val totalRequiredCards: Int
        get() = allocations.sumOf { it.quantity }
}

data class CollectionDeckMismatchItem(
    val scryfallId: String,
    val oracleId: String,
    val cardName: String,
    val finish: CardFinish,
    val isProxy: Boolean,
    val deckQuantity: Int,
    val collectionDeckQuantity: Int,
) {
    /** Positive = missing from Collection Deck (need to move in); Negative = extra in Collection Deck (need to take out). */
    val delta: Int
        get() = deckQuantity - collectionDeckQuantity
}

data class CollectionDeckDiff(
    val deckId: String,
    val deckName: String,
    val deckBinderId: String,
    val mismatches: List<CollectionDeckMismatchItem> = emptyList(),
) {
    val isInSync: Boolean
        get() = mismatches.isEmpty()

    val missingInCollectionCount: Int
        get() = mismatches.filter { it.delta > 0 }.sumOf { it.delta }

    val extraInCollectionCount: Int
        get() = mismatches.filter { it.delta < 0 }.sumOf { -it.delta }
}

enum class DisassembleDeckMode(
    val labelIt: String,
    val descriptionIt: String,
    val labelEn: String,
    val descriptionEn: String,
) {
    RETURN_TO_SOURCE_BINDERS(
        labelIt = "Rimetti nei raccoglitori di origine",
        descriptionIt = "Ogni carta torna automaticamente al raccoglitore da cui era stata presa (o nel raccoglitore scelto se l'originale non esiste più).",
        labelEn = "Return to source binders",
        descriptionEn = "Each card automatically returns to the binder it came from (or to the chosen fallback binder if the original no longer exists).",
    ),
    MOVE_ALL_TO_BINDER(
        labelIt = "Sposta tutte in un raccoglitore",
        descriptionIt = "Tutte le carte del mazzo vengono spostate nel raccoglitore selezionato.",
        labelEn = "Move all to a binder",
        descriptionEn = "All cards from this deck are moved into the selected binder.",
    ),
    DELETE_FROM_COLLECTION(
        labelIt = "Rimuovi carte dalla collezione",
        descriptionIt = "Elimina le copie fisiche di questo mazzo dalla collezione. La decklist rimane salva nella sezione Mazzi.",
        labelEn = "Remove cards from collection",
        descriptionEn = "Deletes the physical copies of this deck from your collection. The decklist remains saved in the Decks section.",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedDescription(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) descriptionEn else descriptionIt
}

/**
 * Thrown when attempting to delete a Deck that is currently built in the Collection (`DECK_BINDER`),
 * or raw-deleting a `DECK_BINDER` without going through explicit disassembly.
 */
class DeckInCollectionGuardException(message: String) : IllegalStateException(message)

/**
 * Pure domain reconciler computing exact build plans and decklist ↔ collection-deck diffs
 * without mutating storage directly.
 */
object DeckCollectionReconciler {

    data class DeckNeedKey(
        val oracleId: String,
        val scryfallId: String,
        val finish: CardFinish,
        val isProxy: Boolean,
    )

    /**
     * Expands playable decklist cards (excluding Maybeboard) into real & proxy demand buckets
     * grouped by `(scryfallId, finish, isProxy)` for exact reconciliation.
     */
    fun expandDeckNeeds(deckCards: List<DeckCardRecord>): Map<DeckNeedKey, Int> {
        val result = LinkedHashMap<DeckNeedKey, Int>()
        deckCards
            .filter { it.deletedAt == null && it.board != DeckBoard.MAYBEBOARD }
            .forEach { card ->
                val realQty = card.realQuantity
                val proxyQty = card.effectiveProxyQuantity
                if (realQty > 0) {
                    val key = DeckNeedKey(card.oracleId, card.scryfallId, card.finish, isProxy = false)
                    result[key] = (result[key] ?: 0) + realQty
                }
                if (proxyQty > 0) {
                    val key = DeckNeedKey(card.oracleId, card.scryfallId, card.finish, isProxy = true)
                    result[key] = (result[key] ?: 0) + proxyQty
                }
            }
        return result
    }

    /**
     * Computes exact quantity mismatches between the abstract decklist and its linked `DECK_BINDER`.
     * Matches by `(oracleId, isProxy)` first on exact printing `(scryfallId, finish, isProxy)`,
     * with printing-aware fallback on `oracleId` so alternate printings in the deck binder are still recognized cleanly.
     */
    fun computeDiff(
        deckId: String,
        deckName: String,
        deckBinderId: String,
        deckCards: List<DeckCardRecord>,
        deckBinderEntries: List<CollectionEntryRecord>,
        cardNamesByScryfall: Map<String, String> = emptyMap(),
        cardNamesByOracle: Map<String, String> = emptyMap(),
    ): CollectionDeckDiff {
        val deckNeeds = expandDeckNeeds(deckCards)

        // Group collection entries in this deck binder by (oracleId, scryfallId, finish, isProxy)
        val binderPool = LinkedHashMap<DeckNeedKey, Int>()
        deckBinderEntries
            .filter { it.deletedAt == null && it.quantity > 0 }
            .forEach { entry ->
                val key = DeckNeedKey(entry.oracleId, entry.scryfallId, entry.finish, entry.isProxy)
                binderPool[key] = (binderPool[key] ?: 0) + entry.quantity
            }

        // First match exact (scryfallId, finish, isProxy), then flexible oracleId + isProxy
        val remainingDeck = deckNeeds.toMutableMap()
        val remainingBinder = binderPool.toMutableMap()

        for (key in deckNeeds.keys) {
            val dQty = remainingDeck[key] ?: 0
            val bQty = remainingBinder[key] ?: 0
            if (dQty > 0 && bQty > 0) {
                val matched = minOf(dQty, bQty)
                remainingDeck[key] = dQty - matched
                remainingBinder[key] = bQty - matched
            }
        }

        // Flexible oracleId + isProxy match across different printings/finishes
        for (deckKey in remainingDeck.keys.toList()) {
            var dQty = remainingDeck[deckKey] ?: 0
            if (dQty <= 0) continue
            for (binderKey in remainingBinder.keys.toList()) {
                if (dQty <= 0) break
                val bQty = remainingBinder[binderKey] ?: 0
                if (bQty > 0 && binderKey.oracleId == deckKey.oracleId && binderKey.isProxy == deckKey.isProxy) {
                    val matched = minOf(dQty, bQty)
                    dQty -= matched
                    remainingDeck[deckKey] = dQty
                    remainingBinder[binderKey] = bQty - matched
                }
            }
        }

        val mismatches = mutableListOf<CollectionDeckMismatchItem>()

        remainingDeck.forEach { (key, missingQty) ->
            if (missingQty > 0) {
                val totalDeckQty = deckNeeds[key] ?: missingQty
                val name = cardNamesByScryfall[key.scryfallId] ?: cardNamesByOracle[key.oracleId] ?: key.scryfallId
                mismatches += CollectionDeckMismatchItem(
                    scryfallId = key.scryfallId,
                    oracleId = key.oracleId,
                    cardName = name,
                    finish = key.finish,
                    isProxy = key.isProxy,
                    deckQuantity = totalDeckQty,
                    collectionDeckQuantity = totalDeckQty - missingQty,
                )
            }
        }

        remainingBinder.forEach { (key, extraQty) ->
            if (extraQty > 0) {
                val totalBinderQty = binderPool[key] ?: extraQty
                val name = cardNamesByScryfall[key.scryfallId] ?: cardNamesByOracle[key.oracleId] ?: key.scryfallId
                mismatches += CollectionDeckMismatchItem(
                    scryfallId = key.scryfallId,
                    oracleId = key.oracleId,
                    cardName = name,
                    finish = key.finish,
                    isProxy = key.isProxy,
                    deckQuantity = totalBinderQty - extraQty,
                    collectionDeckQuantity = totalBinderQty,
                )
            }
        }

        return CollectionDeckDiff(
            deckId = deckId,
            deckName = deckName,
            deckBinderId = deckBinderId,
            mismatches = mismatches.sortedBy { it.cardName.lowercase() },
        )
    }

    /**
     * Proposes a ManaBox-style allocation plan to build or update a Collection Deck from all owned containers:
     * 1. Already in target deck binder
     * 2. Move from regular binders (COLLECTION / TRADE / CUSTOM), exact printing first then oracle fallback
     * 3. Move from other Collection Decks (`DECK_BINDER`)
     * 4. Mark remaining as Missing (optionally register as new cards)
     */
    fun planBuild(
        deckId: String,
        deckName: String,
        existingDeckBinderId: String?,
        deckCards: List<DeckCardRecord>,
        allActiveBinders: List<BinderRecord>,
        allActiveEntries: List<CollectionEntryRecord>,
        cardNamesByScryfall: Map<String, String> = emptyMap(),
        cardNamesByOracle: Map<String, String> = emptyMap(),
    ): BuildCollectionDeckPlan {
        val bindersById = allActiveBinders.associateBy { it.id }
        val needs = expandDeckNeeds(deckCards)

        // Track remaining available copies per entry id during greedy matching
        val availableByEntryId = allActiveEntries
            .filter { it.deletedAt == null && it.quantity > 0 }
            .associate { it.id to it.quantity }
            .toMutableMap()

        val ownedEntries = allActiveEntries.filter { entry ->
            val binder = bindersById[entry.binderId]
            entry.deletedAt == null && entry.quantity > 0 && binder != null && binder.type.isOwnedContainer
        }

        val allocations = mutableListOf<BuildDeckCardAllocation>()

        for ((need, requiredTotal) in needs) {
            var remaining = requiredTotal
            val cardName = cardNamesByScryfall[need.scryfallId] ?: cardNamesByOracle[need.oracleId] ?: need.scryfallId

            fun consumeFrom(
                candidates: List<CollectionEntryRecord>,
                bucket: DeckCardSourceBucket,
                exactPrinting: Boolean,
            ) {
                for (entry in candidates) {
                    if (remaining <= 0) break
                    val avail = availableByEntryId[entry.id] ?: 0
                    if (avail <= 0) continue
                    val take = minOf(remaining, avail)
                    availableByEntryId[entry.id] = avail - take
                    remaining -= take
                    val sourceBinder = bindersById[entry.binderId]
                    allocations += BuildDeckCardAllocation(
                        scryfallId = entry.scryfallId,
                        oracleId = entry.oracleId,
                        cardName = cardName,
                        finish = entry.finish,
                        isProxy = entry.isProxy,
                        quantity = take,
                        bucket = bucket,
                        sourceEntryId = entry.id,
                        sourceBinderId = entry.binderId,
                        sourceBinderName = sourceBinder?.name,
                        exactPrintingMatch = exactPrinting,
                    )
                }
            }

            // 1. Already in this deck's Collection Deck binder (if already built)
            if (existingDeckBinderId != null) {
                val inThisDeck = ownedEntries.filter { it.binderId == existingDeckBinderId && it.isProxy == need.isProxy }
                consumeFrom(
                    inThisDeck.filter { it.scryfallId == need.scryfallId && it.finish == need.finish },
                    DeckCardSourceBucket.ALREADY_IN_DECK,
                    exactPrinting = true,
                )
                consumeFrom(
                    inThisDeck.filter { it.oracleId == need.oracleId },
                    DeckCardSourceBucket.ALREADY_IN_DECK,
                    exactPrinting = false,
                )
            }

            // 2. Available in regular owned binders (COLLECTION, CUSTOM, TRADE)
            val regularEntries = ownedEntries.filter { entry ->
                val b = bindersById[entry.binderId]
                b != null && b.type.isRegularBinder && entry.isProxy == need.isProxy
            }.sortedWith(
                compareBy<CollectionEntryRecord>(
                    { bindersById[it.binderId]?.type != BinderType.COLLECTION },
                    { it.purchasePrice == null },
                    { it.createdAt },
                ),
            )
            consumeFrom(
                regularEntries.filter { it.scryfallId == need.scryfallId && it.finish == need.finish },
                DeckCardSourceBucket.MOVE_FROM_BINDER,
                exactPrinting = true,
            )
            consumeFrom(
                regularEntries.filter { it.oracleId == need.oracleId },
                DeckCardSourceBucket.MOVE_FROM_BINDER,
                exactPrinting = false,
            )

            // 3. Currently engaged in another Collection Deck
            val otherDeckEntries = ownedEntries.filter { entry ->
                val b = bindersById[entry.binderId]
                b != null && b.type == BinderType.DECK_BINDER && b.id != existingDeckBinderId && entry.isProxy == need.isProxy
            }
            consumeFrom(
                otherDeckEntries.filter { it.scryfallId == need.scryfallId && it.finish == need.finish },
                DeckCardSourceBucket.MOVE_FROM_OTHER_DECK,
                exactPrinting = true,
            )
            consumeFrom(
                otherDeckEntries.filter { it.oracleId == need.oracleId },
                DeckCardSourceBucket.MOVE_FROM_OTHER_DECK,
                exactPrinting = false,
            )

            // 4. Remaining cards are missing from collection
            if (remaining > 0) {
                allocations += BuildDeckCardAllocation(
                    scryfallId = need.scryfallId,
                    oracleId = need.oracleId,
                    cardName = cardName,
                    finish = need.finish,
                    isProxy = need.isProxy,
                    quantity = remaining,
                    bucket = DeckCardSourceBucket.CREATE_NEW_MISSING,
                    exactPrintingMatch = true,
                )
            }
        }

        return BuildCollectionDeckPlan(
            deckId = deckId,
            deckName = deckName,
            existingDeckBinderId = existingDeckBinderId,
            allocations = allocations,
        )
    }
}
