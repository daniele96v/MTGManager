package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderRecord
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.BuildCollectionDeckPlan
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CollectionDeckDiff
import com.mtgmanager.core.model.CollectionEntryRecord
import com.mtgmanager.core.model.CollectionEntryView
import com.mtgmanager.core.model.CollectionOverview
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardRecord
import com.mtgmanager.core.model.DeckCardSourceBucket
import com.mtgmanager.core.model.DeckCollectionReconciler
import com.mtgmanager.core.model.DeckInCollectionGuardException
import com.mtgmanager.core.model.DeckOwnershipAnalyzer
import com.mtgmanager.core.model.DeckRecord
import com.mtgmanager.core.model.DisassembleDeckMode
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SmartShoppingBinderType
import com.mtgmanager.core.model.SmartShoppingItem
import com.mtgmanager.core.model.SmartShoppingOverview
import com.mtgmanager.core.model.ValuationSnapshotRecord
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.generateUuidV7
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class CollectionRepository(
    private val userDb: UserDatabase,
    private val catalogRepository: CatalogRepository,
    private val deviceId: String = "local-device",
    private val clockMillis: () -> Long = ::currentEpochMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries = userDb.userDataQueries
    private val json = Json { encodeDefaults = true }

    fun observeActiveBinders(): Flow<List<BinderRecord>> =
        queries.selectActiveBinders()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toModel() } }

    fun observeCollectionOverview(
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Flow<CollectionOverview> = combine(
        queries.selectActiveBinders().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveEntries().asFlow().mapToList(ioDispatcher),
        queries.selectActiveDecks().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveDeckCards().asFlow().mapToList(ioDispatcher),
    ) { binderRows, entryRows, deckRows, deckCardRows ->
        val entries = entryRows.map { it.toModel() }
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfallId },
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        val entriesByBinder = entries.groupBy { it.binderId }
        val deckNamesById = deckRows.associate { it.id to it.name }
        val deckCardsByDeckId = deckCardRows.map { it.toDeckCardModel() }.groupBy { it.deckId }

        val binderSummaries = binderRows.map { bRow ->
            val binder = bRow.toModel()
            val binderEntries = entriesByBinder[binder.id].orEmpty()
            var cardsCount = 0
            var pricedCards = 0
            var value = 0.0
            binderEntries.forEach { e ->
                cardsCount += e.quantity
                if (!e.isProxy) {
                    val unitPrice = lookups[e.scryfallId]?.priceForFinish(e.finish)
                    if (unitPrice != null) {
                        pricedCards += e.quantity
                        value += unitPrice * e.quantity
                    }
                }
            }
            val linkedDeckId = binder.linkedDeckId
            val mismatchCount = if (binder.type == BinderType.DECK_BINDER && linkedDeckId != null) {
                val deckCards = deckCardsByDeckId[linkedDeckId].orEmpty()
                DeckCollectionReconciler.computeDiff(
                    deckId = linkedDeckId,
                    deckName = deckNamesById[linkedDeckId] ?: binder.name,
                    deckBinderId = binder.id,
                    deckCards = deckCards,
                    deckBinderEntries = binderEntries,
                ).mismatches.size
            } else {
                0
            }
            BinderSummary(
                binder = binder,
                totalCards = cardsCount,
                uniqueCards = binderEntries.map { it.scryfallId }.distinct().size,
                totalValue = value,
                pricedCards = pricedCards,
                currency = currency,
                linkedDeckName = linkedDeckId?.let { deckNamesById[it] },
                mismatchCount = mismatchCount,
            )
        }

        val includedSummaries = binderSummaries.filter { it.binder.includeInTotalValue }
        val includedBinderIds = includedSummaries.map { it.binder.id }.toSet()
        val includedEntries = entries.filter { it.binderId in includedBinderIds }

        CollectionOverview(
            binders = binderSummaries,
            totalValue = includedSummaries.sumOf { it.totalValue },
            totalCards = includedSummaries.sumOf { it.totalCards },
            uniqueCards = includedEntries.map { it.scryfallId }.distinct().size,
            currency = currency,
        )
    }

    fun observeEntriesForBinder(
        binderId: String,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Flow<List<CollectionEntryView>> = combine(
        queries.selectActiveEntriesByBinder(binderId).asFlow().mapToList(ioDispatcher),
        queries.selectActiveBinders().asFlow().mapToList(ioDispatcher),
    ) { rows, allBinders ->
        val binderNamesById = allBinders.associate { it.id to it.name }
        val entries = rows.map { it.toModel() }
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfallId },
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        entries.map { entry ->
            val meta = lookups[entry.scryfallId]
            CollectionEntryView(
                entry = entry,
                cardName = meta?.name ?: entry.scryfallId,
                setCode = meta?.setCode ?: "---",
                setName = meta?.setName ?: "",
                collectorNumber = meta?.collectorNumber ?: "",
                manaCost = meta?.manaCost,
                cmc = meta?.cmc ?: 0.0,
                typeLine = meta?.typeLine ?: "",
                colorsMask = meta?.colorsMask ?: 0,
                colorIdentityMask = meta?.colorIdentityMask ?: 0,
                rarity = meta?.rarity ?: CardRarity.COMMON,
                imageUriSmall = meta?.imageUriSmall,
                imageUriNormal = meta?.imageUriNormal,
                imageUriArtCrop = meta?.imageUriArtCrop,
                unitPrice = meta?.priceForFinish(entry.finish),
                priceCurrency = meta?.priceCurrency ?: currency,
                sourceBinderName = entry.sourceBinderId?.let { binderNamesById[it] },
            )
        }
    }

    fun observeValuationHistory(
        binderId: String?,
        store: PriceStore,
    ): Flow<List<ValuationSnapshotRecord>> {
        val query = if (binderId == null) {
            queries.selectTotalValuationHistory(store.dbKey)
        } else {
            queries.selectBinderValuationHistory(binderId, store.dbKey)
        }
        return query.asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map { row ->
                ValuationSnapshotRecord(
                    id = row.id,
                    scopeType = row.scope_type,
                    scopeId = row.scope_id,
                    snapshotDate = row.snapshot_date,
                    provider = PriceStore.fromDbKey(row.provider),
                    currency = Currency.fromCode(row.currency),
                    totalValue = row.total_value,
                    cardCount = row.card_count.toInt(),
                    pricedCardCount = row.priced_card_count.toInt(),
                    createdAt = row.created_at,
                    updatedAt = row.updated_at,
                    deletedAt = row.deleted_at,
                    updatedByDevice = row.updated_by_device,
                )
            }
                // Collapse strictly to 1 daily point per calendar day (YYYY-MM-DD), keeping the latest value of each day
                .groupBy { it.snapshotDate.take(10) }
                .entries
                .map { (dayKey, sameDay) ->
                    val latest = sameDay.maxWith(compareBy<ValuationSnapshotRecord>({ it.updatedAt }, { it.snapshotDate }))
                    latest.copy(snapshotDate = dayKey)
                }
                .sortedBy { it.snapshotDate }
        }
    }

    /**
     * Reactive live smart shopping overview split into:
     * - [SmartShoppingBinderType.MISSING_COMPLETELY]: deck cards with 0 owned copies
     * - [SmartShoppingBinderType.EXTRA_SHARED_COPIES]: deck cards where owned copies > 0 but < total used across decks
     */
    fun observeSmartShoppingOverview(
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Flow<SmartShoppingOverview> = combine(
        queries.selectActiveBinders().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveEntries().asFlow().mapToList(ioDispatcher),
        queries.selectActiveDecks().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveDeckCards().asFlow().mapToList(ioDispatcher),
    ) { binderRows, entryRows, deckRows, deckCardRows ->
        val binders = binderRows.map { it.toModel() }
        val entries = entryRows.map { it.toModel() }
        val decks = deckRows.map { it.toDeckModel() }
        val deckCards = deckCardRows.map { it.toDeckCardModel() }
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency

        val ownedByOracle = DeckOwnershipAnalyzer.computeOwnedByOracle(binders, entries)
        val drafts = DeckOwnershipAnalyzer.computeShoppingDrafts(decks, deckCards, ownedByOracle)
        if (drafts.isEmpty()) {
            return@combine SmartShoppingOverview(currency = currency)
        }

        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = drafts.map { it.representativeScryfallId }.distinct(),
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )

        val items = drafts.map { draft ->
            val meta = lookups[draft.representativeScryfallId]
            SmartShoppingItem(
                oracleId = draft.oracleId,
                representativeScryfallId = draft.representativeScryfallId,
                cardName = meta?.name ?: draft.representativeScryfallId,
                setCode = meta?.setCode ?: "---",
                collectorNumber = meta?.collectorNumber ?: "",
                manaCost = meta?.manaCost,
                typeLine = meta?.typeLine ?: "",
                imageUriSmall = meta?.imageUriSmall,
                imageUriNormal = meta?.imageUriNormal,
                imageUriArtCrop = meta?.imageUriArtCrop,
                unitPrice = meta?.priceForFinish(CardFinish.NONFOIL),
                priceCurrency = meta?.priceCurrency ?: currency,
                ownedQuantity = draft.ownedQuantity,
                totalUsedAcrossDecks = draft.totalUsedAcrossDecks,
                shortfallQuantity = draft.shortfallQuantity,
                usedInDecks = draft.usedInDecks,
                bucket = draft.bucket,
            )
        }.sortedBy { it.cardName.lowercase() }

        SmartShoppingOverview(
            missingItems = items.filter { it.bucket == SmartShoppingBinderType.MISSING_COMPLETELY },
            extraSharedItems = items.filter { it.bucket == SmartShoppingBinderType.EXTRA_SHARED_COPIES },
            currency = currency,
        )
    }

    /**
     * Non-destructive helper that adds missing copies required by [deckId] into [targetBinderId].
     * NEVER modifies `deck_cards` and NEVER moves or deletes entries from other binders or decks.
     */
    suspend fun addMissingDeckCardsToBinder(
        deckId: String,
        targetBinderId: String,
        includeSharedShortfall: Boolean = false,
    ): Int = withContext(ioDispatcher) {
        val now = clockMillis()
        var addedCopies = 0

        userDb.transaction {
            val activeBinders = queries.selectActiveBinders().executeAsList().map { it.toModel() }
            val activeEntries = queries.selectAllActiveEntries().executeAsList().map { it.toModel() }
            val activeDecks = queries.selectActiveDecks().executeAsList().map { it.toDeckModel() }
            val allDeckCards = queries.selectAllActiveDeckCards().executeAsList().map { it.toDeckCardModel() }

            val targetExists = activeBinders.any { it.id == targetBinderId && it.type.isOwnedContainer }
            if (!targetExists) return@transaction

            val ownedByOracle = DeckOwnershipAnalyzer.computeOwnedByOracle(activeBinders, activeEntries)
            val demandByOracle = DeckOwnershipAnalyzer.computeDeckDemandByOracle(activeDecks, allDeckCards)
            val deckPlayableCards = allDeckCards.filter { it.deckId == deckId && it.board != DeckBoard.MAYBEBOARD }
            if (deckPlayableCards.isEmpty()) return@transaction

            deckPlayableCards.groupBy { it.oracleId }.forEach { (oracleId, cardsForOracle) ->
                val deckNeed = cardsForOracle.sumOf { it.totalQuantity }
                val owned = ownedByOracle[oracleId] ?: 0
                val totalNeed = demandByOracle[oracleId]?.sumOf { it.quantity } ?: deckNeed
                val toAdd = if (includeSharedShortfall) {
                    (totalNeed - owned).coerceAtLeast(0)
                } else {
                    (deckNeed - owned).coerceAtLeast(0)
                }
                if (toAdd > 0) {
                    val rep = cardsForOracle.maxByOrNull { it.updatedAt } ?: cardsForOracle.first()
                    addToCollectionInTx(
                        AddToCollectionRequest(
                            binderId = targetBinderId,
                            scryfallId = rep.scryfallId,
                            oracleId = oracleId,
                            quantity = toAdd,
                            finish = rep.finish,
                        ),
                        now = now,
                    )
                    addedCopies += toAdd
                }
            }
        }

        addedCopies
    }

    suspend fun getOwnedQuantityForOracle(oracleId: String): Int = withContext(ioDispatcher) {
        queries.selectOwnedQuantityByOracleId(oracleId).executeAsOne().toInt()
    }

    suspend fun getOwnedQuantitiesForOracles(oracleIds: Collection<String>): Map<String, Int> =
        withContext(ioDispatcher) {
            val unique = oracleIds.distinct()
            if (unique.isEmpty()) return@withContext emptyMap()
            val result = HashMap<String, Int>(unique.size)
            unique.chunked(400).forEach { chunk ->
                queries.selectOwnedQuantitiesByOracleIds(chunk).executeAsList().forEach { row ->
                    result[row.oracle_id] = row.total_qty.toInt()
                }
            }
            result
        }

    suspend fun createOrUpdateBinder(
        id: String? = null,
        name: String,
        type: BinderType,
        description: String?,
        colorHex: String,
        includeInTotalValue: Boolean,
        linkedDeckId: String? = null,
    ): BinderRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = id?.let { queries.selectBinderById(it).executeAsOneOrNull()?.toModel() }
        val effectiveType = existing?.takeIf { it.type == BinderType.DECK_BINDER }?.type ?: type
        val effectiveLinkedDeckId = when (effectiveType) {
            BinderType.DECK_BINDER -> linkedDeckId ?: existing?.linkedDeckId
                ?: throw IllegalArgumentException("Un contenitore deck_binder richiede linkedDeckId.")
            else -> null
        }
        val binder = BinderRecord(
            id = existing?.id ?: generateUuidV7(),
            name = name.trim(),
            type = effectiveType,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            colorHex = colorHex,
            iconName = existing?.iconName ?: when (effectiveType) {
                BinderType.COLLECTION -> "collections_bookmark"
                BinderType.TRADE -> "swap_horiz"
                BinderType.WISHLIST -> "favorite"
                BinderType.CUSTOM -> "folder"
                BinderType.DECK_BINDER -> "style"
            },
            sortOrder = existing?.sortOrder ?: queries.countAllBinders().executeAsOne().toInt(),
            includeInTotalValue = includeInTotalValue,
            linkedDeckId = effectiveLinkedDeckId,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            updatedByDevice = deviceId,
        )
        userDb.transaction {
            persistBinder(binder, now)
        }
        binder
    }

    /**
     * Soft-deletes a regular binder or list.
     * Application guard: refuses raw deletion of a `DECK_BINDER`; caller must use [disassembleCollectionDeck]
     * so physical cards are explicitly returned to their source binders or intentionally deleted.
     */
    suspend fun deleteBinder(binderId: String) = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = queries.selectBinderById(binderId).executeAsOneOrNull()?.toModel() ?: return@withContext
        if (existing.type == BinderType.DECK_BINDER && existing.deletedAt == null) {
            throw DeckInCollectionGuardException(
                com.mtgmanager.core.model.tr(
                    "Questo è un Mazzo in Collezione collegato a una decklist. Usa \"Smonta mazzo\" per decidere dove riporre le carte.",
                    "This is a Collection Deck linked to a decklist. Use \"Disassemble deck\" to choose where to move the cards.",
                ),
            )
        }
        val deleted = existing.copy(updatedAt = now, deletedAt = now, updatedByDevice = deviceId)
        val childEntries = queries.selectActiveEntriesByBinder(binderId).executeAsList().map { it.toModel() }
        userDb.transaction {
            childEntries.forEach { entry ->
                persistEntry(entry.copy(updatedAt = now, deletedAt = now, updatedByDevice = deviceId), now)
            }
            persistBinder(deleted, now)
        }
    }

    /**
     * Adds cards to a binder. If an identical copy (same printing, finish, condition, language, flags, proxy)
     * already exists in the binder and no custom notes/purchase price are supplied, merges quantities cleanly.
     */
    suspend fun addToCollection(request: AddToCollectionRequest): CollectionEntryRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val qty = request.quantity.coerceAtLeast(1)
        var result: CollectionEntryRecord? = null
        userDb.transaction {
            result = addToCollectionInTx(request.copy(quantity = qty), now)
        }
        result!!
    }

    suspend fun updateEntry(updated: CollectionEntryRecord) = withContext(ioDispatcher) {
        val now = clockMillis()
        val normalized = if (updated.quantity <= 0) {
            updated.copy(quantity = 0, updatedAt = now, deletedAt = now, updatedByDevice = deviceId)
        } else {
            updated.copy(updatedAt = now, updatedByDevice = deviceId)
        }
        userDb.transaction {
            persistEntry(normalized, now)
        }
    }

    suspend fun adjustEntryQuantity(entryId: String, delta: Int) = withContext(ioDispatcher) {
        val existing = queries.selectCollectionEntryById(entryId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val nextQty = existing.quantity + delta
        updateEntry(existing.copy(quantity = nextQty))
    }

    suspend fun changeEntryPrinting(entryId: String, newScryfallId: String, newOracleId: String) = withContext(ioDispatcher) {
        val existing = queries.selectCollectionEntryById(entryId).executeAsOneOrNull()?.toModel() ?: return@withContext
        updateEntry(existing.copy(scryfallId = newScryfallId, oracleId = newOracleId))
    }

    suspend fun deleteEntry(entryId: String) = withContext(ioDispatcher) {
        val existing = queries.selectCollectionEntryById(entryId).executeAsOneOrNull()?.toModel() ?: return@withContext
        updateEntry(existing.copy(quantity = 0))
    }

    /**
     * Moves [quantityToMove] copies of [entryId] into [targetBinderId], preserving condition/price/flags
     * and optionally recording [sourceBinderId] (used when moving cards into a Collection Deck).
     */
    suspend fun moveEntryToBinder(
        entryId: String,
        targetBinderId: String,
        quantityToMove: Int? = null,
        recordSourceBinder: Boolean = false,
    ) = withContext(ioDispatcher) {
        val now = clockMillis()
        userDb.transaction {
            val source = queries.selectCollectionEntryById(entryId).executeAsOneOrNull()?.toModel() ?: return@transaction
            if (source.deletedAt != null || source.quantity <= 0 || source.binderId == targetBinderId) return@transaction
            val moveQty = (quantityToMove ?: source.quantity).coerceIn(1, source.quantity)
            moveEntryInTx(
                source = source,
                targetBinderId = targetBinderId,
                moveQty = moveQty,
                sourceBinderIdForTarget = if (recordSourceBinder) source.binderId else null,
                now = now,
            )
        }
    }

    // =========================================================================
    // Collection Deck Lifecycle (Build / Diff / Sync / Disassemble)
    // =========================================================================

    suspend fun planBuildCollectionDeck(deckId: String): BuildCollectionDeckPlan? = withContext(ioDispatcher) {
        val deck = queries.selectDeckById(deckId).executeAsOneOrNull() ?: return@withContext null
        val deckCards = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toDeckCardModel() }
        val activeBinders = queries.selectActiveBinders().executeAsList().map { it.toModel() }
        val activeEntries = queries.selectAllActiveEntries().executeAsList().map { it.toModel() }
        val existingDeckBinder = activeBinders.firstOrNull {
            it.type == BinderType.DECK_BINDER && it.linkedDeckId == deckId
        }

        val allScryfallIds = (deckCards.map { it.scryfallId } + activeEntries.map { it.scryfallId }).distinct()
        val metas = catalogRepository.getCardsMetadataByIds(
            scryfallIds = allScryfallIds,
            store = PriceStore.DEFAULT,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        val namesByScryfall = metas.mapValues { it.value.name }
        val namesByOracle = metas.values.associate { it.oracleId to it.name }

        DeckCollectionReconciler.planBuild(
            deckId = deck.id,
            deckName = deck.name,
            existingDeckBinderId = existingDeckBinder?.id,
            deckCards = deckCards,
            allActiveBinders = activeBinders,
            allActiveEntries = activeEntries,
            cardNamesByScryfall = namesByScryfall,
            cardNamesByOracle = namesByOracle,
        )
    }

    suspend fun computeCollectionDeckDiff(deckId: String): CollectionDeckDiff? = withContext(ioDispatcher) {
        val deck = queries.selectDeckById(deckId).executeAsOneOrNull() ?: return@withContext null
        val deckBinder = queries.selectActiveDeckBinderByDeckId(deckId).executeAsOneOrNull()?.toModel()
            ?: return@withContext null
        val deckCards = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toDeckCardModel() }
        val binderEntries = queries.selectActiveEntriesByBinder(deckBinder.id).executeAsList().map { it.toModel() }

        val allScryfallIds = (deckCards.map { it.scryfallId } + binderEntries.map { it.scryfallId }).distinct()
        val metas = catalogRepository.getCardsMetadataByIds(
            scryfallIds = allScryfallIds,
            store = PriceStore.DEFAULT,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        val namesByScryfall = metas.mapValues { it.value.name }
        val namesByOracle = metas.values.associate { it.oracleId to it.name }

        DeckCollectionReconciler.computeDiff(
            deckId = deck.id,
            deckName = deck.name,
            deckBinderId = deckBinder.id,
            deckCards = deckCards,
            deckBinderEntries = binderEntries,
            cardNamesByScryfall = namesByScryfall,
            cardNamesByOracle = namesByOracle,
        )
    }

    /**
     * Explicit **Sync Deck → Collection** (and initial **Build Collection Deck**):
     * - Creates the linked `DECK_BINDER` (`linked_deck_id = deckId`) if not yet present
     * - Moves required cards from regular binders (storing `source_binder_id` for 1-tap disassembly)
     * - Optionally pulls cards from other Collection Decks and/or creates missing cards as new entries
     * - Returns any extra cards that were removed from the decklist back to their `source_binder_id` (or [fallbackReturnBinderId])
     */
    suspend fun buildOrSyncCollectionDeckFromDecklist(
        deckId: String,
        includeOtherDecks: Boolean = false,
        createMissingCards: Boolean = false,
        fallbackReturnBinderId: String? = null,
    ): BinderRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val deck = queries.selectDeckById(deckId).executeAsOneOrNull()
            ?: throw IllegalArgumentException(com.mtgmanager.core.model.tr("Mazzo non trovato: $deckId", "Deck not found: $deckId"))

        val plan = planBuildCollectionDeck(deckId)
            ?: throw IllegalArgumentException(com.mtgmanager.core.model.tr("Impossibile calcolare il piano per il mazzo: $deckId", "Unable to build plan for deck: $deckId"))

        var resultBinder: BinderRecord? = null

        userDb.transaction {
            val activeBinders = queries.selectActiveBinders().executeAsList().map { it.toModel() }
            val activeBindersById = activeBinders.associateBy { it.id }

            // 1. Ensure linked DECK_BINDER exists
            val deckBinder = activeBinders.firstOrNull {
                it.type == BinderType.DECK_BINDER && it.linkedDeckId == deckId
            } ?: BinderRecord(
                id = generateUuidV7(),
                name = deck.name,
                type = BinderType.DECK_BINDER,
                description = com.mtgmanager.core.model.tr(
                    "Mazzo montato in collezione (${deck.name})",
                    "Physical deck built in collection (${deck.name})",
                ),
                colorHex = "#5B8DEF",
                iconName = "style",
                sortOrder = queries.countAllBinders().executeAsOne().toInt(),
                includeInTotalValue = true,
                linkedDeckId = deck.id,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                updatedByDevice = deviceId,
            ).also { created ->
                persistBinder(created, now)
            }

            // Keep linked binder name synced if deck was renamed
            val syncedBinder = if (deckBinder.name != deck.name) {
                deckBinder.copy(name = deck.name, updatedAt = now, updatedByDevice = deviceId).also {
                    persistBinder(it, now)
                }
            } else {
                deckBinder
            }

            // 2. Move cards IN from regular binders (and optionally other decks), or create missing cards
            plan.allocations.forEach { alloc ->
                when (alloc.bucket) {
                    DeckCardSourceBucket.ALREADY_IN_DECK -> Unit

                    DeckCardSourceBucket.MOVE_FROM_BINDER -> {
                        val srcId = alloc.sourceEntryId ?: return@forEach
                        val src = queries.selectCollectionEntryById(srcId).executeAsOneOrNull()?.toModel()
                            ?: return@forEach
                        if (src.deletedAt == null && src.quantity > 0) {
                            val moveQty = minOf(alloc.quantity, src.quantity)
                            moveEntryInTx(
                                source = src,
                                targetBinderId = syncedBinder.id,
                                moveQty = moveQty,
                                sourceBinderIdForTarget = src.binderId,
                                now = now,
                            )
                        }
                    }

                    DeckCardSourceBucket.MOVE_FROM_OTHER_DECK -> {
                        if (!includeOtherDecks) return@forEach
                        val srcId = alloc.sourceEntryId ?: return@forEach
                        val src = queries.selectCollectionEntryById(srcId).executeAsOneOrNull()?.toModel()
                            ?: return@forEach
                        if (src.deletedAt == null && src.quantity > 0) {
                            val moveQty = minOf(alloc.quantity, src.quantity)
                            // Preserve original regular sourceBinderId if it came from a binder before!
                            val preservedOrigin = src.sourceBinderId?.takeIf {
                                activeBindersById[it]?.type?.isRegularBinder == true
                            }
                            moveEntryInTx(
                                source = src,
                                targetBinderId = syncedBinder.id,
                                moveQty = moveQty,
                                sourceBinderIdForTarget = preservedOrigin,
                                now = now,
                            )
                        }
                    }

                    DeckCardSourceBucket.CREATE_NEW_MISSING -> {
                        if (!createMissingCards) return@forEach
                        addToCollectionInTx(
                            AddToCollectionRequest(
                                binderId = syncedBinder.id,
                                scryfallId = alloc.scryfallId,
                                oracleId = alloc.oracleId,
                                quantity = alloc.quantity,
                                finish = alloc.finish,
                                isProxy = alloc.isProxy,
                            ),
                            now = now,
                        )
                    }
                }
            }

            // 3. Return any EXTRA cards in the deck binder that are no longer needed by the decklist
            val deckCards = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toDeckCardModel() }
            val currentDeckEntries = queries.selectActiveEntriesByBinder(syncedBinder.id).executeAsList().map { it.toModel() }
            val postDiff = DeckCollectionReconciler.computeDiff(
                deckId = deck.id,
                deckName = deck.name,
                deckBinderId = syncedBinder.id,
                deckCards = deckCards,
                deckBinderEntries = currentDeckEntries,
            )

            val defaultReturnId = fallbackReturnBinderId?.takeIf {
                activeBindersById[it]?.type?.isRegularBinder == true
            } ?: activeBinders.firstOrNull { it.type == BinderType.COLLECTION }?.id
                ?: activeBinders.firstOrNull { it.type.isRegularBinder }?.id

            postDiff.mismatches.filter { it.delta < 0 }.forEach { extra ->
                var toRemove = -extra.delta
                val matchingEntries = queries.selectActiveEntriesByBinder(syncedBinder.id)
                    .executeAsList()
                    .map { it.toModel() }
                    .filter {
                        it.scryfallId == extra.scryfallId &&
                            it.finish == extra.finish &&
                            it.isProxy == extra.isProxy
                    }

                for (entry in matchingEntries) {
                    if (toRemove <= 0) break
                    val moveOutQty = minOf(toRemove, entry.quantity)
                    val returnTarget = entry.sourceBinderId?.takeIf {
                        activeBindersById[it]?.type?.isRegularBinder == true
                    } ?: defaultReturnId

                    if (returnTarget != null) {
                        moveEntryInTx(
                            source = entry,
                            targetBinderId = returnTarget,
                            moveQty = moveOutQty,
                            sourceBinderIdForTarget = null,
                            now = now,
                        )
                    } else {
                        val remaining = entry.quantity - moveOutQty
                        persistEntry(
                            entry.copy(
                                quantity = remaining.coerceAtLeast(0),
                                updatedAt = now,
                                deletedAt = if (remaining <= 0) now else null,
                                updatedByDevice = deviceId,
                            ),
                            now,
                        )
                    }
                    toRemove -= moveOutQty
                }
            }

            resultBinder = syncedBinder
        }

        resultBinder!!
    }

    /**
     * Disassembles a physical Collection Deck (`DECK_BINDER`), keeping the abstract decklist untouched.
     * Supports 1-tap return to each card's recorded `source_binder_id`, moving all to one binder, or deleting physical copies.
     */
    suspend fun disassembleCollectionDeck(
        deckId: String,
        mode: DisassembleDeckMode,
        fallbackOrTargetBinderId: String? = null,
    ): Int = withContext(ioDispatcher) {
        val now = clockMillis()
        var affectedCards = 0

        userDb.transaction {
            val deckBinder = queries.selectActiveDeckBinderByDeckId(deckId).executeAsOneOrNull()?.toModel()
                ?: return@transaction
            val entries = queries.selectActiveEntriesByBinder(deckBinder.id).executeAsList().map { it.toModel() }
            val activeBinders = queries.selectActiveBinders().executeAsList().map { it.toModel() }
            val regularBindersById = activeBinders.filter { it.type.isRegularBinder }.associateBy { it.id }

            val fallbackTargetId = fallbackOrTargetBinderId?.takeIf { it in regularBindersById }
                ?: activeBinders.firstOrNull { it.type == BinderType.COLLECTION }?.id
                ?: regularBindersById.keys.firstOrNull()

            entries.forEach { entry ->
                affectedCards += entry.quantity
                when (mode) {
                    DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS -> {
                        val destId = entry.sourceBinderId?.takeIf { it in regularBindersById } ?: fallbackTargetId
                        if (destId != null) {
                            moveEntryInTx(
                                source = entry,
                                targetBinderId = destId,
                                moveQty = entry.quantity,
                                sourceBinderIdForTarget = null,
                                now = now,
                            )
                        } else {
                            persistEntry(entry.copy(quantity = 0, updatedAt = now, deletedAt = now, updatedByDevice = deviceId), now)
                        }
                    }

                    DisassembleDeckMode.MOVE_ALL_TO_BINDER -> {
                        val destId = fallbackTargetId
                            ?: throw IllegalStateException(
                                com.mtgmanager.core.model.tr(
                                    "Nessun raccoglitore di destinazione disponibile.",
                                    "No target binder available.",
                                ),
                            )
                        moveEntryInTx(
                            source = entry,
                            targetBinderId = destId,
                            moveQty = entry.quantity,
                            sourceBinderIdForTarget = null,
                            now = now,
                        )
                    }

                    DisassembleDeckMode.DELETE_FROM_COLLECTION -> {
                        persistEntry(
                            entry.copy(
                                quantity = 0,
                                updatedAt = now,
                                deletedAt = now,
                                updatedByDevice = deviceId,
                            ),
                            now,
                        )
                    }
                }
            }

            // Soft-delete the DECK_BINDER itself while keeping the abstract Deck intact
            persistBinder(
                deckBinder.copy(
                    updatedAt = now,
                    deletedAt = now,
                    updatedByDevice = deviceId,
                ),
                now,
            )
        }

        affectedCards
    }

    /**
     * Records or updates today's single daily valuation snapshot (total + each active binder) in
     * `valuation_snapshots` using calendar date `YYYY-MM-DD`. Repeated collection or price changes
     * on the same day update today's point in-place rather than creating intraday duplicates.
     * Proxies always contribute 0.0.
     */
    @OptIn(ExperimentalTime::class)
    suspend fun recordDailyValuationSnapshots(
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ) = withContext(ioDispatcher) {
        val now = clockMillis()
        val localDate = Instant.fromEpochMilliseconds(now).toLocalDateTime(TimeZone.currentSystemDefault())
        val todayKey = "${localDate.year}-${(localDate.month.ordinal + 1).toString().padStart(2, '0')}-${localDate.day.toString().padStart(2, '0')}"

        val binders = queries.selectActiveBinders().executeAsList().map { it.toModel() }
        val entries = queries.selectAllActiveEntries().executeAsList().map { it.toModel() }
        val existingProviderSnaps = queries.selectAllValuationSnapshotsRaw().executeAsList()
            .filter { it.provider == store.dbKey && it.deleted_at == null }
        val existingTodayByScopeKey = existingProviderSnaps
            .filter { it.snapshot_date == todayKey }
            .associateBy { "${it.scope_type}:${it.scope_id ?: "all"}" }
        val latestTodayAnyFormatByScopeKey = existingProviderSnaps
            .filter { it.snapshot_date.take(10) == todayKey }
            .groupBy { "${it.scope_type}:${it.scope_id ?: "all"}" }
            .mapValues { (_, list) -> list.maxWith(compareBy({ it.updated_at }, { it.snapshot_date })) }

        if (entries.isEmpty() && existingProviderSnaps.isEmpty()) return@withContext

        val lookups = if (entries.isEmpty()) {
            emptyMap()
        } else {
            catalogRepository.getCardsMetadataByIds(
                scryfallIds = entries.map { it.scryfallId },
                store = store,
                metric = metric,
                displayCurrency = displayCurrency,
            )
        }
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        val byBinder = entries.groupBy { it.binderId }

        var totalVal = 0.0
        var totalCards = 0
        var totalPriced = 0

        val snapshots = mutableListOf<ValuationSnapshotRecord>()
        binders.forEach { binder ->
            val list = byBinder[binder.id].orEmpty()
            var bVal = 0.0
            var bCards = 0
            var bPriced = 0
            list.forEach { e ->
                bCards += e.quantity
                if (!e.isProxy) {
                    val p = lookups[e.scryfallId]?.priceForFinish(e.finish)
                    if (p != null) {
                        bPriced += e.quantity
                        bVal += p * e.quantity
                    }
                }
            }
            if (binder.includeInTotalValue) {
                totalVal += bVal
                totalCards += bCards
                totalPriced += bPriced
            }
            val scopeKey = "binder:${binder.id}"
            val exactToday = existingTodayByScopeKey[scopeKey]
            val prevToday = latestTodayAnyFormatByScopeKey[scopeKey]
            val needsUpsert = exactToday == null ||
                prevToday == null ||
                kotlin.math.abs(prevToday.total_value - bVal) >= 0.005 ||
                prevToday.card_count != bCards.toLong() ||
                prevToday.currency != currency.code
            if (needsUpsert) {
                snapshots += ValuationSnapshotRecord(
                    id = exactToday?.id ?: "binder:${binder.id}:$todayKey:${store.dbKey}",
                    scopeType = "binder",
                    scopeId = binder.id,
                    snapshotDate = todayKey,
                    provider = store,
                    currency = currency,
                    totalValue = bVal,
                    cardCount = bCards,
                    pricedCardCount = bPriced,
                    createdAt = exactToday?.created_at ?: now,
                    updatedAt = now,
                    deletedAt = null,
                    updatedByDevice = deviceId,
                )
            }
        }

        val totalScopeKey = "total:all"
        val exactTodayTotal = existingTodayByScopeKey[totalScopeKey]
        val prevTodayTotal = latestTodayAnyFormatByScopeKey[totalScopeKey]
        val totalNeedsUpsert = exactTodayTotal == null ||
            prevTodayTotal == null ||
            kotlin.math.abs(prevTodayTotal.total_value - totalVal) >= 0.005 ||
            prevTodayTotal.card_count != totalCards.toLong() ||
            prevTodayTotal.currency != currency.code
        if (totalNeedsUpsert) {
            snapshots += ValuationSnapshotRecord(
                id = exactTodayTotal?.id ?: "total:all:$todayKey:${store.dbKey}",
                scopeType = "total",
                scopeId = null,
                snapshotDate = todayKey,
                provider = store,
                currency = currency,
                totalValue = totalVal,
                cardCount = totalCards,
                pricedCardCount = totalPriced,
                createdAt = exactTodayTotal?.created_at ?: now,
                updatedAt = now,
                deletedAt = null,
                updatedByDevice = deviceId,
            )
        }

        if (snapshots.isEmpty()) return@withContext

        userDb.transaction {
            snapshots.forEach { snap ->
                queries.upsertValuationSnapshot(
                    id = snap.id,
                    scope_type = snap.scopeType,
                    scope_id = snap.scopeId,
                    snapshot_date = snap.snapshotDate,
                    provider = snap.provider.dbKey,
                    currency = snap.currency.code,
                    total_value = snap.totalValue,
                    card_count = snap.cardCount.toLong(),
                    priced_card_count = snap.pricedCardCount.toLong(),
                    created_at = snap.createdAt,
                    updated_at = snap.updatedAt,
                    updated_by_device = snap.updatedByDevice,
                )
                queries.enqueueOutbox(
                    entity_type = "valuation_snapshots",
                    entity_id = snap.id,
                    operation = "UPSERT",
                    payload_json = json.encodeToString(snap),
                    client_updated_at = snap.updatedAt,
                    created_at = now,
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Internal transactional helpers
    // -------------------------------------------------------------------------

    private fun addToCollectionInTx(request: AddToCollectionRequest, now: Long): CollectionEntryRecord {
        val qty = request.quantity.coerceAtLeast(1)
        val existingMatch = if (
            request.notes.isNullOrBlank() &&
            request.purchasePrice == null &&
            request.sourceBinderId == null
        ) {
            queries.findMatchingCollectionEntry(
                binder_id = request.binderId,
                scryfall_id = request.scryfallId,
                finish = request.finish.dbKey,
                condition = request.condition.code,
                language = request.language.lowercase(),
                is_altered = if (request.isAltered) 1L else 0L,
                is_signed = if (request.isSigned) 1L else 0L,
                is_misprint = if (request.isMisprint) 1L else 0L,
                is_proxy = if (request.isProxy) 1L else 0L,
            ).executeAsOneOrNull()?.toModel()
        } else {
            null
        }

        val record = if (existingMatch != null) {
            existingMatch.copy(
                quantity = existingMatch.quantity + qty,
                updatedAt = now,
                updatedByDevice = deviceId,
            )
        } else {
            CollectionEntryRecord(
                id = generateUuidV7(),
                binderId = request.binderId,
                scryfallId = request.scryfallId,
                oracleId = request.oracleId,
                quantity = qty,
                finish = request.finish,
                condition = request.condition,
                language = request.language.lowercase(),
                isAltered = request.isAltered,
                isSigned = request.isSigned,
                isMisprint = request.isMisprint,
                isProxy = request.isProxy,
                sourceBinderId = request.sourceBinderId,
                purchasePrice = request.purchasePrice,
                purchaseCurrency = request.purchaseCurrency,
                purchasedAt = if (request.purchasePrice != null) now else null,
                notes = request.notes?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                updatedByDevice = deviceId,
            )
        }

        persistEntry(record, now)
        return record
    }

    private fun moveEntryInTx(
        source: CollectionEntryRecord,
        targetBinderId: String,
        moveQty: Int,
        sourceBinderIdForTarget: String?,
        now: Long,
    ) {
        val remaining = source.quantity - moveQty
        if (remaining <= 0) {
            // If returning to a regular binder without custom price/notes, merge into matching stack if present
            val mergeTarget = if (
                sourceBinderIdForTarget == null &&
                source.purchasePrice == null &&
                source.notes.isNullOrBlank()
            ) {
                queries.findMatchingCollectionEntry(
                    binder_id = targetBinderId,
                    scryfall_id = source.scryfallId,
                    finish = source.finish.dbKey,
                    condition = source.condition.code,
                    language = source.language.lowercase(),
                    is_altered = if (source.isAltered) 1L else 0L,
                    is_signed = if (source.isSigned) 1L else 0L,
                    is_misprint = if (source.isMisprint) 1L else 0L,
                    is_proxy = if (source.isProxy) 1L else 0L,
                ).executeAsOneOrNull()?.toModel()?.takeIf { it.id != source.id }
            } else {
                null
            }

            if (mergeTarget != null) {
                persistEntry(
                    mergeTarget.copy(
                        quantity = mergeTarget.quantity + moveQty,
                        updatedAt = now,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
                persistEntry(
                    source.copy(
                        quantity = 0,
                        updatedAt = now,
                        deletedAt = now,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
            } else {
                persistEntry(
                    source.copy(
                        binderId = targetBinderId,
                        sourceBinderId = sourceBinderIdForTarget,
                        updatedAt = now,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
            }
        } else {
            // Split: decrement source and create/merge moved slice in target binder
            persistEntry(
                source.copy(
                    quantity = remaining,
                    updatedAt = now,
                    updatedByDevice = deviceId,
                ),
                now,
            )
            addToCollectionInTx(
                AddToCollectionRequest(
                    binderId = targetBinderId,
                    scryfallId = source.scryfallId,
                    oracleId = source.oracleId,
                    quantity = moveQty,
                    finish = source.finish,
                    condition = source.condition,
                    language = source.language,
                    isAltered = source.isAltered,
                    isSigned = source.isSigned,
                    isMisprint = source.isMisprint,
                    isProxy = source.isProxy,
                    sourceBinderId = sourceBinderIdForTarget,
                    purchasePrice = source.purchasePrice,
                    purchaseCurrency = source.purchaseCurrency,
                    notes = source.notes,
                ),
                now = now,
            )
        }
    }

    private fun persistBinder(binder: BinderRecord, now: Long) {
        queries.upsertBinder(
            id = binder.id,
            name = binder.name,
            type = binder.type.dbKey,
            description = binder.description,
            color_hex = binder.colorHex,
            icon_name = binder.iconName,
            sort_order = binder.sortOrder.toLong(),
            include_in_total_value = if (binder.includeInTotalValue) 1L else 0L,
            linked_deck_id = binder.linkedDeckId,
            created_at = binder.createdAt,
            updated_at = binder.updatedAt,
            deleted_at = binder.deletedAt,
            updated_by_device = binder.updatedByDevice,
        )
        queries.enqueueOutbox(
            entity_type = "binders",
            entity_id = binder.id,
            operation = if (binder.deletedAt != null) "DELETE" else "UPSERT",
            payload_json = json.encodeToString(binder),
            client_updated_at = binder.updatedAt,
            created_at = now,
        )
    }

    private fun persistEntry(entry: CollectionEntryRecord, now: Long) {
        queries.upsertCollectionEntry(
            id = entry.id,
            binder_id = entry.binderId,
            scryfall_id = entry.scryfallId,
            oracle_id = entry.oracleId,
            quantity = entry.quantity.toLong(),
            finish = entry.finish.dbKey,
            condition = entry.condition.code,
            language = entry.language,
            is_altered = if (entry.isAltered) 1L else 0L,
            is_signed = if (entry.isSigned) 1L else 0L,
            is_misprint = if (entry.isMisprint) 1L else 0L,
            is_proxy = if (entry.isProxy) 1L else 0L,
            source_binder_id = entry.sourceBinderId,
            purchase_price = entry.purchasePrice,
            purchase_currency = entry.purchaseCurrency?.code,
            purchased_at = entry.purchasedAt,
            notes = entry.notes,
            created_at = entry.createdAt,
            updated_at = entry.updatedAt,
            deleted_at = entry.deletedAt,
            updated_by_device = entry.updatedByDevice,
        )
        queries.enqueueOutbox(
            entity_type = "collection_entries",
            entity_id = entry.id,
            operation = if (entry.deletedAt != null) "DELETE" else "UPSERT",
            payload_json = json.encodeToString(entry),
            client_updated_at = entry.updatedAt,
            created_at = now,
        )
    }

    private fun com.mtgmanager.core.database.user.Binders.toModel(): BinderRecord = BinderRecord(
        id = id,
        name = name,
        type = BinderType.fromDbKey(type),
        description = description,
        colorHex = color_hex,
        iconName = icon_name,
        sortOrder = sort_order.toInt(),
        includeInTotalValue = include_in_total_value != 0L,
        linkedDeckId = linked_deck_id,
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        updatedByDevice = updated_by_device,
    )

    private fun com.mtgmanager.core.database.user.Collection_entries.toModel(): CollectionEntryRecord =
        CollectionEntryRecord(
            id = id,
            binderId = binder_id,
            scryfallId = scryfall_id,
            oracleId = oracle_id,
            quantity = quantity.toInt(),
            finish = CardFinish.fromDbKey(finish),
            condition = CardCondition.fromCode(condition),
            language = language,
            isAltered = is_altered != 0L,
            isSigned = is_signed != 0L,
            isMisprint = is_misprint != 0L,
            isProxy = is_proxy != 0L,
            sourceBinderId = source_binder_id,
            purchasePrice = purchase_price,
            purchaseCurrency = purchase_currency?.let(Currency::fromCode),
            purchasedAt = purchased_at,
            notes = notes,
            createdAt = created_at,
            updatedAt = updated_at,
            deletedAt = deleted_at,
            updatedByDevice = updated_by_device,
        )

    private fun com.mtgmanager.core.database.user.Decks.toDeckModel(): DeckRecord =
        DeckRecord(
            id = id,
            name = name,
            format = MtgFormat.fromDbKey(format),
            description = description,
            coverScryfallId = cover_scryfall_id,
            colorIdentityMask = color_identity_mask.toInt(),
            createdAt = created_at,
            updatedAt = updated_at,
            deletedAt = deleted_at,
            updatedByDevice = updated_by_device,
        )

    private fun com.mtgmanager.core.database.user.Deck_cards.toDeckCardModel(): DeckCardRecord =
        DeckCardRecord(
            id = id,
            deckId = deck_id,
            scryfallId = scryfall_id,
            oracleId = oracle_id,
            board = DeckBoard.fromDbKey(board),
            quantity = quantity.toInt(),
            proxyQuantity = proxy_quantity.toInt(),
            finish = CardFinish.fromDbKey(finish),
            categoryTag = category_tag,
            isProxy = is_proxy != 0L,
            createdAt = created_at,
            updatedAt = updated_at,
            deletedAt = deleted_at,
            updatedByDevice = updated_by_device,
        )
}
