package com.mtgmanager.core.database.repository

import com.mtgmanager.core.database.user.Binders
import com.mtgmanager.core.database.user.Collection_entries
import com.mtgmanager.core.database.user.Deck_cards
import com.mtgmanager.core.database.user.Decks
import com.mtgmanager.core.database.user.Sync_outbox
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.database.user.User_settings
import com.mtgmanager.core.database.user.Valuation_snapshots
import com.mtgmanager.core.model.LwwResolver
import com.mtgmanager.core.model.ResolvedAppLanguage
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.tr
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalUserDataInspection(
    val activeDecks: Long,
    val activeCollectionEntries: Long,
    val activeCustomBinders: Long,
) {
    val hasMeaningfulData: Boolean
        get() = activeDecks > 0L || activeCollectionEntries > 0L || activeCustomBinders > 0L

    fun summaryIt(): String = localizedSummary(ResolvedAppLanguage.IT)

    fun localizedSummary(lang: ResolvedAppLanguage = com.mtgmanager.core.model.AppLocalization.current): String {
        val parts = buildList {
            if (activeDecks > 0L) add("$activeDecks ${tr("mazzi", "decks", lang)}")
            if (activeCollectionEntries > 0L) add("$activeCollectionEntries ${tr("carte in collezione", "collection cards", lang)}")
            if (activeCustomBinders > 0L) add("$activeCustomBinders ${tr("raccoglitori personalizzati", "custom binders", lang)}")
        }
        return parts.joinToString(", ")
    }
}

data class SyncCursorRecord(
    val entityType: String,
    val lastServerSyncAt: String?,
    val lastPushAt: Long?,
    val syncedUserId: String?,
)

/**
 * Local SQLite adapter for Phase 6 Cloud Sync:
 * - Reads outbox + resolves live local rows for FK-ordered upsert
 * - Enqueues full local data for first-time cloud migration
 * - Applies remote deltas via deterministic LWW without re-triggering outbox writes
 */
