package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.BinderRecord
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CollectionEntryRecord
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardOwnershipStatus
import com.mtgmanager.core.model.DeckCardRecord
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.DeckCollectionReconciler
import com.mtgmanager.core.model.DeckInCollectionGuardException
import com.mtgmanager.core.model.DeckLegalityAlertModel
import com.mtgmanager.core.model.DeckOwnershipAnalyzer
import com.mtgmanager.core.model.DeckRecord
import com.mtgmanager.core.model.DeckRuleValidator
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.OfflineCommanderBracketEstimator
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.ValidationSeverity
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.generateUuidV7
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DeckRepository(
    private val userDb: UserDatabase,
    private val catalogRepository: CatalogRepository,
    private val collectionRepository: CollectionRepository,
    private val deviceId: String = "local-device",
    private val clockMillis: () -> Long = ::currentEpochMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries = userDb.userDataQueries
    private val json = Json { encodeDefaults = true }

    fun observeDeckSummaries(
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Flow<List<DeckSummary>> = combine(
        queries.selectActiveDecks().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveDeckCards().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveLegalityAlerts().asFlow().mapToList(ioDispatcher),
        queries.selectActiveBinders().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveEntries().asFlow().mapToList(ioDispatcher),
    ) { deckRows, allCardRows, alertRows, binderRows, allEntryRows ->
        val decks = deckRows.map { it.toModel() }
        val cards = allCardRows.map { it.toModel() }
        val binders = binderRows.map { it.toBinderModel() }
        val allEntries = allEntryRows.map { it.toEntryModel() }
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = (cards.map { it.scryfallId } + decks.mapNotNull { it.coverScryfallId }).distinct(),
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        val cardsByDeck = cards.groupBy { it.deckId }
        val unreadAlertsByDeck = alertRows.filter { it.is_read == 0L }.groupBy { it.deck_id }
        val deckBinderByDeckId = binders
            .filter { it.type == BinderType.DECK_BINDER && it.linkedDeckId != null }
            .associate { it.linkedDeckId!! to it.id }
        val entriesByBinderId = allEntries.groupBy { it.binderId }
        val ownedByOracle = DeckOwnershipAnalyzer.computeOwnedByOracle(binders, allEntries)
        val demandByOracle = DeckOwnershipAnalyzer.computeDeckDemandByOracle(decks, cards)

        decks.map { deck ->
            val deckCards = cardsByDeck[deck.id].orEmpty()
            val deckTotalByOracle = deckCards
                .filter { it.board != DeckBoard.MAYBEBOARD }
                .groupBy { it.oracleId }
                .mapValues { (_, list) -> list.sumOf { it.totalQuantity } }
            val legalities = if (deck.format == MtgFormat.CASUAL) {
                emptyMap()
            } else {
                catalogRepository.getLegalitiesForFormat(deckCards.map { it.oracleId }, deck.format)
            }
            val views = deckCards.map { card ->
                val meta = lookups[card.scryfallId]
                val ownership = DeckOwnershipAnalyzer.evaluateCardOwnership(
                    deckId = deck.id,
                    card = card,
                    deckTotalForOracle = deckTotalByOracle[card.oracleId] ?: card.totalQuantity,
                    ownedByOracle = ownedByOracle,
                    demandByOracle = demandByOracle,
                )
                DeckCardView(
                    entry = card,
                    cardName = meta?.name ?: card.scryfallId,
                    manaCost = meta?.manaCost,
                    cmc = meta?.cmc ?: 0.0,
                    typeLine = meta?.typeLine ?: "",
                    oracleText = meta?.oracleText,
                    colorsMask = meta?.colorsMask ?: 0,
                    colorIdentityMask = meta?.colorIdentityMask ?: 0,
                    setCode = meta?.setCode ?: "---",
                    collectorNumber = meta?.collectorNumber ?: "",
                    rarity = meta?.rarity ?: CardRarity.COMMON,
                    imageUriSmall = meta?.imageUriSmall,
                    imageUriNormal = meta?.imageUriNormal,
                    imageUriArtCrop = meta?.imageUriArtCrop,
                    unitPrice = meta?.priceForFinish(card.finish),
                    priceCurrency = meta?.priceCurrency ?: currency,
                    legalityStatus = if (deck.format == MtgFormat.CASUAL) {
                        LegalityStatus.LEGAL
                    } else {
                        legalities[card.oracleId] ?: LegalityStatus.NOT_LEGAL
                    },
                    ownedQuantity = ownership.ownedQuantity,
                    ownershipStatus = ownership.status,
                    sharedWithDecks = ownership.otherDecks,
                    totalDemandAcrossDecks = ownership.totalDemandAcrossDecks,
                )
            }

            val playableViews = views.filter { it.entry.board != DeckBoard.MAYBEBOARD }
            val ownedCardCount = playableViews.filter { it.ownershipStatus == DeckCardOwnershipStatus.OWNED }.sumOf { it.entry.totalQuantity }
            val sharedCardCount = playableViews.filter { it.ownershipStatus == DeckCardOwnershipStatus.SHARED }.sumOf { it.entry.totalQuantity }
            val missingCardCount = playableViews.filter { it.ownershipStatus == DeckCardOwnershipStatus.MISSING }.sumOf { it.entry.totalQuantity }

            val issues = DeckRuleValidator.validate(deck.format, views)
            val errorCount = issues.count { it.severity == ValidationSeverity.ERROR }
            val coverCardId = deck.coverScryfallId
                ?: views.firstOrNull { it.entry.board == DeckBoard.COMMANDER }?.entry?.scryfallId
                ?: views.firstOrNull()?.entry?.scryfallId
            val coverLookup = coverCardId?.let { lookups[it] }
            val coverUrl = coverLookup?.imageUriNormal ?: coverLookup?.imageUriSmall
                ?: views.firstOrNull { it.entry.board == DeckBoard.COMMANDER }?.imageUriSmall
                ?: views.firstOrNull()?.imageUriSmall
            val coverArtCropUrl = coverLookup?.imageUriArtCrop
                ?: views.firstOrNull { it.entry.board == DeckBoard.COMMANDER }?.let { lookups[it.entry.scryfallId]?.imageUriArtCrop }
                ?: views.firstOrNull()?.let { lookups[it.entry.scryfallId]?.imageUriArtCrop }

            val linkedBinderId = deckBinderByDeckId[deck.id]
            val mismatchCount = if (linkedBinderId != null) {
                DeckCollectionReconciler.computeDiff(
                    deckId = deck.id,
                    deckName = deck.name,
                    deckBinderId = linkedBinderId,
                    deckCards = deckCards,
                    deckBinderEntries = entriesByBinderId[linkedBinderId].orEmpty(),
                ).mismatches.size
            } else {
                0
            }

            val estimatedBracket: CommanderBracket? = if (deck.format.usesCommanderBrackets && views.isNotEmpty()) {
                OfflineCommanderBracketEstimator.estimate(views).calculatedBracket
            } else {
                null
            }

            DeckSummary(
                deck = deck,
                mainCardCount = views.filter { it.entry.board == DeckBoard.MAIN }.sumOf { it.entry.totalQuantity },
                commanderCount = views.filter { it.entry.board == DeckBoard.COMMANDER }.sumOf { it.entry.totalQuantity },
                sideboardCount = views.filter { it.entry.board == DeckBoard.SIDEBOARD }.sumOf { it.entry.totalQuantity },
                estimatedValue = views.filter { it.entry.board != DeckBoard.MAYBEBOARD }.sumOf { it.totalPrice ?: 0.0 },
                currency = currency,
                coverImageUri = coverUrl,
                coverArtCropUri = coverArtCropUrl,
                isValid = errorCount == 0,
                errorCount = errorCount,
                unreadAlertCount = unreadAlertsByDeck[deck.id]?.size ?: 0,
                linkedBinderId = linkedBinderId,
                collectionMismatchCount = mismatchCount,
                proxyCount = views.filter { it.entry.board != DeckBoard.MAYBEBOARD }.sumOf { it.entry.effectiveProxyQuantity },
                estimatedBracket = estimatedBracket,
                ownedCardCount = ownedCardCount,
                sharedCardCount = sharedCardCount,
                missingCardCount = missingCardCount,
            )
        }
    }

    fun observeDeckCards(
        deckId: String,
        format: MtgFormat,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Flow<List<DeckCardView>> = combine(
        queries.selectActiveDeckCards(deckId).asFlow().mapToList(ioDispatcher),
        queries.selectActiveDecks().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveDeckCards().asFlow().mapToList(ioDispatcher),
        queries.selectActiveBinders().asFlow().mapToList(ioDispatcher),
        queries.selectAllActiveEntries().asFlow().mapToList(ioDispatcher),
    ) { rows, deckRows, allDeckCardRows, binderRows, allEntryRows ->
        val entries = rows.map { it.toModel() }
        val decks = deckRows.map { it.toModel() }
        val allDeckCards = allDeckCardRows.map { it.toModel() }
        val binders = binderRows.map { it.toBinderModel() }
        val allEntries = allEntryRows.map { it.toEntryModel() }

        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfallId },
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val legalities = if (format == MtgFormat.CASUAL) {
            emptyMap()
        } else {
            catalogRepository.getLegalitiesForFormat(entries.map { it.oracleId }, format)
        }
        val ownedByOracle = DeckOwnershipAnalyzer.computeOwnedByOracle(binders, allEntries)
        val demandByOracle = DeckOwnershipAnalyzer.computeDeckDemandByOracle(decks, allDeckCards)
        val deckTotalByOracle = entries
            .filter { it.board != DeckBoard.MAYBEBOARD }
            .groupBy { it.oracleId }
            .mapValues { (_, list) -> list.sumOf { it.totalQuantity } }
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency

        entries.map { entry ->
            val meta = lookups[entry.scryfallId]
            val ownership = DeckOwnershipAnalyzer.evaluateCardOwnership(
                deckId = deckId,
                card = entry,
                deckTotalForOracle = deckTotalByOracle[entry.oracleId] ?: entry.totalQuantity,
                ownedByOracle = ownedByOracle,
                demandByOracle = demandByOracle,
            )
            DeckCardView(
                entry = entry,
                cardName = meta?.name ?: entry.scryfallId,
                manaCost = meta?.manaCost,
                cmc = meta?.cmc ?: 0.0,
                typeLine = meta?.typeLine ?: "",
                oracleText = meta?.oracleText,
                colorsMask = meta?.colorsMask ?: 0,
                colorIdentityMask = meta?.colorIdentityMask ?: 0,
                setCode = meta?.setCode ?: "---",
                collectorNumber = meta?.collectorNumber ?: "",
                rarity = meta?.rarity ?: CardRarity.COMMON,
                imageUriSmall = meta?.imageUriSmall,
                imageUriNormal = meta?.imageUriNormal,
                imageUriArtCrop = meta?.imageUriArtCrop,
                unitPrice = meta?.priceForFinish(entry.finish),
                priceCurrency = meta?.priceCurrency ?: currency,
                legalityStatus = if (format == MtgFormat.CASUAL) {
                    LegalityStatus.LEGAL
                } else {
                    legalities[entry.oracleId] ?: LegalityStatus.NOT_LEGAL
                },
                ownedQuantity = ownership.ownedQuantity,
                ownershipStatus = ownership.status,
                sharedWithDecks = ownership.otherDecks,
                totalDemandAcrossDecks = ownership.totalDemandAcrossDecks,
            )
        }
    }

    /**
     * One-shot snapshot of a deck's cards (used for quick TXT copy/export from the deck list without opening the deck).
     */
    suspend fun getDeckCardsSnapshot(
        deckId: String,
        format: MtgFormat,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): List<DeckCardView> = withContext(ioDispatcher) {
        val entries = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toModel() }
        if (entries.isEmpty()) return@withContext emptyList()
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfallId },
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        entries.map { entry ->
            val meta = lookups[entry.scryfallId]
            DeckCardView(
                entry = entry,
                cardName = meta?.name ?: entry.scryfallId,
                manaCost = meta?.manaCost,
                cmc = meta?.cmc ?: 0.0,
                typeLine = meta?.typeLine ?: "",
                oracleText = meta?.oracleText,
                colorsMask = meta?.colorsMask ?: 0,
                colorIdentityMask = meta?.colorIdentityMask ?: 0,
                setCode = meta?.setCode ?: "---",
                collectorNumber = meta?.collectorNumber ?: "",
                rarity = meta?.rarity ?: CardRarity.COMMON,
                imageUriSmall = meta?.imageUriSmall,
                imageUriNormal = meta?.imageUriNormal,
                imageUriArtCrop = meta?.imageUriArtCrop,
                unitPrice = meta?.priceForFinish(entry.finish),
                priceCurrency = meta?.priceCurrency ?: currency,
                legalityStatus = LegalityStatus.LEGAL,
                ownedQuantity = 0,
            )
        }
    }

    fun observeActiveLegalityAlerts(): Flow<List<DeckLegalityAlertModel>> =
        queries.selectAllActiveLegalityAlerts()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows ->
                rows.map { r ->
                    DeckLegalityAlertModel(
                        id = r.id,
                        deckId = r.deck_id,
                        deckName = r.deck_name,
                        oracleId = r.oracle_id,
                        cardName = r.card_name,
                        format = MtgFormat.fromDbKey(r.format),
                        previousStatus = LegalityStatus.fromDbKey(r.previous_status),
                        newStatus = LegalityStatus.fromDbKey(r.new_status),
                        detectedAt = r.detected_at,
                        isRead = r.is_read != 0L,
                    )
                }
            }

    suspend fun createOrUpdateDeck(
        id: String? = null,
        name: String,
        format: MtgFormat,
        description: String?,
    ): DeckRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = id?.let { queries.selectDeckById(it).executeAsOneOrNull()?.toModel() }
        val deck = DeckRecord(
            id = existing?.id ?: generateUuidV7(),
            name = name.trim(),
            format = format,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            coverScryfallId = existing?.coverScryfallId,
            colorIdentityMask = existing?.colorIdentityMask ?: 0,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            updatedByDevice = deviceId,
        )
        userDb.transaction {
            persistDeck(deck, now)
            // Keep linked Collection Deck binder name in sync if present
            val linkedBinder = queries.selectActiveDeckBinderByDeckId(deck.id).executeAsOneOrNull()
            if (linkedBinder != null && linkedBinder.name != deck.name) {
                queries.upsertBinder(
                    id = linkedBinder.id,
                    name = deck.name,
                    type = linkedBinder.type,
                    description = linkedBinder.description,
                    color_hex = linkedBinder.color_hex,
                    icon_name = linkedBinder.icon_name,
                    sort_order = linkedBinder.sort_order,
                    include_in_total_value = linkedBinder.include_in_total_value,
                    linked_deck_id = linkedBinder.linked_deck_id,
                    created_at = linkedBinder.created_at,
                    updated_at = now,
                    deleted_at = linkedBinder.deleted_at,
                    updated_by_device = deviceId,
                )
            }
        }
        if (existing != null && existing.format != format) {
            queries.deleteLegalitySnapshotsForDeck(deck.id)
            reconcileDeckLegality(deck)
        }
        deck
    }

    /**
     * Duplicates an existing deck (metadata + all active cards across all boards) as an independent
     * digital decklist (never steals physical collection cards from a linked DECK_BINDER).
     */
    suspend fun duplicateDeck(sourceDeckId: String): DeckRecord? = withContext(ioDispatcher) {
        val source = queries.selectDeckById(sourceDeckId).executeAsOneOrNull()?.toModel()
            ?: return@withContext null
        val sourceCards = queries.selectActiveDeckCards(sourceDeckId).executeAsList().map { it.toModel() }
        val existingNamesLower = queries.selectActiveDecks().executeAsList()
            .map { it.name.trim().lowercase() }
            .toSet()

        val baseCopyName = "${source.name.trim()} (Copia)"
        val copyName = if (baseCopyName.lowercase() !in existingNamesLower) {
            baseCopyName
        } else {
            var idx = 2
            while ("${source.name.trim()} (Copia $idx)".lowercase() in existingNamesLower) {
                idx++
            }
            "${source.name.trim()} (Copia $idx)"
        }

        val now = clockMillis()
        val newDeckId = generateUuidV7()
        val copyDeck = DeckRecord(
            id = newDeckId,
            name = copyName,
            format = source.format,
            description = source.description,
            coverScryfallId = source.coverScryfallId,
            colorIdentityMask = source.colorIdentityMask,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            updatedByDevice = deviceId,
        )

        userDb.transaction {
            persistDeck(copyDeck, now)
            sourceCards.forEach { card ->
                persistDeckCard(
                    card.copy(
                        id = generateUuidV7(),
                        deckId = newDeckId,
                        createdAt = now,
                        updatedAt = now,
                        deletedAt = null,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
            }
        }
        copyDeck
    }

    /**
     * Soft-deletes a deck.
     * Application guard: refuses deletion if the deck is currently mounted in the Collection (`DECK_BINDER`),
     * enforcing explicit disassembly first so physical collection cards are never accidentally lost.
     */
    suspend fun deleteDeck(deckId: String) = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = queries.selectDeckById(deckId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val linkedBinder = queries.selectActiveDeckBinderByDeckId(deckId).executeAsOneOrNull()
        if (linkedBinder != null) {
            throw DeckInCollectionGuardException(
                com.mtgmanager.core.model.tr(
                    "Questo mazzo è montato nella collezione (\"${linkedBinder.name}\"). Smontalo prima di eliminarlo.",
                    "This deck is built in your collection (\"${linkedBinder.name}\"). Disassemble it before deleting.",
                ),
            )
        }
        val children = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toModel() }
        userDb.transaction {
            children.forEach { card ->
                persistDeckCard(card.copy(updatedAt = now, deletedAt = now, updatedByDevice = deviceId), now)
            }
            persistDeck(existing.copy(updatedAt = now, deletedAt = now, updatedByDevice = deviceId), now)
            queries.deleteLegalitySnapshotsForDeck(deckId)
        }
    }

    suspend fun addCardToDeck(
        deckId: String,
        scryfallId: String,
        oracleId: String,
        board: DeckBoard,
        quantity: Int = 1,
        proxyQuantity: Int = 0,
        finish: CardFinish = CardFinish.NONFOIL,
        categoryTag: String? = null,
    ): DeckCardRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val realQty = quantity.coerceAtLeast(0)
        val pQty = proxyQuantity.coerceAtLeast(0)
        val effectiveReal = if (realQty == 0 && pQty == 0) 1 else realQty
        val existing = queries.findMatchingDeckCard(
            deck_id = deckId,
            scryfall_id = scryfallId,
            board = board.dbKey,
            finish = finish.dbKey,
        ).executeAsOneOrNull()?.toModel()

        val record = if (existing != null) {
            val nextReal = existing.realQuantity + effectiveReal
            val nextProxy = existing.effectiveProxyQuantity + pQty
            existing.copy(
                quantity = nextReal,
                proxyQuantity = nextProxy,
                isProxy = nextReal == 0 && nextProxy > 0,
                categoryTag = categoryTag ?: existing.categoryTag,
                updatedAt = now,
                updatedByDevice = deviceId,
            )
        } else {
            DeckCardRecord(
                id = generateUuidV7(),
                deckId = deckId,
                scryfallId = scryfallId,
                oracleId = oracleId,
                board = board,
                quantity = effectiveReal,
                proxyQuantity = pQty,
                finish = finish,
                categoryTag = categoryTag?.trim()?.takeIf { it.isNotEmpty() },
                isProxy = effectiveReal == 0 && pQty > 0,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                updatedByDevice = deviceId,
            )
        }

        userDb.transaction {
            persistDeckCard(record, now)
        }
        refreshDeckDerivedMetadata(deckId)
        recordLegalityBaselineForCard(deckId, oracleId)
        record
    }

    suspend fun adjustDeckCardQuantity(deckCardId: String, delta: Int) = withContext(ioDispatcher) {
        val existing = queries.selectDeckCardById(deckCardId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val now = clockMillis()
        val curReal = existing.realQuantity
        val curProxy = existing.effectiveProxyQuantity

        val nextReal: Int
        val nextProxy: Int
        if (curReal > 0 || delta > 0) {
            nextReal = (curReal + delta).coerceAtLeast(0)
            nextProxy = curProxy
        } else {
            nextReal = 0
            nextProxy = (curProxy + delta).coerceAtLeast(0)
        }

        val total = nextReal + nextProxy
        val updated = if (total <= 0) {
            existing.copy(
                quantity = 0,
                proxyQuantity = 0,
                isProxy = false,
                updatedAt = now,
                deletedAt = now,
                updatedByDevice = deviceId,
            )
        } else {
            existing.copy(
                quantity = nextReal,
                proxyQuantity = nextProxy,
                isProxy = nextReal == 0 && nextProxy > 0,
                updatedAt = now,
                updatedByDevice = deviceId,
            )
        }
        userDb.transaction {
            persistDeckCard(updated, now)
        }
        refreshDeckDerivedMetadata(existing.deckId)
    }

    suspend fun adjustDeckCardProxyQuantity(deckCardId: String, delta: Int) = withContext(ioDispatcher) {
        val existing = queries.selectDeckCardById(deckCardId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val now = clockMillis()
        val nextReal = existing.realQuantity
        val nextProxy = (existing.effectiveProxyQuantity + delta).coerceAtLeast(0)
        val total = nextReal + nextProxy
        val updated = if (total <= 0) {
            existing.copy(
                quantity = 0,
                proxyQuantity = 0,
                isProxy = false,
                updatedAt = now,
                deletedAt = now,
                updatedByDevice = deviceId,
            )
        } else {
            existing.copy(
                quantity = nextReal,
                proxyQuantity = nextProxy,
                isProxy = nextReal == 0 && nextProxy > 0,
                updatedAt = now,
                updatedByDevice = deviceId,
            )
        }
        userDb.transaction {
            persistDeckCard(updated, now)
        }
        refreshDeckDerivedMetadata(existing.deckId)
    }

    /**
     * Explicit **Sync Collection → Deck**:
     * Updates playable `deck_cards` (non-Maybeboard) so quantities & proxy counts match the physical
     * copies currently stored in the linked `DECK_BINDER`. Preserves Commander/Sideboard assignments where possible.
     */
    suspend fun syncDecklistFromCollectionDeck(deckId: String): Int = withContext(ioDispatcher) {
        val now = clockMillis()
        val deckBinder = queries.selectActiveDeckBinderByDeckId(deckId).executeAsOneOrNull()
            ?: return@withContext 0
        val binderEntries = queries.selectActiveEntriesByBinder(deckBinder.id).executeAsList().map { it.toEntryModel() }
        val existingDeckCards = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toModel() }

        // Group physical copies by (scryfallId, finish) -> (realQty, proxyQty, oracleId)
        data class PhysicalBucket(val oracleId: String, var realQty: Int = 0, var proxyQty: Int = 0)

        val physicalByKey = LinkedHashMap<Pair<String, CardFinish>, PhysicalBucket>()
        binderEntries.forEach { e ->
            val key = e.scryfallId to e.finish
            val bucket = physicalByKey.getOrPut(key) { PhysicalBucket(e.oracleId) }
            if (e.isProxy) bucket.proxyQty += e.quantity else bucket.realQty += e.quantity
        }

        val playableExisting = existingDeckCards.filter { it.board != DeckBoard.MAYBEBOARD }
        val preferredBoardByOracle = playableExisting.associate { it.oracleId to it.board }
        var changedRows = 0

        userDb.transaction {
            // Soft-delete existing playable rows that no longer match physical entries, or update matching ones in place
            val remainingPhysical = physicalByKey.toMutableMap()

            playableExisting.forEach { card ->
                val key = card.scryfallId to card.finish
                val bucket = remainingPhysical.remove(key)
                if (bucket == null || (bucket.realQty + bucket.proxyQty) <= 0) {
                    persistDeckCard(
                        card.copy(
                            quantity = 0,
                            proxyQuantity = 0,
                            isProxy = false,
                            updatedAt = now,
                            deletedAt = now,
                            updatedByDevice = deviceId,
                        ),
                        now,
                    )
                    changedRows++
                } else if (card.realQuantity != bucket.realQty || card.effectiveProxyQuantity != bucket.proxyQty) {
                    persistDeckCard(
                        card.copy(
                            quantity = bucket.realQty,
                            proxyQuantity = bucket.proxyQty,
                            isProxy = bucket.realQty == 0 && bucket.proxyQty > 0,
                            updatedAt = now,
                            updatedByDevice = deviceId,
                        ),
                        now,
                    )
                    changedRows++
                }
            }

            // Insert any physical cards not yet present in the decklist
            remainingPhysical.forEach { (key, bucket) ->
                val (scryfallId, finish) = key
                if (bucket.realQty + bucket.proxyQty <= 0) return@forEach
                val board = preferredBoardByOracle[bucket.oracleId] ?: DeckBoard.MAIN
                persistDeckCard(
                    DeckCardRecord(
                        id = generateUuidV7(),
                        deckId = deckId,
                        scryfallId = scryfallId,
                        oracleId = bucket.oracleId,
                        board = board,
                        quantity = bucket.realQty,
                        proxyQuantity = bucket.proxyQty,
                        finish = finish,
                        categoryTag = null,
                        isProxy = bucket.realQty == 0 && bucket.proxyQty > 0,
                        createdAt = now,
                        updatedAt = now,
                        deletedAt = null,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
                changedRows++
            }
        }

        refreshDeckDerivedMetadata(deckId)
        changedRows
    }

    suspend fun moveDeckCardBoard(deckCardId: String, targetBoard: DeckBoard) = withContext(ioDispatcher) {
        val existing = queries.selectDeckCardById(deckCardId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val now = clockMillis()
        userDb.transaction {
            persistDeckCard(existing.copy(board = targetBoard, updatedAt = now, updatedByDevice = deviceId), now)
        }
        refreshDeckDerivedMetadata(existing.deckId)
    }

    suspend fun changeCardPrinting(deckCardId: String, newScryfallId: String, newOracleId: String) = withContext(ioDispatcher) {
        val existing = queries.selectDeckCardById(deckCardId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val now = clockMillis()
        userDb.transaction {
            persistDeckCard(
                existing.copy(
                    scryfallId = newScryfallId,
                    oracleId = newOracleId,
                    updatedAt = now,
                    updatedByDevice = deviceId,
                ),
                now,
            )
        }
        refreshDeckDerivedMetadata(existing.deckId)
        recordLegalityBaselineForCard(existing.deckId, newOracleId)
    }

    suspend fun markAlertRead(alertId: String) = withContext(ioDispatcher) {
        queries.markLegalityAlertRead(alertId)
    }

    suspend fun markDeckAlertsRead(deckId: String) = withContext(ioDispatcher) {
        queries.markDeckLegalityAlertsRead(deckId)
    }

    suspend fun dismissAlert(alertId: String) = withContext(ioDispatcher) {
        queries.dismissLegalityAlert(clockMillis(), alertId)
    }

    suspend fun dismissAllAlerts() = withContext(ioDispatcher) {
        queries.dismissAllLegalityAlerts(clockMillis())
    }

    suspend fun reconcileAllDecksLegality(): Int = withContext(ioDispatcher) {
        val decks = queries.selectActiveDecks().executeAsList().map { it.toModel() }
        var totalNewAlerts = 0
        decks.forEach { deck ->
            totalNewAlerts += reconcileDeckLegality(deck)
        }
        totalNewAlerts
    }

    private suspend fun reconcileDeckLegality(deck: DeckRecord): Int {
        if (deck.format == MtgFormat.CASUAL) return 0
        val now = clockMillis()
        val deckCards = queries.selectActiveDeckCards(deck.id)
            .executeAsList()
            .map { it.toModel() }
            .filter { it.board.countsTowardLegality }

        if (deckCards.isEmpty()) return 0

        val oracleIds = deckCards.map { it.oracleId }.distinct()
        val currentLegalities = catalogRepository.getLegalitiesForFormat(oracleIds, deck.format)
        if (currentLegalities.isEmpty()) return 0

        val snapshots = queries.selectLegalitySnapshotsForDeck(deck.id, deck.format.dbKey)
            .executeAsList()
            .associateBy { it.oracle_id }

        val cardMeta = catalogRepository.getCardsMetadataByIds(
            scryfallIds = deckCards.map { it.scryfallId },
            store = PriceStore.DEFAULT,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        val oracleNames = catalogRepository.getCardNamesByOracleIds(oracleIds)
        val nameByOracle = deckCards.associate { c ->
            c.oracleId to (cardMeta[c.scryfallId]?.name ?: oracleNames[c.oracleId])
        }

        var newAlerts = 0
        userDb.transaction {
            oracleIds.forEach { oracleId ->
                // Never treat a card missing from the local catalog as NOT_LEGAL (prevents false
                // "Non legale -> Legale" alerts when cloud decks sync before a catalog update).
                val currentStatus = currentLegalities[oracleId] ?: return@forEach
                val previous = snapshots[oracleId]?.last_known_status?.let(LegalityStatus::fromDbKey)

                val resolvedName = nameByOracle[oracleId]
                if (previous != null && previous != currentStatus && !resolvedName.isNullOrBlank()) {
                    queries.insertLegalityAlert(
                        id = generateUuidV7(),
                        deck_id = deck.id,
                        oracle_id = oracleId,
                        card_name = resolvedName,
                        format = deck.format.dbKey,
                        previous_status = previous.dbKey,
                        new_status = currentStatus.dbKey,
                        detected_at = now,
                    )
                    newAlerts++
                }

                queries.upsertLegalitySnapshot(
                    deck_id = deck.id,
                    oracle_id = oracleId,
                    format = deck.format.dbKey,
                    last_known_status = currentStatus.dbKey,
                    checked_at = now,
                )
            }
        }
        return newAlerts
    }

    private suspend fun recordLegalityBaselineForCard(deckId: String, oracleId: String) {
        val deck = queries.selectDeckById(deckId).executeAsOneOrNull()?.toModel() ?: return
        if (deck.format == MtgFormat.CASUAL) return
        val status = catalogRepository.getLegalitiesForFormat(listOf(oracleId), deck.format)[oracleId] ?: return
        queries.upsertLegalitySnapshot(
            deck_id = deck.id,
            oracle_id = oracleId,
            format = deck.format.dbKey,
            last_known_status = status.dbKey,
            checked_at = clockMillis(),
        )
    }

    suspend fun updateDeckCover(deckId: String, coverScryfallId: String?) = withContext(ioDispatcher) {
        val deck = queries.selectDeckById(deckId).executeAsOneOrNull()?.toModel() ?: return@withContext
        val now = clockMillis()
        if (coverScryfallId == null) {
            userDb.transaction {
                persistDeck(
                    deck.copy(
                        coverScryfallId = null,
                        updatedAt = now,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
            }
            refreshDeckDerivedMetadata(deckId)
        } else {
            userDb.transaction {
                persistDeck(
                    deck.copy(
                        coverScryfallId = coverScryfallId,
                        updatedAt = now,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
            }
        }
    }

    private suspend fun refreshDeckDerivedMetadata(deckId: String) {
        val deck = queries.selectDeckById(deckId).executeAsOneOrNull()?.toModel() ?: return
        val cards = queries.selectActiveDeckCards(deckId).executeAsList().map { it.toModel() }
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = cards.map { it.scryfallId },
            store = PriceStore.DEFAULT,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        val commanders = cards.filter { it.board == DeckBoard.COMMANDER }
        val identitySource = if (commanders.isNotEmpty()) commanders else cards.filter { it.board.countsTowardPlayableDeck }
        val identityMask = identitySource.fold(0) { acc, c -> acc or (lookups[c.scryfallId]?.colorIdentityMask ?: 0) }
        val coverId = deck.coverScryfallId
            ?: commanders.firstOrNull()?.scryfallId
            ?: cards.firstOrNull()?.scryfallId

        if (identityMask != deck.colorIdentityMask || coverId != deck.coverScryfallId) {
            val now = clockMillis()
            userDb.transaction {
                persistDeck(
                    deck.copy(
                        colorIdentityMask = identityMask,
                        coverScryfallId = coverId,
                        updatedAt = now,
                        updatedByDevice = deviceId,
                    ),
                    now,
                )
            }
        }
    }

    private fun persistDeck(deck: DeckRecord, now: Long) {
        queries.upsertDeck(
            id = deck.id,
            name = deck.name,
            format = deck.format.dbKey,
            description = deck.description,
            cover_scryfall_id = deck.coverScryfallId,
            color_identity_mask = deck.colorIdentityMask.toLong(),
            created_at = deck.createdAt,
            updated_at = deck.updatedAt,
            deleted_at = deck.deletedAt,
            updated_by_device = deck.updatedByDevice,
        )
        queries.enqueueOutbox(
            entity_type = "decks",
            entity_id = deck.id,
            operation = if (deck.deletedAt != null) "DELETE" else "UPSERT",
            payload_json = json.encodeToString(deck),
            client_updated_at = deck.updatedAt,
            created_at = now,
        )
    }

    private fun persistDeckCard(card: DeckCardRecord, now: Long) {
        queries.upsertDeckCard(
            id = card.id,
            deck_id = card.deckId,
            scryfall_id = card.scryfallId,
            oracle_id = card.oracleId,
            board = card.board.dbKey,
            quantity = card.quantity.toLong(),
            proxy_quantity = card.proxyQuantity.toLong(),
            finish = card.finish.dbKey,
            category_tag = card.categoryTag,
            is_proxy = if (card.isProxy) 1L else 0L,
            created_at = card.createdAt,
            updated_at = card.updatedAt,
            deleted_at = card.deletedAt,
            updated_by_device = card.updatedByDevice,
        )
        queries.enqueueOutbox(
            entity_type = "deck_cards",
            entity_id = card.id,
            operation = if (card.deletedAt != null) "DELETE" else "UPSERT",
            payload_json = json.encodeToString(card),
            client_updated_at = card.updatedAt,
            created_at = now,
        )
    }

    private fun com.mtgmanager.core.database.user.Binders.toBinderModel(): BinderRecord = BinderRecord(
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

    private fun com.mtgmanager.core.database.user.Decks.toModel(): DeckRecord = DeckRecord(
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

    private fun com.mtgmanager.core.database.user.Deck_cards.toModel(): DeckCardRecord = DeckCardRecord(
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

    private fun com.mtgmanager.core.database.user.Collection_entries.toEntryModel(): CollectionEntryRecord =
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
}
