package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AppAccentColor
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
    onAccentColorSelected: (AppAccentColor) -> Unit = {},
    onPriceStoreSelected: (PriceStore) -> Unit,
    onCurrencySelected: (Currency) -> Unit,
    onPriceMetricSelected: (PriceMetric) -> Unit,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onLegalityAlertsChanged: (Boolean) -> Unit,
    onSyncAllClick: () -> Unit,
    onSyncPricesOnlyClick: () -> Unit,
    onCancelSyncClick: () -> Unit = {},
    onSaveSupabaseConfig: (projectUrl: String, publishableKey: String) -> Unit = { _, _ -> },
    onSignInCloud: (email: String, password: String) -> Unit = { _, _ -> },
    onSignUpCloud: (email: String, password: String, inviteCode: String) -> Unit = { _, _, _ -> },
    onRequestPasswordReset: (email: String) -> Unit = {},
    onCompletePasswordReset: (email: String, otpCode: String, newPassword: String) -> Unit = { _, _, _ -> },
    onChangePassword: (newPassword: String) -> Unit = {},
    onDeleteCloudAccount: () -> Unit = {},
    onSignOutCloud: () -> Unit = {},
    onSyncCloudNow: (forceFullUpload: Boolean) -> Unit = {},
    onExportLocalBackup: () -> Unit = {},
    onRestoreLocalBackup: () -> Unit = {},
    onCheckForUpdatesClick: () -> Unit = {},
) {
    val stats = uiState.catalogStats
    val syncProgress = uiState.catalogSyncProgress
    val cloud = uiState.cloudSyncStatus

    var supabaseUrlInput by remember(cloud.config.projectUrl) { mutableStateOf(cloud.config.projectUrl) }
    var supabaseKeyInput by remember(cloud.config.publishableKey) { mutableStateOf(cloud.config.publishableKey) }
    var showServerConfig by remember(cloud.config.isConfigured) { mutableStateOf(!cloud.config.isConfigured) }
    var isSignUpMode by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var inviteCodeInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var newPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showResetPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }
    var resetOtpInput by remember { mutableStateOf("") }
    var resetNewPasswordInput by remember { mutableStateOf("") }
    var resetCodeSent by remember { mutableStateOf(false) }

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

        // Cloud Auth & Multi-Device Sync (Fase 6 — Supabase)
        SettingsCard(title = "Account & Sincronizzazione Cloud (PC ↔ Cellulare)") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SyncStatusChip(state = uiState.syncState)
                MetricPill(label = "In coda Outbox", value = uiState.pendingOutboxCount.toString())
                if (cloud.isSignedIn) {
                    MetricPill(label = "Ultimo Sync", value = formatTimestamp(cloud.lastSyncedAt))
                }
            }

            if (cloud.isSignedIn) {
                Text(
                    text = "Account connesso: ${cloud.userEmail ?: cloud.userId ?: "Utente"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Collezione, raccoglitori, mazzi e impostazioni si sincronizzano automaticamente ad ogni modifica e all'avvio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (cloud.isSyncing || cloud.isAuthBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                cloud.lastSummary?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                cloud.lastError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onSyncCloudNow(false) },
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Sincronizza ora")
                    }
                    OutlinedButton(
                        onClick = { onSyncCloudNow(true) },
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Forza sync completo")
                    }
                    OutlinedButton(
                        onClick = onSignOutCloud,
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Esci")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextButton(
                        onClick = {
                            newPasswordInput = ""
                            confirmPasswordInput = ""
                            showChangePasswordDialog = true
                        },
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                    ) {
                        Icon(Icons.Outlined.Password, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Cambia password")
                    }
                    TextButton(
                        onClick = { showDeleteAccountDialog = true },
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Elimina account cloud")
                    }
                }
            } else {
                Text(
                    text = if (cloud.config.isConfigured) {
                        "Accedi o crea un account sul tuo server Supabase per sincronizzare automaticamente PC e smartphone."
                    } else {
                        "Collega il tuo progetto Supabase gratuito (Project URL + Publishable Key) per sincronizzare collezione e mazzi tra PC e smartphone. Trovi lo script supabase_setup.sql e la guida nella pagina Release."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = !isSignUpMode,
                        onClick = { isSignUpMode = false },
                        label = { Text("Accedi") },
                    )
                    FilterChip(
                        selected = isSignUpMode,
                        onClick = { isSignUpMode = true },
                        label = { Text("Nuovo account") },
                    )
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email") },
                    leadingIcon = { Icon(Icons.Outlined.MailOutline, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = {
                        Text(
                            if (isSignUpMode) "Password (min. 8 caratteri)" else "Password",
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Nascondi password" else "Mostra password",
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (isSignUpMode) {
                    OutlinedTextField(
                        value = inviteCodeInput,
                        onValueChange = { inviteCodeInput = it.uppercase() },
                        label = { Text("Codice invito (opzionale)") },
                        placeholder = { Text("Lascia vuoto su Supabase personale") },
                        supportingText = {
                            Text("Opzionale: necessario solo se il server richiede registrazione su invito.")
                        },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                cloud.lastSummary?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                cloud.lastError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                val minPwdLen = if (isSignUpMode) 8 else 6
                val canAuth = cloud.config.isConfigured &&
                    emailInput.trim().contains("@") &&
                    passwordInput.length >= minPwdLen &&
                    !cloud.isAuthBusy

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isSignUpMode) {
                        Button(
                            onClick = { onSignInCloud(emailInput, passwordInput) },
                            enabled = canAuth,
                        ) {
                            if (cloud.isAuthBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.size(8.dp))
                            }
                            Text("Accedi")
                        }
                        TextButton(
                            onClick = {
                                resetEmailInput = emailInput.trim()
                                resetOtpInput = ""
                                resetNewPasswordInput = ""
                                resetCodeSent = false
                                showResetPasswordDialog = true
                            },
                            enabled = cloud.config.isConfigured && !cloud.isAuthBusy,
                        ) {
                            Text("Password dimenticata?")
                        }
                    } else {
                        Button(
                            onClick = { onSignUpCloud(emailInput, passwordInput, inviteCodeInput) },
                            enabled = canAuth,
                        ) {
                            if (cloud.isAuthBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.size(8.dp))
                            }
                            Text("Crea account")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Advanced self-hosted server configuration (collapsed by default for community users)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (cloud.config.isConfigured) {
                        "Server Supabase configurato (${cloud.config.normalizedUrl.removePrefix("https://")})"
                    } else {
                        "1. Configura il tuo server Supabase (Project URL e Publishable Key)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (cloud.config.isConfigured) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showServerConfig = !showServerConfig }) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(if (showServerConfig) "Nascondi" else "Modifica server")
                }
            }

            if (showServerConfig) {
                OutlinedTextField(
                    value = supabaseUrlInput,
                    onValueChange = { supabaseUrlInput = it },
                    label = { Text("Supabase Project URL") },
                    placeholder = { Text("https://xxxxx.supabase.co") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = supabaseKeyInput,
                    onValueChange = { supabaseKeyInput = it },
                    label = { Text("Publishable / Anon Key (chiave pubblica)") },
                    placeholder = { Text("sb_publishable_... oppure eyJ...") },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onSaveSupabaseConfig(supabaseUrlInput, supabaseKeyInput)
                        if (supabaseUrlInput.trim().startsWith("https://") && supabaseKeyInput.trim().length >= 20) {
                            showServerConfig = false
                        }
                    },
                    enabled = supabaseUrlInput.trim().startsWith("https://") && supabaseKeyInput.trim().length >= 20,
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Salva configurazione server")
                }
            }
        }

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
                if (!platformInfo.isDesktop) {
                    Text(
                        text = "Il download continua anche in background o a schermo spento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                if (syncProgress.isRunning) {
                    OutlinedButton(
                        onClick = onCancelSyncClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Annulla")
                    }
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

        // Theme & Accent Color selector
        SettingsCard(title = "Aspetto") {
            Text(
                text = "Tema",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.themeMode == mode,
                        onClick = { onThemeModeSelected(mode) },
                        label = { Text(mode.labelIt) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Colore dell'app",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = uiState.accentColor.labelIt,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            AccentColorSwatchBar(
                selectedAccent = uiState.accentColor,
                onSelectAccent = onAccentColorSelected,
            )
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

        // Local Manual Backup (Fase 7)
        SettingsCard(title = "Backup Locale Manuale (JSON)") {
            Text(
                text = "Esporta o ripristina una copia completa offline di tutti i tuoi raccoglitori, collezione, mazzi, storico valore e impostazioni (indipendente dal cloud).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onExportLocalBackup) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Esporta Backup (.json)")
                }
                OutlinedButton(onClick = onRestoreLocalBackup) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Ripristina da Backup")
                }
            }
        }

        // Platform info
        SettingsCard(title = "Informazioni Piattaforma & Aggiornamenti") {
            val update = uiState.appUpdate
            Text(
                text = buildString {
                    append("Versione installata: v${update.currentVersionName.ifBlank { "1.4.0" }}")
                    if (update.currentVersionCode > 0) append(" (build ${update.currentVersionCode})")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (!platformInfo.isDesktop) {
                    "All'avvio su Android l'app controlla automaticamente se è disponibile una nuova versione."
                } else {
                    "Database locali SQLite offline-first attivi (catalog.db + user_data.db)."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            update.statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            update.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            OutlinedButton(
                enabled = !update.isChecking && !update.isDownloading,
                onClick = onCheckForUpdatesClick,
            ) {
                if (update.isChecking) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.size(6.dp))
                Text("Controlla aggiornamenti")
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Ambiente: ${platformInfo.name}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Scanner fotocamera disponibile: ${if (platformInfo.hasCameraScanner) "Sì (CameraX + ML Kit offline)" else "No (Desktop)"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showResetPasswordDialog) {
        val validEmail = resetEmailInput.trim().contains("@")
        val canSubmitOtp = validEmail &&
            resetOtpInput.trim().length >= 6 &&
            resetNewPasswordInput.length >= 8 &&
            !cloud.isAuthBusy

        AlertDialog(
            onDismissRequest = { showResetPasswordDialog = false },
            title = { Text("Ripristina password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (!resetCodeSent) {
                            "Inserisci l'email del tuo account: ti invieremo un codice di ripristino da inserire qui sotto."
                        } else {
                            "Controlla la posta (anche Spam) e inserisci il codice ricevuto insieme alla nuova password."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        label = { Text("Email account") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (resetCodeSent) {
                        OutlinedTextField(
                            value = resetOtpInput,
                            onValueChange = { resetOtpInput = it.filter { ch -> !ch.isWhitespace() } },
                            label = { Text("Codice ricevuto via email") },
                            placeholder = { Text("Es. 123456") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = resetNewPasswordInput,
                            onValueChange = { resetNewPasswordInput = it },
                            label = { Text("Nuova password (min. 8 caratteri)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        TextButton(
                            onClick = { resetCodeSent = true },
                            enabled = validEmail,
                        ) {
                            Text("Ho già il codice ricevuto via email")
                        }
                    }
                }
            },
            confirmButton = {
                if (!resetCodeSent) {
                    Button(
                        enabled = validEmail && !cloud.isAuthBusy,
                        onClick = {
                            onRequestPasswordReset(resetEmailInput.trim())
                            resetCodeSent = true
                        },
                    ) {
                        Text("Invia codice")
                    }
                } else {
                    Button(
                        enabled = canSubmitOtp,
                        onClick = {
                            onCompletePasswordReset(
                                resetEmailInput.trim(),
                                resetOtpInput.trim(),
                                resetNewPasswordInput,
                            )
                            showResetPasswordDialog = false
                            resetOtpInput = ""
                            resetNewPasswordInput = ""
                        },
                    ) {
                        Text("Imposta nuova password")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPasswordDialog = false }) {
                    Text("Annulla")
                }
            },
        )
    }

    if (showChangePasswordDialog) {
        val passwordsMatch = newPasswordInput.isNotEmpty() && newPasswordInput == confirmPasswordInput
        val canSave = newPasswordInput.length >= 8 && passwordsMatch && !cloud.isAuthBusy
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("Cambia password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = { newPasswordInput = it },
                        label = { Text("Nuova password (min. 8 caratteri)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = { confirmPasswordInput = it },
                        label = { Text("Conferma nuova password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = confirmPasswordInput.isNotEmpty() && !passwordsMatch,
                        supportingText = if (confirmPasswordInput.isNotEmpty() && !passwordsMatch) {
                            { Text("Le password non coincidono") }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = canSave,
                    onClick = {
                        onChangePassword(newPasswordInput)
                        showChangePasswordDialog = false
                        newPasswordInput = ""
                        confirmPasswordInput = ""
                    },
                ) {
                    Text("Aggiorna")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text("Annulla")
                }
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Eliminare l'account cloud?") },
            text = {
                Text(
                    "Tutti i tuoi dati salvati sul server cloud (${cloud.userEmail ?: "account corrente"}) " +
                        "verranno eliminati definitivamente e non potranno essere recuperati.\n\n" +
                        "I dati locali salvati su questo dispositivo rimarranno intatti.",
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteCloudAccount()
                    },
                ) {
                    Text("Elimina definitivamente")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Annulla")
                }
            },
        )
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
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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

@Composable
private fun AccentColorSwatchBar(
    selectedAccent: AppAccentColor,
    onSelectAccent: (AppAccentColor) -> Unit,
) {
    val defaultAccent = AppAccentColor.COBALT
    val customAccents = AppAccentColor.entries.filter { it != defaultAccent }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
    ) {
        AccentColorSwatch(
            accent = defaultAccent,
            isSelected = selectedAccent == defaultAccent,
            onClick = { onSelectAccent(defaultAccent) },
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(30.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        customAccents.forEach { accent ->
            AccentColorSwatch(
                accent = accent,
                isSelected = selectedAccent == accent,
                onClick = { onSelectAccent(accent) },
            )
        }
    }
}

@Composable
private fun AccentColorSwatch(
    accent: AppAccentColor,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val swatchColor = Color(accent.swatchArgb)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .semantics {
                contentDescription = accent.labelIt
                selected = isSelected
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .background(
                color = if (isSelected) swatchColor else swatchColor.copy(alpha = 0.22f),
                shape = CircleShape,
            )
            .border(
                width = if (isSelected) 2.5.dp else 2.dp,
                color = swatchColor,
                shape = CircleShape,
            ),
    ) {
        if (isSelected) {
            // Crisp inner halo ring matching the active solid swatch style
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .border(
                        width = 1.5.dp,
                        color = Color.Black.copy(alpha = 0.22f),
                        shape = CircleShape,
                    ),
            )
        } else {
            // Centered solid dot inside the muted ring
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatchColor),
            )
        }
    }
}
