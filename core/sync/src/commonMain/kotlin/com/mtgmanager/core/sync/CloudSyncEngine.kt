package com.mtgmanager.core.sync

import com.mtgmanager.core.database.repository.CloudSyncLocalStore
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.database.user.Binders
import com.mtgmanager.core.database.user.Collection_entries
import com.mtgmanager.core.database.user.Deck_cards
import com.mtgmanager.core.database.user.Decks
import com.mtgmanager.core.database.user.Valuation_snapshots
import com.mtgmanager.core.model.AuthSession
import com.mtgmanager.core.model.CloudSyncStatus
import com.mtgmanager.core.model.LocalMigrationChoice
import com.mtgmanager.core.model.SupabaseConfig
import com.mtgmanager.core.model.SyncConnectionState
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.network.supabase.RemoteBinderDto
import com.mtgmanager.core.network.supabase.RemoteCollectionEntryDto
import com.mtgmanager.core.network.supabase.RemoteDeckCardDto
import com.mtgmanager.core.network.supabase.RemoteDeckDto
import com.mtgmanager.core.network.supabase.RemoteUserSettingsDto
import com.mtgmanager.core.network.supabase.RemoteValuationSnapshotDto
import com.mtgmanager.core.network.supabase.SupabaseHttpException
import com.mtgmanager.core.network.supabase.SupabaseRestClient
import com.mtgmanager.core.network.supabase.SupabaseSignUpOutcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

/**
 * Bidirectional offline-first Cloud Sync Engine for Supabase (Android <-> PC):
 * - Email/Password Auth + automatic JWT refresh
 * - First-login local-to-cloud migration (Merge or Cloud-only)
 * - FK-ordered Outbox push + paginated delta pull (`server_updated_at`)
 * - Deterministic LWW merge via [CloudSyncLocalStore]
 */
