package com.mtgmanager.core.model

/**
 * Real-time ownership status of a card in a Deck relative to the user's owned Collection
 * and all other active Decks (matched by `oracleId`, never mutating any decklist).
 */
enum class DeckCardOwnershipStatus(val labelIt: String, val labelEn: String) {
    OWNED("Posseduta", "Owned"),
    SHARED("Condivisa", "Shared"),
    MISSING("Mancante", "Missing");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

/**
 * Records how many copies of a card (by `oracleId`) are used inside a given active Deck.
 */
data class DeckUsageEntry(
    val deckId: String,
    val deckName: String,
    val quantity: Int,
)

/**
 * Computed ownership breakdown for a single `DeckCardRecord` in a deck.
 */
data class DeckCardOwnershipInfo(
    val status: DeckCardOwnershipStatus,
    val ownedQuantity: Int,
    val deckRequiredQuantity: Int,
    val totalDemandAcrossDecks: Int,
    val otherDecks: List<DeckUsageEntry> = emptyList(),
    val isMarkedProxy: Boolean = false,
) {
    val missingForThisDeck: Int
        get() = (deckRequiredQuantity - ownedQuantity).coerceAtLeast(0)

    val extraCopiesNeededGlobally: Int
        get() = (totalDemandAcrossDecks - ownedQuantity).coerceAtLeast(0)

    fun otherDeckNamesSummary(maxNames: Int = 2): String {
        if (otherDecks.isEmpty()) return ""
        val head = otherDecks.take(maxNames).joinToString(", ") { it.deckName }
        val overflow = otherDecks.size - maxNames
        return if (overflow > 0) "$head +$overflow" else head
    }
}

/**
 * Virtual live smart binders inside the Collection screen that track cards needed across decks.
 * Never persisted into `collection_entries`, never inflate total collection value, zero sync conflicts.
 */
enum class SmartShoppingBinderType(
    val titleIt: String,
    val titleEn: String,
    val subtitleIt: String,
    val subtitleEn: String,
) {
    MISSING_COMPLETELY(
        titleIt = "Da Acquistare · Assenti",
        titleEn = "To Buy · Missing",
        subtitleIt = "Carte dei mazzi non ancora in collezione",
        subtitleEn = "Deck cards not yet in your collection",
    ),
    EXTRA_SHARED_COPIES(
        titleIt = "Da Acquistare · Copie Extra",
        titleEn = "To Buy · Extra Copies",
        subtitleIt = "Possedute, ma meno copie di quelle usate nei mazzi",
        subtitleEn = "Owned, but fewer copies than used across decks",
    );

    fun localizedTitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) titleEn else titleIt

    fun localizedSubtitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) subtitleEn else subtitleIt
}

/**
 * Enriched item shown inside either live "Da Acquistare" smart binder.
 */
data class SmartShoppingItem(
    val oracleId: String,
    val representativeScryfallId: String,
    val cardName: String,
    val setCode: String,
    val collectorNumber: String,
    val manaCost: String?,
    val typeLine: String,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val imageUriArtCrop: String? = null,
    val unitPrice: Double?,
    val priceCurrency: Currency,
    val ownedQuantity: Int,
    val totalUsedAcrossDecks: Int,
    val shortfallQuantity: Int,
    val usedInDecks: List<DeckUsageEntry>,
    val bucket: SmartShoppingBinderType,
) {
    val estimatedCost: Double?
        get() = unitPrice?.let { it * shortfallQuantity }
}

/**
 * Aggregate state for the two live smart shopping binders in the Collection screen.
 */
