package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardRecord
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.DeckLegalityAlertModel
import com.mtgmanager.core.model.DeckRecord
import com.mtgmanager.core.model.DeckRuleValidator
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MtgFormat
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
    ) { deckRows, allCardRows, alertRows ->
        val decks = deckRows.map { it.toModel() }
        val cards = allCardRows.map { it.toModel() }
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = (cards.map { it.scryfallId } + decks.mapNotNull { it.coverScryfallId }).distinct(),
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        val cardsByDeck = cards.groupBy { it.deckId }
        val unreadAlertsByDeck = alertRows.filter { it.is_read == 0L }.groupBy { it.deck_id }

        decks.map { deck ->
            val deckCards = cardsByDeck[deck.id].orEmpty()
            val legalities = if (deck.format == MtgFormat.CASUAL) {
                emptyMap()
            } else {
                catalogRepository.getLegalitiesForFormat(deckCards.map { it.oracleId }, deck.format)
            }
            val views = deckCards.map { card ->
                val meta = lookups[card.scryfallId]
                DeckCardView(
                    entry = card,
                    cardName = meta?.name ?: card.scryfallId,
                    manaCost = meta?.manaCost,
                    cmc = meta?.cmc ?: 0.0,
                    typeLine = meta?.typeLine ?: "",
                    colorsMask = meta?.colorsMask ?: 0,
                    colorIdentityMask = meta?.colorIdentityMask ?: 0,
                    setCode = meta?.setCode ?: "---",
                    collectorNumber = meta?.collectorNumber ?: "",
                    imageUriSmall = meta?.imageUriSmall,
                    imageUriNormal = meta?.imageUriNormal,
                    unitPrice = meta?.priceForFinish(card.finish),
                    priceCurrency = meta?.priceCurrency ?: currency,
                    legalityStatus = if (deck.format == MtgFormat.CASUAL) {
                        LegalityStatus.LEGAL
                    } else {
                        legalities[card.oracleId] ?: LegalityStatus.NOT_LEGAL
                    },
                    ownedQuantity = 0,
                )
            }

            val issues = DeckRuleValidator.validate(deck.format, views)
            val errorCount = issues.count { it.severity == ValidationSeverity.ERROR }
            val coverUrl = deck.coverScryfallId?.let { lookups[it]?.imageUriNormal ?: lookups[it]?.imageUriSmall }
                ?: views.firstOrNull { it.entry.board == DeckBoard.COMMANDER }?.imageUriSmall
                ?: views.firstOrNull()?.imageUriSmall

            DeckSummary(
                deck = deck,
                mainCardCount = views.filter { it.entry.board == DeckBoard.MAIN }.sumOf { it.entry.quantity },
                commanderCount = views.filter { it.entry.board == DeckBoard.COMMANDER }.sumOf { it.entry.quantity },
                sideboardCount = views.filter { it.entry.board == DeckBoard.SIDEBOARD }.sumOf { it.entry.quantity },
                estimatedValue = views.filter { it.entry.board != DeckBoard.MAYBEBOARD }.sumOf { it.totalPrice ?: 0.0 },
                currency = currency,
                coverImageUri = coverUrl,
                isValid = errorCount == 0,
                errorCount = errorCount,
                unreadAlertCount = unreadAlertsByDeck[deck.id]?.size ?: 0,
            )
        }
    }

    fun observeDeckCards(
        deckId: String,
        format: MtgFormat,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Flow<List<DeckCardView>> =
        queries.selectActiveDeckCards(deckId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows ->
                val entries = rows.map { it.toModel() }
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
                val ownedMap = collectionRepository.getOwnedQuantitiesForOracles(entries.map { it.oracleId })
                val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency

                entries.map { entry ->
                    val meta = lookups[entry.scryfallId]
                    DeckCardView(
                        entry = entry,
                        cardName = meta?.name ?: entry.scryfallId,
                        manaCost = meta?.manaCost,
                        cmc = meta?.cmc ?: 0.0,
                        typeLine = meta?.typeLine ?: "",
                        colorsMask = meta?.colorsMask ?: 0,
                        colorIdentityMask = meta?.colorIdentityMask ?: 0,
                        setCode = meta?.setCode ?: "---",
                        collectorNumber = meta?.collectorNumber ?: "",
                        imageUriSmall = meta?.imageUriSmall,
                        imageUriNormal = meta?.imageUriNormal,
                        unitPrice = meta?.priceForFinish(entry.finish),
                        priceCurrency = meta?.priceCurrency ?: currency,
                        legalityStatus = if (format == MtgFormat.CASUAL) {
                            LegalityStatus.LEGAL
                        } else {
                            legalities[entry.oracleId] ?: LegalityStatus.NOT_LEGAL
                        },
                        ownedQuantity = ownedMap[entry.oracleId] ?: 0,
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
        }
        // If format changed, reset baseline snapshots cleanly for the new format
        if (existing != null && existing.format != format) {
            queries.deleteLegalitySnapshotsForDeck(deck.id)
            reconcileDeckLegality(deck)
        }
        deck
    }

    suspend fun deleteDeck(deckId: String) = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = queries.selectDeckById(deckId).executeAsOneOrNull()?.toModel() ?: return@withContext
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
        finish: CardFinish = CardFinish.NONFOIL,
        categoryTag: String? = null,
    ): DeckCardRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val qty = quantity.coerceAtLeast(1)
        val existing = queries.findMatchingDeckCard(
            deck_id = deckId,
            scryfall_id = scryfallId,
            board = board.dbKey,
            finish = finish.dbKey,
        ).executeAsOneOrNull()?.toModel()

        val record = if (existing != null) {
            existing.copy(
                quantity = existing.quantity + qty,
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
                quantity = qty,
                finish = finish,
                categoryTag = categoryTag?.trim()?.takeIf { it.isNotEmpty() },
                isProxy = false,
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
        val nextQty = existing.quantity + delta
        val now = clockMillis()
        val updated = if (nextQty <= 0) {
            existing.copy(quantity = 0, updatedAt = now, deletedAt = now, updatedByDevice = deviceId)
        } else {
            existing.copy(quantity = nextQty, updatedAt = now, updatedByDevice = deviceId)
        }
        userDb.transaction {
            persistDeckCard(updated, now)
        }
        refreshDeckDerivedMetadata(existing.deckId)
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

    /**
     * Reactive legality reconciliation run automatically after every catalog/legality update.
     * Detects bans, unbans, restrictions, and format rotations across all saved decks and generates
     * targeted alerts in `deck_legality_alerts`.
     */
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
        if (currentLegalities.isEmpty()) return 0 // Catalog legalities not imported yet

        val snapshots = queries.selectLegalitySnapshotsForDeck(deck.id, deck.format.dbKey)
            .executeAsList()
            .associateBy { it.oracle_id }

        val cardMeta = catalogRepository.getCardsMetadataByIds(
            scryfallIds = deckCards.map { it.scryfallId },
            store = PriceStore.DEFAULT,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        val nameByOracle = deckCards.associate { c -> c.oracleId to (cardMeta[c.scryfallId]?.name ?: c.scryfallId) }

        var newAlerts = 0
        userDb.transaction {
            oracleIds.forEach { oracleId ->
                val currentStatus = currentLegalities[oracleId] ?: LegalityStatus.NOT_LEGAL
                val previous = snapshots[oracleId]?.last_known_status?.let(LegalityStatus::fromDbKey)

                if (previous != null && previous != currentStatus) {
                    queries.insertLegalityAlert(
                        id = generateUuidV7(),
                        deck_id = deck.id,
                        oracle_id = oracleId,
                        card_name = nameByOracle[oracleId] ?: oracleId,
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
        val coverId = commanders.firstOrNull()?.scryfallId ?: cards.firstOrNull()?.scryfallId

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
        finish = CardFinish.fromDbKey(finish),
        categoryTag = category_tag,
        isProxy = is_proxy != 0L,
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        updatedByDevice = updated_by_device,
    )
}