class CloudSyncEngine(
    private val supabaseClient: SupabaseRestClient,
    private val localStore: CloudSyncLocalStore,
    private val userSettingsRepository: UserSettingsRepository,
    private val sessionStore: CloudSessionStore,
    private val onRemoteDataApplied: (suspend () -> Unit)? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val syncMutex = Mutex()
    private val initialPersisted = sessionStore.load().let {
        it.copy(config = it.config.withDefaultsIfBlank())
    }
    private var currentSession: AuthSession? = initialPersisted.session

    private val _status = MutableStateFlow(
        CloudSyncStatus(
            connectionState = if (initialPersisted.session != null) {
                SyncConnectionState.SYNCED
            } else {
                SyncConnectionState.LOCAL_ONLY
            },
            config = initialPersisted.config,
            userEmail = initialPersisted.session?.email,
            userId = initialPersisted.session?.userId,
            isSignedIn = initialPersisted.session != null,
            lastSyncedAt = initialPersisted.lastSyncedAt,
        ),
    )
    val status: StateFlow<CloudSyncStatus> = _status.asStateFlow()

    fun saveSupabaseConfig(projectUrl: String, publishableKey: String) {
        val cleaned = SupabaseConfig(
            projectUrl = projectUrl.trim().trimEnd('/'),
            publishableKey = publishableKey.trim(),
        )
        val persisted = sessionStore.load().copy(config = cleaned)
        sessionStore.save(persisted)
        _status.update {
            it.copy(
                config = cleaned,
                lastError = null,
                lastSummary = if (cleaned.isConfigured) {
                    tr("Configurazione Supabase salvata.", "Supabase configuration saved.")
                } else {
                    null
                },
            )
        }
    }

    suspend fun signUp(
        email: String,
        password: String,
        inviteCode: String = "",
    ): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException(tr("Inserisci prima l'URL e la Publishable Key di Supabase.", "Enter Supabase URL and Publishable Key first.")),
            )
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            val msg = tr(
                "La password deve essere lunga almeno $MIN_PASSWORD_LENGTH caratteri.",
                "Password must be at least $MIN_PASSWORD_LENGTH characters long.",
            )
            _status.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalArgumentException(msg))
        }
        _status.update { it.copy(isAuthBusy = true, lastError = null, lastSummary = null) }
        try {
            when (val outcome = supabaseClient.signUp(config, email, password, inviteCode.ifBlank { null })) {
                is SupabaseSignUpOutcome.ConfirmationEmailRequired -> {
                    val msg = tr(
                        "Account creato! Conferma l'email inviata a ${outcome.email} e poi accedi.",
                        "Account created! Confirm the email sent to ${outcome.email} and then sign in.",
                    )
                    _status.update { it.copy(isAuthBusy = false, lastSummary = msg) }
                    Result.success(msg)
                }

                is SupabaseSignUpOutcome.SignedIn -> {
                    handleAuthenticatedSession(outcome.session)
                    Result.success(
                        tr(
                            "Account creato e connesso come ${outcome.session.email}",
                            "Account created and signed in as ${outcome.session.email}",
                        ),
                    )
                }
            }
        } catch (t: Throwable) {
            val msg = t.message ?: tr("Registrazione fallita", "Sign-up failed")
            _status.update { it.copy(isAuthBusy = false, lastError = msg) }
            Result.failure(t)
        }
    }

    suspend fun requestPasswordReset(email: String): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException(tr("Configurazione server Supabase assente.", "Supabase server configuration missing.")),
            )
        }
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@")) {
            val msg = tr("Inserisci prima l'indirizzo email del tuo account.", "Enter your account email address first.")
            _status.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalArgumentException(msg))
        }
        _status.update { it.copy(isAuthBusy = true, lastError = null, lastSummary = null) }
        try {
            supabaseClient.requestPasswordReset(config, cleanEmail)
            val msg = tr(
                "Se l'account esiste, abbiamo inviato un codice di ripristino a $cleanEmail.",
                "If the account exists, we sent a recovery code to $cleanEmail.",
            )
            _status.update { it.copy(isAuthBusy = false, lastSummary = msg) }
            Result.success(msg)
        } catch (t: Throwable) {
            val msg = t.message ?: tr("Impossibile inviare l'email di ripristino", "Unable to send recovery email")
            _status.update { it.copy(isAuthBusy = false, lastError = msg) }
            Result.failure(t)
        }
    }

    suspend fun completePasswordResetWithOtp(
        email: String,
        otpCode: String,
        newPassword: String,
    ): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException(tr("Configurazione server Supabase assente.", "Supabase server configuration missing.")),
            )
        }
        val cleanEmail = email.trim()
        val cleanCode = otpCode.trim()
        if (!cleanEmail.contains("@") || cleanCode.length < 6) {
            val msg = tr(
                "Inserisci email e codice di ripristino ricevuto via email.",
                "Enter your email and the recovery code received via email.",
            )
            _status.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalArgumentException(msg))
        }
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            val msg = tr(
                "La nuova password deve essere lunga almeno $MIN_PASSWORD_LENGTH caratteri.",
                "New password must be at least $MIN_PASSWORD_LENGTH characters long.",
            )
            _status.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalArgumentException(msg))
        }
        _status.update { it.copy(isAuthBusy = true, lastError = null, lastSummary = null) }
        try {
            val session = supabaseClient.verifyRecoveryOtp(config, cleanEmail, cleanCode)
            supabaseClient.updatePassword(config, session.accessToken, newPassword)
            handleAuthenticatedSession(session)
            val msg = tr("Password aggiornata! Connesso come ${session.email}", "Password updated! Signed in as ${session.email}")
            _status.update { it.copy(isAuthBusy = false, lastSummary = msg, lastError = null) }
            Result.success(msg)
        } catch (t: Throwable) {
            val msg = t.message ?: tr("Codice non valido o scaduto: richiedi un nuovo codice.", "Invalid or expired code: request a new code.")
            _status.update { it.copy(isAuthBusy = false, lastError = msg) }
            Result.failure(t)
        }
    }

    suspend fun changePassword(newPassword: String): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured || currentSession == null) {
            return@withContext Result.failure(IllegalStateException(tr("Devi prima effettuare l'accesso.", "You need to sign in first.")))
        }
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            val msg = tr(
                "La nuova password deve essere lunga almeno $MIN_PASSWORD_LENGTH caratteri.",
                "New password must be at least $MIN_PASSWORD_LENGTH characters long.",
            )
            _status.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalArgumentException(msg))
        }
        _status.update { it.copy(isAuthBusy = true, lastError = null, lastSummary = null) }
        try {
            var session = ensureFreshSession(config)
            try {
                supabaseClient.updatePassword(config, session.accessToken, newPassword)
            } catch (e: SupabaseHttpException) {
                if (e.statusCode == 401) {
                    session = forceRefreshSession(config, session)
                    supabaseClient.updatePassword(config, session.accessToken, newPassword)
                } else {
                    throw e
                }
            }
            val msg = tr("Password aggiornata con successo.", "Password updated successfully.")
            _status.update { it.copy(isAuthBusy = false, lastSummary = msg, lastError = null) }
            Result.success(msg)
        } catch (t: Throwable) {
            val msg = t.message ?: tr("Impossibile aggiornare la password", "Unable to update password")
            _status.update { it.copy(isAuthBusy = false, lastError = msg) }
            Result.failure(t)
        }
    }

    suspend fun deleteCloudAccount(): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured || currentSession == null) {
            return@withContext Result.failure(IllegalStateException(tr("Devi prima effettuare l'accesso.", "You need to sign in first.")))
        }
        syncMutex.withLock {
            _status.update { it.copy(isAuthBusy = true, lastError = null, lastSummary = null) }
            try {
                var session = ensureFreshSession(config)
                try {
                    supabaseClient.deleteMyAccount(config, session.accessToken)
                } catch (e: SupabaseHttpException) {
                    if (e.statusCode == 401) {
                        session = forceRefreshSession(config, session)
                        supabaseClient.deleteMyAccount(config, session.accessToken)
                    } else {
                        throw e
                    }
                }
                currentSession = null
                localStore.clearAllSyncCursors()
                sessionStore.save(
                    sessionStore.load().copy(
                        config = config,
                        session = null,
                        lastSyncedAt = null,
                    ),
                )
                val msg = tr(
                    "Account cloud eliminato definitivamente. I dati locali rimangono sul dispositivo.",
                    "Cloud account permanently deleted. Local data remains on your device.",
                )
                _status.update {
                    it.copy(
                        connectionState = SyncConnectionState.LOCAL_ONLY,
                        userEmail = null,
                        userId = null,
                        isSignedIn = false,
                        isAuthBusy = false,
                        isSyncing = false,
                        pendingMigrationPrompt = false,
                        localDataSummary = null,
                        cloudDataSummary = null,
                        lastSyncedAt = null,
                        lastSummary = msg,
                        lastError = null,
                    )
                }
                Result.success(msg)
            } catch (t: Throwable) {
                val msg = t.message ?: tr("Impossibile eliminare l'account cloud", "Unable to delete cloud account")
                _status.update { it.copy(isAuthBusy = false, lastError = msg) }
                Result.failure(t)
            }
        }
    }

    suspend fun signIn(email: String, password: String): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException(tr("Inserisci prima l'URL e la Publishable Key di Supabase.", "Enter Supabase URL and Publishable Key first.")),
            )
        }
        _status.update { it.copy(isAuthBusy = true, lastError = null, lastSummary = null) }
        try {
            val session = supabaseClient.signIn(config, email, password)
            handleAuthenticatedSession(session)
            Result.success(tr("Connesso come ${session.email}", "Signed in as ${session.email}"))
        } catch (t: Throwable) {
            val msg = t.message ?: tr("Accesso fallito", "Sign in failed")
            _status.update { it.copy(isAuthBusy = false, lastError = msg) }
            Result.failure(t)
        }
    }

    private suspend fun handleAuthenticatedSession(session: AuthSession) {
        currentSession = session
        sessionStore.save(
            sessionStore.load().copy(
                config = _status.value.config,
                session = session,
            ),
        )

        val previousUserId = localStore.getLastSyncedUserId()
        val inspection = localStore.inspectLocalUserData()
        val needsMigrationChoice = previousUserId != session.userId && inspection.hasMeaningfulData

        if (needsMigrationChoice) {
            val cloudSummary = runCatching { fetchCloudDataSummary(_status.value.config, session) }.getOrNull()
            _status.update {
                it.copy(
                    isAuthBusy = false,
                    isSignedIn = true,
                    userEmail = session.email,
                    userId = session.userId,
                    connectionState = SyncConnectionState.SYNCED,
                    pendingMigrationPrompt = true,
                    localDataSummary = inspection.localizedSummary(),
                    cloudDataSummary = cloudSummary,
                    lastError = null,
                )
            }
        } else {
            // Fresh device (e.g., new phone) or same user re-logging in: sync immediately!
            if (previousUserId != session.userId) {
                localStore.clearAllSyncCursors()
                localStore.enqueueAllLocalDataForUpload()
            }
            _status.update {
                it.copy(
                    isAuthBusy = false,
                    isSignedIn = true,
                    userEmail = session.email,
                    userId = session.userId,
                    pendingMigrationPrompt = false,
                    localDataSummary = null,
                    cloudDataSummary = null,
                    lastError = null,
                )
            }
            syncNow(forceFullUpload = false)
        }
    }

    private suspend fun fetchCloudDataSummary(config: SupabaseConfig, session: AuthSession): String {
        val decksJson = supabaseClient.fetchDeltaJson(config, session.accessToken, CloudSyncLocalStore.ENTITY_DECKS, null, limit = 1000, offset = 0)
        val entriesJson = supabaseClient.fetchDeltaJson(config, session.accessToken, CloudSyncLocalStore.ENTITY_COLLECTION_ENTRIES, null, limit = 1000, offset = 0)
        val activeDecks = supabaseClient.json.decodeFromString<List<RemoteDeckDto>>(decksJson).count { it.deletedAt == null }
        val activeEntries = supabaseClient.json.decodeFromString<List<RemoteCollectionEntryDto>>(entriesJson).count { it.deletedAt == null }
        val parts = buildList {
            if (activeDecks > 0) add("$activeDecks ${tr("mazzi", "decks")}")
            if (activeEntries > 0) add("$activeEntries ${tr("carte in collezione", "collection cards")}")
        }
        return if (parts.isEmpty()) {
            tr("Nessun dato ancora presente sul Cloud (account vuoto)", "No cloud data yet (empty account)")
        } else {
            parts.joinToString(", ")
        }
    }

    suspend fun completeMigration(choice: LocalMigrationChoice) = withContext(ioDispatcher) {
        _status.update {
            it.copy(
                pendingMigrationPrompt = false,
                localDataSummary = null,
                cloudDataSummary = null,
                lastError = null,
            )
        }
        when (choice) {
            LocalMigrationChoice.MERGE_LOCAL_AND_CLOUD -> {
                localStore.clearAllSyncCursors()
                localStore.enqueueAllLocalDataForUpload()
                syncNow(forceFullUpload = false)
            }

            LocalMigrationChoice.KEEP_CLOUD_ONLY -> {
                localStore.clearAllLocalUserDataForCloudReset()
                syncNow(forceFullUpload = false)
                // Re-ensure standard binders exist if cloud account was completely empty
                userSettingsRepository.ensureInitialized()
            }
        }
    }

    suspend fun signOut() = withContext(ioDispatcher) {
        val session = currentSession
        val config = _status.value.config
        if (session != null && config.isConfigured) {
            supabaseClient.signOut(config, session.accessToken)
        }
        currentSession = null
        localStore.clearAllSyncCursors()
        sessionStore.save(
            sessionStore.load().copy(
                config = config,
                session = null,
                lastSyncedAt = null,
            ),
        )
        _status.update {
            it.copy(
                connectionState = SyncConnectionState.LOCAL_ONLY,
                userEmail = null,
                userId = null,
                isSignedIn = false,
                isSyncing = false,
                pendingMigrationPrompt = false,
                localDataSummary = null,
                lastSyncedAt = null,
                lastSummary = tr("Disconnesso. I dati locali rimangono salvati sul dispositivo.", "Signed out. Local data remains saved on this device."),
                lastError = null,
            )
        }
    }

    /**
     * Executes a full Push (Outbox -> Supabase) followed by Pull (Supabase delta -> SQLite LWW).
     */
    suspend fun syncNow(forceFullUpload: Boolean = false): Result<String> = withContext(ioDispatcher) {
        val config = _status.value.config
        if (!config.isConfigured || currentSession == null) {
            return@withContext Result.failure(IllegalStateException(tr("Cloud Sync non connesso.", "Cloud Sync is not connected.")))
        }
        if (_status.value.pendingMigrationPrompt) {
            return@withContext Result.success(tr("In attesa di conferma migrazione dati locali.", "Waiting for local data migration confirmation."))
        }

        syncMutex.withLock {
            _status.update {
                it.copy(
                    isSyncing = true,
                    connectionState = SyncConnectionState.SYNCING,
                    lastError = null,
                )
            }

            try {
                if (forceFullUpload) {
                    localStore.clearAllSyncCursors()
                    localStore.enqueueAllLocalDataForUpload()
                }

                var session = ensureFreshSession(config)
                val (pushedCount, pulledCount) = try {
                    runPushAndPull(config, session)
                } catch (e: SupabaseHttpException) {
                    if (e.statusCode == 401) {
                        session = forceRefreshSession(config, session)
                        runPushAndPull(config, session)
                    } else {
                        throw e
                    }
                }

                val completedAt = currentEpochMillis()
                sessionStore.save(
                    sessionStore.load().copy(
                        config = config,
                        session = session,
                        lastSyncedAt = completedAt,
                    ),
                )

                if (pulledCount > 0) {
                    onRemoteDataApplied?.invoke()
                }

                val summary = tr(
                    "Sync completato · ↑ $pushedCount inviati · ↓ $pulledCount ricevuti",
                    "Sync complete · ↑ $pushedCount pushed · ↓ $pulledCount pulled",
                )
                _status.update {
                    it.copy(
                        isSyncing = false,
                        connectionState = SyncConnectionState.SYNCED,
                        lastSyncedAt = completedAt,
                        lastSummary = summary,
                        lastError = null,
                    )
                }
                Result.success(summary)
            } catch (t: Throwable) {
                val isNetwork = t !is SupabaseHttpException
                val message = t.message ?: tr("Errore di sincronizzazione", "Sync error")
                _status.update {
                    it.copy(
                        isSyncing = false,
                        connectionState = if (isNetwork) SyncConnectionState.OFFLINE_PENDING else SyncConnectionState.ERROR,
                        lastError = message,
                    )
                }
                Result.failure(t)
            }
        }
    }

    private suspend fun ensureFreshSession(config: SupabaseConfig): AuthSession {
        val session = currentSession ?: throw IllegalStateException(tr("Sessione assente", "No active session"))
        return if (session.isExpiringSoon(currentEpochMillis())) {
            forceRefreshSession(config, session)
        } else {
            session
        }
    }

    private suspend fun forceRefreshSession(config: SupabaseConfig, current: AuthSession): AuthSession {
        val refreshed = supabaseClient.refreshSession(
            config = config,
            refreshToken = current.refreshToken,
            fallbackEmail = current.email,
        )
        currentSession = refreshed
        sessionStore.save(sessionStore.load().copy(session = refreshed))
        return refreshed
    }

    private suspend fun runPushAndPull(
        config: SupabaseConfig,
        session: AuthSession,
    ): Pair<Int, Int> {
        // Pull first so deterministic LWW resolves against any newer remote rows before pushing outbox,
        // ensuring stale local copies never overwrite newer server edits during a merge.
        val pulled = pullAllDeltas(config, session)
        val pushed = pushOutbox(config, session)
        return pushed to pulled
    }

    private suspend fun pushOutbox(
        config: SupabaseConfig,
        session: AuthSession,
    ): Int {
        var totalPushed = 0
        val outbox = localStore.getPendingOutboxBatch(limit = 2000L)
        if (outbox.isEmpty()) return 0

        val byType = outbox.groupBy { it.entity_type }
        val userId = session.userId

        // 1. user_settings
        byType[CloudSyncLocalStore.ENTITY_USER_SETTINGS]?.let { items ->
            val row = localStore.getSettingsRow()
            if (row != null) {
                val dto = RemoteUserSettingsDto(
                    userId = userId,
                    priceProvider = row.price_provider,
                    priceMetric = row.price_metric,
                    displayCurrency = row.display_currency,
                    themeMode = row.theme_mode,
                    preferredLanguage = row.preferred_language,
                    autoUpdateWifiOnly = row.auto_update_wifi_only != 0L,
                    legalityAlertsEnabled = row.legality_alerts_enabled != 0L,
                    updatedAt = row.updated_at,
                    updatedByDevice = row.updated_by_device,
                )
                supabaseClient.upsertJsonRows(
                    config = config,
                    accessToken = session.accessToken,
                    table = CloudSyncLocalStore.ENTITY_USER_SETTINGS,
                    onConflict = "user_id",
                    payloadJson = supabaseClient.json.encodeToString(listOf(dto)),
                )
                totalPushed += 1
            }
            localStore.deleteOutboxSeqIds(items.map { it.seq_id })
        }

        // Pre-fetch child entries so parent decks/binders are always guaranteed to exist on Supabase before FK insert
        val pendingEntryItems = byType[CloudSyncLocalStore.ENTITY_COLLECTION_ENTRIES].orEmpty()
        val entryRows = localStore.getCollectionEntriesByIds(pendingEntryItems.map { it.entity_id }.toSet())

        val pendingDeckCardItems = byType[CloudSyncLocalStore.ENTITY_DECK_CARDS].orEmpty()
        val deckCardRows = localStore.getDeckCardsByIds(pendingDeckCardItems.map { it.entity_id }.toSet())

        val pendingBinderItems = byType[CloudSyncLocalStore.ENTITY_BINDERS].orEmpty()
        val binderIdsToPush = buildSet {
            pendingBinderItems.forEach { add(it.entity_id) }
            entryRows.forEach { entry ->
                add(entry.binder_id)
                entry.source_binder_id?.let { add(it) }
            }
        }
        val bindersToPush = if (binderIdsToPush.isNotEmpty()) {
            localStore.getBindersByIds(binderIdsToPush)
        } else {
            emptyList()
        }

        // 2. decks BEFORE binders (explicit outbox + parent decks of pending deck_cards + linked_deck_id of deck_binders)
        val pendingDeckItems = byType[CloudSyncLocalStore.ENTITY_DECKS].orEmpty()
        val deckIdsToPush = buildSet {
            pendingDeckItems.forEach { add(it.entity_id) }
            deckCardRows.forEach { add(it.deck_id) }
            bindersToPush.forEach { binder -> binder.linked_deck_id?.let { add(it) } }
        }
        if (deckIdsToPush.isNotEmpty()) {
            val decks = localStore.getDecksByIds(deckIdsToPush)
            decks.chunked(200).forEach { batch ->
                val dtos = batch.map { it.toRemoteDto(userId) }
                supabaseClient.upsertJsonRows(
                    config = config,
                    accessToken = session.accessToken,
                    table = CloudSyncLocalStore.ENTITY_DECKS,
                    onConflict = "user_id,id",
                    payloadJson = supabaseClient.json.encodeToString(dtos),
                )
                totalPushed += dtos.size
            }
            if (pendingDeckItems.isNotEmpty()) {
                localStore.deleteOutboxSeqIds(pendingDeckItems.map { it.seq_id })
            }
        }

        // 3. deck_cards
        if (pendingDeckCardItems.isNotEmpty()) {
            deckCardRows.chunked(200).forEach { batch ->
                val dtos = batch.map { it.toRemoteDto(userId) }
                supabaseClient.upsertJsonRows(
                    config = config,
                    accessToken = session.accessToken,
                    table = CloudSyncLocalStore.ENTITY_DECK_CARDS,
                    onConflict = "user_id,id",
                    payloadJson = supabaseClient.json.encodeToString(dtos),
                )
                totalPushed += dtos.size
            }
            localStore.deleteOutboxSeqIds(pendingDeckCardItems.map { it.seq_id })
        }

        // 4. binders (explicit outbox + parent/source binders of pending collection entries)
        if (bindersToPush.isNotEmpty()) {
            bindersToPush.chunked(200).forEach { batch ->
                val dtos = batch.map { it.toRemoteDto(userId) }
                supabaseClient.upsertJsonRows(
                    config = config,
                    accessToken = session.accessToken,
                    table = CloudSyncLocalStore.ENTITY_BINDERS,
                    onConflict = "user_id,id",
                    payloadJson = supabaseClient.json.encodeToString(dtos),
                )
                totalPushed += dtos.size
            }
            if (pendingBinderItems.isNotEmpty()) {
                localStore.deleteOutboxSeqIds(pendingBinderItems.map { it.seq_id })
            }
        }

        // 5. collection_entries
        if (pendingEntryItems.isNotEmpty()) {
            entryRows.chunked(200).forEach { batch ->
                val dtos = batch.map { it.toRemoteDto(userId) }
                supabaseClient.upsertJsonRows(
                    config = config,
                    accessToken = session.accessToken,
                    table = CloudSyncLocalStore.ENTITY_COLLECTION_ENTRIES,
                    onConflict = "user_id,id",
                    payloadJson = supabaseClient.json.encodeToString(dtos),
                )
                totalPushed += dtos.size
            }
            localStore.deleteOutboxSeqIds(pendingEntryItems.map { it.seq_id })
        }

        // 6. valuation_snapshots (deduplicated by daily unique key before upsert)
        byType[CloudSyncLocalStore.ENTITY_VALUATION_SNAPSHOTS]?.let { items ->
            val snaps = localStore.getValuationSnapshotsByIds(items.map { it.entity_id }.toSet())
                .groupBy { listOf(it.scope_type, it.scope_id.orEmpty(), it.snapshot_date, it.provider) }
                .values
                .mapNotNull { group ->
                    group.maxWithOrNull(compareBy<Valuation_snapshots>({ it.updated_at }, { it.updated_by_device }))
                }
            snaps.chunked(200).forEach { batch ->
                val dtos = batch.map { it.toRemoteDto(userId) }
                supabaseClient.upsertJsonRows(
                    config = config,
                    accessToken = session.accessToken,
                    table = CloudSyncLocalStore.ENTITY_VALUATION_SNAPSHOTS,
                    onConflict = "user_id,scope_type,scope_id,snapshot_date,provider",
                    payloadJson = supabaseClient.json.encodeToString(dtos),
                )
                totalPushed += dtos.size
            }
            localStore.deleteOutboxSeqIds(items.map { it.seq_id })
        }

        return totalPushed
    }

    private suspend fun pullAllDeltas(
        config: SupabaseConfig,
        session: AuthSession,
    ): Int {
        var totalApplied = 0
        val now = currentEpochMillis()

        // 1. user_settings
        totalApplied += pullEntityPages(
            config = config,
            session = session,
            entityType = CloudSyncLocalStore.ENTITY_USER_SETTINGS,
            now = now,
        ) { rawJson ->
            val rows = supabaseClient.json.decodeFromString<List<RemoteUserSettingsDto>>(rawJson)
            var applied = 0
            rows.forEach { dto ->
                if (localStore.applyRemoteSettings(
                        priceProvider = dto.priceProvider,
                        priceMetric = dto.priceMetric,
                        displayCurrency = dto.displayCurrency,
                        themeMode = dto.themeMode,
                        preferredLanguage = dto.preferredLanguage,
                        autoUpdateWifiOnly = dto.autoUpdateWifiOnly,
                        legalityAlertsEnabled = dto.legalityAlertsEnabled,
                        updatedAt = dto.updatedAt,
                        updatedByDevice = dto.updatedByDevice,
                    )
                ) {
                    applied++
                }
            }
            Triple(rows.size, applied, rows.mapNotNull { it.serverUpdatedAt }.maxOrNull())
        }

        // 2. decks (pulled BEFORE binders so binders.linked_deck_id FK is always satisfied)
        totalApplied += pullEntityPages(
            config = config,
            session = session,
            entityType = CloudSyncLocalStore.ENTITY_DECKS,
            now = now,
        ) { rawJson ->
            val rows = supabaseClient.json.decodeFromString<List<RemoteDeckDto>>(rawJson)
            val applied = localStore.applyRemoteDecks(rows.map { it.toLocalEntity() })
            Triple(rows.size, applied, rows.mapNotNull { it.serverUpdatedAt }.maxOrNull())
        }

        // 3. deck_cards
        totalApplied += pullEntityPages(
            config = config,
            session = session,
            entityType = CloudSyncLocalStore.ENTITY_DECK_CARDS,
            now = now,
        ) { rawJson ->
            val rows = supabaseClient.json.decodeFromString<List<RemoteDeckCardDto>>(rawJson)
            val applied = localStore.applyRemoteDeckCards(rows.map { it.toLocalEntity() })
            Triple(rows.size, applied, rows.mapNotNull { it.serverUpdatedAt }.maxOrNull())
        }

        // 4. binders
        totalApplied += pullEntityPages(
            config = config,
            session = session,
            entityType = CloudSyncLocalStore.ENTITY_BINDERS,
            now = now,
        ) { rawJson ->
            val rows = supabaseClient.json.decodeFromString<List<RemoteBinderDto>>(rawJson)
            val applied = localStore.applyRemoteBinders(rows.map { it.toLocalEntity() })
            Triple(rows.size, applied, rows.mapNotNull { it.serverUpdatedAt }.maxOrNull())
        }

        // 5. collection_entries
        totalApplied += pullEntityPages(
            config = config,
            session = session,
            entityType = CloudSyncLocalStore.ENTITY_COLLECTION_ENTRIES,
            now = now,
        ) { rawJson ->
            val rows = supabaseClient.json.decodeFromString<List<RemoteCollectionEntryDto>>(rawJson)
            val applied = localStore.applyRemoteCollectionEntries(rows.map { it.toLocalEntity() })
            Triple(rows.size, applied, rows.mapNotNull { it.serverUpdatedAt }.maxOrNull())
        }

        // 6. valuation_snapshots
        totalApplied += pullEntityPages(
            config = config,
            session = session,
            entityType = CloudSyncLocalStore.ENTITY_VALUATION_SNAPSHOTS,
            now = now,
        ) { rawJson ->
            val rows = supabaseClient.json.decodeFromString<List<RemoteValuationSnapshotDto>>(rawJson)
            val applied = localStore.applyRemoteValuationSnapshots(rows.map { it.toLocalEntity() })
            Triple(rows.size, applied, rows.mapNotNull { it.serverUpdatedAt }.maxOrNull())
        }

        return totalApplied
    }

    private suspend fun pullEntityPages(
        config: SupabaseConfig,
        session: AuthSession,
        entityType: String,
        now: Long,
        decoderAndApplier: suspend (String) -> Triple<Int, Int, String?>,
    ): Int {
        val cursor = localStore.getSyncCursor(entityType)
        val since = if (cursor?.syncedUserId == session.userId) cursor.lastServerSyncAt else null
        var maxServerTs = since
        var offset = 0
        var appliedTotal = 0
        val pageSize = 500

        while (true) {
            val rawJson = supabaseClient.fetchDeltaJson(
                config = config,
                accessToken = session.accessToken,
                table = entityType,
                sinceServerUpdatedAt = since,
                limit = pageSize,
                offset = offset,
            )
            val (fetched, applied, pageMaxTs) = decoderAndApplier(rawJson)
            appliedTotal += applied
            if (pageMaxTs != null && (maxServerTs == null || pageMaxTs > maxServerTs)) {
                maxServerTs = pageMaxTs
            }
            if (fetched < pageSize) break
            offset += pageSize
        }

        localStore.saveSyncCursor(
            entityType = entityType,
            lastServerSyncAt = maxServerTs,
            lastPushAt = now,
            syncedUserId = session.userId,
        )
        return appliedTotal
    }

    // -------------------------------------------------------------------------
    // Entity <-> DTO mappers
    // -------------------------------------------------------------------------

    private fun Binders.toRemoteDto(userId: String) = RemoteBinderDto(
        userId = userId,
        id = id,
        name = name,
        type = type,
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

    private fun RemoteBinderDto.toLocalEntity() = Binders(
        id = id,
        name = name,
        type = type,
        description = description,
        color_hex = colorHex,
        icon_name = iconName,
        sort_order = sortOrder.toLong(),
        include_in_total_value = if (includeInTotalValue) 1L else 0L,
        linked_deck_id = linkedDeckId,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = deletedAt,
        updated_by_device = updatedByDevice,
    )

    private fun Collection_entries.toRemoteDto(userId: String) = RemoteCollectionEntryDto(
        userId = userId,
        id = id,
        binderId = binder_id,
        scryfallId = scryfall_id,
        oracleId = oracle_id,
        quantity = quantity.toInt(),
        finish = finish,
        condition = condition,
        language = language,
        isAltered = is_altered != 0L,
        isSigned = is_signed != 0L,
        isMisprint = is_misprint != 0L,
        isProxy = is_proxy != 0L,
        sourceBinderId = source_binder_id,
        purchasePrice = purchase_price,
        purchaseCurrency = purchase_currency,
        purchasedAt = purchased_at,
        notes = notes,
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        updatedByDevice = updated_by_device,
    )

    private fun RemoteCollectionEntryDto.toLocalEntity() = Collection_entries(
        id = id,
        binder_id = binderId,
        scryfall_id = scryfallId,
        oracle_id = oracleId,
        quantity = quantity.toLong(),
        finish = finish,
        condition = condition,
        language = language,
        is_altered = if (isAltered) 1L else 0L,
        is_signed = if (isSigned) 1L else 0L,
        is_misprint = if (isMisprint) 1L else 0L,
        is_proxy = if (isProxy) 1L else 0L,
        source_binder_id = sourceBinderId,
        purchase_price = purchasePrice,
        purchase_currency = purchaseCurrency,
        purchased_at = purchasedAt,
        notes = notes,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = deletedAt,
        updated_by_device = updatedByDevice,
    )

    private fun Decks.toRemoteDto(userId: String) = RemoteDeckDto(
        userId = userId,
        id = id,
        name = name,
        format = format,
        description = description,
        coverScryfallId = cover_scryfall_id,
        colorIdentityMask = color_identity_mask.toInt(),
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        updatedByDevice = updated_by_device,
    )

    private fun RemoteDeckDto.toLocalEntity() = Decks(
        id = id,
        name = name,
        format = format,
        description = description,
        cover_scryfall_id = coverScryfallId,
        color_identity_mask = colorIdentityMask.toLong(),
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = deletedAt,
        updated_by_device = updatedByDevice,
    )

    private fun Deck_cards.toRemoteDto(userId: String) = RemoteDeckCardDto(
        userId = userId,
        id = id,
        deckId = deck_id,
        scryfallId = scryfall_id,
        oracleId = oracle_id,
        board = board,
        quantity = quantity.toInt(),
        finish = finish,
        categoryTag = category_tag,
        isProxy = is_proxy != 0L,
        proxyQuantity = proxy_quantity.toInt(),
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        updatedByDevice = updated_by_device,
    )

    private fun RemoteDeckCardDto.toLocalEntity() = Deck_cards(
        id = id,
        deck_id = deckId,
        scryfall_id = scryfallId,
        oracle_id = oracleId,
        board = board,
        quantity = (if (isProxy && proxyQuantity == 0) 0 else quantity).coerceAtLeast(0).toLong(),
        finish = finish,
        category_tag = categoryTag,
        is_proxy = if (isProxy || proxyQuantity > 0) 1L else 0L,
        proxy_quantity = (if (proxyQuantity > 0) proxyQuantity else if (isProxy) quantity else 0).coerceAtLeast(0).toLong(),
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = deletedAt,
        updated_by_device = updatedByDevice,
    )

    private fun Valuation_snapshots.toRemoteDto(userId: String) = RemoteValuationSnapshotDto(
        userId = userId,
        id = id,
        scopeType = scope_type,
        scopeId = scope_id.orEmpty(),
        snapshotDate = snapshot_date,
        provider = provider,
        currency = currency,
        totalValue = total_value,
        cardCount = card_count.toInt(),
        pricedCardCount = priced_card_count.toInt(),
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        updatedByDevice = updated_by_device,
    )

    private fun RemoteValuationSnapshotDto.toLocalEntity() = Valuation_snapshots(
        id = id,
        scope_type = scopeType,
        scope_id = scopeId.ifBlank { null },
        snapshot_date = snapshotDate,
        provider = provider,
        currency = currency,
        total_value = totalValue,
        card_count = cardCount.toLong(),
        priced_card_count = pricedCardCount.toLong(),
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = deletedAt,
        updated_by_device = updatedByDevice,
    )

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
    }
}