data class SmartShoppingOverview(
    val missingItems: List<SmartShoppingItem> = emptyList(),
    val extraSharedItems: List<SmartShoppingItem> = emptyList(),
    val currency: Currency = Currency.EUR,
) {
    val missingTotalCopies: Int
        get() = missingItems.sumOf { it.shortfallQuantity }

    val missingEstimatedCost: Double
        get() = missingItems.sumOf { it.estimatedCost ?: 0.0 }

    val extraTotalCopies: Int
        get() = extraSharedItems.sumOf { it.shortfallQuantity }

    val extraEstimatedCost: Double
        get() = extraSharedItems.sumOf { it.estimatedCost ?: 0.0 }

    fun itemsFor(type: SmartShoppingBinderType): List<SmartShoppingItem> = when (type) {
        SmartShoppingBinderType.MISSING_COMPLETELY -> missingItems
        SmartShoppingBinderType.EXTRA_SHARED_COPIES -> extraSharedItems
    }

    fun totalCopiesFor(type: SmartShoppingBinderType): Int = when (type) {
        SmartShoppingBinderType.MISSING_COMPLETELY -> missingTotalCopies
        SmartShoppingBinderType.EXTRA_SHARED_COPIES -> extraTotalCopies
    }

    fun estimatedCostFor(type: SmartShoppingBinderType): Double = when (type) {
        SmartShoppingBinderType.MISSING_COMPLETELY -> missingEstimatedCost
        SmartShoppingBinderType.EXTRA_SHARED_COPIES -> extraEstimatedCost
    }
}

/**
 * Pure domain analyzer calculating real-time Deck ↔ Collection ownership, multi-deck sharing,
 * and automatic shopping lists without ever modifying any decklist.
 */
object DeckOwnershipAnalyzer {

    data class ShoppingNeedDraft(
        val oracleId: String,
        val representativeScryfallId: String,
        val ownedQuantity: Int,
        val totalUsedAcrossDecks: Int,
        val shortfallQuantity: Int,
        val usedInDecks: List<DeckUsageEntry>,
        val bucket: SmartShoppingBinderType,
    )

    /**
     * Sums active, non-proxy owned copies per `oracleId` across all owned containers
     * (excludes `WISHLIST`; includes regular binders and any legacy `DECK_BINDER`).
     */
    fun computeOwnedByOracle(
        binders: List<BinderRecord>,
        entries: List<CollectionEntryRecord>,
    ): Map<String, Int> {
        val ownedBinderIds = binders
            .asSequence()
            .filter { it.deletedAt == null && it.type.isOwnedContainer }
            .map { it.id }
            .toHashSet()
        if (ownedBinderIds.isEmpty()) return emptyMap()

        val result = HashMap<String, Int>()
        entries.forEach { entry ->
            if (entry.deletedAt == null &&
                !entry.isProxy &&
                entry.quantity > 0 &&
                entry.binderId in ownedBinderIds
            ) {
                result[entry.oracleId] = (result[entry.oracleId] ?: 0) + entry.quantity
            }
        }
        return result
    }

    /**
     * Aggregates playable card demand (excluding `MAYBEBOARD`) per `oracleId` across all active decks.
     */
    fun computeDeckDemandByOracle(
        decks: List<DeckRecord>,
        allDeckCards: List<DeckCardRecord>,
    ): Map<String, List<DeckUsageEntry>> {
        val activeDeckNames = decks
            .asSequence()
            .filter { it.deletedAt == null }
            .associate { it.id to it.name }
        if (activeDeckNames.isEmpty()) return emptyMap()

        val qtyByOracleAndDeck = HashMap<String, HashMap<String, Int>>()
        allDeckCards.forEach { card ->
            if (card.deletedAt == null &&
                card.board != DeckBoard.MAYBEBOARD &&
                card.totalQuantity > 0 &&
                card.deckId in activeDeckNames
            ) {
                val perDeck = qtyByOracleAndDeck.getOrPut(card.oracleId) { HashMap() }
                perDeck[card.deckId] = (perDeck[card.deckId] ?: 0) + card.totalQuantity
            }
        }

        return qtyByOracleAndDeck.mapValues { (_, perDeck) ->
            perDeck.entries
                .map { (deckId, qty) ->
                    DeckUsageEntry(
                        deckId = deckId,
                        deckName = activeDeckNames[deckId].orEmpty(),
                        quantity = qty,
                    )
                }
                .sortedBy { it.deckName.lowercase() }
        }
    }

