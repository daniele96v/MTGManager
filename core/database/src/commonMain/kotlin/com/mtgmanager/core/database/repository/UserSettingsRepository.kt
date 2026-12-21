package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.AppAccentColor
import com.mtgmanager.core.model.AppLanguage
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.LocalUiViewPrefs
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SavedCardViewMode
import com.mtgmanager.core.model.SavedGridSize
import com.mtgmanager.core.model.UserSettingsModel
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.tr
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class UserSettingsRepository(
    private val db: UserDatabase,
    private val deviceId: String = "local-device",
    private val clockMillis: () -> Long = ::currentEpochMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries = db.userDataQueries
    private val json = Json { encodeDefaults = true }

    /**
     * Ensures default settings and the 3 standard binders (Collezione, Scambi, Wishlist) exist on first run.
     * When [seedStarterContent] is true and this is a brand-new installation (`user_settings` did not exist yet),
     * also seeds the starter Commander deck (Urza, 100 cards) and 3 iconic staples in Collezione Principale
     * (Lightning Bolt, Sol Ring, Dark Ritual).
     */
    suspend fun ensureInitialized(seedStarterContent: Boolean = false) = withContext(ioDispatcher) {
        val now = clockMillis()
        db.transaction {
            val isFirstRun = queries.selectSettings().executeAsOneOrNull() == null
            val firstRunLang = AppLanguage.SYSTEM.resolve()
            if (isFirstRun) {
                queries.upsertSettings(
                    price_provider = PriceStore.DEFAULT.dbKey,
                    price_metric = PriceMetric.TREND.dbKey,
                    display_currency = Currency.EUR.code,
                    theme_mode = AppThemeMode.DARK.dbKey,
                    preferred_language = AppLanguage.SYSTEM.dbKey,
                    auto_update_wifi_only = 1L,
                    legality_alerts_enabled = 1L,
                    updated_at = now,
                    updated_by_device = deviceId,
                )
            }

            if (queries.countAllBinders().executeAsOne() == 0L) {
                queries.insertBinderIfMissing(
                    id = "00000000-0000-7000-8000-000000000001",
                    name = tr("Collezione Principale", "Main Collection", firstRunLang),
                    type = "collection",
                    description = tr("Raccolta principale delle carte possedute", "Main collection of owned cards", firstRunLang),
                    color_hex = "#A98BFF",
                    icon_name = "collections_bookmark",
                    sort_order = 0L,
                    include_in_total_value = 1L,
                    created_at = now,
                    updated_at = now,
                    updated_by_device = deviceId,
                )
                queries.insertBinderIfMissing(
                    id = "00000000-0000-7000-8000-000000000002",
                    name = tr("Scambi", "Trades", firstRunLang),
                    type = "trade",
                    description = tr("Carte disponibili per scambi o vendita", "Cards available for trade or sale", firstRunLang),
                    color_hex = "#E5B85C",
                    icon_name = "swap_horiz",
                    sort_order = 1L,
                    include_in_total_value = 1L,
                    created_at = now,
                    updated_at = now,
                    updated_by_device = deviceId,
                )
                queries.insertBinderIfMissing(
                    id = "00000000-0000-7000-8000-000000000003",
                    name = "Wishlist",
                    type = "wishlist",
                    description = tr("Carte cercate (escluse dal valore totale)", "Wanted cards (excluded from total value)", firstRunLang),
                    color_hex = "#4FD1C5",
                    icon_name = "favorite",
                    sort_order = 2L,
                    include_in_total_value = 0L,
                    created_at = now,
                    updated_at = now,
                    updated_by_device = deviceId,
                )
            }

            if (isFirstRun && seedStarterContent) {
                StarterSeedData.starterCollectionCards.forEachIndexed { idx, staple ->
                    val ts = now + idx
                    queries.upsertCollectionEntry(
                        id = staple.entryId,
                        binder_id = StarterSeedData.MAIN_COLLECTION_BINDER_ID,
                        scryfall_id = staple.scryfallId,
                        oracle_id = staple.oracleId,
                        quantity = staple.quantity.toLong(),
                        finish = "nonfoil",
                        condition = "NM",
                        language = "en",
                        is_altered = 0L,
                        is_signed = 0L,
                        is_misprint = 0L,
                        is_proxy = 0L,
                        source_binder_id = null,
                        purchase_price = null,
                        purchase_currency = null,
                        purchased_at = null,
                        notes = null,
                        created_at = ts,
                        updated_at = ts,
                        deleted_at = null,
                        updated_by_device = deviceId,
                    )
                }

                queries.upsertDeck(
                    id = StarterSeedData.STARTER_DECK_ID,
                    name = StarterSeedData.STARTER_DECK_NAME,
                    format = StarterSeedData.STARTER_DECK_FORMAT,
                    description = StarterSeedData.localizedStarterDeckDescription(firstRunLang),
                    cover_scryfall_id = StarterSeedData.STARTER_DECK_COVER_SCRYFALL_ID,
                    color_identity_mask = StarterSeedData.STARTER_DECK_COLOR_MASK,
                    created_at = now,
                    updated_at = now,
                    deleted_at = null,
                    updated_by_device = deviceId,
                )

                StarterSeedData.starterDeckCards.forEachIndexed { idx, card ->
                    val ts = now + idx
                    queries.upsertDeckCard(
                        id = card.deckCardId,
                        deck_id = StarterSeedData.STARTER_DECK_ID,
                        scryfall_id = card.scryfallId,
                        oracle_id = card.oracleId,
                        board = card.board,
                        quantity = card.quantity.toLong(),
                        proxy_quantity = 0L,
                        finish = "nonfoil",
                        category_tag = card.categoryTag,
                        is_proxy = 0L,
                        created_at = ts,
                        updated_at = ts,
                        deleted_at = null,
                        updated_by_device = deviceId,
                    )
                }
            }
        }
    }

    fun observeSettings(): Flow<UserSettingsModel> =
        queries.selectSettings()
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { row ->
                if (row == null) {
                    UserSettingsModel(updatedByDevice = deviceId)
                } else {
                    UserSettingsModel(
                        id = row.id,
                        priceProvider = PriceStore.fromDbKey(row.price_provider),
                        priceMetric = PriceMetric.fromDbKey(row.price_metric),
                        displayCurrency = Currency.fromCode(row.display_currency),
                        themeMode = AppThemeMode.fromDbKey(row.theme_mode),
                        accentColor = AppAccentColor.fromThemeDbKey(row.theme_mode),
                        preferredLanguage = row.preferred_language,
                        autoUpdateWifiOnly = row.auto_update_wifi_only != 0L,
                        legalityAlertsEnabled = row.legality_alerts_enabled != 0L,
                        updatedAt = row.updated_at,
                        updatedByDevice = row.updated_by_device,
                    )
                }
            }

    fun observePendingOutboxCount(): Flow<Long> =
        queries.countOutboxPending().asFlow().mapToOne(ioDispatcher)

    fun observeUnreadLegalityAlertsCount(): Flow<Long> =
        queries.countUnreadLegalityAlerts().asFlow().mapToOne(ioDispatcher)

    suspend fun getCurrentSettings(): UserSettingsModel = withContext(ioDispatcher) {
        val row = queries.selectSettings().executeAsOneOrNull() ?: return@withContext UserSettingsModel(updatedByDevice = deviceId)
        UserSettingsModel(
            id = row.id,
            priceProvider = PriceStore.fromDbKey(row.price_provider),
            priceMetric = PriceMetric.fromDbKey(row.price_metric),
            displayCurrency = Currency.fromCode(row.display_currency),
            themeMode = AppThemeMode.fromDbKey(row.theme_mode),
            accentColor = AppAccentColor.fromThemeDbKey(row.theme_mode),
            preferredLanguage = row.preferred_language,
            autoUpdateWifiOnly = row.auto_update_wifi_only != 0L,
            legalityAlertsEnabled = row.legality_alerts_enabled != 0L,
            updatedAt = row.updated_at,
            updatedByDevice = row.updated_by_device,
        )
    }

    /**
     * Atomically persists settings and enqueues a coalesced sync_outbox record for cloud sync.
     */
    suspend fun updateSettings(transform: (UserSettingsModel) -> UserSettingsModel) = withContext(ioDispatcher) {
        val now = clockMillis()
        db.transaction {
            val current = queries.selectSettings().executeAsOneOrNull()?.let { row ->
                UserSettingsModel(
                    id = row.id,
                    priceProvider = PriceStore.fromDbKey(row.price_provider),
                    priceMetric = PriceMetric.fromDbKey(row.price_metric),
                    displayCurrency = Currency.fromCode(row.display_currency),
                    themeMode = AppThemeMode.fromDbKey(row.theme_mode),
                    accentColor = AppAccentColor.fromThemeDbKey(row.theme_mode),
                    preferredLanguage = row.preferred_language,
                    autoUpdateWifiOnly = row.auto_update_wifi_only != 0L,
                    legalityAlertsEnabled = row.legality_alerts_enabled != 0L,
                    updatedAt = row.updated_at,
                    updatedByDevice = row.updated_by_device,
                )
            } ?: UserSettingsModel(updatedByDevice = deviceId)

            val next = transform(current).copy(
                updatedAt = now,
                updatedByDevice = deviceId,
            )

            queries.upsertSettings(
                price_provider = next.priceProvider.dbKey,
                price_metric = next.priceMetric.dbKey,
                display_currency = next.displayCurrency.code,
                theme_mode = AppAccentColor.encodeThemeDbKey(next.themeMode, next.accentColor),
                preferred_language = next.preferredLanguage,
                auto_update_wifi_only = if (next.autoUpdateWifiOnly) 1L else 0L,
                legality_alerts_enabled = if (next.legalityAlertsEnabled) 1L else 0L,
                updated_at = next.updatedAt,
                updated_by_device = next.updatedByDevice,
            )

            queries.enqueueOutbox(
                entity_type = "user_settings",
                entity_id = next.id,
                operation = "UPSERT",
                payload_json = json.encodeToString(next),
                client_updated_at = next.updatedAt,
                created_at = now,
            )
        }
    }

    /**
     * Device-local UI view preferences (intentionally NOT enqueued to sync_outbox).
     */
    fun observeLocalUiViewPrefs(): Flow<LocalUiViewPrefs> =
        queries.selectAllLocalUiPrefs()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rowsToLocalUiViewPrefs(rows.associate { it.pref_key to it.pref_value }) }

    suspend fun getLocalUiViewPrefs(): LocalUiViewPrefs = withContext(ioDispatcher) {
        val map = queries.selectAllLocalUiPrefs().executeAsList().associate { it.pref_key to it.pref_value }
        rowsToLocalUiViewPrefs(map)
    }

    suspend fun saveLocalUiViewPrefs(prefs: LocalUiViewPrefs) = withContext(ioDispatcher) {
        db.transaction {
            queries.upsertLocalUiPref(KEY_CATALOG_VIEW_MODE, prefs.catalogViewMode.dbKey)
            queries.upsertLocalUiPref(KEY_CATALOG_GRID_SIZE, prefs.catalogGridSize.dbKey)
            queries.upsertLocalUiPref(KEY_COLLECTION_VIEW_MODE, prefs.collectionViewMode.dbKey)
            queries.upsertLocalUiPref(KEY_COLLECTION_GRID_SIZE, prefs.collectionGridSize.dbKey)
            queries.upsertLocalUiPref(KEY_DECK_VIEW_MODE, prefs.deckViewMode.dbKey)
            queries.upsertLocalUiPref(KEY_DECK_GRID_SIZE, prefs.deckGridSize.dbKey)
        }
    }

    private fun rowsToLocalUiViewPrefs(map: Map<String, String>): LocalUiViewPrefs {
        val defaults = LocalUiViewPrefs()
        return LocalUiViewPrefs(
            catalogViewMode = SavedCardViewMode.fromDbKey(map[KEY_CATALOG_VIEW_MODE], defaults.catalogViewMode),
            catalogGridSize = SavedGridSize.fromDbKey(map[KEY_CATALOG_GRID_SIZE], defaults.catalogGridSize),
            collectionViewMode = SavedCardViewMode.fromDbKey(map[KEY_COLLECTION_VIEW_MODE], defaults.collectionViewMode),
            collectionGridSize = SavedGridSize.fromDbKey(map[KEY_COLLECTION_GRID_SIZE], defaults.collectionGridSize),
            deckViewMode = SavedCardViewMode.fromDbKey(map[KEY_DECK_VIEW_MODE], defaults.deckViewMode),
            deckGridSize = SavedGridSize.fromDbKey(map[KEY_DECK_GRID_SIZE], defaults.deckGridSize),
        )
    }

    companion object {
        private const val KEY_CATALOG_VIEW_MODE = "catalog_view_mode"
        private const val KEY_CATALOG_GRID_SIZE = "catalog_grid_size"
        private const val KEY_COLLECTION_VIEW_MODE = "collection_view_mode"
        private const val KEY_COLLECTION_GRID_SIZE = "collection_grid_size"
        private const val KEY_DECK_VIEW_MODE = "deck_view_mode"
        private const val KEY_DECK_GRID_SIZE = "deck_grid_size"
    }
}
