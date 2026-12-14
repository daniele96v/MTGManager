package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderRecord
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CollectionEntryRecord
import com.mtgmanager.core.model.CollectionEntryView
import com.mtgmanager.core.model.CollectionOverview
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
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
    ) { binderRows, entryRows ->
        val entries = entryRows.map { it.toModel() }
        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfallId },
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        val entriesByBinder = entries.groupBy { it.binderId }

        val binderSummaries = binderRows.map { bRow ->
            val binder = bRow.toModel()
            val binderEntries = entriesByBinder[binder.id].orEmpty()
            var cardsCount = 0
            var pricedCards = 0
            var value = 0.0
            binderEntries.forEach { e ->
                cardsCount += e.quantity
                val unitPrice = lookups[e.scryfallId]?.priceForFinish(e.finish)
                if (unitPrice != null) {
                    pricedCards += e.quantity
                    value += unitPrice * e.quantity
                }
            }
            BinderSummary(
                binder = binder,
                totalCards = cardsCount,
                uniqueCards = binderEntries.map { it.scryfallId }.distinct().size,
                totalValue = value,
                pricedCards = pricedCards,
                currency = currency,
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
    ): Flow<List<CollectionEntryView>> =
        queries.selectActiveEntriesByBinder(binderId)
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
                val currency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
                entries.map { entry ->
                    val meta = lookups[entry.scryfallId]
                    CollectionEntryView(
                        entry = entry,
                        cardName = meta?.name ?: entry.scryfallId,
                        setCode = meta?.setCode ?: "---",
                        setName = meta?.setName ?: "",
                        collectorNumber = meta?.collectorNumber ?: "",
                        typeLine = meta?.typeLine ?: "",
                        colorIdentityMask = meta?.colorIdentityMask ?: 0,
                        rarity = meta?.rarity ?: CardRarity.COMMON,
                        imageUriSmall = meta?.imageUriSmall,
                        imageUriNormal = meta?.imageUriNormal,
                        unitPrice = meta?.priceForFinish(entry.finish),
                        priceCurrency = meta?.priceCurrency ?: currency,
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
        }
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
    ): BinderRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = id?.let { queries.selectBinderById(it).executeAsOneOrNull()?.toModel() }
        val binder = BinderRecord(
            id = existing?.id ?: generateUuidV7(),
            name = name.trim(),
            type = type,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            colorHex = colorHex,
            iconName = existing?.iconName ?: when (type) {
                BinderType.COLLECTION -> "collections_bookmark"
                BinderType.TRADE -> "swap_horiz"
                BinderType.WISHLIST -> "favorite"
                BinderType.CUSTOM -> "folder"
            },
            sortOrder = existing?.sortOrder ?: queries.countAllBinders().executeAsOne().toInt(),
            includeInTotalValue = includeInTotalValue,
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

    suspend fun deleteBinder(binderId: String) = withContext(ioDispatcher) {
        val now = clockMillis()
        val existing = queries.selectBinderById(binderId).executeAsOneOrNull()?.toModel() ?: return@withContext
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
     * Adds cards to a binder. If an identical copy (same printing, finish, condition, language, flags)
     * already exists in the binder and no custom notes/purchase price are supplied, merges quantities cleanly.
     */
    suspend fun addToCollection(request: AddToCollectionRequest): CollectionEntryRecord = withContext(ioDispatcher) {
        val now = clockMillis()
        val qty = request.quantity.coerceAtLeast(1)
        val existingMatch = if (request.notes.isNullOrBlank() && request.purchasePrice == null) {
            queries.findMatchingCollectionEntry(
                binder_id = request.binderId,
                scryfall_id = request.scryfallId,
                finish = request.finish.dbKey,
                condition = request.condition.code,
                language = request.language.lowercase(),
                is_altered = if (request.isAltered) 1L else 0L,
                is_signed = if (request.isSigned) 1L else 0L,
                is_misprint = if (request.isMisprint) 1L else 0L,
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

        userDb.transaction {
            persistEntry(record, now)
        }
        record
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
     * Records today's daily valuation snapshots (total + each active binder) in `valuation_snapshots`
     * for historical portfolio tracking. Safe to call repeatedly: upserts once per day per scope+store.
     */
    @OptIn(ExperimentalTime::class)
    suspend fun recordDailyValuationSnapshots(
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ) = withContext(ioDispatcher) {
        val now = clockMillis()
        val localDate = Instant.fromEpochMilliseconds(now).toLocalDateTime(TimeZone.currentSystemDefault())
        val today = "${localDate.year}-${(localDate.month.ordinal + 1).toString().padStart(2, '0')}-${localDate.day.toString().padStart(2, '0')}"

        val binders = queries.selectActiveBinders().executeAsList().map { it.toModel() }
        val entries = queries.selectAllActiveEntries().executeAsList().map { it.toModel() }
        if (entries.isEmpty()) return@withContext

        val lookups = catalogRepository.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfallId },
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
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
                val p = lookups[e.scryfallId]?.priceForFinish(e.finish)
                if (p != null) {
                    bPriced += e.quantity
                    bVal += p * e.quantity
                }
            }
            if (binder.includeInTotalValue) {
                totalVal += bVal
                totalCards += bCards
                totalPriced += bPriced
            }
            snapshots += ValuationSnapshotRecord(
                id = generateUuidV7(),
                scopeType = "binder",
                scopeId = binder.id,
                snapshotDate = today,
                provider = store,
                currency = currency,
                totalValue = bVal,
                cardCount = bCards,
                pricedCardCount = bPriced,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
                updatedByDevice = deviceId,
            )
        }

        snapshots += ValuationSnapshotRecord(
            id = generateUuidV7(),
            scopeType = "total",
            scopeId = null,
            snapshotDate = today,
            provider = store,
            currency = currency,
            totalValue = totalVal,
            cardCount = totalCards,
            pricedCardCount = totalPriced,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            updatedByDevice = deviceId,
        )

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
                    entity_id = "${snap.scopeType}:${snap.scopeId ?: "all"}:${snap.snapshotDate}:${snap.provider.dbKey}",
                    operation = "UPSERT",
                    payload_json = json.encodeToString(snap),
                    client_updated_at = snap.updatedAt,
                    created_at = now,
                )
            }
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
