package com.mtgmanager.core.database.repository

import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.BackupBinderDto
import com.mtgmanager.core.model.BackupCollectionEntryDto
import com.mtgmanager.core.model.BackupDeckCardDto
import com.mtgmanager.core.model.BackupDeckDto
import com.mtgmanager.core.model.BackupSettingsDto
import com.mtgmanager.core.model.BackupValuationSnapshotDto
import com.mtgmanager.core.model.LocalBackupArchive
import com.mtgmanager.core.model.LocalBackupCodec
import com.mtgmanager.core.model.LocalBackupRestoreResult
import com.mtgmanager.core.model.LwwResolver
import com.mtgmanager.core.model.currentEpochMillis
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Full manual local backup & restore for `user_data.db` as human-readable `.json`.
 * Restored records are automatically enqueued into `sync_outbox` so cloud sync propagates them too.
 */
class LocalBackupRepository(
    private val userDb: UserDatabase,
    private val cloudSyncLocalStore: CloudSyncLocalStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries = userDb.userDataQueries

    @OptIn(ExperimentalTime::class)
    suspend fun exportBackup(): Pair<String, String> = withContext(ioDispatcher) {
        val now = currentEpochMillis()
        val settings = queries.selectSettings().executeAsOneOrNull()?.let { s ->
            BackupSettingsDto(
                priceProvider = s.price_provider,
                priceMetric = s.price_metric,
                displayCurrency = s.display_currency,
                themeMode = s.theme_mode,
                preferredLanguage = s.preferred_language,
                autoUpdateWifiOnly = s.auto_update_wifi_only != 0L,
                legalityAlertsEnabled = s.legality_alerts_enabled != 0L,
                updatedAt = s.updated_at,
                updatedByDevice = s.updated_by_device,
            )
        }
        val binders = queries.selectAllBindersRaw().executeAsList().map { b ->
            BackupBinderDto(
                id = b.id,
                name = b.name,
                type = b.type,
                description = b.description,
                colorHex = b.color_hex,
                iconName = b.icon_name,
                sortOrder = b.sort_order.toInt(),
                includeInTotalValue = b.include_in_total_value != 0L,
                linkedDeckId = b.linked_deck_id,
                createdAt = b.created_at,
                updatedAt = b.updated_at,
                deletedAt = b.deleted_at,
                updatedByDevice = b.updated_by_device,
            )
        }
        val entries = queries.selectAllCollectionEntriesRaw().executeAsList().map { e ->
            BackupCollectionEntryDto(
                id = e.id,
                binderId = e.binder_id,
                scryfallId = e.scryfall_id,
                oracleId = e.oracle_id,
                quantity = e.quantity.toInt(),
                finish = e.finish,
                condition = e.condition,
                language = e.language,
                isAltered = e.is_altered != 0L,
                isSigned = e.is_signed != 0L,
                isMisprint = e.is_misprint != 0L,
                isProxy = e.is_proxy != 0L,
                sourceBinderId = e.source_binder_id,
                purchasePrice = e.purchase_price,
                purchaseCurrency = e.purchase_currency,
                purchasedAt = e.purchased_at,
                notes = e.notes,
                createdAt = e.created_at,
                updatedAt = e.updated_at,
                deletedAt = e.deleted_at,
                updatedByDevice = e.updated_by_device,
            )
        }
        val decks = queries.selectAllDecksRaw().executeAsList().map { d ->
            BackupDeckDto(
                id = d.id,
                name = d.name,
                format = d.format,
                description = d.description,
                coverScryfallId = d.cover_scryfall_id,
                colorIdentityMask = d.color_identity_mask.toInt(),
                createdAt = d.created_at,
                updatedAt = d.updated_at,
                deletedAt = d.deleted_at,
                updatedByDevice = d.updated_by_device,
            )
        }
        val deckCards = queries.selectAllDeckCardsRaw().executeAsList().map { dc ->
            BackupDeckCardDto(
                id = dc.id,
                deckId = dc.deck_id,
                scryfallId = dc.scryfall_id,
                oracleId = dc.oracle_id,
                board = dc.board,
                quantity = dc.quantity.toInt(),
                finish = dc.finish,
                categoryTag = dc.category_tag,
                isProxy = dc.is_proxy != 0L,
                proxyQuantity = dc.proxy_quantity.toInt(),
                createdAt = dc.created_at,
                updatedAt = dc.updated_at,
                deletedAt = dc.deleted_at,
                updatedByDevice = dc.updated_by_device,
            )
        }
        val snapshots = queries.selectAllValuationSnapshotsRaw().executeAsList().map { snap ->
            BackupValuationSnapshotDto(
                id = snap.id,
                scopeType = snap.scope_type,
                scopeId = snap.scope_id,
                snapshotDate = snap.snapshot_date,
                provider = snap.provider,
                currency = snap.currency,
                totalValue = snap.total_value,
                cardCount = snap.card_count.toInt(),
                pricedCardCount = snap.priced_card_count.toInt(),
                createdAt = snap.created_at,
                updatedAt = snap.updated_at,
                deletedAt = snap.deleted_at,
                updatedByDevice = snap.updated_by_device,
            )
        }

        val archive = LocalBackupArchive(
            exportedAtMillis = now,
            settings = settings,
            binders = binders,
            collectionEntries = entries,
            decks = decks,
            deckCards = deckCards,
            valuationSnapshots = snapshots,
        )
        val dt = Instant.fromEpochMilliseconds(now).toLocalDateTime(TimeZone.currentSystemDefault())
        val dateStamp = "${dt.year}-${(dt.month.ordinal + 1).toString().padStart(2, '0')}-${dt.day.toString().padStart(2, '0')}"
        "mtgmanager-backup-$dateStamp.json" to LocalBackupCodec.encode(archive)
    }

    suspend fun restoreBackup(
        archive: LocalBackupArchive,
        mergeWithExisting: Boolean,
    ): LocalBackupRestoreResult = withContext(ioDispatcher) {
        var bindersRestored = 0
        var entriesRestored = 0
        var decksRestored = 0
        var deckCardsRestored = 0
        var snapshotsRestored = 0

        userDb.transaction {
            if (!mergeWithExisting) {
                queries.deleteAllDeckCards()
                queries.deleteAllCollectionEntries()
                queries.deleteAllValuationSnapshots()
                queries.deleteAllBinders()
                queries.deleteAllDecks()
                queries.deleteAllLegalitySnapshots()
                queries.deleteAllLegalityAlerts()
                queries.clearOutbox()
            }

            archive.settings?.let { s ->
                val local = queries.selectSettings().executeAsOneOrNull()
                val apply = !mergeWithExisting ||
                    LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, s.updatedAt, s.updatedByDevice)
                if (apply) {
                    queries.upsertSettings(
                        price_provider = s.priceProvider,
                        price_metric = s.priceMetric,
                        display_currency = s.displayCurrency,
                        theme_mode = s.themeMode,
                        preferred_language = s.preferredLanguage,
                        auto_update_wifi_only = if (s.autoUpdateWifiOnly) 1L else 0L,
                        legality_alerts_enabled = if (s.legalityAlertsEnabled) 1L else 0L,
                        updated_at = s.updatedAt,
                        updated_by_device = s.updatedByDevice,
                    )
                }
            }

            // Restore decks BEFORE binders so binders.linked_deck_id FK is always satisfied
            archive.decks.forEach { d ->
                val local = queries.selectDeckById(d.id).executeAsOneOrNull()
                val apply = !mergeWithExisting ||
                    LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, d.updatedAt, d.updatedByDevice)
                if (apply) {
                    queries.upsertDeck(
                        id = d.id,
                        name = d.name,
                        format = d.format,
                        description = d.description,
                        cover_scryfall_id = d.coverScryfallId,
                        color_identity_mask = d.colorIdentityMask.toLong(),
                        created_at = d.createdAt,
                        updated_at = d.updatedAt,
                        deleted_at = d.deletedAt,
                        updated_by_device = d.updatedByDevice,
                    )
                    if (d.deletedAt == null) decksRestored++
                }
            }

            archive.deckCards.forEach { dc ->
                if (queries.selectDeckById(dc.deckId).executeAsOneOrNull() == null) return@forEach
                val local = queries.selectDeckCardById(dc.id).executeAsOneOrNull()
                val apply = !mergeWithExisting ||
                    LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, dc.updatedAt, dc.updatedByDevice)
                if (apply) {
                    val effectiveProxyQty = when {
                        dc.proxyQuantity > 0 -> dc.proxyQuantity
                        dc.isProxy -> dc.quantity
                        else -> 0
                    }.coerceAtLeast(0)
                    val effectiveRealQty = if (dc.isProxy && dc.proxyQuantity == 0) 0 else dc.quantity.coerceAtLeast(0)
                    queries.upsertDeckCard(
                        id = dc.id,
                        deck_id = dc.deckId,
                        scryfall_id = dc.scryfallId,
                        oracle_id = dc.oracleId,
                        board = dc.board,
                        quantity = effectiveRealQty.toLong(),
                        finish = dc.finish,
                        category_tag = dc.categoryTag,
                        is_proxy = if (effectiveProxyQty > 0) 1L else 0L,
                        proxy_quantity = effectiveProxyQty.toLong(),
                        created_at = dc.createdAt,
                        updated_at = dc.updatedAt,
                        deleted_at = dc.deletedAt,
                        updated_by_device = dc.updatedByDevice,
                    )
                    if (dc.deletedAt == null) deckCardsRestored++
                }
            }

            archive.binders.forEach { b ->
                val validLinkedDeckId = b.linkedDeckId?.takeIf {
                    queries.selectDeckById(it).executeAsOneOrNull() != null
                }
                if (b.type == "deck_binder" && validLinkedDeckId == null) return@forEach
                val local = queries.selectBinderById(b.id).executeAsOneOrNull()
                val apply = !mergeWithExisting ||
                    LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, b.updatedAt, b.updatedByDevice)
                if (apply) {
                    queries.upsertBinder(
                        id = b.id,
                        name = b.name,
                        type = b.type,
                        description = b.description,
                        color_hex = b.colorHex,
                        icon_name = b.iconName,
                        sort_order = b.sortOrder.toLong(),
                        include_in_total_value = if (b.includeInTotalValue) 1L else 0L,
                        linked_deck_id = if (b.type == "deck_binder") validLinkedDeckId else null,
                        created_at = b.createdAt,
                        updated_at = b.updatedAt,
                        deleted_at = b.deletedAt,
                        updated_by_device = b.updatedByDevice,
                    )
                    if (b.deletedAt == null) bindersRestored++
                }
            }

            archive.collectionEntries.forEach { e ->
                if (queries.selectBinderById(e.binderId).executeAsOneOrNull() == null) return@forEach
                val validSourceBinderId = e.sourceBinderId?.takeIf {
                    queries.selectBinderById(it).executeAsOneOrNull() != null
                }
                val local = queries.selectCollectionEntryById(e.id).executeAsOneOrNull()
                val apply = !mergeWithExisting ||
                    LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, e.updatedAt, e.updatedByDevice)
                if (apply) {
                    queries.upsertCollectionEntry(
                        id = e.id,
                        binder_id = e.binderId,
                        scryfall_id = e.scryfallId,
                        oracle_id = e.oracleId,
                        quantity = e.quantity.toLong(),
                        finish = e.finish,
                        condition = e.condition,
                        language = e.language,
                        is_altered = if (e.isAltered) 1L else 0L,
                        is_signed = if (e.isSigned) 1L else 0L,
                        is_misprint = if (e.isMisprint) 1L else 0L,
                        is_proxy = if (e.isProxy) 1L else 0L,
                        source_binder_id = validSourceBinderId,
                        purchase_price = e.purchasePrice,
                        purchase_currency = e.purchaseCurrency,
                        purchased_at = e.purchasedAt,
                        notes = e.notes,
                        created_at = e.createdAt,
                        updated_at = e.updatedAt,
                        deleted_at = e.deletedAt,
                        updated_by_device = e.updatedByDevice,
                    )
                    if (e.deletedAt == null) entriesRestored++
                }
            }

            archive.valuationSnapshots.forEach { snap ->
                val local = queries.selectValuationSnapshotById(snap.id).executeAsOneOrNull()
                val apply = !mergeWithExisting ||
                    LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, snap.updatedAt, snap.updatedByDevice)
                if (apply) {
                    runCatching {
                        queries.upsertValuationSnapshotRaw(
                            id = snap.id,
                            scope_type = snap.scopeType,
                            scope_id = snap.scopeId,
                            snapshot_date = snap.snapshotDate,
                            provider = snap.provider,
                            currency = snap.currency,
                            total_value = snap.totalValue,
                            card_count = snap.cardCount.toLong(),
                            priced_card_count = snap.pricedCardCount.toLong(),
                            created_at = snap.createdAt,
                            updated_at = snap.updatedAt,
                            deleted_at = snap.deletedAt,
                            updated_by_device = snap.updatedByDevice,
                        )
                        snapshotsRestored++
                    }
                }
            }
        }

        // Enqueue restored data into sync_outbox so Supabase cloud stays aligned when signed in
        cloudSyncLocalStore.enqueueAllLocalDataForUpload()

        LocalBackupRestoreResult(
            bindersRestored = bindersRestored,
            collectionEntriesRestored = entriesRestored,
            decksRestored = decksRestored,
            deckCardsRestored = deckCardsRestored,
            snapshotsRestored = snapshotsRestored,
        )
    }
}
