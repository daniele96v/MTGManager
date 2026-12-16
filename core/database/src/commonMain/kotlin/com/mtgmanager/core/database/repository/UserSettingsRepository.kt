package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.AppAccentColor
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.UserSettingsModel
import com.mtgmanager.core.model.currentEpochMillis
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
     */
    suspend fun ensureInitialized() = withContext(ioDispatcher) {
        val now = clockMillis()
        db.transaction {
            if (queries.selectSettings().executeAsOneOrNull() == null) {
                queries.upsertSettings(
                    price_provider = PriceStore.DEFAULT.dbKey,
                    price_metric = PriceMetric.TREND.dbKey,
                    display_currency = Currency.EUR.code,
                    theme_mode = AppThemeMode.DARK.dbKey,
                    preferred_language = "en",
                    auto_update_wifi_only = 1L,
                    legality_alerts_enabled = 1L,
                    updated_at = now,
                    updated_by_device = deviceId,
                )
            }

            if (queries.countAllBinders().executeAsOne() == 0L) {
                queries.insertBinderIfMissing(
                    id = "00000000-0000-7000-8000-000000000001",
                    name = "Collezione Principale",
                    type = "collection",
                    description = "Raccolta principale delle carte possedute",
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
                    name = "Scambi",
                    type = "trade",
                    description = "Carte disponibili per scambi o vendita",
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
                    description = "Carte cercate (escluse dal valore totale)",
                    color_hex = "#4FD1C5",
                    icon_name = "favorite",
                    sort_order = 2L,
                    include_in_total_value = 0L,
                    created_at = now,
                    updated_at = now,
                    updated_by_device = deviceId,
                )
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
}