    /**
     * Evaluates the real-time ownership status of a single deck card entry.
     * - `MISSING`: `owned == 0`, OR marked as proxy, OR `owned < deckTotalForOracle`.
     * - `SHARED`: not missing, and `totalDemandAcrossDecks > owned` (shared with other decks).
     * - `OWNED`: not missing, and `owned >= totalDemandAcrossDecks`.
     */
    fun evaluateCardOwnership(
        deckId: String,
        card: DeckCardRecord,
        deckTotalForOracle: Int,
        ownedByOracle: Map<String, Int>,
        demandByOracle: Map<String, List<DeckUsageEntry>>,
    ): DeckCardOwnershipInfo {
        val owned = ownedByOracle[card.oracleId] ?: 0
        val allUsages = demandByOracle[card.oracleId].orEmpty()
        val otherDecks = allUsages.filter { it.deckId != deckId }
        val totalDemand = allUsages.sumOf { it.quantity }
        val requiredHere = deckTotalForOracle.coerceAtLeast(card.totalQuantity)
        val markedProxy = card.effectiveProxyQuantity > 0

        val status = when {
            owned <= 0 || markedProxy || owned < requiredHere -> DeckCardOwnershipStatus.MISSING
            totalDemand > owned -> DeckCardOwnershipStatus.SHARED
            else -> DeckCardOwnershipStatus.OWNED
        }

        return DeckCardOwnershipInfo(
            status = status,
            ownedQuantity = owned,
            deckRequiredQuantity = requiredHere,
            totalDemandAcrossDecks = totalDemand,
            otherDecks = otherDecks,
            isMarkedProxy = markedProxy,
        )
    }

    /**
     * Computes raw shopping list drafts split into:
     * - `MISSING_COMPLETELY`: `owned == 0 && totalUsed > 0`
     * - `EXTRA_SHARED_COPIES`: `owned > 0 && owned < totalUsed`
     * Picks the most recently updated active deck card's `scryfallId` as representative printing.
     */
    fun computeShoppingDrafts(
        decks: List<DeckRecord>,
        allDeckCards: List<DeckCardRecord>,
        ownedByOracle: Map<String, Int>,
    ): List<ShoppingNeedDraft> {
        val activeDeckIds = decks
            .asSequence()
            .filter { it.deletedAt == null }
            .map { it.id }
            .toHashSet()
        if (activeDeckIds.isEmpty()) return emptyList()

        val demandByOracle = computeDeckDemandByOracle(decks, allDeckCards)
        if (demandByOracle.isEmpty()) return emptyList()

        // Track the most recently updated playable printing per oracleId
        val repByOracle = HashMap<String, DeckCardRecord>()
        allDeckCards.forEach { card ->
            if (card.deletedAt == null &&
                card.board != DeckBoard.MAYBEBOARD &&
                card.totalQuantity > 0 &&
                card.deckId in activeDeckIds
            ) {
                val prev = repByOracle[card.oracleId]
                if (prev == null || card.updatedAt >= prev.updatedAt) {
                    repByOracle[card.oracleId] = card
                }
            }
        }

        val drafts = mutableListOf<ShoppingNeedDraft>()
        demandByOracle.forEach { (oracleId, usages) ->
            val totalUsed = usages.sumOf { it.quantity }
            if (totalUsed <= 0) return@forEach
            val owned = ownedByOracle[oracleId] ?: 0
            val shortfall = totalUsed - owned
            if (shortfall <= 0) return@forEach
            val rep = repByOracle[oracleId] ?: return@forEach
            val bucket = if (owned <= 0) {
                SmartShoppingBinderType.MISSING_COMPLETELY
            } else {
                SmartShoppingBinderType.EXTRA_SHARED_COPIES
            }
            drafts += ShoppingNeedDraft(
                oracleId = oracleId,
                representativeScryfallId = rep.scryfallId,
                ownedQuantity = owned,
                totalUsedAcrossDecks = totalUsed,
                shortfallQuantity = shortfall,
                usedInDecks = usages,
                bucket = bucket,
            )
        }
        return drafts
    }

    /**
     * Formats shopping items as plain text (`"<qty> <Card Name>"` per line),
     * ready to paste into Cardmarket Wants or CardTrader.
     */
    fun formatShoppingListTxt(items: List<SmartShoppingItem>): String =
        items
            .filter { it.shortfallQuantity > 0 }
            .sortedBy { it.cardName.lowercase() }
            .joinToString("\n") { "${it.shortfallQuantity} ${it.cardName}" }
}
