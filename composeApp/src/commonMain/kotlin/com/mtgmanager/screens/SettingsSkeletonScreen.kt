package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.ui.components.SyncStatusChip
import com.mtgmanager.platform.PlatformInfo
import com.mtgmanager.state.AppUiState
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToLong
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSkeletonScreen(
    uiState: AppUiState,
    platformInfo: PlatformInfo,
    onThemeModeSelected: (AppThemeMode) -> Unit,
    onPriceStoreSelected: (PriceStore) -> Unit,
    onCurrencySelected: (Currency) -> Unit,
    onPriceMetricSelected: (PriceMetric) -> Unit,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onLegalityAlertsChanged: (Boolean) -> Unit,
    onSyncAllClick: () -> Unit,
    onSyncPricesOnlyClick: () -> Unit,
) {
    val stats = uiState.catalogStats
    val syncProgress = uiState.catalogSyncProgress

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "Impostazioni",
            style = MaterialTheme.typography.headlineMedium,
        )

        // Catalog & Multi-Store Prices Sync Engine (Fase 2)
        SettingsCard(title = "Catalogo Offline & Motore Prezzi (Scryfall + MTGJSON)") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricPill(label = "Carte in DB", value = stats.cardCount.toString())
                MetricPill(label = "Espansioni", value = stats.setCount.toString())
                MetricPill(label = "Quotazioni", value = stats.priceCount.toString())
                MetricPill(label = "Legalità", value = stats.legalityCount.toString())
                MetricPill(
                    label = "Cambio EUR→USD",
                    value = formatDecimal4(stats.eurToUsdRate),
                )
            }

            Text(
                text = "Ultimo aggiornamento catalogo: ${formatTimestamp(stats.lastCatalogSyncAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Ultimo aggiornamento prezzi: ${formatTimestamp(stats.lastPriceSyncAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (syncProgress.isRunning) {
                val fraction = syncProgress.progressFraction
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (syncProgress.message.isNotBlank()) {
                Text(
                    text = syncProgress.message,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (syncProgress.errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            if (syncProgress.errorMessage != null) {
                Text(
                    text = syncProgress.errorMessage ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSyncAllClick,
                    enabled = !syncProgress.isRunning,
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (stats.cardCount == 0L) "Scarica Catalogo + Prezzi" else "Aggiorna ora")
                }
                OutlinedButton(
                    onClick = onSyncPricesOnlyClick,
                    enabled = !syncProgress.isRunning && stats.cardCount > 0L,
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Solo Prezzi & FX")
                }
            }
        }

        // Pricing store & currency
        SettingsCard(title = "Prezzi & Negozio Predefinito") {
            Text(
                text = "Negozio principale (persistito in SQLite e accodato in Sync Outbox)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PriceStore.entries.forEach { store ->
                    FilterChip(
                        selected = uiState.priceStore == store,
                        onClick = { onPriceStoreSelected(store) },
                        label = { Text("${store.displayName} (${store.nativeCurrency.code})") },
                    )
                }
            }

            if (uiState.priceStore != PriceStore.CARDHOARDER) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Valuta visualizzata",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Currency.EUR, Currency.USD).forEach { currency ->
                        FilterChip(
                            selected = uiState.displayCurrency == currency,
                            onClick = { onCurrencySelected(currency) },
                            label = { Text("${currency.code} (${currency.symbol})") },
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Metrica listino",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = uiState.priceMetric == metric,
                        onClick = { onPriceMetricSelected(metric) },
                        label = { Text(metric.label) },
                    )
                }
            }
        }

        // Theme selector
        SettingsCard(title = "Aspetto (Material 3)") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.themeMode == mode,
                        onClick = { onThemeModeSelected(mode) },
                        label = { Text(mode.labelIt) },
                    )
                }
            }
        }

        // Background updates & legality alerts
        SettingsCard(title = "Aggiornamenti Background & Alert Legalità") {
            SettingsToggleRow(
                title = "Aggiornamento prezzi solo sotto Wi-Fi",
                subtitle = "Configura WorkManager giornaliero su Android e check leggero su Desktop",
                checked = uiState.autoUpdateWifiOnly,
                onCheckedChange = onWifiOnlyChanged,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsToggleRow(
                title = "Alert automatici cambio legalità mazzi",
                subtitle = "Verifica i mazzi salvati ad ogni aggiornamento banlist",
                checked = uiState.legalityAlertsEnabled,
                onCheckedChange = onLegalityAlertsChanged,
            )
        }

        // Cloud Sync & Platform info
        SettingsCard(title = "Sincronizzazione Cloud & Piattaforma") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SyncStatusChip(state = uiState.syncState)
                Text(
                    text = "Modifiche in Outbox: ${uiState.pendingOutboxCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "Database locali SQLite attivi (catalog.db + user_data.db). Sync cloud Supabase nella Fase 6.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Ambiente: ${platformInfo.name}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Scanner fotocamera disponibile: ${if (platformInfo.hasCameraScanner) "Sì (Fase 7)" else "No (Desktop)"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
private fun formatTimestamp(epochMillis: Long?): String {
    if (epochMillis == null || epochMillis <= 0L) return "Mai eseguito"
    val local = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    val day = local.day.toString().padStart(2, '0')
    val month = local.month.ordinal.plus(1).toString().padStart(2, '0')
    val hour = local.hour.toString().padStart(2, '0')
    val minute = local.minute.toString().padStart(2, '0')
    return "$day/$month/${local.year} $hour:$minute"
}

private fun formatDecimal4(value: Double): String {
    val scaled = (value * 10_000.0).roundToLong()
    val whole = scaled / 10_000
    val frac = (scaled % 10_000).toString().padStart(4, '0')
    return "$whole.$frac"
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