class CloudSyncLocalStore(
    private val userDb: UserDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries = userDb.userDataQueries

    suspend fun inspectLocalUserData(): LocalUserDataInspection = withContext(ioDispatcher) {
        LocalUserDataInspection(
            activeDecks = queries.countActiveDecks().executeAsOne(),
            activeCollectionEntries = queries.countActiveCollectionEntries().executeAsOne(),
            activeCustomBinders = queries.countActiveCustomBinders().executeAsOne(),
        )
    }

    suspend fun getLastSyncedUserId(): String? = withContext(ioDispatcher) {
        queries.selectAllSyncStates().executeAsList().firstNotNullOfOrNull { it.synced_user_id }
    }

    suspend fun getSyncCursor(entityType: String): SyncCursorRecord? = withContext(ioDispatcher) {
        queries.selectSyncState(entityType).executeAsOneOrNull()?.let { row ->
            SyncCursorRecord(
                entityType = row.entity_type,
                lastServerSyncAt = row.last_server_sync_at,
                lastPushAt = row.last_push_at,
                syncedUserId = row.synced_user_id,
            )
        }
    }

    suspend fun saveSyncCursor(
        entityType: String,
        lastServerSyncAt: String?,
        lastPushAt: Long?,
        syncedUserId: String?,
    ) = withContext(ioDispatcher) {
        queries.upsertSyncState(
            entity_type = entityType,
            last_server_sync_at = lastServerSyncAt,
            last_push_at = lastPushAt,
            synced_user_id = syncedUserId,
        )
    }

    suspend fun clearAllSyncCursors() = withContext(ioDispatcher) {
        queries.clearAllSyncStates()
    }

    /**
     * Enqueues every local user record (settings, binders, entries, decks, deck_cards, snapshots)
     * into `sync_outbox` so first-time sign-in or forced full sync uploads everything cleanly.
     */
    suspend fun enqueueAllLocalDataForUpload() = withContext(ioDispatcher) {
        val now = currentEpochMillis()
        userDb.transaction {
            queries.selectSettings().executeAsOneOrNull()?.let { s ->
                queries.enqueueOutbox(ENTITY_USER_SETTINGS, s.id, "UPSERT", "{}", s.updated_at, now)
            }
            queries.selectAllBindersRaw().executeAsList().forEach { b ->
                val op = if (b.deleted_at != null) "DELETE" else "UPSERT"
                queries.enqueueOutbox(ENTITY_BINDERS, b.id, op, "{}", b.updated_at, now)
            }
            queries.selectAllCollectionEntriesRaw().executeAsList().forEach { e ->
                val op = if (e.deleted_at != null) "DELETE" else "UPSERT"
                queries.enqueueOutbox(ENTITY_COLLECTION_ENTRIES, e.id, op, "{}", e.updated_at, now)
            }
            queries.selectAllDecksRaw().executeAsList().forEach { d ->
                val op = if (d.deleted_at != null) "DELETE" else "UPSERT"
                queries.enqueueOutbox(ENTITY_DECKS, d.id, op, "{}", d.updated_at, now)
            }
            queries.selectAllDeckCardsRaw().executeAsList().forEach { dc ->
                val op = if (dc.deleted_at != null) "DELETE" else "UPSERT"
                queries.enqueueOutbox(ENTITY_DECK_CARDS, dc.id, op, "{}", dc.updated_at, now)
            }
            queries.selectAllValuationSnapshotsRaw().executeAsList().forEach { snap ->
                val op = if (snap.deleted_at != null) "DELETE" else "UPSERT"
                queries.enqueueOutbox(ENTITY_VALUATION_SNAPSHOTS, snap.id, op, "{}", snap.updated_at, now)
            }
        }
    }

    /**
     * Clears local user data when the user explicitly selects "Usa solo dati dal Cloud" on first sign-in.
     */
    suspend fun clearAllLocalUserDataForCloudReset() = withContext(ioDispatcher) {
        userDb.transaction {
            queries.deleteAllDeckCards()
            queries.deleteAllCollectionEntries()
            queries.deleteAllValuationSnapshots()
            queries.deleteAllBinders()
            queries.deleteAllDecks()
            queries.deleteAllLegalitySnapshots()
            queries.deleteAllLegalityAlerts()
            queries.clearOutbox()
            queries.clearAllSyncStates()
        }
    }

    suspend fun getPendingOutboxBatch(limit: Long = 1000L): List<Sync_outbox> = withContext(ioDispatcher) {
        queries.selectOutboxBatch(limit).executeAsList()
    }

    suspend fun deleteOutboxSeqIds(seqIds: Collection<Long>) = withContext(ioDispatcher) {
        if (seqIds.isEmpty()) return@withContext
        userDb.transaction {
            seqIds.forEach { queries.deleteOutboxBySeqId(it) }
        }
    }

    suspend fun markOutboxErrors(seqIds: Collection<Long>, errorMessage: String) = withContext(ioDispatcher) {
        if (seqIds.isEmpty()) return@withContext
        userDb.transaction {
            seqIds.forEach { queries.updateOutboxError(errorMessage.take(300), it) }
        }
    }

    suspend fun getSettingsRow(): User_settings? = withContext(ioDispatcher) {
        queries.selectSettings().executeAsOneOrNull()
    }

    suspend fun getBindersByIds(ids: Set<String>): List<Binders> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        queries.selectAllBindersRaw().executeAsList().filter { it.id in ids }
    }

    suspend fun getCollectionEntriesByIds(ids: Set<String>): List<Collection_entries> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        queries.selectAllCollectionEntriesRaw().executeAsList().filter { it.id in ids }
    }

    suspend fun getDecksByIds(ids: Set<String>): List<Decks> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        queries.selectAllDecksRaw().executeAsList().filter { it.id in ids }
    }

    suspend fun getDeckCardsByIds(ids: Set<String>): List<Deck_cards> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        queries.selectAllDeckCardsRaw().executeAsList().filter { it.id in ids }
    }

    suspend fun getValuationSnapshotsByIds(ids: Set<String>): List<Valuation_snapshots> = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext emptyList()
        queries.selectAllValuationSnapshotsRaw().executeAsList().filter { it.id in ids }
    }

    // -------------------------------------------------------------------------
    // LWW Pull Appliers (strictly transactional, never enqueue to sync_outbox)
    // -------------------------------------------------------------------------

    suspend fun applyRemoteSettings(
        priceProvider: String,
        priceMetric: String,
        displayCurrency: String,
        themeMode: String,
        preferredLanguage: String,
        autoUpdateWifiOnly: Boolean,
        legalityAlertsEnabled: Boolean,
        updatedAt: Long,
        updatedByDevice: String,
    ): Boolean = withContext(ioDispatcher) {
        val local = queries.selectSettings().executeAsOneOrNull()
        if (!LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, updatedAt, updatedByDevice)) {
            return@withContext false
        }
        queries.upsertSettings(
            price_provider = priceProvider,
            price_metric = priceMetric,
            display_currency = displayCurrency,
            theme_mode = themeMode,
            preferred_language = preferredLanguage,
            auto_update_wifi_only = if (autoUpdateWifiOnly) 1L else 0L,
            legality_alerts_enabled = if (legalityAlertsEnabled) 1L else 0L,
            updated_at = updatedAt,
            updated_by_device = updatedByDevice,
        )
        true
    }

    suspend fun applyRemoteBinders(rows: List<Binders>): Int = withContext(ioDispatcher) {
        if (rows.isEmpty()) return@withContext 0
        var applied = 0
        userDb.transaction {
            rows.forEach { remote ->
                val validLinkedDeckId = remote.linked_deck_id?.takeIf {
                    queries.selectDeckById(it).executeAsOneOrNull() != null
                }
                if (remote.type == "deck_binder" && validLinkedDeckId == null) return@forEach
                val local = queries.selectBinderById(remote.id).executeAsOneOrNull()
                if (LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, remote.updated_at, remote.updated_by_device)) {
                    queries.upsertBinder(
                        id = remote.id,
                        name = remote.name,
                        type = remote.type,
                        description = remote.description,
                        color_hex = remote.color_hex,
                        icon_name = remote.icon_name,
                        sort_order = remote.sort_order,
                        include_in_total_value = remote.include_in_total_value,
                        linked_deck_id = if (remote.type == "deck_binder") validLinkedDeckId else null,
                        created_at = remote.created_at,
                        updated_at = remote.updated_at,
                        deleted_at = remote.deleted_at,
                        updated_by_device = remote.updated_by_device,
                    )
                    applied++
                }
            }
        }
        applied
    }

    suspend fun applyRemoteCollectionEntries(rows: List<Collection_entries>): Int = withContext(ioDispatcher) {
        if (rows.isEmpty()) return@withContext 0
        var applied = 0
        userDb.transaction {
            rows.forEach { remote ->
                // Guard FK: only apply if parent binder exists locally
                if (queries.selectBinderById(remote.binder_id).executeAsOneOrNull() == null) return@forEach
                val validSourceBinderId = remote.source_binder_id?.takeIf {
                    queries.selectBinderById(it).executeAsOneOrNull() != null
                }
                val local = queries.selectCollectionEntryById(remote.id).executeAsOneOrNull()
                if (LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, remote.updated_at, remote.updated_by_device)) {
                    queries.upsertCollectionEntry(
                        id = remote.id,
                        binder_id = remote.binder_id,
                        scryfall_id = remote.scryfall_id,
                        oracle_id = remote.oracle_id,
                        quantity = remote.quantity,
                        finish = remote.finish,
                        condition = remote.condition,
                        language = remote.language,
                        is_altered = remote.is_altered,
                        is_signed = remote.is_signed,
                        is_misprint = remote.is_misprint,
                        is_proxy = remote.is_proxy,
                        source_binder_id = validSourceBinderId,
                        purchase_price = remote.purchase_price,
                        purchase_currency = remote.purchase_currency,
                        purchased_at = remote.purchased_at,
                        notes = remote.notes,
                        created_at = remote.created_at,
                        updated_at = remote.updated_at,
                        deleted_at = remote.deleted_at,
                        updated_by_device = remote.updated_by_device,
                    )
                    applied++
                }
            }
        }
        applied
    }

    suspend fun applyRemoteDecks(rows: List<Decks>): Int = withContext(ioDispatcher) {
        if (rows.isEmpty()) return@withContext 0
        var applied = 0
        userDb.transaction {
            rows.forEach { remote ->
                val local = queries.selectDeckById(remote.id).executeAsOneOrNull()
                if (LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, remote.updated_at, remote.updated_by_device)) {
                    queries.upsertDeck(
                        id = remote.id,
                        name = remote.name,
                        format = remote.format,
                        description = remote.description,
                        cover_scryfall_id = remote.cover_scryfall_id,
                        color_identity_mask = remote.color_identity_mask,
                        created_at = remote.created_at,
                        updated_at = remote.updated_at,
                        deleted_at = remote.deleted_at,
                        updated_by_device = remote.updated_by_device,
                    )
                    applied++
                }
            }
        }
        applied
    }

    suspend fun applyRemoteDeckCards(rows: List<Deck_cards>): Int = withContext(ioDispatcher) {
        if (rows.isEmpty()) return@withContext 0
        var applied = 0
        userDb.transaction {
            rows.forEach { remote ->
                if (queries.selectDeckById(remote.deck_id).executeAsOneOrNull() == null) return@forEach
                val local = queries.selectDeckCardById(remote.id).executeAsOneOrNull()
                if (LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, remote.updated_at, remote.updated_by_device)) {
                    val effectiveProxyQty = when {
                        remote.proxy_quantity > 0L -> remote.proxy_quantity
                        remote.is_proxy != 0L -> remote.quantity
                        else -> 0L
                    }.coerceAtLeast(0L)
                    val effectiveRealQty = if (remote.is_proxy != 0L && remote.proxy_quantity == 0L) 0L else remote.quantity.coerceAtLeast(0L)
                    queries.upsertDeckCard(
                        id = remote.id,
                        deck_id = remote.deck_id,
                        scryfall_id = remote.scryfall_id,
                        oracle_id = remote.oracle_id,
                        board = remote.board,
                        quantity = effectiveRealQty,
                        finish = remote.finish,
                        category_tag = remote.category_tag,
                        is_proxy = if (effectiveProxyQty > 0L) 1L else 0L,
                        proxy_quantity = effectiveProxyQty,
                        created_at = remote.created_at,
                        updated_at = remote.updated_at,
                        deleted_at = remote.deleted_at,
                        updated_by_device = remote.updated_by_device,
                    )
                    applied++
                }
            }
        }
        applied
    }

    suspend fun applyRemoteValuationSnapshots(rows: List<Valuation_snapshots>): Int = withContext(ioDispatcher) {
        if (rows.isEmpty()) return@withContext 0
        var applied = 0
        userDb.transaction {
            rows.forEach { remote ->
                val local = queries.selectValuationSnapshotByKey(
                    scope_type = remote.scope_type,
                    scope_id = remote.scope_id,
                    snapshot_date = remote.snapshot_date,
                    provider = remote.provider,
                ).executeAsOneOrNull()
                    ?: queries.selectValuationSnapshotById(remote.id).executeAsOneOrNull()
                if (LwwResolver.remoteWins(local?.updated_at, local?.updated_by_device, remote.updated_at, remote.updated_by_device)) {
                    runCatching {
                        queries.deleteValuationSnapshotByKeyExceptId(
                            scope_type = remote.scope_type,
                            scope_id = remote.scope_id,
                            snapshot_date = remote.snapshot_date,
                            provider = remote.provider,
                            keep_id = remote.id,
                        )
                        if (local != null && local.id != remote.id) {
                            queries.deleteOutboxByEntity(
                                entity_type = ENTITY_VALUATION_SNAPSHOTS,
                                entity_id = local.id,
                            )
                        }
                        queries.upsertValuationSnapshotRaw(
                            id = remote.id,
                            scope_type = remote.scope_type,
                            scope_id = remote.scope_id,
                            snapshot_date = remote.snapshot_date,
                            provider = remote.provider,
                            currency = remote.currency,
                            total_value = remote.total_value,
                            card_count = remote.card_count,
                            priced_card_count = remote.priced_card_count,
                            created_at = remote.created_at,
                            updated_at = remote.updated_at,
                            deleted_at = remote.deleted_at,
                            updated_by_device = remote.updated_by_device,
                        )
                        applied++
                    }
                }
            }
        }
        applied
    }

    companion object {
        const val ENTITY_USER_SETTINGS = "user_settings"
        const val ENTITY_BINDERS = "binders"
        const val ENTITY_COLLECTION_ENTRIES = "collection_entries"
        const val ENTITY_DECKS = "decks"
        const val ENTITY_DECK_CARDS = "deck_cards"
        const val ENTITY_VALUATION_SNAPSHOTS = "valuation_snapshots"
    }
}
