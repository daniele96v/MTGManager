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
import com.mtgmanager.core.model.AppLanguage
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.ui.components.SyncStatusChip
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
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
    onLanguageSelected: (AppLanguage) -> Unit = {},
    onPriceStoreSelected: (PriceStore) -> Unit,
    onCurrencySelected: (Currency) -> Unit,
    onPriceMetricSelected: (PriceMetric) -> Unit,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onLegalityAlertsChanged: (Boolean) -> Unit,
    onSyncAllClick: () -> Unit,
    onSyncPricesOnlyClick: () -> Unit,
    onSyncLegalitiesOnlyClick: () -> Unit = {},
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
    val lang = currentAppLanguage()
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
            text = t("Impostazioni", "Settings"),
            style = MaterialTheme.typography.headlineMedium,
        )

        // Cloud Auth & Multi-Device Sync (Fase 6 — Supabase)
        SettingsCard(title = t("Account & Sincronizzazione Cloud (PC ↔ Cellulare)", "Account & Cloud Sync (PC ↔ Mobile)")) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SyncStatusChip(state = uiState.syncState)
                MetricPill(label = t("In coda Outbox", "Outbox Queue"), value = uiState.pendingOutboxCount.toString())
                if (cloud.isSignedIn) {
                    MetricPill(label = t("Ultimo Sync", "Last Sync"), value = formatTimestamp(cloud.lastSyncedAt))
                }
            }

            if (cloud.isSignedIn) {
                Text(
                    text = "${t("Account connesso", "Signed-in account")}: ${cloud.userEmail ?: cloud.userId ?: t("Utente", "User")}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = t(
                        "Collezione, raccoglitori, mazzi e impostazioni si sincronizzano automaticamente ad ogni modifica e all'avvio.",
                        "Collection, binders, decks, and settings sync automatically on every change and on startup.",
                    ),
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
                        Text(t("Sincronizza ora", "Sync now"))
                    }
                    OutlinedButton(
                        onClick = { onSyncCloudNow(true) },
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Forza sync completo", "Force full sync"))
                    }
                    OutlinedButton(
                        onClick = onSignOutCloud,
                        enabled = !cloud.isSyncing && !cloud.isAuthBusy,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Esci", "Sign out"))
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
                        Text(t("Cambia password", "Change password"))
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
                        Text(t("Elimina account cloud", "Delete cloud account"))
                    }
                }
            } else {
                Text(
                    text = if (cloud.config.isConfigured) {
                        t(
                            "Accedi o crea un account sul tuo server Supabase per sincronizzare automaticamente PC e smartphone.",
                            "Sign in or create an account on your Supabase server to automatically sync PC and smartphone.",
                        )
                    } else {
                        t(
                            "Collega il tuo progetto Supabase gratuito (Project URL + Publishable Key) per sincronizzare collezione e mazzi tra PC e smartphone. Trovi lo script supabase_setup.sql e la guida nella pagina Release.",
                            "Connect your free Supabase project (Project URL + Publishable Key) to sync collection and decks across PC and mobile. Find supabase_setup.sql and the guide on the Releases page.",
                        )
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
                        label = { Text(t("Accedi", "Sign in")) },
                    )
                    FilterChip(
                        selected = isSignUpMode,
                        onClick = { isSignUpMode = true },
                        label = { Text(t("Nuovo account", "New account")) },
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
                            if (isSignUpMode) t("Password (min. 8 caratteri)", "Password (min. 8 chars)") else "Password",
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) t("Nascondi password", "Hide password") else t("Mostra password", "Show password"),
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
                        label = { Text(t("Codice invito (opzionale)", "Invite code (optional)")) },
                        placeholder = { Text(t("Lascia vuoto su Supabase personale", "Leave empty on personal Supabase")) },
                        supportingText = {
                            Text(t("Opzionale: necessario solo se il server richiede registrazione su invito.", "Optional: only needed if your server restricts sign-up by invite."))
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
                            Text(t("Accedi", "Sign in"))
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
                            Text(t("Password dimenticata?", "Forgot password?"))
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
                            Text(t("Crea account", "Create account"))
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
                        "${t("Server Supabase configurato", "Supabase server configured")} (${cloud.config.normalizedUrl.removePrefix("https://")})"
                    } else {
                        t("1. Configura il tuo server Supabase (Project URL e Publishable Key)", "1. Configure your Supabase server (Project URL & Publishable Key)")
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
                    Text(if (showServerConfig) t("Nascondi", "Hide") else t("Modifica server", "Edit server"))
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
                    label = { Text(t("Publishable / Anon Key (chiave pubblica)", "Publishable / Anon Key (public key)")) },
                    placeholder = { Text(t("sb_publishable_... oppure eyJ...", "sb_publishable_... or eyJ...")) },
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
                    Text(t("Salva configurazione server", "Save server configuration"))
                }
            }
        }

        // Catalog & Multi-Store Prices Sync Engine (Fase 2)
        SettingsCard(title = t("Catalogo Offline, Prezzi & Legalità (Scryfall + MTGJSON)", "Offline Catalog, Prices & Legality (Scryfall + MTGJSON)")) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricPill(label = t("Carte in DB", "Cards in DB"), value = stats.cardCount.toString())
                MetricPill(label = t("Espansioni", "Sets"), value = stats.setCount.toString())
                MetricPill(label = t("Quotazioni", "Price quotes"), value = stats.priceCount.toString())
                MetricPill(label = t("Legalità", "Legalities"), value = stats.legalityCount.toString())
                MetricPill(
                    label = t("Cambio EUR→USD", "EUR→USD Rate"),
                    value = formatDecimal4(stats.eurToUsdRate),
                )
            }

            Text(
                text = "${t("Ultimo aggiornamento catalogo", "Last catalog update")}: ${formatTimestamp(stats.lastCatalogSyncAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${t("Ultimo aggiornamento prezzi", "Last prices update")}: ${formatTimestamp(stats.lastPriceSyncAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${t("Ultimo aggiornamento legalità", "Last legalities update")}: ${formatTimestamp(stats.lastLegalitySyncAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${t("Regole Commander Bracket", "Commander Bracket rules")}: ${CommanderBracketKnowledge.localizedRulesSourceShort(lang)} · ${t("Aggiornate al", "Updated")} ${CommanderBracketKnowledge.localizedRulesUpdatedDate(lang)}",
                style = MaterialTheme.typography.bodySmall,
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
                        text = t(
                            "Il download continua anche in background o a schermo spento.",
                            "Download continues in background even with the screen off.",
                        ),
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
                    Text(if (stats.cardCount == 0L) t("Scarica Catalogo + Prezzi", "Download Catalog + Prices") else t("Aggiorna ora", "Update now"))
                }
                OutlinedButton(
                    onClick = onSyncPricesOnlyClick,
                    enabled = !syncProgress.isRunning && stats.cardCount > 0L,
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(t("Solo Prezzi & FX", "Prices & FX Only"))
                }
                OutlinedButton(
                    onClick = onSyncLegalitiesOnlyClick,
                    enabled = !syncProgress.isRunning && stats.cardCount > 0L,
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(t("Aggiorna Legalità", "Refresh Legality"))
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
                        Text(t("Annulla", "Cancel"))
                    }
                }
            }
        }

        // Pricing store & currency
        SettingsCard(title = t("Prezzi & Negozio Predefinito", "Prices & Default Store")) {
            Text(
                text = t("Negozio principale (persistito in SQLite e accodato in Sync Outbox)", "Primary marketplace (saved to SQLite and queued in Sync Outbox)"),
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
                    text = t("Valuta visualizzata", "Display currency"),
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
                text = t("Metrica listino", "Price metric"),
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

        // Theme, Accent Color & Language selector
        SettingsCard(title = t("Aspetto & Lingua", "Appearance & Language")) {
            Text(
                text = t("Lingua interfaccia", "Interface language"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppLanguage.entries.forEach { option ->
                    FilterChip(
                        selected = uiState.appLanguage == option,
                        onClick = { onLanguageSelected(option) },
                        label = { Text(option.localizedLabel(lang)) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = t("Tema", "Theme"),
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
                        label = { Text(mode.localizedLabel(lang)) },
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
                    text = t("Colore dell'app", "App accent color"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = uiState.accentColor.localizedLabel(lang),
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
        SettingsCard(title = t("Aggiornamenti Background & Alert Legalità", "Background Updates & Legality Alerts")) {
            SettingsToggleRow(
                title = t("Aggiornamento prezzi solo sotto Wi-Fi", "Update prices on Wi-Fi only"),
                subtitle = t("Configura WorkManager giornaliero su Android e check leggero su Desktop", "Configures daily WorkManager on Android and lightweight check on Desktop"),
                checked = uiState.autoUpdateWifiOnly,
                onCheckedChange = onWifiOnlyChanged,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsToggleRow(
                title = t("Alert automatici cambio legalità mazzi", "Automatic deck legality change alerts"),
                subtitle = t("Verifica i mazzi salvati ad ogni aggiornamento banlist", "Checks saved decks on every banlist update"),
                checked = uiState.legalityAlertsEnabled,
                onCheckedChange = onLegalityAlertsChanged,
            )
        }

        // Local Manual Backup (Fase 7)
        SettingsCard(title = t("Backup Locale Manuale (JSON)", "Manual Local Backup (JSON)")) {
            Text(
                text = t(
                    "Esporta o ripristina una copia completa offline di tutti i tuoi raccoglitori, collezione, mazzi, storico valore e impostazioni (indipendente dal cloud).",
                    "Export or restore a full offline copy of all your binders, collection, decks, valuation history, and settings (independent of cloud sync).",
                ),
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
                    Text(t("Esporta Backup (.json)", "Export Backup (.json)"))
                }
                OutlinedButton(onClick = onRestoreLocalBackup) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(t("Ripristina da Backup", "Restore from Backup"))
                }
            }
        }

        // Platform info
        SettingsCard(title = t("Informazioni Piattaforma & Aggiornamenti", "Platform Info & Updates")) {
            val update = uiState.appUpdate
            Text(
                text = buildString {
                    append("${t("Versione installata", "Installed version")}: v${update.currentVersionName.ifBlank { "1.4.0" }}")
                    if (update.currentVersionCode > 0) append(" (build ${update.currentVersionCode})")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (!platformInfo.isDesktop) {
                    t(
                        "All'avvio su Android l'app controlla automaticamente se è disponibile una nuova versione.",
                        "On Android startup, the app automatically checks if a newer version is available.",
                    )
                } else {
                    t(
                        "Database locali SQLite offline-first attivi (catalog.db + user_data.db).",
                        "Offline-first local SQLite databases active (catalog.db + user_data.db).",
                    )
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
                Text(t("Controlla aggiornamenti", "Check for updates"))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "${t("Ambiente", "Environment")}: ${platformInfo.name}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${t("Scanner fotocamera disponibile", "Camera scanner available")}: " +
                    if (platformInfo.hasCameraScanner) t("Sì (CameraX + ML Kit offline)", "Yes (CameraX + offline ML Kit)") else t("No (Desktop)", "No (Desktop)"),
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
            title = { Text(t("Ripristina password", "Reset password")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (!resetCodeSent) {
                            t(
                                "Inserisci l'email del tuo account: ti invieremo un codice di ripristino da inserire qui sotto.",
                                "Enter your account email: we'll send a recovery code to enter below.",
                            )
                        } else {
                            t(
                                "Controlla la posta (anche Spam) e inserisci il codice ricevuto insieme alla nuova password.",
                                "Check your inbox (and spam folder) and enter the code received along with your new password.",
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        label = { Text(t("Email account", "Account email")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (resetCodeSent) {
                        OutlinedTextField(
                            value = resetOtpInput,
                            onValueChange = { resetOtpInput = it.filter { ch -> !ch.isWhitespace() } },
                            label = { Text(t("Codice ricevuto via email", "Email verification code")) },
                            placeholder = { Text(t("Es. 123456", "e.g. 123456")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = resetNewPasswordInput,
                            onValueChange = { resetNewPasswordInput = it },
                            label = { Text(t("Nuova password (min. 8 caratteri)", "New password (min. 8 chars)")) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        TextButton(
                            onClick = { resetCodeSent = true },
                            enabled = validEmail,
                        ) {
                            Text(t("Ho già il codice ricevuto via email", "I already have the email code"))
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
                        Text(t("Invia codice", "Send code"))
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
                        Text(t("Imposta nuova password", "Set new password"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPasswordDialog = false }) {
                    Text(t("Annulla", "Cancel"))
                }
            },
        )
    }

    if (showChangePasswordDialog) {
        val passwordsMatch = newPasswordInput.isNotEmpty() && newPasswordInput == confirmPasswordInput
        val canSave = newPasswordInput.length >= 8 && passwordsMatch && !cloud.isAuthBusy
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(t("Cambia password", "Change password")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = { newPasswordInput = it },
                        label = { Text(t("Nuova password (min. 8 caratteri)", "New password (min. 8 chars)")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = { confirmPasswordInput = it },
                        label = { Text(t("Conferma nuova password", "Confirm new password")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = confirmPasswordInput.isNotEmpty() && !passwordsMatch,
                        supportingText = if (confirmPasswordInput.isNotEmpty() && !passwordsMatch) {
                            { Text(t("Le password non coincidono", "Passwords do not match")) }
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
                    Text(t("Aggiorna", "Update"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text(t("Annulla", "Cancel"))
                }
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(t("Eliminare l'account cloud?", "Delete cloud account?")) },
            text = {
                Text(
                    t(
                        "Tutti i tuoi dati salvati sul server cloud (${cloud.userEmail ?: "account corrente"}) " +
                            "verranno eliminati definitivamente e non potranno essere recuperati.\n\n" +
                            "I dati locali salvati su questo dispositivo rimarranno intatti.",
                        "All data stored on the cloud server (${cloud.userEmail ?: "current account"}) " +
                            "will be permanently deleted and cannot be recovered.\n\n" +
                            "Local data stored on this device will remain intact.",
                    ),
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
                    Text(t("Elimina definitivamente", "Delete permanently"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(t("Annulla", "Cancel"))
                }
            },
        )
    }
}

@Composable
private fun MetricPill(label: String, value: String, highlightValue: Boolean = true) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                color = if (highlightValue) MtgTheme.extendedColors.metricHighlight else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun formatTimestamp(epochMillis: Long?): String {
    if (epochMillis == null || epochMillis <= 0L) return t("Mai eseguito", "Never")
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
    val lang = currentAppLanguage()
    val swatchColor = Color(accent.swatchArgb)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .semantics {
                contentDescription = accent.localizedLabel(lang)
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
