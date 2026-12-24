package com.mtgmanager.state

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CollectionRepository
import com.mtgmanager.core.database.repository.DeckRepository
import com.mtgmanager.core.database.repository.LocalBackupRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.AppAccentColor
import com.mtgmanager.core.model.AppDestination
import com.mtgmanager.core.model.AppLanguage
import com.mtgmanager.core.model.AppLocalization
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.model.AppUpdateUiState
import com.mtgmanager.core.model.AppVersionComparator
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.BracketReferenceCard
import com.mtgmanager.core.model.BracketReferenceSnapshot
import com.mtgmanager.core.model.BuildCollectionDeckPlan
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardListExporter
import com.mtgmanager.core.model.CardListImportParser
import com.mtgmanager.core.model.CardScanCandidate
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogSearchFilter
import com.mtgmanager.core.model.CatalogSearchScope
import com.mtgmanager.core.model.CatalogStats
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CloudSyncStatus
import com.mtgmanager.core.model.CollectionDeckDiff
import com.mtgmanager.core.model.CollectionEntryRecord
import com.mtgmanager.core.model.CollectionEntryView
import com.mtgmanager.core.model.CollectionOverview
import com.mtgmanager.core.model.ColorMatchMode
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.CommanderDeckAnalysis
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardSearchHit
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.DeckComboModel
import com.mtgmanager.core.model.DeckInCollectionGuardException
import com.mtgmanager.core.model.DeckLegalityAlertModel
import com.mtgmanager.core.model.DeckOwnershipAnalyzer
import com.mtgmanager.core.model.DeckRoleAnalyzer
import com.mtgmanager.core.model.DeckRuleValidator
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.SmartShoppingBinderType
import com.mtgmanager.core.model.SmartShoppingItem
import com.mtgmanager.core.model.SmartShoppingOverview
import com.mtgmanager.core.model.DesktopDragMode
import com.mtgmanager.core.model.DisassembleDeckMode
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.ImportResolutionReport
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.LocalBackupArchive
import com.mtgmanager.core.model.LocalBackupCodec
import com.mtgmanager.core.model.LocalMigrationChoice
import com.mtgmanager.core.model.LocalUiViewPrefs
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.OfflineCommanderBracketEstimator
import com.mtgmanager.core.model.PendingDeckCardAddWarning
import com.mtgmanager.core.model.PendingWebCardDropDestination
import com.mtgmanager.core.model.PersistedScanSessionCodec
import com.mtgmanager.core.model.PersistedScanSessionItemDto
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.ResolvedAppLanguage
import com.mtgmanager.core.model.ResolvedEdhrecRecommendation
import com.mtgmanager.core.model.SavedCardViewMode
import com.mtgmanager.core.model.SavedGridSize
import com.mtgmanager.core.model.ResolvedWebCard
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.model.SyncConnectionState
import com.mtgmanager.core.model.ValuationSnapshotRecord
import com.mtgmanager.core.model.WebCardDropParser
import com.mtgmanager.core.model.WebCardDropPayload
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.network.AppUpdateClient
import com.mtgmanager.core.network.BracketReferenceClient
import com.mtgmanager.core.network.CommanderSpellbookClient
import com.mtgmanager.core.network.DeckUrlImportClient
import com.mtgmanager.core.network.EdhrecCommanderClient
import com.mtgmanager.core.network.ScryfallLocalizedLookupClient
import com.mtgmanager.core.sync.BackgroundSyncScheduler
import com.mtgmanager.core.sync.CatalogAndPriceSyncOrchestrator
import com.mtgmanager.core.sync.CloudSyncEngine
import com.mtgmanager.platform.AppInstallLaunchResult
import com.mtgmanager.platform.AppUpdateInstaller
import com.mtgmanager.platform.ScanSessionStore
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val SAME_CARD_RESCAN_COOLDOWN_MS = 2_000L

enum class CardInspectorOrigin { DECK_CARD, COLLECTION_ENTRY, PREVIEW }

enum class ScannerTargetMode { COLLECTION, DECK }

data class ScannedSessionItem(
    val id: String,
    val card: CatalogCardDetail,
    val quantity: Int = 1,
    val finish: CardFinish = CardFinish.NONFOIL,
    val board: DeckBoard = DeckBoard.MAIN,
    val isSelected: Boolean = true,
)

data class CardScannerState(
    val isOpen: Boolean = false,
    val isReviewOpen: Boolean = false,
    val targetMode: ScannerTargetMode = ScannerTargetMode.COLLECTION,
    val isPaused: Boolean = false,
    val isCardLockedInFrame: Boolean = false,
    val lastDetectedText: String? = null,
    val matchedCard: CatalogCardDetail? = null,
    val matchedCardOwnedCount: Int = 0,
    val lockedSetCodes: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val defaultFinish: CardFinish = CardFinish.NONFOIL,
    val defaultBoard: DeckBoard = DeckBoard.MAIN,
    val isMatching: Boolean = false,
    val isCommitting: Boolean = false,
    val stagedItems: List<ScannedSessionItem> = emptyList(),
    val sessionVersion: Int = 0,
    val lastAddedLabel: String? = null,
) {
    val totalStagedCards: Int
        get() = stagedItems.sumOf { it.quantity }

    val selectedStagedCardsCount: Int
        get() = stagedItems.filter { it.isSelected }.sumOf { it.quantity }
}

data class CardInspectorNavItem(
    val origin: CardInspectorOrigin,
    val entryId: String,
    val scryfallId: String? = null,
    val cardName: String? = null,
)

data class CardInspectorState(
    val origin: CardInspectorOrigin,
    val entryId: String,
    val scryfallId: String,
    val detail: CatalogCardDetail? = null,
    val isLoading: Boolean = true,
    val siblingItems: List<CardInspectorNavItem> = emptyList(),
    val currentIndex: Int = -1,
) {
    val hasPrevious: Boolean get() = currentIndex > 0 && siblingItems.size > 1
    val hasNext: Boolean get() = currentIndex in 0 until (siblingItems.size - 1)
}

data class AppUiState(
    val currentDestination: AppDestination = AppDestination.HOME,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.COBALT,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val priceStore: PriceStore = PriceStore.DEFAULT,
    val priceMetric: PriceMetric = PriceMetric.TREND,
    val displayCurrency: Currency = Currency.EUR,
    val syncState: SyncConnectionState = SyncConnectionState.LOCAL_ONLY,
    val legalityAlertCount: Int = 0,
    val catalogFilter: CatalogSearchFilter = CatalogSearchFilter(),
    val isDesktopTableView: Boolean = false,
    val uiViewPrefs: LocalUiViewPrefs = LocalUiViewPrefs(),
    val availableSets: List<SetRecord> = emptyList(),
    val selectedCardId: String? = null,
    val selectedCardOwnedCount: Int = 0,
    val isQuickSearchOpen: Boolean = false,
    val autoUpdateWifiOnly: Boolean = true,
    val legalityAlertsEnabled: Boolean = true,
    val catalogStats: CatalogStats = CatalogStats(),
    val catalogSyncProgress: CatalogSyncProgress = CatalogSyncProgress(),
    val catalogResults: List<CatalogCardSummary> = emptyList(),
    val homeRecentSets: List<SetRecord> = emptyList(),
    val homeFeaturedSet: SetRecord? = null,
    val homeFeaturedCards: List<CatalogCardSummary> = emptyList(),
    val selectedCatalogCardDetail: CatalogCardDetail? = null,
    val pendingOutboxCount: Long = 0L,
    // Fase 4: Collection & Binders
    val collectionOverview: CollectionOverview = CollectionOverview(),
    val smartShoppingOverview: SmartShoppingOverview = SmartShoppingOverview(),
    val selectedBinderId: String? = null,
    val selectedSmartBinder: SmartShoppingBinderType? = null,
    val selectedBinderEntries: List<CollectionEntryView> = emptyList(),
    val totalValuationHistory: List<ValuationSnapshotRecord> = emptyList(),
    val valuationHistory: List<ValuationSnapshotRecord> = emptyList(),
    // Fase 5: Deck Builder & Reactive Legality Alerts
    val deckSummaries: List<DeckSummary> = emptyList(),
    val selectedDeckId: String? = null,
    val selectedDeckCards: List<DeckCardView> = emptyList(),
    val legalityAlerts: List<DeckLegalityAlertModel> = emptyList(),
    val deckCardSearchQuery: String = "",
    val deckCardSearchScope: CatalogSearchScope = CatalogSearchScope.NAME,
    val deckSearchOnlyLegal: Boolean = true,
    val deckSearchMatchColorIdentity: Boolean = true,
    val deckCardSearchResults: List<CatalogCardSummary> = emptyList(),
    val deckCardSearchHits: List<DeckCardSearchHit> = emptyList(),
    val pendingDeckCardAddWarning: PendingDeckCardAddWarning? = null,
    // Inline Quick-Add Search (Collection & Global Quick Search)
    val collectionQuickAddQuery: String = "",
    val collectionQuickAddResults: List<CatalogCardSummary> = emptyList(),
    val globalQuickSearchQuery: String = "",
    val globalQuickSearchResults: List<CatalogCardSummary> = emptyList(),
    // Drag & Drop / Import & Export
    val desktopDragMode: DesktopDragMode = DesktopDragMode.NONE,
    val hoveredDropBoard: DeckBoard = DeckBoard.MAIN,
    val pendingWebCardDrop: PendingWebCardDropDestination? = null,
    val isManualImportOpen: Boolean = false,
    val isImportProcessing: Boolean = false,
    val pendingImportReport: ImportResolutionReport? = null,
    val importStatusBanner: String? = null,
    // In-place Card Inspector & Printing Picker Overlay
    val cardInspector: CardInspectorState? = null,
    // Android Camera Card Scanner Overlay
    val cardScanner: CardScannerState = CardScannerState(),
    // Fase 6: Cloud Auth & Sync (Supabase)
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    // Fase 7: Local JSON Backup Restore confirmation
    val pendingLocalBackupRestore: Pair<String, LocalBackupArchive>? = null,
    // Collection Deck (Build / Diff / Reconcile / Disassemble) dialogs
    val pendingBuildCollectionDeckPlan: BuildCollectionDeckPlan? = null,
    val pendingCollectionDeckDiff: CollectionDeckDiff? = null,
    val pendingDisassembleDeckId: String? = null,
    val pendingDisassembleDeleteAfter: Boolean = false,
    val isCollectionDeckBusy: Boolean = false,
    // Commander Bracket & Spellbook Combo Analysis (per deckId)
    val deckBracketAnalyses: Map<String, CommanderDeckAnalysis> = emptyMap(),
    val deckAnalysisLoadingIds: Set<String> = emptySet(),
    // Commander Bracket Rules & Live Scryfall Reference Lists
    val bracketReference: BracketReferenceSnapshot = CommanderBracketKnowledge.defaultOfflineReferenceSnapshot(),
    val isBracketReferenceLoading: Boolean = false,
    // EDHREC Commander Profile, Type Averages & Categorized Card Recommendations (per deckId)
    val edhrecCommanderProfiles: Map<String, EdhrecCommanderProfile> = emptyMap(),
    val edhrecRecommendationsByDeck: Map<String, List<ResolvedEdhrecRecommendation>> = emptyMap(),
    val edhrecLoadingIds: Set<String> = emptySet(),
    // When a Commander deck is created with an initial Commander, auto-focus EDHREC Top Cards tab
    val autoOpenEdhrecForDeckId: String? = null,
    // Automatic Startup App Update Check (Android) & Manual Check
    val appUpdate: AppUpdateUiState = AppUpdateUiState(),
) {
    val searchQuery: String
        get() = catalogFilter.query

    val isFileDragHovering: Boolean
        get() = desktopDragMode == DesktopDragMode.FILE_IMPORT
}

class AppStateHolder(
    private val userSettingsRepository: UserSettingsRepository? = null,
    private val catalogRepository: CatalogRepository? = null,
    private val collectionRepository: CollectionRepository? = null,
    private val deckRepository: DeckRepository? = null,
    private val syncOrchestrator: CatalogAndPriceSyncOrchestrator? = null,
    private val backgroundSyncScheduler: BackgroundSyncScheduler? = null,
    private val cloudSyncEngine: CloudSyncEngine? = null,
    private val localBackupRepository: LocalBackupRepository? = null,
    private val scryfallLocalizedLookupClient: ScryfallLocalizedLookupClient? = null,
    private val commanderSpellbookClient: CommanderSpellbookClient? = null,
    private val bracketReferenceClient: BracketReferenceClient? = null,
    private val edhrecCommanderClient: EdhrecCommanderClient? = null,
    private val appUpdateClient: AppUpdateClient? = null,
    private val appUpdateInstaller: AppUpdateInstaller? = null,
    private val scanSessionStore: ScanSessionStore? = null,
    private val deckUrlImportClient: DeckUrlImportClient? = null,
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        throwable.printStackTrace()
        _uiState.update {
            it.copy(
                isImportProcessing = false,
                importStatusBanner = tr(
                    "Errore: ${throwable.message ?: throwable::class.simpleName ?: "Operazione interrotta"}",
                    "Error: ${throwable.message ?: throwable::class.simpleName ?: "Operation interrupted"}",
                ),
            )
        }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var detailJob: Job? = null
    private var collectionOverviewJob: Job? = null
    private var smartShoppingJob: Job? = null
    private var binderEntriesJob: Job? = null
    private var totalValuationHistoryJob: Job? = null
    private var valuationHistoryJob: Job? = null
    private var decksOverviewJob: Job? = null
    private var deckCardsJob: Job? = null
    private var deckSearchJob: Job? = null
    private var collectionQuickAddJob: Job? = null
    private var globalQuickSearchJob: Job? = null
    private var lastDeckSearchForCommanderPicker: Boolean = false
    private var homeHighlightsJob: Job? = null
    private var deckAnalysisJob: Job? = null
    private val deckOnlineAnalysisFingerprints = mutableMapOf<String, String>()
    private var edhrecProfileJob: Job? = null
    private var edhrecInFlightKey: Pair<String, String>? = null
    private val edhrecCommanderSlugCache = mutableMapOf<String, EdhrecCommanderProfile>()
    private var scannerMatchJob: Job? = null
    private var scannerRestoreJob: Job? = null
    private var hasRestoredScanSessionFromDisk = false
    private val scanSessionPersistMutex = Mutex()
    private var latestPersistedScanVersion = -1
    private var lastScannerQueryKey: String? = null
    private var lastAutoQueuedOracleId: String? = null
    private var lastAutoQueuedScryfallId: String? = null
    private var lastAutoQueuedItemId: String? = null
    private var lastAutoQueuedWasNewItem: Boolean = false
    private var lastAutoQueuedPrintingSpecificity: Int = 0
    private var lastRecentOracleId: String? = null
    private var lastRecentOracleDetectedAtMs: Long = 0L
    private var autoCloudSyncJob: Job? = null

    init {
        if (userSettingsRepository != null) {
            scope.launch(Dispatchers.IO) {
                userSettingsRepository.ensureInitialized(seedStarterContent = true)
                val initial = userSettingsRepository.getCurrentSettings()
                backgroundSyncScheduler?.triggerStartupCheckIfStale(initial.autoUpdateWifiOnly)
            }

            scope.launch {
                userSettingsRepository.observeSettings().collectLatest { settings ->
                    val nextLang = settings.appLanguage
                    AppLocalization.setLanguage(nextLang)
                    _uiState.update {
                        it.copy(
                            themeMode = settings.themeMode,
                            accentColor = settings.accentColor,
                            appLanguage = nextLang,
                            priceStore = settings.priceProvider,
                            priceMetric = settings.priceMetric,
                            displayCurrency = settings.displayCurrency,
                            autoUpdateWifiOnly = settings.autoUpdateWifiOnly,
                            legalityAlertsEnabled = settings.legalityAlertsEnabled,
                        )
                    }
                    refreshCatalogResults(debounceMs = 0L)
                    _uiState.value.selectedCardId?.let(::loadCardDetail)
                    restartPriceSensitiveObservers()
                }
            }

            scope.launch {
                userSettingsRepository.observePendingOutboxCount().collectLatest { count ->
                    _uiState.update { it.copy(pendingOutboxCount = count) }
                    if (count > 0L) {
                        scheduleDebouncedCloudSync()
                    }
                }
            }

            scope.launch {
                userSettingsRepository.observeUnreadLegalityAlertsCount().collectLatest { count ->
                    _uiState.update { it.copy(legalityAlertCount = count.toInt()) }
                }
            }

            scope.launch {
                userSettingsRepository.observeLocalUiViewPrefs().collectLatest { prefs ->
                    _uiState.update {
                        it.copy(
                            uiViewPrefs = prefs,
                            isDesktopTableView = prefs.catalogViewMode == SavedCardViewMode.TABLE,
                        )
                    }
                }
            }
        }

        if (cloudSyncEngine != null) {
            scope.launch {
                cloudSyncEngine.status.collectLatest { cloudStatus ->
                    _uiState.update {
                        it.copy(
                            cloudSyncStatus = cloudStatus,
                            syncState = cloudStatus.connectionState,
                        )
                    }
                }
            }

            // Automatic startup sync if already logged in
            scope.launch(Dispatchers.IO) {
                if (cloudSyncEngine.status.value.isSignedIn && !cloudSyncEngine.status.value.pendingMigrationPrompt) {
                    delay(1200L)
                    cloudSyncEngine.syncNow(forceFullUpload = false)
                }
            }
        }

        if (deckRepository != null) {
            scope.launch {
                deckRepository.observeActiveLegalityAlerts().collectLatest { alerts ->
                    _uiState.update { it.copy(legalityAlerts = alerts) }
                }
            }
        }

        if (catalogRepository != null) {
            scope.launch {
                catalogRepository.observeStats().collectLatest { stats ->
                    val previousCount = _uiState.value.catalogStats.cardCount
                    val previousSets = _uiState.value.catalogStats.setCount
                    _uiState.update { it.copy(catalogStats = stats) }
                    if (stats.setCount > 0L && (previousSets == 0L || _uiState.value.availableSets.isEmpty())) {
                        loadAvailableSets()
                    }
                    if (stats.cardCount > 0L && (previousCount == 0L || previousCount != stats.cardCount)) {
                        refreshCatalogResults(debounceMs = 150L)
                        restartPriceSensitiveObservers()
                    }
                }
            }
        }

        if (syncOrchestrator != null) {
            scope.launch {
                syncOrchestrator.progress.collectLatest { progress ->
                    _uiState.update { it.copy(catalogSyncProgress = progress) }
                    if (!progress.isRunning && progress.lastCompletedAt != null) {
                        loadAvailableSets()
                        refreshCatalogResults(debounceMs = 0L)
                        _uiState.value.selectedCardId?.let(::loadCardDetail)
                        restartPriceSensitiveObservers()
                    }
                }
            }
        }

        if (appUpdateInstaller != null) {
            _uiState.update {
                it.copy(
                    appUpdate = it.appUpdate.copy(
                        currentVersionCode = appUpdateInstaller.currentVersionCode,
                        currentVersionName = appUpdateInstaller.currentVersionName,
                    ),
                )
            }
            if (appUpdateInstaller.autoCheckOnStartup && appUpdateClient != null) {
                scope.launch(Dispatchers.IO) {
                    delay(1500L)
                    checkForAppUpdates(silent = true)
                }
            }
        }
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        val client = appUpdateClient ?: return
        val installer = appUpdateInstaller ?: return
        if (_uiState.value.appUpdate.isChecking || _uiState.value.appUpdate.isDownloading) return

        _uiState.update {
            it.copy(
                appUpdate = it.appUpdate.copy(
                    isChecking = true,
                    errorMessage = null,
                    statusMessage = if (silent) it.appUpdate.statusMessage else tr("Controllo aggiornamenti in corso…", "Checking for updates…"),
                ),
            )
        }

        scope.launch(Dispatchers.IO) {
            client.fetchLatestManifest().fold(
                onSuccess = { remote ->
                    val newer = AppVersionComparator.isRemoteNewer(
                        currentVersionCode = installer.currentVersionCode,
                        currentVersionName = installer.currentVersionName,
                        remote = remote,
                    )
                    _uiState.update { state ->
                        state.copy(
                            appUpdate = state.appUpdate.copy(
                                isChecking = false,
                                availableUpdate = if (newer) remote else null,
                                isDialogVisible = if (newer) true else false,
                                statusMessage = if (newer) {
                                    tr(
                                        "Disponibile v${remote.versionName} (build ${remote.versionCode})",
                                        "Available v${remote.versionName} (build ${remote.versionCode})",
                                    )
                                } else if (!silent) {
                                    tr(
                                        "App già aggiornata (v${installer.currentVersionName})",
                                        "App already up to date (v${installer.currentVersionName})",
                                    )
                                } else {
                                    null
                                },
                                errorMessage = null,
                            ),
                            importStatusBanner = if (!newer && !silent) {
                                tr(
                                    "Hai già l'ultima versione di MTGManager (v${installer.currentVersionName})",
                                    "You already have the latest MTGManager version (v${installer.currentVersionName})",
                                )
                            } else {
                                state.importStatusBanner
                            },
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            appUpdate = state.appUpdate.copy(
                                isChecking = false,
                                statusMessage = null,
                                errorMessage = if (silent) null else (err.message ?: tr("Impossibile verificare aggiornamenti", "Unable to check for updates")),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun dismissAppUpdateDialog() {
        _uiState.update {
            it.copy(
                appUpdate = it.appUpdate.copy(
                    isDialogVisible = false,
                    errorMessage = null,
                ),
            )
        }
    }

    fun startAppUpdateInstall() {
        val installer = appUpdateInstaller ?: return
        val remote = _uiState.value.appUpdate.availableUpdate ?: return

        if (!installer.supportsInAppInstall) {
            val targetUrl = remote.msiUrl ?: remote.releasePageUrl
            installer.openDownloadUrl(targetUrl)
            dismissAppUpdateDialog()
            return
        }

        if (_uiState.value.appUpdate.isDownloading) return
        _uiState.update {
            it.copy(
                appUpdate = it.appUpdate.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    errorMessage = null,
                    statusMessage = tr("Download aggiornamento v${remote.versionName}…", "Downloading update v${remote.versionName}…"),
                ),
            )
        }

        scope.launch(Dispatchers.IO) {
            val result = installer.downloadAndInstallApk(
                apkUrl = remote.apkUrl,
                expectedVersionCode = remote.versionCode,
                onProgress = { fraction ->
                    _uiState.update { state ->
                        state.copy(
                            appUpdate = state.appUpdate.copy(downloadProgress = fraction),
                        )
                    }
                },
            )
            result.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        AppInstallLaunchResult.InstallerOpened -> {
                            _uiState.update { state ->
                                state.copy(
                                    appUpdate = state.appUpdate.copy(
                                        isDownloading = false,
                                        isDialogVisible = false,
                                        statusMessage = tr("Installer aperto per v${remote.versionName}", "Installer opened for v${remote.versionName}"),
                                    ),
                                )
                            }
                        }

                        AppInstallLaunchResult.NeedsInstallPermission -> {
                            _uiState.update { state ->
                                state.copy(
                                    appUpdate = state.appUpdate.copy(
                                        isDownloading = false,
                                        downloadProgress = 1f,
                                        statusMessage = tr(
                                            "Abilita 'Consenti da questa fonte' per MTGManager e tocca di nuovo 'Aggiorna ora'.",
                                            "Enable 'Allow from this source' for MTGManager and tap 'Update now' again.",
                                        ),
                                        errorMessage = null,
                                    ),
                                )
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            appUpdate = state.appUpdate.copy(
                                isDownloading = false,
                                downloadProgress = null,
                                errorMessage = err.message ?: tr("Errore durante il download dell'aggiornamento", "Error while downloading update"),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun openAppUpdateInBrowser() {
        val installer = appUpdateInstaller ?: return
        val remote = _uiState.value.appUpdate.availableUpdate ?: return
        val url = if (installer.supportsInAppInstall) remote.apkUrl else (remote.msiUrl ?: remote.releasePageUrl)
        installer.openDownloadUrl(url)
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
        if (destination == AppDestination.BRACKETS &&
            !_uiState.value.bracketReference.isFromLiveScryfall &&
            !_uiState.value.isBracketReferenceLoading
        ) {
            refreshBracketReference(showToastOnComplete = false)
        }
    }

    /** Re-tapping an active destination pops back to its root list (and guarantees navigation if not active). */
    fun onDestinationReselected(destination: AppDestination) {
        if (_uiState.value.currentDestination != destination) {
            selectDestination(destination)
            return
        }
        when (destination) {
            AppDestination.HOME -> Unit
            AppDestination.CATALOG -> selectCard(null)
            AppDestination.COLLECTION -> selectBinder(null)
            AppDestination.DECKS -> selectDeck(null)
            AppDestination.BRACKETS -> Unit
            AppDestination.SETTINGS -> Unit
        }
    }

    fun refreshBracketReference(showToastOnComplete: Boolean = true) {
        val client = bracketReferenceClient ?: return
        if (_uiState.value.isBracketReferenceLoading) return
        _uiState.update {
            it.copy(
                isBracketReferenceLoading = true,
                bracketReference = it.bracketReference.copy(errorMessage = null),
            )
        }
        scope.launch(Dispatchers.IO) {
            val initialSnapshot = _uiState.value.bracketReference
            if (initialSnapshot.gameChangers.any { it.imageUriArtCrop.isNullOrBlank() }) {
                val quickEnriched = enrichBracketReferenceSnapshot(initialSnapshot)
                if (quickEnriched != initialSnapshot) {
                    _uiState.update { it.copy(bracketReference = quickEnriched) }
                }
            }
            val result = client.fetchLiveSnapshot(currentEpochMillis())
            result.fold(
                onSuccess = { snapshot ->
                    val enriched = enrichBracketReferenceSnapshot(snapshot)
                    _uiState.update {
                        it.copy(
                            bracketReference = enriched,
                            isBracketReferenceLoading = false,
                        )
                    }
                    if (showToastOnComplete) {
                        val diffCount = enriched.addedGameChangersLive.size + enriched.removedGameChangersLive.size
                        val msg = if (diffCount > 0) {
                            tr(
                                "Liste Bracket aggiornate da Scryfall live: rilevate $diffCount variazioni Game Changers rispetto al ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}.",
                                "Bracket lists updated from live Scryfall: $diffCount Game Changer change(s) detected vs ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}.",
                            )
                        } else {
                            tr(
                                "Liste Bracket aggiornate da Scryfall live (${enriched.gameChangers.size} Game Changers, ${enriched.massLandDenial.size} MLD, ${enriched.commanderBanned.size} bandite). Allineato a WotC CFP ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}.",
                                "Bracket lists updated from live Scryfall (${enriched.gameChangers.size} Game Changers, ${enriched.massLandDenial.size} MLD, ${enriched.commanderBanned.size} banned). Aligned with WotC CFP ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}.",
                            )
                        }
                        showBannerMessage(msg)
                    }
                },
                onFailure = { err ->
                    val errMsg = err.message ?: tr(
                        "Connessione a Scryfall non disponibile",
                        "Scryfall connection unavailable",
                    )
                    val fallbackEnriched = enrichBracketReferenceSnapshot(_uiState.value.bracketReference)
                    _uiState.update {
                        it.copy(
                            bracketReference = fallbackEnriched.copy(errorMessage = errMsg),
                            isBracketReferenceLoading = false,
                        )
                    }
                },
            )
        }
    }

    private suspend fun enrichBracketReferenceSnapshot(snapshot: BracketReferenceSnapshot): BracketReferenceSnapshot {
        val allCards = snapshot.gameChangers +
            snapshot.permanentFastMana +
            snapshot.massLandDenial +
            snapshot.extraTurns +
            snapshot.commanderBanned +
            snapshot.nonlandTutors
        val namesToResolve = allCards
            .filter {
                it.imageUriArtCrop.isNullOrBlank() ||
                    it.imageUriNormal.isNullOrBlank() ||
                    it.manaCost.isNullOrBlank() ||
                    it.typeLine.isNullOrBlank()
            }
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (namesToResolve.isEmpty()) return snapshot

        val s = _uiState.value
        val catRepo = catalogRepository ?: return snapshot
        val lookups = runCatching {
            catRepo.resolveCardsByOracleOrName(
                cards = namesToResolve.map { null to it },
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            )
        }.getOrDefault(emptyMap())
        if (lookups.isEmpty()) return snapshot

        fun List<BracketReferenceCard>.enrich(): List<BracketReferenceCard> = map { card ->
            val lookup = lookups[card.name.trim().lowercase()]
                ?: lookups[card.name.substringBefore(" // ").trim().lowercase()]
                ?: return@map card
            card.copy(
                manaCost = card.manaCost?.takeIf { it.isNotBlank() } ?: lookup.manaCost,
                typeLine = card.typeLine?.takeIf { it.isNotBlank() } ?: lookup.typeLine,
                imageUriSmall = card.imageUriSmall?.takeIf { it.isNotBlank() } ?: lookup.imageUriSmall,
                imageUriNormal = card.imageUriNormal?.takeIf { it.isNotBlank() } ?: lookup.imageUriNormal,
                imageUriArtCrop = card.imageUriArtCrop?.takeIf { it.isNotBlank() } ?: lookup.imageUriArtCrop,
                scryfallId = card.scryfallId?.takeIf { it.isNotBlank() } ?: lookup.scryfallId,
            )
        }

        return snapshot.copy(
            gameChangers = snapshot.gameChangers.enrich(),
            permanentFastMana = snapshot.permanentFastMana.enrich(),
            massLandDenial = snapshot.massLandDenial.enrich(),
            extraTurns = snapshot.extraTurns.enrich(),
            commanderBanned = snapshot.commanderBanned.enrich(),
            nonlandTutors = snapshot.nonlandTutors.enrich(),
        )
    }

    fun updateThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persistSettings { it.copy(themeMode = mode) }
    }

    fun updateAccentColor(accent: AppAccentColor) {
        _uiState.update { it.copy(accentColor = accent) }
        persistSettings { it.copy(accentColor = accent) }
    }

    fun updateAppLanguage(language: AppLanguage) {
        AppLocalization.setLanguage(language)
        _uiState.update { state ->
            val updatedBrackets = state.deckBracketAnalyses.mapValues { (deckId, analysis) ->
                if (analysis.isFromOnlineSpellbook) {
                    analysis.copy(
                        reasonsIt = OfflineCommanderBracketEstimator.buildReasons(
                            bracket = analysis.calculatedBracket,
                            gameChangers = analysis.gameChangers,
                            permanentFastMana = analysis.permanentFastMana,
                            massLandDenial = analysis.massLandDenial,
                            extraTurns = analysis.extraTurns,
                            twoCardCombos = analysis.twoCardCombos,
                            nonlandTutors = analysis.nonlandTutors,
                            bannedCards = analysis.bannedCards,
                            hasMldCombo = analysis.includedCombos.any { it.isMassLandDenial },
                            hasExtraTurnCombo = analysis.includedCombos.any { it.isExtraTurn },
                            commanderCombos = analysis.commanderCombos,
                        ),
                    )
                } else {
                    val cards = if (deckId == state.selectedDeckId) state.selectedDeckCards else emptyList()
                    if (cards.isNotEmpty()) {
                        OfflineCommanderBracketEstimator.estimate(
                            cards = cards,
                            analyzedAtMillis = analysis.analyzedAtMillis,
                            onlineError = analysis.onlineError,
                        )
                    } else {
                        analysis.copy(
                            reasonsIt = OfflineCommanderBracketEstimator.buildReasons(
                                bracket = analysis.calculatedBracket,
                                gameChangers = analysis.gameChangers,
                                permanentFastMana = analysis.permanentFastMana,
                                massLandDenial = analysis.massLandDenial,
                                extraTurns = analysis.extraTurns,
                                twoCardCombos = analysis.twoCardCombos,
                                nonlandTutors = analysis.nonlandTutors,
                                bannedCards = analysis.bannedCards,
                                hasMldCombo = analysis.includedCombos.any { it.isMassLandDenial },
                                hasExtraTurnCombo = analysis.includedCombos.any { it.isExtraTurn },
                                commanderCombos = analysis.commanderCombos,
                            ),
                        )
                    }
                }
            }
            state.copy(
                appLanguage = language,
                deckBracketAnalyses = updatedBrackets,
            )
        }
        persistSettings { it.copy(preferredLanguage = language.dbKey) }
    }

    fun updatePriceStore(store: PriceStore) {
        val nextCurrency = when (store) {
            PriceStore.CARDHOARDER -> Currency.TIX
            PriceStore.CARDMARKET -> Currency.EUR
            PriceStore.TCGPLAYER, PriceStore.CARD_KINGDOM -> Currency.USD
        }
        _uiState.update { it.copy(priceStore = store, displayCurrency = nextCurrency) }
        persistSettings { it.copy(priceProvider = store, displayCurrency = nextCurrency) }
        refreshCatalogResults(debounceMs = 0L)
        _uiState.value.selectedCardId?.let(::loadCardDetail)
        restartPriceSensitiveObservers()
    }

    fun updateDisplayCurrency(currency: Currency) {
        _uiState.update { it.copy(displayCurrency = currency) }
        persistSettings { it.copy(displayCurrency = currency) }
        refreshCatalogResults(debounceMs = 0L)
        _uiState.value.selectedCardId?.let(::loadCardDetail)
        restartPriceSensitiveObservers()
    }

    fun updatePriceMetric(metric: PriceMetric) {
        _uiState.update { it.copy(priceMetric = metric) }
        persistSettings { it.copy(priceMetric = metric) }
        refreshCatalogResults(debounceMs = 0L)
        _uiState.value.selectedCardId?.let(::loadCardDetail)
        restartPriceSensitiveObservers()
    }

    fun updateSearchQuery(query: String) {
        updateCatalogFilter { it.copy(query = query) }
    }

    fun updateCatalogFilter(transform: (CatalogSearchFilter) -> CatalogSearchFilter) {
        _uiState.update { it.copy(catalogFilter = transform(it.catalogFilter)) }
        refreshCatalogResults(debounceMs = 120L)
    }

    fun toggleColorFilter(color: ManaColor) {
        updateCatalogFilter { filter ->
            val nextMask = filter.selectedColorsMask xor color.bit
            val nextMode = if (filter.colorMatchMode == ColorMatchMode.COLORLESS) ColorMatchMode.ANY else filter.colorMatchMode
            filter.copy(selectedColorsMask = nextMask, colorMatchMode = nextMode)
        }
    }

    fun toggleColorlessFilter() {
        updateCatalogFilter { filter ->
            if (filter.colorMatchMode == ColorMatchMode.COLORLESS) {
                filter.copy(colorMatchMode = ColorMatchMode.ANY)
            } else {
                filter.copy(selectedColorsMask = 0, colorMatchMode = ColorMatchMode.COLORLESS)
            }
        }
    }

    fun resetCatalogFilters() {
        val current = _uiState.value.catalogFilter
        _uiState.update {
            it.copy(catalogFilter = CatalogSearchFilter(query = current.query, searchScope = current.searchScope))
        }
        refreshCatalogResults(debounceMs = 0L)
    }

    fun searchFromHome(query: String) {
        val trimmed = query.trim()
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.CATALOG,
                selectedCardId = null,
                selectedCatalogCardDetail = null,
                catalogFilter = it.catalogFilter.copy(
                    query = trimmed,
                    setCode = null,
                    artist = null,
                ),
            )
        }
        refreshCatalogResults(debounceMs = 0L)
    }

    fun openHomeCardInCatalog(card: CatalogCardSummary) {
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.CATALOG,
                selectedCardId = card.scryfallId,
            )
        }
        loadCardDetail(card.scryfallId)
    }

    fun openHomeDeck(deckId: String) {
        _uiState.update { it.copy(currentDestination = AppDestination.DECKS) }
        selectDeck(deckId)
    }

    /**
     * Jumps directly to the Catalog filtered to all cards belonging to [setCode].
     */
    fun browseSet(setCode: String) {
        val normalized = setCode.trim().lowercase()
        if (normalized.isEmpty()) return
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.CATALOG,
                cardInspector = null,
                selectedCardId = null,
                selectedCatalogCardDetail = null,
                catalogFilter = CatalogSearchFilter(setCode = normalized),
            )
        }
        refreshCatalogResults(debounceMs = 0L)
    }

    /**
     * Jumps directly to the Catalog filtered to all cards illustrated by [artistName].
     */
    fun browseArtist(artistName: String) {
        val normalized = artistName.trim()
        if (normalized.isEmpty()) return
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.CATALOG,
                cardInspector = null,
                selectedCardId = null,
                selectedCatalogCardDetail = null,
                catalogFilter = CatalogSearchFilter(artist = normalized),
            )
        }
        refreshCatalogResults(debounceMs = 0L)
    }

    fun toggleDesktopTableView(enabled: Boolean) {
        updateCatalogViewPrefs(
            mode = if (enabled) SavedCardViewMode.TABLE else SavedCardViewMode.LIST,
        )
    }

    fun updateCatalogViewPrefs(
        mode: SavedCardViewMode? = null,
        gridSize: SavedGridSize? = null,
    ) {
        updateLocalUiViewPrefs { current ->
            current.copy(
                catalogViewMode = mode ?: current.catalogViewMode,
                catalogGridSize = gridSize ?: current.catalogGridSize,
            )
        }
    }

    fun updateCollectionViewPrefs(
        mode: SavedCardViewMode? = null,
        gridSize: SavedGridSize? = null,
    ) {
        updateLocalUiViewPrefs { current ->
            current.copy(
                collectionViewMode = mode ?: current.collectionViewMode,
                collectionGridSize = gridSize ?: current.collectionGridSize,
            )
        }
    }

    fun updateDeckViewPrefs(
        mode: SavedCardViewMode? = null,
        gridSize: SavedGridSize? = null,
    ) {
        updateLocalUiViewPrefs { current ->
            current.copy(
                deckViewMode = mode ?: current.deckViewMode,
                deckGridSize = gridSize ?: current.deckGridSize,
            )
        }
    }

    private fun updateLocalUiViewPrefs(transform: (LocalUiViewPrefs) -> LocalUiViewPrefs) {
        var nextPrefs: LocalUiViewPrefs? = null
        _uiState.update { state ->
            val updated = transform(state.uiViewPrefs)
            nextPrefs = updated
            state.copy(
                uiViewPrefs = updated,
                isDesktopTableView = updated.catalogViewMode == SavedCardViewMode.TABLE,
            )
        }
        val toSave = nextPrefs ?: return
        if (userSettingsRepository != null) {
            scope.launch(Dispatchers.IO) {
                userSettingsRepository.saveLocalUiViewPrefs(toSave)
            }
        }
    }

    fun selectCard(cardId: String?) {
        _uiState.update { it.copy(selectedCardId = cardId) }
        if (cardId != null) {
            loadCardDetail(cardId)
        } else {
            _uiState.update { it.copy(selectedCatalogCardDetail = null, selectedCardOwnedCount = 0) }
        }
    }

    fun setQuickSearchOpen(open: Boolean) {
        _uiState.update { it.copy(isQuickSearchOpen = open) }
        if (open && _uiState.value.globalQuickSearchResults.isEmpty()) {
            updateGlobalQuickSearchQuery(_uiState.value.globalQuickSearchQuery)
        }
    }

    fun updateCollectionQuickAddQuery(query: String) {
        _uiState.update { it.copy(collectionQuickAddQuery = query) }
        collectionQuickAddJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(collectionQuickAddResults = emptyList()) }
            return
        }
        val repo = catalogRepository ?: return
        collectionQuickAddJob = scope.launch(Dispatchers.IO) {
            delay(120)
            val s = _uiState.value
            val filter = CatalogSearchFilter(
                query = query,
                searchScope = CatalogSearchScope.NAME,
            )
            var results = repo.searchCards(
                filter = filter,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
                limit = 25L,
            )
            if (results.isEmpty() && query.trim().length >= 3 && scryfallLocalizedLookupClient != null) {
                val localizedHit = scryfallLocalizedLookupClient.findByLocalizedTitle(query.trim())
                if (localizedHit != null) {
                    results = repo.searchCards(
                        filter = filter.copy(query = localizedHit.name),
                        store = s.priceStore,
                        metric = s.priceMetric,
                        displayCurrency = s.displayCurrency,
                        limit = 25L,
                    )
                }
            }
            _uiState.update { it.copy(collectionQuickAddResults = results) }
        }
    }

    fun quickAddCardToBinder(binderId: String, card: CatalogCardSummary) {
        val binderName = _uiState.value.collectionOverview.binders
            .firstOrNull { it.binder.id == binderId }?.binder?.name.orEmpty()
        addToCollection(
            AddToCollectionRequest(
                binderId = binderId,
                scryfallId = card.scryfallId,
                oracleId = card.oracleId,
                quantity = 1,
                finish = CardFinish.NONFOIL,
                condition = CardCondition.NEAR_MINT,
                language = "en",
            ),
        )
        _uiState.update {
            it.copy(
                importStatusBanner = tr(
                    "+1 ${card.name} (${card.setCode}) → $binderName",
                    "+1 ${card.name} (${card.setCode}) → $binderName",
                ),
            )
        }
    }

    fun addCardToPrimaryCollectionQuick(card: CatalogCardSummary) {
        val binders = _uiState.value.collectionOverview.binders
        val selectedId = _uiState.value.selectedBinderId
        val target = binders.firstOrNull { it.binder.id == selectedId && !it.binder.isDeckBinder }
            ?: binders.firstOrNull { it.binder.type == BinderType.COLLECTION }
            ?: binders.firstOrNull { !it.binder.isDeckBinder }
            ?: return
        quickAddCardToBinder(target.binder.id, card)
    }

    fun updateGlobalQuickSearchQuery(query: String) {
        _uiState.update { it.copy(globalQuickSearchQuery = query) }
        globalQuickSearchJob?.cancel()
        val repo = catalogRepository ?: return
        globalQuickSearchJob = scope.launch(Dispatchers.IO) {
            if (query.isNotBlank()) delay(120)
            val s = _uiState.value
            val limit = if (query.isBlank()) 12L else 25L
            val filter = CatalogSearchFilter(
                query = query,
                searchScope = if (query.isBlank()) CatalogSearchScope.ALL else CatalogSearchScope.NAME,
            )
            var results = repo.searchCards(
                filter = filter,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
                limit = limit,
            )
            if (results.isEmpty() && query.isNotBlank()) {
                results = repo.searchCards(
                    filter = filter.copy(searchScope = CatalogSearchScope.ALL),
                    store = s.priceStore,
                    metric = s.priceMetric,
                    displayCurrency = s.displayCurrency,
                    limit = limit,
                )
            }
            if (results.isEmpty() && query.trim().length >= 3 && scryfallLocalizedLookupClient != null) {
                val localizedHit = scryfallLocalizedLookupClient.findByLocalizedTitle(query.trim())
                if (localizedHit != null) {
                    results = repo.searchCards(
                        filter = filter.copy(query = localizedHit.name, searchScope = CatalogSearchScope.NAME),
                        store = s.priceStore,
                        metric = s.priceMetric,
                        displayCurrency = s.displayCurrency,
                        limit = limit,
                    )
                }
            }
            _uiState.update { it.copy(globalQuickSearchResults = results) }
        }
    }

    fun toggleWifiOnly(enabled: Boolean) {
        _uiState.update { it.copy(autoUpdateWifiOnly = enabled) }
        persistSettings { it.copy(autoUpdateWifiOnly = enabled) }
        backgroundSyncScheduler?.schedulePeriodicSync(enabled)
    }

    fun toggleLegalityAlerts(enabled: Boolean) {
        _uiState.update { it.copy(legalityAlertsEnabled = enabled) }
        persistSettings { it.copy(legalityAlertsEnabled = enabled) }
    }

    fun syncCatalogAndPrices(forceRefresh: Boolean = false) {
        val scheduler = backgroundSyncScheduler
        if (scheduler != null) {
            scheduler.triggerImmediateSync(pricesOnly = false, forceRefresh = forceRefresh)
            return
        }
        val orchestrator = syncOrchestrator ?: return
        scope.launch(Dispatchers.IO) {
            orchestrator.syncAll(forceRefresh = forceRefresh)
        }
    }

    fun syncPricesOnly(forceRefresh: Boolean = false) {
        val scheduler = backgroundSyncScheduler
        if (scheduler != null) {
            scheduler.triggerImmediateSync(pricesOnly = true, forceRefresh = forceRefresh)
            return
        }
        val orchestrator = syncOrchestrator ?: return
        scope.launch(Dispatchers.IO) {
            orchestrator.syncPricesAndFxOnly(forceRefresh = forceRefresh)
        }
    }

    fun syncLegalitiesOnly(forceRefresh: Boolean = true) {
        val canSyncOnline = backgroundSyncScheduler != null || syncOrchestrator != null
        showBannerMessage(
            CommanderBracketKnowledge.localizedLegalityRefreshPopup(
                startedOnlineSync = canSyncOnline,
            ),
        )
        if (_uiState.value.selectedDeckId != null && _uiState.value.selectedDeckCards.isNotEmpty()) {
            refreshSelectedDeckBracketAndCombos()
        }
        val scheduler = backgroundSyncScheduler
        if (scheduler != null) {
            scheduler.triggerImmediateLegalitySync(forceRefresh = forceRefresh)
            return
        }
        val orchestrator = syncOrchestrator ?: return
        scope.launch(Dispatchers.IO) {
            orchestrator.syncLegalitiesOnly(forceRefresh = forceRefresh)
        }
    }

    fun cancelCatalogSync() {
        backgroundSyncScheduler?.cancelImmediateSync()
    }

    // =========================================================================
    // Fase 4: Collection & Binders Actions
    // =========================================================================

    fun selectBinder(binderId: String?) {
        _uiState.update { it.copy(selectedBinderId = binderId, selectedSmartBinder = null) }
        observeSelectedBinderEntries(binderId)
        observeValuationHistoryFor(binderId)
    }

    fun selectSmartBinder(type: SmartShoppingBinderType?) {
        binderEntriesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedSmartBinder = type,
                selectedBinderId = if (type != null) null else it.selectedBinderId,
                selectedBinderEntries = if (type != null) emptyList() else it.selectedBinderEntries,
            )
        }
    }

    fun openSmartShoppingBinder(type: SmartShoppingBinderType) {
        binderEntriesJob?.cancel()
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.COLLECTION,
                selectedSmartBinder = type,
                selectedBinderId = null,
                selectedBinderEntries = emptyList(),
            )
        }
    }

    fun quickAddShoppingItemToCollection(
        item: SmartShoppingItem,
        quantity: Int = 1,
        targetBinderId: String? = null,
    ) {
        val repo = collectionRepository ?: return
        val safeQty = quantity.coerceAtLeast(1)
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val dest = targetBinderId
                ?.let { id -> s.collectionOverview.binders.firstOrNull { it.binder.id == id && it.binder.isOwnedContainer }?.binder }
                ?: s.collectionOverview.binders.firstOrNull { it.binder.type == BinderType.COLLECTION }?.binder
                ?: s.collectionOverview.binders.firstOrNull { it.binder.isRegularBinder }?.binder
            if (dest == null) {
                showBannerMessage(
                    tr(
                        "Crea prima un raccoglitore in Collezione.",
                        "Create a binder in Collection first.",
                    ),
                )
                return@launch
            }
            repo.addToCollection(
                AddToCollectionRequest(
                    binderId = dest.id,
                    scryfallId = item.representativeScryfallId,
                    oracleId = item.oracleId,
                    quantity = safeQty,
                ),
            )
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
            showBannerMessage("+${safeQty}x ${item.cardName} → ${dest.name}")
        }
    }

    fun addMissingDeckCardsToCollection(
        deckId: String,
        targetBinderId: String,
        includeSharedShortfall: Boolean = false,
    ) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            val added = repo.addMissingDeckCardsToBinder(
                deckId = deckId,
                targetBinderId = targetBinderId,
                includeSharedShortfall = includeSharedShortfall,
            )
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
            val binderName = s.collectionOverview.binders.firstOrNull { it.binder.id == targetBinderId }?.binder?.name
                ?: tr("Collezione", "Collection")
            val msg = if (added > 0) {
                tr(
                    "Aggiunte $added carte in \"$binderName\".",
                    "Added $added cards to \"$binderName\".",
                )
            } else {
                tr(
                    "Tutte le carte richieste sono già presenti in collezione.",
                    "All required cards are already in your collection.",
                )
            }
            showBannerMessage(msg)
        }
    }

    fun buildSmartShoppingListTxt(
        type: SmartShoppingBinderType,
        deckFilterId: String? = null,
    ): Pair<String, String>? {
        val rawItems = _uiState.value.smartShoppingOverview.itemsFor(type)
        val filtered = if (deckFilterId == null) {
            rawItems
        } else {
            rawItems.filter { item -> item.usedInDecks.any { it.deckId == deckFilterId } }
        }
        if (filtered.isEmpty()) return null
        val slug = when (type) {
            SmartShoppingBinderType.MISSING_COMPLETELY -> "da_acquistare_assenti"
            SmartShoppingBinderType.EXTRA_SHARED_COPIES -> "da_acquistare_copie_extra"
        }
        return "${slug}.txt" to DeckOwnershipAnalyzer.formatShoppingListTxt(filtered)
    }

    fun createOrUpdateBinder(
        id: String? = null,
        name: String,
        type: BinderType,
        description: String?,
        colorHex: String,
        includeInTotalValue: Boolean,
    ) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            val saved = repo.createOrUpdateBinder(id, name, type, description, colorHex, includeInTotalValue)
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            if (id == null) {
                selectBinder(saved.id)
            }
        }
    }

    fun deleteBinder(binderId: String) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            try {
                repo.deleteBinder(binderId)
                val s = _uiState.value
                repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
                if (_uiState.value.selectedBinderId == binderId) {
                    selectBinder(null)
                }
            } catch (guard: DeckInCollectionGuardException) {
                showBannerMessage(guard.message ?: tr("Smonta prima il mazzo in collezione.", "Disassemble the Collection Deck first."))
            }
        }
    }

    fun moveCollectionEntryToBinder(entryId: String, targetBinderId: String) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.moveEntryToBinder(entryId, targetBinderId)
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            val targetName = s.collectionOverview.binders.firstOrNull { it.binder.id == targetBinderId }?.binder?.name ?: tr("raccoglitore", "binder")
            showBannerMessage(tr("Carta spostata in $targetName", "Card moved to $targetName"))
        }
    }

    fun addToCollection(request: AddToCollectionRequest) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.addToCollection(request)
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
        }
    }

    fun adjustCollectionQuantity(entryId: String, delta: Int) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.adjustEntryQuantity(entryId, delta)
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
        }
    }

    fun updateCollectionEntry(entry: CollectionEntryRecord) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.updateEntry(entry)
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
        }
    }

    fun deleteCollectionEntry(entryId: String) {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.deleteEntry(entryId)
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
        }
    }

    fun recordValuationSnapshotNow() {
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
        }
    }

    // =========================================================================
    // Fase 5: Deck Builder & Reactive Legality Alerts Actions
    // =========================================================================

    fun selectDeck(deckId: String?) {
        _uiState.update { it.copy(selectedDeckId = deckId) }
        observeSelectedDeckCards(deckId)
        if (deckId != null) {
            scope.launch(Dispatchers.IO) {
                deckRepository?.markDeckAlertsRead(deckId)
            }
        }
    }

    fun createOrUpdateDeck(
        id: String? = null,
        name: String,
        format: MtgFormat,
        description: String?,
        initialCommander: CatalogCardSummary? = null,
    ) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            val saved = repo.createOrUpdateDeck(id, name, format, description)
            if (id == null && initialCommander != null && format.usesCommander) {
                repo.addCardToDeck(
                    deckId = saved.id,
                    scryfallId = initialCommander.scryfallId,
                    oracleId = initialCommander.oracleId,
                    board = DeckBoard.COMMANDER,
                    quantity = 1,
                )
                _uiState.update { it.copy(autoOpenEdhrecForDeckId = saved.id) }
            }
            withContext(Dispatchers.Main.immediate) {
                selectDeck(saved.id)
            }
        }
    }

    fun consumeAutoOpenEdhrecForDeck() {
        _uiState.update { it.copy(autoOpenEdhrecForDeckId = null) }
    }

    fun duplicateDeck(deckId: String) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            val copy = repo.duplicateDeck(deckId)
            if (copy != null) {
                showBannerMessage(tr("Mazzo duplicato: ${copy.name}", "Deck duplicated: ${copy.name}"))
            }
        }
    }

    fun updateDeckCover(deckId: String, coverScryfallId: String?) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.updateDeckCover(deckId, coverScryfallId)
            showBannerMessage(
                if (coverScryfallId == null) {
                    tr("Copertina automatica ripristinata.", "Automatic cover restored.")
                } else {
                    tr("Immagine di copertina aggiornata!", "Deck cover art updated!")
                },
            )
        }
    }

    fun deleteDeck(deckId: String) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            try {
                repo.deleteDeck(deckId)
                if (_uiState.value.selectedDeckId == deckId) {
                    selectDeck(null)
                }
            } catch (guard: DeckInCollectionGuardException) {
                openDisassembleCollectionDeck(deckId, deleteDeckAfter = true)
            }
        }
    }

    fun adjustDeckCardProxyQuantity(deckCardId: String, delta: Int) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.adjustDeckCardProxyQuantity(deckCardId, delta)
        }
    }

    // =========================================================================
    // Collection Deck Lifecycle (Build / Reconcile / Disassemble)
    // =========================================================================

    fun openBuildCollectionDeckPlan(deckId: String) {
        val repo = collectionRepository ?: return
        _uiState.update { it.copy(isCollectionDeckBusy = true) }
        scope.launch(Dispatchers.IO) {
            val plan = repo.planBuildCollectionDeck(deckId)
            _uiState.update {
                it.copy(
                    isCollectionDeckBusy = false,
                    pendingBuildCollectionDeckPlan = plan,
                )
            }
        }
    }

    fun dismissBuildCollectionDeckPlan() {
        _uiState.update { it.copy(pendingBuildCollectionDeckPlan = null) }
    }

    fun confirmBuildOrSyncCollectionDeck(
        deckId: String,
        includeOtherDecks: Boolean,
        createMissingCards: Boolean,
        fallbackReturnBinderId: String? = null,
    ) {
        val repo = collectionRepository ?: return
        _uiState.update {
            it.copy(
                pendingBuildCollectionDeckPlan = null,
                pendingCollectionDeckDiff = null,
                isCollectionDeckBusy = true,
            )
        }
        scope.launch(Dispatchers.IO) {
            val binder = repo.buildOrSyncCollectionDeckFromDecklist(
                deckId = deckId,
                includeOtherDecks = includeOtherDecks,
                createMissingCards = createMissingCards,
                fallbackReturnBinderId = fallbackReturnBinderId,
            )
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            _uiState.update {
                it.copy(
                    isCollectionDeckBusy = false,
                    importStatusBanner = tr(
                        "Mazzo \"${binder.name}\" sincronizzato nella Collezione!",
                        "Deck \"${binder.name}\" synced to Collection!",
                    ),
                )
            }
        }
    }

    fun openCollectionDeckDiff(deckId: String) {
        val repo = collectionRepository ?: return
        _uiState.update { it.copy(isCollectionDeckBusy = true) }
        scope.launch(Dispatchers.IO) {
            val diff = repo.computeCollectionDeckDiff(deckId)
            _uiState.update {
                it.copy(
                    isCollectionDeckBusy = false,
                    pendingCollectionDeckDiff = diff,
                )
            }
        }
    }

    fun dismissCollectionDeckDiff() {
        _uiState.update { it.copy(pendingCollectionDeckDiff = null) }
    }

    fun syncDecklistFromCollectionDeck(deckId: String) {
        val repo = deckRepository ?: return
        _uiState.update { it.copy(pendingCollectionDeckDiff = null, isCollectionDeckBusy = true) }
        scope.launch(Dispatchers.IO) {
            val syncedCount = repo.syncDecklistFromCollectionDeck(deckId)
            _uiState.update {
                it.copy(
                    isCollectionDeckBusy = false,
                    importStatusBanner = tr(
                        "Decklist aggiornata dalla Collezione ($syncedCount carte fisiche).",
                        "Decklist updated from Collection ($syncedCount physical cards).",
                    ),
                )
            }
        }
    }

    fun openDisassembleCollectionDeck(deckId: String, deleteDeckAfter: Boolean = false) {
        _uiState.update {
            it.copy(
                pendingDisassembleDeckId = deckId,
                pendingDisassembleDeleteAfter = deleteDeckAfter,
            )
        }
    }

    fun dismissDisassembleCollectionDeck() {
        _uiState.update {
            it.copy(
                pendingDisassembleDeckId = null,
                pendingDisassembleDeleteAfter = false,
            )
        }
    }

    fun confirmDisassembleCollectionDeck(
        deckId: String,
        mode: DisassembleDeckMode,
        targetBinderId: String? = null,
        deleteDeckAfter: Boolean = false,
    ) {
        val repo = collectionRepository ?: return
        _uiState.update {
            it.copy(
                pendingDisassembleDeckId = null,
                pendingDisassembleDeleteAfter = false,
                isCollectionDeckBusy = true,
            )
        }
        scope.launch(Dispatchers.IO) {
            val movedCards = repo.disassembleCollectionDeck(
                deckId = deckId,
                mode = mode,
                fallbackOrTargetBinderId = targetBinderId,
            )
            if (deleteDeckAfter) {
                deckRepository?.deleteDeck(deckId)
                if (_uiState.value.selectedDeckId == deckId) {
                    withContext(Dispatchers.Main.immediate) {
                        selectDeck(null)
                    }
                }
            }
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            val currentSelectedBinder = s.collectionOverview.binders.firstOrNull { it.binder.id == s.selectedBinderId }
            if (currentSelectedBinder?.binder?.linkedDeckId == deckId) {
                selectBinder(null)
            }
            val msg = if (deleteDeckAfter) {
                when (mode) {
                    DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS -> tr(
                        "Mazzo smontato ed eliminato: $movedCards carte restituite ai raccoglitori di origine.",
                        "Deck disassembled & deleted: $movedCards cards returned to source binders.",
                    )
                    DisassembleDeckMode.MOVE_ALL_TO_BINDER -> tr(
                        "Mazzo smontato ed eliminato: $movedCards carte spostate nel raccoglitore scelto.",
                        "Deck disassembled & deleted: $movedCards cards moved to the selected binder.",
                    )
                    DisassembleDeckMode.DELETE_FROM_COLLECTION -> tr(
                        "Mazzo smontato, eliminato e $movedCards carte rimosse dalla collezione.",
                        "Deck disassembled, deleted, and $movedCards cards removed from collection.",
                    )
                }
            } else {
                when (mode) {
                    DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS -> tr(
                        "Mazzo smontato: $movedCards carte restituite ai raccoglitori di origine.",
                        "Deck disassembled: $movedCards cards returned to source binders.",
                    )
                    DisassembleDeckMode.MOVE_ALL_TO_BINDER -> tr(
                        "Mazzo smontato: $movedCards carte spostate nel raccoglitore scelto.",
                        "Deck disassembled: $movedCards cards moved to the selected binder.",
                    )
                    DisassembleDeckMode.DELETE_FROM_COLLECTION -> tr(
                        "Mazzo smontato e $movedCards carte rimosse dalla collezione.",
                        "Deck disassembled and $movedCards cards removed from collection.",
                    )
                }
            }
            _uiState.update {
                it.copy(
                    isCollectionDeckBusy = false,
                    importStatusBanner = msg,
                )
            }
        }
    }

    fun openLinkedDeckBinder(binderId: String) {
        _uiState.update { it.copy(currentDestination = AppDestination.COLLECTION) }
        selectBinder(binderId)
    }

    fun openLinkedDeckFromBinder(deckId: String) {
        _uiState.update { it.copy(currentDestination = AppDestination.DECKS) }
        selectDeck(deckId)
    }

    fun addCardToDeck(
        deckId: String,
        scryfallId: String,
        oracleId: String,
        board: DeckBoard,
        quantity: Int = 1,
        finish: CardFinish = CardFinish.NONFOIL,
        categoryTag: String? = null,
        bypassLegalityWarning: Boolean = false,
        confirmationBanner: String? = null,
    ) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            if (!bypassLegalityWarning && board != DeckBoard.MAYBEBOARD) {
                val stateSnap = _uiState.value
                val deckSummary = stateSnap.deckSummaries.firstOrNull { it.deck.id == deckId }
                val catRepo = catalogRepository
                if (deckSummary != null && deckSummary.deck.format != MtgFormat.CASUAL && catRepo != null) {
                    val format = deckSummary.deck.format
                    val legality = catRepo.getLegalitiesForFormat(listOf(oracleId), format)[oracleId]
                        ?: LegalityStatus.NOT_LEGAL
                    val meta = catRepo.getCardsMetadataByIds(
                        scryfallIds = listOf(scryfallId),
                        store = stateSnap.priceStore,
                        metric = stateSnap.priceMetric,
                        displayCurrency = stateSnap.displayCurrency,
                    )[scryfallId]
                    val cardName = meta?.name ?: scryfallId
                    val isBannedAsCmd = format == MtgFormat.DUEL_COMMANDER &&
                        board == DeckBoard.COMMANDER &&
                        DeckRuleValidator.isBannedAsDuelCommanderName(cardName, legality)
                    val commanderMask: Int? = if (format.usesCommander && board != DeckBoard.COMMANDER) {
                        if (deckId == stateSnap.selectedDeckId) {
                            val cmds = stateSnap.selectedDeckCards.filter { it.entry.board == DeckBoard.COMMANDER }
                            if (cmds.isNotEmpty()) cmds.fold(0) { acc, c -> acc or c.colorIdentityMask } else null
                        } else if (deckSummary.commanderCount > 0) {
                            deckSummary.deck.colorIdentityMask
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                    val isOutsideIdentity = format.usesCommander &&
                        board != DeckBoard.COMMANDER &&
                        commanderMask != null &&
                        meta != null &&
                        !ManaColor.isSubsetOfIdentity(meta.colorIdentityMask, commanderMask)
                    if (
                        legality == LegalityStatus.BANNED ||
                        legality == LegalityStatus.NOT_LEGAL ||
                        isBannedAsCmd ||
                        isOutsideIdentity
                    ) {
                        _uiState.update {
                            it.copy(
                                pendingDeckCardAddWarning = PendingDeckCardAddWarning(
                                    deckId = deckId,
                                    deckName = deckSummary.deck.name,
                                    format = format,
                                    cardName = cardName,
                                    scryfallId = scryfallId,
                                    oracleId = oracleId,
                                    requestedBoard = board,
                                    quantity = quantity,
                                    finish = finish,
                                    categoryTag = categoryTag,
                                    legalityStatus = legality,
                                    isBannedAsCommander = isBannedAsCmd,
                                    isOutsideColorIdentity = isOutsideIdentity,
                                ),
                            )
                        }
                        return@launch
                    }
                }
            }
            repo.addCardToDeck(
                deckId = deckId,
                scryfallId = scryfallId,
                oracleId = oracleId,
                board = board,
                quantity = quantity,
                finish = finish,
                categoryTag = categoryTag,
            )
            if (confirmationBanner != null) {
                _uiState.update { it.copy(importStatusBanner = confirmationBanner) }
            }
        }
    }

    fun dismissPendingDeckCardAddWarning() {
        _uiState.update { it.copy(pendingDeckCardAddWarning = null) }
    }

    fun confirmPendingDeckCardAddAnyway() {
        val w = _uiState.value.pendingDeckCardAddWarning ?: return
        _uiState.update { it.copy(pendingDeckCardAddWarning = null) }
        addCardToDeck(
            deckId = w.deckId,
            scryfallId = w.scryfallId,
            oracleId = w.oracleId,
            board = w.requestedBoard,
            quantity = w.quantity,
            finish = w.finish,
            categoryTag = w.categoryTag,
            bypassLegalityWarning = true,
        )
    }

    fun confirmPendingDeckCardAddToMaybeboard() {
        val w = _uiState.value.pendingDeckCardAddWarning ?: return
        _uiState.update { it.copy(pendingDeckCardAddWarning = null) }
        addCardToDeck(
            deckId = w.deckId,
            scryfallId = w.scryfallId,
            oracleId = w.oracleId,
            board = DeckBoard.MAYBEBOARD,
            quantity = w.quantity,
            finish = w.finish,
            categoryTag = w.categoryTag,
            bypassLegalityWarning = true,
        )
    }

    fun adjustDeckCardQuantity(deckCardId: String, delta: Int) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.adjustDeckCardQuantity(deckCardId, delta)
        }
    }

    fun moveDeckCardBoard(deckCardId: String, board: DeckBoard) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.moveDeckCardBoard(deckCardId, board)
        }
    }

    fun updateDeckCardSearchScope(scope: CatalogSearchScope) {
        _uiState.update { it.copy(deckCardSearchScope = scope) }
        updateDeckCardSearchQuery(_uiState.value.deckCardSearchQuery, lastDeckSearchForCommanderPicker)
    }

    fun toggleDeckSearchOnlyLegal() {
        _uiState.update { it.copy(deckSearchOnlyLegal = !it.deckSearchOnlyLegal) }
        updateDeckCardSearchQuery(_uiState.value.deckCardSearchQuery, lastDeckSearchForCommanderPicker)
    }

    fun toggleDeckSearchMatchColorIdentity() {
        _uiState.update { it.copy(deckSearchMatchColorIdentity = !it.deckSearchMatchColorIdentity) }
        updateDeckCardSearchQuery(_uiState.value.deckCardSearchQuery, lastDeckSearchForCommanderPicker)
    }

    fun updateDeckCardSearchQuery(query: String, forCommanderPicker: Boolean = false) {
        lastDeckSearchForCommanderPicker = forCommanderPicker
        _uiState.update { it.copy(deckCardSearchQuery = query) }
        val repo = catalogRepository ?: return
        deckSearchJob?.cancel()
        deckSearchJob = scope.launch(Dispatchers.IO) {
            delay(120L)
            val s = _uiState.value
            val activeDeck = if (!forCommanderPicker) {
                s.deckSummaries.firstOrNull { it.deck.id == s.selectedDeckId }
            } else {
                null
            }
            val format = activeDeck?.deck?.format
            val commanders = if (activeDeck != null) {
                s.selectedDeckCards.filter { it.entry.board == DeckBoard.COMMANDER }
            } else {
                emptyList()
            }
            val commanderMask: Int? = if (commanders.isNotEmpty()) {
                commanders.fold(0) { acc, c -> acc or c.colorIdentityMask }
            } else {
                null
            }
            val applyLegalFilter = !forCommanderPicker &&
                s.deckSearchOnlyLegal &&
                format != null &&
                format != MtgFormat.CASUAL
            val applyIdentityFilter = !forCommanderPicker &&
                s.deckSearchMatchColorIdentity &&
                format?.usesCommander == true &&
                commanderMask != null

            val baseFilter = CatalogSearchFilter(
                query = query,
                searchScope = s.deckCardSearchScope,
                legalFormat = if (applyLegalFilter) format else null,
                colorMatchMode = if (applyIdentityFilter) ColorMatchMode.COMMANDER_IDENTITY else ColorMatchMode.ANY,
                selectedColorsMask = if (applyIdentityFilter) commanderMask!! else 0,
            )
            var results = repo.searchCards(
                filter = baseFilter,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
                limit = 40L,
            )
            if (
                results.isEmpty() &&
                baseFilter.searchScope == CatalogSearchScope.NAME &&
                query.trim().length >= 3 &&
                scryfallLocalizedLookupClient != null
            ) {
                val localizedHit = scryfallLocalizedLookupClient.findByLocalizedTitle(query.trim())
                if (localizedHit != null) {
                    results = repo.searchCards(
                        filter = baseFilter.copy(query = localizedHit.name),
                        store = s.priceStore,
                        metric = s.priceMetric,
                        displayCurrency = s.displayCurrency,
                        limit = 40L,
                    )
                }
            }
            val legalities = if (format != null && format != MtgFormat.CASUAL && results.isNotEmpty()) {
                repo.getLegalitiesForFormat(results.map { it.oracleId }, format)
            } else {
                emptyMap()
            }
            val hits = results.map { card ->
                val status = if (format != null && format != MtgFormat.CASUAL) {
                    legalities[card.oracleId] ?: LegalityStatus.NOT_LEGAL
                } else {
                    LegalityStatus.LEGAL
                }
                DeckCardSearchHit(
                    card = card,
                    formatLegality = status,
                    isBannedAsCommander = format == MtgFormat.DUEL_COMMANDER &&
                        DeckRuleValidator.isBannedAsDuelCommanderName(card.name, status),
                    isOutsideColorIdentity = format?.usesCommander == true &&
                        commanderMask != null &&
                        !ManaColor.isSubsetOfIdentity(card.colorIdentityMask, commanderMask),
                    isGameChanger = format?.usesCommanderBrackets == true &&
                        CommanderBracketKnowledge.isGameChanger(card.name),
                )
            }
            _uiState.update {
                it.copy(
                    deckCardSearchResults = results,
                    deckCardSearchHits = hits,
                )
            }
        }
    }

    fun checkDecksLegalityNow() {
        val canSyncOnline = backgroundSyncScheduler != null || syncOrchestrator != null
        if (canSyncOnline) {
            syncLegalitiesOnly(forceRefresh = true)
            return
        }
        showBannerMessage(
            CommanderBracketKnowledge.localizedLegalityRefreshPopup(
                startedOnlineSync = false,
            ),
        )
        if (_uiState.value.selectedDeckId != null && _uiState.value.selectedDeckCards.isNotEmpty()) {
            refreshSelectedDeckBracketAndCombos()
        }
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.reconcileAllDecksLegality()
        }
    }

    fun markLegalityAlertRead(alertId: String) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.markAlertRead(alertId)
        }
    }

    fun dismissLegalityAlert(alertId: String) {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.dismissAlert(alertId)
        }
    }

    fun dismissAllLegalityAlerts() {
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.dismissAllAlerts()
        }
    }

    // =========================================================================
    // Drag & Drop + TXT / CSV Import & Export
    // =========================================================================

    fun setFileDragHovering(hovering: Boolean) {
        updateDesktopDragState(
            mode = if (hovering) DesktopDragMode.FILE_IMPORT else DesktopDragMode.NONE,
            hoveredBoard = DeckBoard.MAIN,
        )
    }

    fun updateDesktopDragState(mode: DesktopDragMode, hoveredBoard: DeckBoard = DeckBoard.MAIN) {
        val current = _uiState.value
        if (current.desktopDragMode == mode && current.hoveredDropBoard == hoveredBoard) return
        _uiState.update { it.copy(desktopDragMode = mode, hoveredDropBoard = hoveredBoard) }
    }

    fun clearDesktopDragState() {
        updateDesktopDragState(DesktopDragMode.NONE, DeckBoard.MAIN)
    }

    fun isDeckDetailCurrentlyOpen(): Boolean {
        val s = _uiState.value
        return s.currentDestination == AppDestination.DECKS && s.selectedDeckId != null
    }

    fun currentOpenDeckSupportsCommander(): Boolean {
        val s = _uiState.value
        val id = s.selectedDeckId ?: return false
        return s.deckSummaries.firstOrNull { it.deck.id == id }?.deck?.format?.usesCommander == true
    }

    fun handleDroppedWebContent(payload: WebCardDropPayload, targetBoard: DeckBoard) {
        val urlClient = deckUrlImportClient
        val candidateDeckUrl = payload.rawUriList
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            ?: payload.rawText?.trim()?.takeIf { !it.contains('\n') }

        if (urlClient != null && candidateDeckUrl != null && urlClient.isSupportedDeckUrl(candidateDeckUrl)) {
            importDeckFromUrl(candidateDeckUrl)
            return
        }

        val parsed = WebCardDropParser.parse(payload)
        if (parsed == null) {
            val rawText = payload.rawText?.trim().orEmpty()
            if (rawText.contains('\n')) {
                val listParse = CardListImportParser.parse(rawText, "dropped-list.txt")
                if (listParse.items.isNotEmpty()) {
                    prepareImportFromText("dropped-list.txt", rawText)
                    return
                }
            }
            _uiState.update {
                it.copy(
                    importStatusBanner = tr(
                        "Contenuto trascinato non riconosciuto come carta MTG.",
                        "Dropped content was not recognized as an MTG card.",
                    ),
                )
            }
            return
        }

        val repo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportProcessing = true, importStatusBanner = null) }
            var resolved = repo.resolveWebCardDrop(parsed)
            if (resolved == null && scryfallLocalizedLookupClient != null) {
                val dto = scryfallLocalizedLookupClient.fetchCardDtoForWebDrop(parsed)
                if (dto != null) {
                    val now = currentEpochMillis()
                    val importItem = dto.toImportItem(now)
                    runCatching {
                        repo.upsertCardsBatch(listOf(importItem), now)
                    }
                    resolved = repo.resolveWebCardDrop(
                        parsed.copy(scryfallId = importItem.scryfallId),
                    ) ?: ResolvedWebCard(
                        scryfallId = importItem.scryfallId,
                        oracleId = importItem.oracleId,
                        name = importItem.name,
                        setCode = importItem.setCode.uppercase(),
                        collectorNumber = importItem.collectorNumber,
                        imageUriSmall = importItem.imageUriSmall,
                        imageUriNormal = importItem.imageUriNormal,
                        availableFinishesMask = importItem.finishesMask,
                    )
                }
            }

            if (resolved == null) {
                val label = parsed.cardName ?: parsed.edhrecSlug ?: tr("sconosciuta", "unknown")
                _uiState.update {
                    it.copy(
                        isImportProcessing = false,
                        importStatusBanner = tr(
                            "Carta non trovata nel catalogo: $label",
                            "Card not found in catalog: $label",
                        ),
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isImportProcessing = false) }

            val snap = _uiState.value
            val openDeckId = snap.selectedDeckId
            if (snap.currentDestination == AppDestination.DECKS && openDeckId != null) {
                val deckName = snap.deckSummaries.firstOrNull { it.deck.id == openDeckId }?.deck?.name.orEmpty()
                val banner = tr(
                    "+1 ${resolved.name} (${resolved.setCode}) → $deckName · ${targetBoard.localizedLabel(ResolvedAppLanguage.IT)}",
                    "+1 ${resolved.name} (${resolved.setCode}) → $deckName · ${targetBoard.localizedLabel(ResolvedAppLanguage.EN)}",
                )
                addCardToDeck(
                    deckId = openDeckId,
                    scryfallId = resolved.scryfallId,
                    oracleId = resolved.oracleId,
                    board = targetBoard,
                    quantity = 1,
                    confirmationBanner = banner,
                )
            } else {
                _uiState.update {
                    it.copy(
                        pendingWebCardDrop = PendingWebCardDropDestination(
                            card = resolved,
                            sourceLabel = parsed.sourceLabel,
                            defaultToCollection = snap.currentDestination == AppDestination.COLLECTION,
                        ),
                    )
                }
            }
        }
    }

    fun dismissPendingWebCardDrop() {
        _uiState.update { it.copy(pendingWebCardDrop = null) }
    }

    fun confirmPendingWebCardDropToDeck(deckId: String, board: DeckBoard, quantity: Int) {
        val pending = _uiState.value.pendingWebCardDrop ?: return
        val card = pending.card
        val deckName = _uiState.value.deckSummaries.firstOrNull { it.deck.id == deckId }?.deck?.name.orEmpty()
        _uiState.update { it.copy(pendingWebCardDrop = null) }
        val banner = tr(
            "+$quantity ${card.name} (${card.setCode}) → $deckName · ${board.localizedLabel(ResolvedAppLanguage.IT)}",
            "+$quantity ${card.name} (${card.setCode}) → $deckName · ${board.localizedLabel(ResolvedAppLanguage.EN)}",
        )
        addCardToDeck(
            deckId = deckId,
            scryfallId = card.scryfallId,
            oracleId = card.oracleId,
            board = board,
            quantity = quantity.coerceAtLeast(1),
            confirmationBanner = banner,
        )
    }

    fun confirmPendingWebCardDropToCollection(request: AddToCollectionRequest) {
        val pending = _uiState.value.pendingWebCardDrop ?: return
        val card = pending.card
        val binderName = _uiState.value.collectionOverview.binders
            .firstOrNull { it.binder.id == request.binderId }?.binder?.name.orEmpty()
        _uiState.update { it.copy(pendingWebCardDrop = null) }
        addToCollection(request)
        _uiState.update {
            it.copy(
                importStatusBanner = tr(
                    "+${request.quantity} ${card.name} (${card.setCode}) → $binderName",
                    "+${request.quantity} ${card.name} (${card.setCode}) → $binderName",
                ),
            )
        }
    }

    fun setManualImportOpen(open: Boolean) {
        _uiState.update { it.copy(isManualImportOpen = open) }
    }

    fun clearImportStatusBanner() {
        _uiState.update { it.copy(importStatusBanner = null) }
    }

    fun prepareImportFromText(fileName: String, content: String) {
        val trimmed = content.trim()
        val urlClient = deckUrlImportClient
        if (urlClient != null && !trimmed.contains('\n') && urlClient.isSupportedDeckUrl(trimmed)) {
            importDeckFromUrl(trimmed)
            return
        }
        val repo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportProcessing = true, importStatusBanner = null) }
            val parsed = CardListImportParser.parse(content, fileName)
            val report = repo.resolveImportedLines(
                fileName = fileName,
                detectedFormat = parsed.detectedFormat,
                lines = parsed.items,
            )
            _uiState.update {
                it.copy(
                    isImportProcessing = false,
                    pendingImportReport = report,
                )
            }
        }
    }

    fun importDeckFromUrl(rawUrl: String) {
        val urlClient = deckUrlImportClient ?: return
        val repo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportProcessing = true, importStatusBanner = null) }
            urlClient.fetchDeckFromUrl(rawUrl).fold(
                onSuccess = { payload ->
                    val fileName = "${payload.deckName}.txt"
                    val parsed = CardListImportParser.parse(payload.deckListText, fileName)
                    val report = repo.resolveImportedLines(
                        fileName = fileName,
                        detectedFormat = parsed.detectedFormat,
                        lines = parsed.items,
                    )
                    _uiState.update {
                        it.copy(
                            isImportProcessing = false,
                            pendingImportReport = report,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isImportProcessing = false,
                            importStatusBanner = tr(
                                "Errore import URL: ${err.message ?: "Impossibile scaricare il mazzo"}",
                                "URL import error: ${err.message ?: "Unable to fetch deck"}",
                            ),
                        )
                    }
                },
            )
        }
    }

    fun dismissPendingImport() {
        _uiState.update { it.copy(pendingImportReport = null) }
    }

    fun confirmImportToBinder(binderId: String?, newBinderName: String?) {
        val report = _uiState.value.pendingImportReport ?: return
        val repo = collectionRepository ?: return
        scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportProcessing = true, pendingImportReport = null) }
            val targetBinderId = if (!newBinderName.isNullOrBlank()) {
                repo.createOrUpdateBinder(
                    name = newBinderName,
                    type = BinderType.CUSTOM,
                    description = tr("Importato da ${report.fileName}", "Imported from ${report.fileName}"),
                    colorHex = "#A98BFF",
                    includeInTotalValue = true,
                ).id
            } else {
                binderId ?: return@launch
            }

            report.resolved.forEach { item ->
                repo.addToCollection(
                    AddToCollectionRequest(
                        binderId = targetBinderId,
                        scryfallId = item.scryfallId,
                        oracleId = item.oracleId,
                        quantity = item.parsed.quantity,
                        finish = item.parsed.finish,
                        condition = item.parsed.condition,
                        language = item.parsed.language,
                        purchasePrice = item.parsed.purchasePrice,
                        purchaseCurrency = item.parsed.purchaseCurrency,
                    ),
                )
            }
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            _uiState.update {
                it.copy(
                    isImportProcessing = false,
                    currentDestination = AppDestination.COLLECTION,
                    importStatusBanner = tr(
                        "Importate ${report.totalResolvedCopies} carte nel raccoglitore!",
                        "Imported ${report.totalResolvedCopies} cards into binder!",
                    ),
                )
            }
            selectBinder(targetBinderId)
        }
    }

    fun confirmImportToDeck(deckId: String?, newDeckName: String?, newDeckFormat: MtgFormat) {
        val report = _uiState.value.pendingImportReport ?: return
        val repo = deckRepository ?: return
        scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportProcessing = true, pendingImportReport = null) }
            val targetDeckId = if (!newDeckName.isNullOrBlank()) {
                repo.createOrUpdateDeck(
                    name = newDeckName,
                    format = newDeckFormat,
                    description = tr("Importato da ${report.fileName}", "Imported from ${report.fileName}"),
                ).id
            } else {
                deckId ?: return@launch
            }

            report.resolved.forEach { item ->
                repo.addCardToDeck(
                    deckId = targetDeckId,
                    scryfallId = item.scryfallId,
                    oracleId = item.oracleId,
                    board = item.parsed.board,
                    quantity = item.parsed.quantity,
                    finish = item.parsed.finish,
                    categoryTag = item.parsed.categoryTag,
                )
            }
            _uiState.update {
                it.copy(
                    isImportProcessing = false,
                    currentDestination = AppDestination.DECKS,
                    importStatusBanner = tr(
                        "Importate ${report.totalResolvedCopies} carte nel mazzo!",
                        "Imported ${report.totalResolvedCopies} cards into deck!",
                    ),
                )
            }
            selectDeck(targetDeckId)
        }
    }

    fun buildSelectedBinderCsvExport(): Pair<String, String>? {
        val s = _uiState.value
        val binder = s.collectionOverview.binders.firstOrNull { it.binder.id == s.selectedBinderId }
            ?: return null
        val safeName = binder.binder.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "${safeName}_collection.csv" to CardListExporter.exportBinderToStandardCsv(s.selectedBinderEntries)
    }

    fun buildSelectedDeckTxtExport(): Pair<String, String>? {
        val s = _uiState.value
        val deck = s.deckSummaries.firstOrNull { it.deck.id == s.selectedDeckId }
            ?: return null
        val safeName = deck.deck.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "${safeName}.txt" to CardListExporter.exportDeckToTxt(s.selectedDeckCards)
    }

    suspend fun buildDeckTxtForClipboard(deckId: String): Pair<String, String>? {
        val s = _uiState.value
        val summary = s.deckSummaries.firstOrNull { it.deck.id == deckId } ?: return null
        val cards = if (deckId == s.selectedDeckId && s.selectedDeckCards.isNotEmpty()) {
            s.selectedDeckCards
        } else {
            deckRepository?.getDeckCardsSnapshot(
                deckId = deckId,
                format = summary.deck.format,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            ).orEmpty()
        }
        if (cards.isEmpty()) return null
        return summary.deck.name to CardListExporter.exportDeckToTxt(cards)
    }

    fun showBannerMessage(message: String) {
        _uiState.update { it.copy(importStatusBanner = message) }
    }

    // =========================================================================
    // In-Place Card Inspector & Printing Picker Overlay (Decks & Collection)
    // =========================================================================

    fun openDeckCardInspector(deckCardId: String, scryfallId: String) {
        openInspector(CardInspectorOrigin.DECK_CARD, deckCardId, scryfallId)
    }

    fun openCollectionCardInspector(entryId: String, scryfallId: String) {
        openInspector(CardInspectorOrigin.COLLECTION_ENTRY, entryId, scryfallId)
    }

    fun openPreviewCardInspector(scryfallId: String) {
        openInspector(CardInspectorOrigin.PREVIEW, entryId = "preview-$scryfallId", scryfallId = scryfallId)
    }

    fun openPreviewCardInspectorByName(
        cardName: String,
        onFallbackNotFound: (() -> Unit)? = null,
    ) {
        val norm = CommanderBracketKnowledge.normalizeCardName(cardName)
        val inDeck = _uiState.value.selectedDeckCards.firstOrNull {
            CommanderBracketKnowledge.normalizeCardName(it.cardName) == norm
        }
        if (inDeck != null) {
            openPreviewCardInspector(inDeck.entry.scryfallId)
            return
        }
        val catRepo = catalogRepository ?: run {
            onFallbackNotFound?.invoke()
            return
        }
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val resolved = catRepo.resolveCardsByOracleOrName(
                cards = listOf(null to cardName),
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            )
            val lookup = resolved[cardName.trim().lowercase()] ?: resolved[norm]
            if (lookup != null) {
                openPreviewCardInspector(lookup.scryfallId)
            } else {
                onFallbackNotFound?.invoke()
            }
        }
    }

    fun openCardInspectorFromList(
        items: List<CardInspectorNavItem>,
        index: Int,
        onFallbackNotFound: (() -> Unit)? = null,
    ) {
        if (items.isEmpty() || index !in items.indices) return
        loadInspectorItemAt(
            items = items,
            index = index,
            keepExistingDetail = false,
            onFallbackNotFound = onFallbackNotFound,
        )
    }

    fun stepCardInspector(delta: Int) {
        val current = _uiState.value.cardInspector ?: return
        if (current.siblingItems.size <= 1 || delta == 0) return
        val nextIndex = current.currentIndex + delta
        if (nextIndex !in current.siblingItems.indices) return
        loadInspectorItemAt(
            items = current.siblingItems,
            index = nextIndex,
            keepExistingDetail = true,
            stepDirectionOnMissing = if (delta >= 0) 1 else -1,
        )
    }

    private fun loadInspectorItemAt(
        items: List<CardInspectorNavItem>,
        index: Int,
        keepExistingDetail: Boolean,
        stepDirectionOnMissing: Int = 0,
        onFallbackNotFound: (() -> Unit)? = null,
    ) {
        val target = items[index]
        _uiState.update { state ->
            state.copy(
                cardInspector = CardInspectorState(
                    origin = target.origin,
                    entryId = target.entryId,
                    scryfallId = target.scryfallId.orEmpty(),
                    detail = if (keepExistingDetail) state.cardInspector?.detail else null,
                    isLoading = true,
                    siblingItems = items,
                    currentIndex = index,
                ),
            )
        }
        val catRepo = catalogRepository ?: run {
            if (stepDirectionOnMissing == 0) {
                _uiState.update { state ->
                    val cur = state.cardInspector
                    if (cur != null && cur.currentIndex == index && cur.entryId == target.entryId) {
                        state.copy(cardInspector = null)
                    } else {
                        state
                    }
                }
                onFallbackNotFound?.invoke()
            } else {
                _uiState.update { state ->
                    val cur = state.cardInspector
                    if (cur != null && cur.currentIndex == index && cur.entryId == target.entryId) {
                        state.copy(cardInspector = cur.copy(isLoading = false))
                    } else {
                        state
                    }
                }
            }
            return
        }
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val resolvedScryfallId = target.scryfallId?.takeIf { it.isNotBlank() }
                ?: target.cardName?.takeIf { it.isNotBlank() }?.let { rawName ->
                    val norm = CommanderBracketKnowledge.normalizeCardName(rawName)
                    val inDeck = s.selectedDeckCards.firstOrNull {
                        CommanderBracketKnowledge.normalizeCardName(it.cardName) == norm
                    }
                    if (inDeck != null) {
                        inDeck.entry.scryfallId
                    } else {
                        val resolved = runCatching {
                            catRepo.resolveCardsByOracleOrName(
                                cards = listOf(null to rawName),
                                store = s.priceStore,
                                metric = s.priceMetric,
                                displayCurrency = s.displayCurrency,
                            )
                        }.getOrDefault(emptyMap())
                        (resolved[rawName.trim().lowercase()] ?: resolved[norm])?.scryfallId
                    }
                }

            if (resolvedScryfallId.isNullOrBlank()) {
                if (stepDirectionOnMissing != 0) {
                    val skipIndex = index + stepDirectionOnMissing
                    if (skipIndex in items.indices) {
                        loadInspectorItemAt(
                            items = items,
                            index = skipIndex,
                            keepExistingDetail = true,
                            stepDirectionOnMissing = stepDirectionOnMissing,
                        )
                    } else {
                        _uiState.update { state ->
                            val cur = state.cardInspector
                            if (cur != null && cur.currentIndex == index && cur.entryId == target.entryId) {
                                state.copy(cardInspector = cur.copy(isLoading = false))
                            } else {
                                state
                            }
                        }
                    }
                } else {
                    _uiState.update { state ->
                        val cur = state.cardInspector
                        if (cur != null && cur.currentIndex == index && cur.entryId == target.entryId) {
                            state.copy(cardInspector = null)
                        } else {
                            state
                        }
                    }
                    onFallbackNotFound?.invoke()
                }
                return@launch
            }

            val detail = catRepo.getCardDetail(
                scryfallId = resolvedScryfallId,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            )
            _uiState.update { state ->
                val cur = state.cardInspector
                if (cur != null && cur.currentIndex == index && cur.entryId == target.entryId) {
                    val updatedItems = if (index in cur.siblingItems.indices && cur.siblingItems[index].scryfallId != resolvedScryfallId) {
                        cur.siblingItems.toMutableList().apply {
                            this[index] = this[index].copy(scryfallId = resolvedScryfallId)
                        }
                    } else {
                        cur.siblingItems
                    }
                    state.copy(
                        cardInspector = cur.copy(
                            scryfallId = resolvedScryfallId,
                            detail = detail,
                            isLoading = false,
                            siblingItems = updatedItems,
                        ),
                    )
                } else {
                    state
                }
            }
        }
    }

    fun closeCardInspector() {
        _uiState.update { it.copy(cardInspector = null) }
    }

    fun changeInspectedCardPrinting(newScryfallId: String) {
        val current = _uiState.value.cardInspector ?: return
        val catRepo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val newDetail = catRepo.getCardDetail(
                scryfallId = newScryfallId,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            ) ?: return@launch

            when (current.origin) {
                CardInspectorOrigin.DECK_CARD -> {
                    deckRepository?.changeCardPrinting(current.entryId, newDetail.scryfallId, newDetail.oracleId)
                }

                CardInspectorOrigin.COLLECTION_ENTRY -> {
                    collectionRepository?.changeEntryPrinting(current.entryId, newDetail.scryfallId, newDetail.oracleId)
                    collectionRepository?.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
                }

                CardInspectorOrigin.PREVIEW -> Unit
            }

            _uiState.update { state ->
                val updatedItems = if (current.currentIndex in current.siblingItems.indices) {
                    current.siblingItems.toMutableList().apply {
                        this[current.currentIndex] = this[current.currentIndex].copy(scryfallId = newDetail.scryfallId)
                    }
                } else {
                    current.siblingItems
                }
                state.copy(
                    cardInspector = current.copy(
                        scryfallId = newDetail.scryfallId,
                        detail = newDetail,
                        isLoading = false,
                        siblingItems = updatedItems,
                    ),
                    importStatusBanner = if (current.origin == CardInspectorOrigin.PREVIEW) {
                        state.importStatusBanner
                    } else {
                        tr(
                            "Versione aggiornata: ${newDetail.name} (${newDetail.setCode} #${newDetail.collectorNumber})",
                            "Printing updated: ${newDetail.name} (${newDetail.setCode} #${newDetail.collectorNumber})",
                        )
                    },
                )
            }
        }
    }

    private fun openInspector(origin: CardInspectorOrigin, entryId: String, scryfallId: String) {
        _uiState.update {
            it.copy(
                cardInspector = CardInspectorState(
                    origin = origin,
                    entryId = entryId,
                    scryfallId = scryfallId,
                    detail = null,
                    isLoading = true,
                ),
            )
        }
        val catRepo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val detail = catRepo.getCardDetail(
                scryfallId = scryfallId,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            )
            _uiState.update { state ->
                val cur = state.cardInspector
                if (cur != null && cur.entryId == entryId && cur.scryfallId == scryfallId) {
                    state.copy(cardInspector = cur.copy(detail = detail, isLoading = false))
                } else {
                    state
                }
            }
        }
    }

    fun close() {
        backgroundSyncScheduler?.cancelPeriodicSync()
        scope.cancel()
    }

    private fun persistSettings(transform: (com.mtgmanager.core.model.UserSettingsModel) -> com.mtgmanager.core.model.UserSettingsModel) {
        val repo = userSettingsRepository ?: return
        scope.launch(Dispatchers.IO) {
            repo.updateSettings(transform)
        }
    }

    private fun restartPriceSensitiveObservers() {
        val s = _uiState.value

        collectionRepository?.let { repo ->
            collectionOverviewJob?.cancel()
            collectionOverviewJob = scope.launch {
                repo.observeCollectionOverview(s.priceStore, s.priceMetric, s.displayCurrency).collectLatest { overview ->
                    _uiState.update { state ->
                        val nextSelectedBinder = state.selectedBinderId
                            ?.takeIf { id -> overview.binders.any { it.binder.id == id } }
                        state.copy(
                            collectionOverview = overview,
                            selectedBinderId = nextSelectedBinder,
                        )
                    }
                }
            }
            smartShoppingJob?.cancel()
            smartShoppingJob = scope.launch {
                repo.observeSmartShoppingOverview(s.priceStore, s.priceMetric, s.displayCurrency).collectLatest { shopping ->
                    _uiState.update { it.copy(smartShoppingOverview = shopping) }
                }
            }
            observeSelectedBinderEntries(s.selectedBinderId)
            observeTotalValuationHistory()
            observeValuationHistoryFor(s.selectedBinderId)
        }

        deckRepository?.let { repo ->
            decksOverviewJob?.cancel()
            decksOverviewJob = scope.launch {
                repo.observeDeckSummaries(s.priceStore, s.priceMetric, s.displayCurrency).collectLatest { summaries ->
                    _uiState.update { state ->
                        val nextSelectedDeck = state.selectedDeckId
                            ?.takeIf { id -> summaries.any { it.deck.id == id } }
                        state.copy(
                            deckSummaries = summaries,
                            selectedDeckId = nextSelectedDeck,
                        )
                    }
                }
            }
            observeSelectedDeckCards(s.selectedDeckId)
        }
    }

    private fun observeSelectedBinderEntries(binderId: String?) {
        binderEntriesJob?.cancel()
        val repo = collectionRepository ?: return
        if (binderId == null) {
            _uiState.update { it.copy(selectedBinderEntries = emptyList()) }
            return
        }
        val s = _uiState.value
        binderEntriesJob = scope.launch {
            repo.observeEntriesForBinder(binderId, s.priceStore, s.priceMetric, s.displayCurrency)
                .collectLatest { entries ->
                    _uiState.update { it.copy(selectedBinderEntries = entries) }
                }
        }
    }

    private fun observeTotalValuationHistory() {
        totalValuationHistoryJob?.cancel()
        val repo = collectionRepository ?: return
        val s = _uiState.value
        totalValuationHistoryJob = scope.launch {
            repo.observeValuationHistory(null, s.priceStore).collectLatest { history ->
                _uiState.update { it.copy(totalValuationHistory = history) }
            }
        }
    }

    private fun observeValuationHistoryFor(binderId: String?) {
        valuationHistoryJob?.cancel()
        val repo = collectionRepository ?: return
        val s = _uiState.value
        valuationHistoryJob = scope.launch {
            repo.observeValuationHistory(binderId, s.priceStore).collectLatest { history ->
                _uiState.update { it.copy(valuationHistory = history) }
            }
        }
    }

    private fun observeSelectedDeckCards(deckId: String?) {
        deckCardsJob?.cancel()
        val repo = deckRepository ?: return
        if (deckId == null) {
            _uiState.update { it.copy(selectedDeckCards = emptyList()) }
            return
        }
        val s = _uiState.value
        val format = s.deckSummaries.firstOrNull { it.deck.id == deckId }?.deck?.format ?: MtgFormat.COMMANDER
        deckCardsJob = scope.launch {
            repo.observeDeckCards(deckId, format, s.priceStore, s.priceMetric, s.displayCurrency)
                .collectLatest { cards ->
                    _uiState.update { it.copy(selectedDeckCards = cards) }
                    analyzeDeckBracketAndCombos(deckId = deckId, cards = cards, forceOnline = false)
                    loadEdhrecCommanderProfileIfNeeded(deckId = deckId, format = format, cards = cards, force = false)
                }
        }
    }

    fun refreshSelectedDeckEdhrecProfile() {
        val state = _uiState.value
        val deckSummary = state.deckSummaries.firstOrNull { it.deck.id == state.selectedDeckId }
            ?: state.deckSummaries.firstOrNull()
            ?: return
        loadEdhrecCommanderProfileIfNeeded(
            deckId = deckSummary.deck.id,
            format = deckSummary.deck.format,
            cards = state.selectedDeckCards,
            force = true,
        )
    }

    private fun loadEdhrecCommanderProfileIfNeeded(
        deckId: String,
        format: MtgFormat,
        cards: List<DeckCardView>,
        force: Boolean,
    ) {
        val client = edhrecCommanderClient ?: return
        if (!format.usesCommander) return
        val commanderName = cards.firstOrNull { it.entry.board == DeckBoard.COMMANDER }?.cardName
            ?: return
        val slug = DeckRoleAnalyzer.toEdhrecSlug(commanderName)
        if (slug.isBlank()) return

        val cached = edhrecCommanderSlugCache[slug]
        if (!force && cached != null) {
            val alreadyResolved = _uiState.value.edhrecCommanderProfiles[deckId]?.slug == cached.slug &&
                _uiState.value.edhrecRecommendationsByDeck[deckId]?.isNotEmpty() == true
            if (!alreadyResolved) {
                scope.launch(Dispatchers.IO) {
                    val resolved = resolveRecommendationsForProfile(cached)
                    _uiState.update { state ->
                        state.copy(
                            edhrecCommanderProfiles = state.edhrecCommanderProfiles + (deckId to cached),
                            edhrecRecommendationsByDeck = state.edhrecRecommendationsByDeck + (deckId to resolved),
                        )
                    }
                }
            }
            return
        }

        val requestKey = deckId to slug
        if (!force && edhrecInFlightKey == requestKey && edhrecProfileJob?.isActive == true) {
            return
        }

        edhrecProfileJob?.cancel()
        edhrecInFlightKey = requestKey
        edhrecProfileJob = scope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(edhrecLoadingIds = it.edhrecLoadingIds + deckId) }
            try {
                client.fetchCommanderProfile(commanderName).fold(
                    onSuccess = { profile ->
                        edhrecCommanderSlugCache[slug] = profile
                        val resolved = resolveRecommendationsForProfile(profile)
                        _uiState.update { state ->
                            state.copy(
                                edhrecCommanderProfiles = state.edhrecCommanderProfiles + (deckId to profile),
                                edhrecRecommendationsByDeck = state.edhrecRecommendationsByDeck + (deckId to resolved),
                                edhrecLoadingIds = state.edhrecLoadingIds - deckId,
                            )
                        }
                    },
                    onFailure = {
                        _uiState.update { state ->
                            state.copy(edhrecLoadingIds = state.edhrecLoadingIds - deckId)
                        }
                    },
                )
            } finally {
                if (edhrecInFlightKey == requestKey) {
                    edhrecInFlightKey = null
                }
            }
        }
    }

    private suspend fun resolveRecommendationsForProfile(
        profile: EdhrecCommanderProfile,
    ): List<ResolvedEdhrecRecommendation> {
        val allPairs = profile.recommendationSections.flatMap { sec ->
            sec.cards.map { it.oracleId to it.name }
        }
        if (allPairs.isEmpty()) return emptyList()

        val s = _uiState.value
        val currency = if (s.priceStore == PriceStore.CARDHOARDER) Currency.TIX else s.displayCurrency
        val lookupsByNorm = catalogRepository?.resolveCardsByOracleOrName(
            cards = allPairs,
            store = s.priceStore,
            metric = s.priceMetric,
            displayCurrency = s.displayCurrency,
        ).orEmpty()

        val resolvedOracles = lookupsByNorm.values.map { it.oracleId }.distinct()
        val ownedByOracle = if (resolvedOracles.isNotEmpty() && collectionRepository != null) {
            collectionRepository.getOwnedQuantitiesForOracles(resolvedOracles)
        } else {
            emptyMap()
        }

        return profile.recommendationSections.flatMap { sec ->
            sec.cards.map { rec ->
                val meta = lookupsByNorm[rec.name.trim().lowercase()]
                ResolvedEdhrecRecommendation(
                    recommendation = rec,
                    sectionKey = sec.key,
                    scryfallId = meta?.scryfallId,
                    oracleId = meta?.oracleId ?: rec.oracleId,
                    manaCost = meta?.manaCost,
                    typeLine = meta?.typeLine,
                    setCode = meta?.setCode,
                    imageUriSmall = meta?.imageUriSmall,
                    imageUriNormal = meta?.imageUriNormal,
                    imageUriArtCrop = meta?.imageUriArtCrop,
                    unitPrice = meta?.priceForFinish(CardFinish.NONFOIL),
                    priceCurrency = meta?.priceCurrency ?: currency,
                    ownedQuantity = meta?.oracleId?.let { ownedByOracle[it] } ?: 0,
                )
            }
        }
    }

    fun refreshSelectedDeckBracketAndCombos() {
        val state = _uiState.value
        val deckId = state.selectedDeckId
            ?: state.deckSummaries.firstOrNull()?.deck?.id
            ?: return
        val cards = state.selectedDeckCards
        if (cards.isEmpty()) return
        analyzeDeckBracketAndCombos(deckId = deckId, cards = cards, forceOnline = true)
    }

    private fun analyzeDeckBracketAndCombos(
        deckId: String,
        cards: List<DeckCardView>,
        forceOnline: Boolean,
    ) {
        val playable = cards.filter { it.entry.board.countsTowardLegality && it.entry.totalQuantity > 0 }
        if (playable.isEmpty()) {
            deckAnalysisJob?.cancel()
            deckOnlineAnalysisFingerprints.remove(deckId)
            _uiState.update { state ->
                state.copy(
                    deckBracketAnalyses = state.deckBracketAnalyses - deckId,
                    deckAnalysisLoadingIds = state.deckAnalysisLoadingIds - deckId,
                )
            }
            return
        }

        val fingerprint = playable
            .map { "${it.entry.board.dbKey}:${it.cardName.lowercase()}:${it.entry.totalQuantity}" }
            .sorted()
            .joinToString("|")

        val existing = _uiState.value.deckBracketAnalyses[deckId]
        val hasFreshOnline = !forceOnline &&
            existing?.isFromOnlineSpellbook == true &&
            deckOnlineAnalysisFingerprints[deckId] == fingerprint

        if (hasFreshOnline) return

        // 1. Instant offline minimum Bracket + iconic 2-card combos fallback (zero network latency)
        val offlineEstimate = OfflineCommanderBracketEstimator.estimate(
            cards = playable,
            analyzedAtMillis = currentEpochMillis(),
        )
        _uiState.update { state ->
            state.copy(deckBracketAnalyses = state.deckBracketAnalyses + (deckId to offlineEstimate))
        }

        // 2. Background online enrichment via Commander Spellbook (/estimate-bracket + /find-my-combos)
        val client = commanderSpellbookClient ?: return
        deckAnalysisJob?.cancel()
        deckAnalysisJob = scope.launch(Dispatchers.IO) {
            if (!forceOnline) delay(350L)
            _uiState.update { state ->
                state.copy(deckAnalysisLoadingIds = state.deckAnalysisLoadingIds + deckId)
            }
            val result = client.analyzeDeck(
                cards = playable,
                analyzedAtMillis = currentEpochMillis(),
            )
            result.fold(
                onSuccess = { online ->
                    val enrichedOnline = enrichDeckAnalysisComboArtCrops(online)
                    deckOnlineAnalysisFingerprints[deckId] = fingerprint
                    _uiState.update { state ->
                        state.copy(
                            deckBracketAnalyses = state.deckBracketAnalyses + (deckId to enrichedOnline),
                            deckAnalysisLoadingIds = state.deckAnalysisLoadingIds - deckId,
                        )
                    }
                },
                onFailure = { err ->
                    val withError = offlineEstimate.copy(
                        onlineError = err.message ?: tr(
                            "Connessione a Commander Spellbook non disponibile",
                            "Commander Spellbook connection unavailable",
                        ),
                    )
                    _uiState.update { state ->
                        state.copy(
                            deckBracketAnalyses = state.deckBracketAnalyses + (deckId to withError),
                            deckAnalysisLoadingIds = state.deckAnalysisLoadingIds - deckId,
                        )
                    }
                },
            )
        }
    }

    private suspend fun enrichDeckAnalysisComboArtCrops(analysis: CommanderDeckAnalysis): CommanderDeckAnalysis {
        val catRepo = catalogRepository ?: return analysis
        val allCombos = analysis.includedCombos + analysis.almostIncludedCombos
        val missingNames = allCombos
            .flatMap { combo ->
                combo.cardNames.filter { name -> combo.cardArtCropUrls[name].isNullOrBlank() }
            }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (missingNames.isEmpty()) return analysis

        val s = _uiState.value
        val lookups = runCatching {
            catRepo.resolveCardsByOracleOrName(
                cards = missingNames.map { null to it },
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            )
        }.getOrDefault(emptyMap())
        if (lookups.isEmpty()) return analysis

        fun DeckComboModel.enrich(): DeckComboModel {
            val updatedArt = cardArtCropUrls.toMutableMap()
            val updatedImages = cardImageUrls.toMutableMap()
            cardNames.forEach { name ->
                val lookup = lookups[name.trim().lowercase()]
                    ?: lookups[name.substringBefore(" // ").trim().lowercase()]
                    ?: return@forEach
                if (updatedArt[name].isNullOrBlank() && !lookup.imageUriArtCrop.isNullOrBlank()) {
                    updatedArt[name] = lookup.imageUriArtCrop
                }
                if (updatedImages[name].isNullOrBlank()) {
                    updatedImages[name] = lookup.imageUriNormal ?: lookup.imageUriSmall
                }
            }
            return copy(cardArtCropUrls = updatedArt, cardImageUrls = updatedImages)
        }

        return analysis.copy(
            includedCombos = analysis.includedCombos.map { it.enrich() },
            almostIncludedCombos = analysis.almostIncludedCombos.map { it.enrich() },
        )
    }

    private fun loadAvailableSets() {
        val repo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            val sets = repo.getAllSets()
            _uiState.update { it.copy(availableSets = sets) }
            refreshHomeHighlights()
        }
    }

    private fun refreshHomeHighlights() {
        val repo = catalogRepository ?: return
        homeHighlightsJob?.cancel()
        homeHighlightsJob = scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val recentSets = repo.getRecentMajorSets(limit = 12L)
            var chosenSet: SetRecord? = null
            var featuredCards: List<CatalogCardSummary> = emptyList()
            for (set in recentSets.take(6)) {
                val cards = repo.getFeaturedCardsForSet(
                    setCode = set.code,
                    store = s.priceStore,
                    metric = s.priceMetric,
                    displayCurrency = s.displayCurrency,
                    limit = 12L,
                )
                if (cards.isNotEmpty()) {
                    chosenSet = set
                    featuredCards = cards
                    break
                }
            }
            _uiState.update {
                it.copy(
                    homeRecentSets = recentSets,
                    homeFeaturedSet = chosenSet,
                    homeFeaturedCards = featuredCards,
                )
            }
        }
    }

    private fun refreshCatalogResults(debounceMs: Long) {
        val repo = catalogRepository ?: return
        searchJob?.cancel()
        searchJob = scope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) delay(debounceMs)
            val snapshot = _uiState.value
            if (snapshot.catalogStats.cardCount == 0L) return@launch
            var results = repo.searchCards(
                filter = snapshot.catalogFilter,
                store = snapshot.priceStore,
                metric = snapshot.priceMetric,
                displayCurrency = snapshot.displayCurrency,
                limit = if (!snapshot.catalogFilter.setCode.isNullOrBlank()) 500L else 150L,
            )
            if (
                results.isEmpty() &&
                snapshot.catalogFilter.searchScope == CatalogSearchScope.NAME &&
                snapshot.catalogFilter.query.trim().length >= 3 &&
                scryfallLocalizedLookupClient != null
            ) {
                val localizedHit = scryfallLocalizedLookupClient.findByLocalizedTitle(snapshot.catalogFilter.query.trim())
                if (localizedHit != null) {
                    results = repo.searchCards(
                        filter = snapshot.catalogFilter.copy(query = localizedHit.name),
                        store = snapshot.priceStore,
                        metric = snapshot.priceMetric,
                        displayCurrency = snapshot.displayCurrency,
                        limit = 150L,
                    )
                }
            }
            _uiState.update { state ->
                val activeSelected = state.selectedCardId
                state.copy(catalogResults = results).also {
                    if (activeSelected != null && state.selectedCatalogCardDetail?.scryfallId != activeSelected) {
                        loadCardDetail(activeSelected)
                    } else if (activeSelected == null && results.isNotEmpty() && state.selectedCatalogCardDetail == null) {
                        loadCardDetail(results.first().scryfallId)
                    }
                }
            }
        }
    }

    private fun loadCardDetail(scryfallId: String) {
        val repo = catalogRepository ?: return
        detailJob?.cancel()
        detailJob = scope.launch(Dispatchers.IO) {
            val snapshot = _uiState.value
            val detail = repo.getCardDetail(
                scryfallId = scryfallId,
                store = snapshot.priceStore,
                metric = snapshot.priceMetric,
                displayCurrency = snapshot.displayCurrency,
            )
            val owned = if (detail != null && collectionRepository != null) {
                collectionRepository.getOwnedQuantityForOracle(detail.oracleId)
            } else {
                0
            }
            _uiState.update {
                it.copy(
                    selectedCatalogCardDetail = detail,
                    selectedCardOwnedCount = owned,
                )
            }
        }
    }

    private suspend fun refreshSelectedCardOwnedCount() {
        val detail = _uiState.value.selectedCatalogCardDetail ?: return
        val owned = collectionRepository?.getOwnedQuantityForOracle(detail.oracleId) ?: 0
        _uiState.update { it.copy(selectedCardOwnedCount = owned) }
    }

    // -------------------------------------------------------------------------
    // Camera Card Scanner + Temporary Staging Session (Android CameraX + ML Kit)
    // -------------------------------------------------------------------------

    private var scannerItemCounter = 0L

    private fun resetScannerTracking(clearCooldown: Boolean = true) {
        lastScannerQueryKey = null
        lastAutoQueuedOracleId = null
        lastAutoQueuedScryfallId = null
        lastAutoQueuedItemId = null
        lastAutoQueuedWasNewItem = false
        lastAutoQueuedPrintingSpecificity = 0
        if (clearCooldown) {
            lastRecentOracleId = null
            lastRecentOracleDetectedAtMs = 0L
        }
    }

    fun openCardScanner(defaultTarget: ScannerTargetMode? = null) {
        val state = _uiState.value
        val target = defaultTarget ?: if (
            state.currentDestination == AppDestination.DECKS && state.deckSummaries.isNotEmpty()
        ) {
            ScannerTargetMode.DECK
        } else {
            ScannerTargetMode.COLLECTION
        }
        resetScannerTracking(clearCooldown = true)
        val updatedState = _uiState.updateAndGet {
            it.copy(
                // Preserve any previously saved staging session in memory!
                cardScanner = it.cardScanner.copy(
                    isOpen = true,
                    isReviewOpen = false,
                    targetMode = target,
                    isPaused = false,
                    matchedCard = null,
                    lastDetectedText = null,
                    isMatching = false,
                    lastAddedLabel = null,
                ),
            )
        }
        // Restore persisted scan queue from disk AT MOST ONCE per app process lifetime
        // (and only if no session is already active in memory).
        if (!hasRestoredScanSessionFromDisk) {
            hasRestoredScanSessionFromDisk = true
            if (updatedState.cardScanner.stagedItems.isEmpty() && scanSessionStore != null) {
                val startVersion = updatedState.cardScanner.sessionVersion
                scannerRestoreJob?.cancel()
                scannerRestoreJob = scope.launch(Dispatchers.IO) {
                    val savedJson = scanSessionStore.readSessionJson()
                    if (!savedJson.isNullOrBlank()) {
                        restoreScannerSessionInternal(savedJson, expectedVersion = startVersion)
                    }
                }
            }
        }
    }

    /** Closes scanner while keeping any staged cards in memory (and on disk) for later review. */
    fun keepScannerSessionInMemoryAndClose() {
        scannerMatchJob?.cancel()
        resetScannerTracking(clearCooldown = true)
        val currentScanner = _uiState.value.cardScanner
        val keptCount = currentScanner.totalStagedCards
        persistScannerItemsAsync(currentScanner.stagedItems, currentScanner.sessionVersion)
        _uiState.update {
            it.copy(
                cardScanner = it.cardScanner.copy(
                    isOpen = false,
                    isReviewOpen = false,
                    isPaused = false,
                    matchedCard = null,
                    lastDetectedText = null,
                    isMatching = false,
                    lastAddedLabel = null,
                ),
                importStatusBanner = if (keptCount > 0) {
                    tr(
                        "Sessione scanner mantenuta in memoria ($keptCount carte in coda)",
                        "Scanner session kept in memory ($keptCount queued cards)",
                    )
                } else {
                    it.importStatusBanner
                },
            )
        }
    }

    /** Clears all staged cards (both in memory and on disk) and closes the scanner session completely. */
    fun discardScannerSessionAndClose() {
        scannerMatchJob?.cancel()
        scannerRestoreJob?.cancel()
        scannerRestoreJob = null
        hasRestoredScanSessionFromDisk = true
        resetScannerTracking(clearCooldown = true)
        val next = _uiState.updateAndGet {
            it.copy(
                cardScanner = CardScannerState(
                    isOpen = false,
                    lockedSetCodes = it.cardScanner.lockedSetCodes,
                    soundEnabled = it.cardScanner.soundEnabled,
                    sessionVersion = it.cardScanner.sessionVersion + 1,
                ),
                importStatusBanner = tr("Sessione di scansione eliminata", "Scanner session discarded"),
            )
        }.cardScanner
        persistScannerItemsAsync(emptyList(), next.sessionVersion)
    }

    fun setScannerReviewOpen(open: Boolean) {
        if (open) {
            scannerMatchJob?.cancel()
        }
        _uiState.update {
            it.copy(
                cardScanner = it.cardScanner.copy(
                    isReviewOpen = open,
                    isPaused = open,
                    isMatching = if (open) false else it.cardScanner.isMatching,
                ),
            )
        }
    }

    fun setScannerPaused(paused: Boolean) {
        if (paused) {
            scannerMatchJob?.cancel()
        }
        _uiState.update {
            it.copy(
                cardScanner = it.cardScanner.copy(
                    isPaused = paused,
                    isMatching = if (paused) false else it.cardScanner.isMatching,
                ),
            )
        }
    }

    fun setScannerTargetMode(mode: ScannerTargetMode) {
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(targetMode = mode)) }
    }

    fun setScannerDefaultFinish(finish: CardFinish) {
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(defaultFinish = finish)) }
    }

    fun setScannerDefaultBoard(board: DeckBoard) {
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(defaultBoard = board)) }
    }

    fun toggleScannerSound(enabled: Boolean) {
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(soundEnabled = enabled)) }
    }

    fun toggleScannerLockedSet(setCode: String) {
        val norm = setCode.trim().uppercase()
        if (norm.isEmpty()) return
        lastScannerQueryKey = null
        _uiState.update { state ->
            val current = state.cardScanner.lockedSetCodes
            val next = if (norm in current) current - norm else current + norm
            state.copy(cardScanner = state.cardScanner.copy(lockedSetCodes = next))
        }
    }

    fun clearScannerLockedSets() {
        lastScannerQueryKey = null
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(lockedSetCodes = emptySet())) }
    }

    /** Single-tap gesture while a card is locked in frame: adds another copy back-to-back. */
    fun rescanLockedCardBackToBack() {
        val current = _uiState.value.cardScanner
        if (!current.isOpen || current.isPaused || current.isReviewOpen) return
        if (current.matchedCard == null) return
        stageMatchedCardToSession(
            finish = current.defaultFinish,
            board = current.defaultBoard,
        )
    }

    fun selectAllStagedItems(selected: Boolean) {
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.map { it.copy(isSelected = selected) },
            )
        }
    }

    fun bulkUpdateStagedFinish(finish: CardFinish) {
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.map { item ->
                    if (item.isSelected) item.copy(finish = finish) else item
                },
            )
        }
    }

    fun bulkUpdateStagedBoard(board: DeckBoard) {
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.map { item ->
                    if (item.isSelected) item.copy(board = board) else item
                },
            )
        }
    }

    private fun encodeScannerItems(items: List<ScannedSessionItem>): String {
        val dtos = items.map { item ->
            PersistedScanSessionItemDto(
                id = item.id,
                scryfallId = item.card.scryfallId,
                quantity = item.quantity,
                finish = item.finish.dbKey,
                board = item.board.dbKey,
                isSelected = item.isSelected,
            )
        }
        return PersistedScanSessionCodec.encode(dtos)
    }

    private fun persistScannerItemsAsync(items: List<ScannedSessionItem>, version: Int) {
        val store = scanSessionStore ?: return
        scope.launch(Dispatchers.IO) {
            persistScannerItemsBlocking(store, items, version)
        }
    }

    private suspend fun persistScannerItemsBlocking(
        store: ScanSessionStore,
        items: List<ScannedSessionItem>,
        version: Int,
    ) {
        scanSessionPersistMutex.withLock {
            if (version < latestPersistedScanVersion) return@withLock
            latestPersistedScanVersion = version
            if (items.isEmpty()) {
                store.clearSession()
            } else {
                store.writeSessionJson(encodeScannerItems(items))
            }
        }
    }

    private fun mutateScannerQueue(transform: (CardScannerState) -> CardScannerState): CardScannerState {
        scannerRestoreJob?.cancel()
        scannerRestoreJob = null
        hasRestoredScanSessionFromDisk = true
        val next = _uiState.updateAndGet { state ->
            val updated = transform(state.cardScanner)
            state.copy(
                cardScanner = updated.copy(
                    sessionVersion = state.cardScanner.sessionVersion + 1,
                ),
            )
        }.cardScanner
        persistScannerItemsAsync(next.stagedItems, next.sessionVersion)
        return next
    }

    fun exportScannerSessionJson(): String = encodeScannerItems(_uiState.value.cardScanner.stagedItems)

    fun restoreScannerSessionFromJson(rawJson: String) {
        if (_uiState.value.cardScanner.stagedItems.isNotEmpty()) return
        val expectedVersion = _uiState.value.cardScanner.sessionVersion
        scannerRestoreJob?.cancel()
        scannerRestoreJob = scope.launch(Dispatchers.IO) {
            restoreScannerSessionInternal(rawJson, expectedVersion)
        }
    }

    private suspend fun restoreScannerSessionInternal(rawJson: String, expectedVersion: Int) {
        val dtos = PersistedScanSessionCodec.decode(rawJson)
        if (dtos.isEmpty()) {
            scanSessionStore?.let { persistScannerItemsBlocking(it, emptyList(), expectedVersion) }
            return
        }
        val repo = catalogRepository ?: return
        val s = _uiState.value
        val restored = dtos.mapNotNull { dto ->
            val detail = repo.getCardDetail(
                scryfallId = dto.scryfallId,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            ) ?: return@mapNotNull null
            ScannedSessionItem(
                id = dto.id,
                card = detail,
                quantity = dto.quantity.coerceAtLeast(1),
                finish = CardFinish.fromDbKey(dto.finish),
                board = DeckBoard.fromDbKey(dto.board),
                isSelected = dto.isSelected,
            )
        }
        if (restored.isEmpty()) {
            scanSessionStore?.let { persistScannerItemsBlocking(it, emptyList(), expectedVersion) }
            return
        }
        _uiState.update { state ->
            // Abort restore if the queue was mutated (new scan, discard, or commit) while disk IO was in flight.
            if (state.cardScanner.stagedItems.isNotEmpty() || state.cardScanner.sessionVersion != expectedVersion) {
                return@update state
            }
            state.copy(
                cardScanner = state.cardScanner.copy(
                    stagedItems = restored,
                    lastAddedLabel = tr(
                        "Ripristinate ${restored.sumOf { it.quantity }} carte dalla sessione precedente",
                        "Restored ${restored.sumOf { it.quantity }} cards from previous session",
                    ),
                ),
            )
        }
    }

    fun clearScannedCard() {
        scannerMatchJob?.cancel()
        resetScannerTracking(clearCooldown = true)
        _uiState.update {
            it.copy(
                cardScanner = it.cardScanner.copy(
                    matchedCard = null,
                    lastDetectedText = null,
                    isPaused = false,
                    isMatching = false,
                ),
            )
        }
    }

    fun onScannerFrameEmpty() {
        val current = _uiState.value.cardScanner
        if (!current.isOpen || current.isPaused || current.isReviewOpen) return
        if (
            lastAutoQueuedOracleId == null &&
            lastAutoQueuedScryfallId == null &&
            !current.isCardLockedInFrame &&
            current.lastDetectedText == null
        ) return
        // Keep short cooldown on lastRecentOracleId so a momentary glare/shadow drop never double-scans the same card.
        resetScannerTracking(clearCooldown = false)
        _uiState.update {
            it.copy(
                cardScanner = it.cardScanner.copy(
                    isCardLockedInFrame = false,
                    lastDetectedText = null,
                    isMatching = false,
                ),
            )
        }
    }

    fun onScannerCandidateDetected(candidate: CardScanCandidate) {
        val current = _uiState.value.cardScanner
        if (!current.isOpen || current.isPaused || current.isReviewOpen) return
        val repo = catalogRepository ?: return
        if (_uiState.value.catalogStats.cardCount == 0L) return

        val previewText = candidate.titleCandidates.firstOrNull()
            ?: listOfNotNull(candidate.setCodeHint, candidate.collectorNumberHint).joinToString(" #").takeIf { it.isNotBlank() }
            ?: return

        val queryKey = buildString {
            append(candidate.titleCandidates.take(2).joinToString("|").lowercase())
            append(':')
            append(candidate.allSetCodeCandidates.take(3).joinToString(",").lowercase())
            append(':')
            append(candidate.allCollectorNumberCandidates.take(2).joinToString(",").lowercase())
            append(':')
            append(current.lockedSetCodes.sorted().joinToString(","))
        }
        if (queryKey == lastScannerQueryKey) return
        lastScannerQueryKey = queryKey

        _uiState.update {
            it.copy(cardScanner = it.cardScanner.copy(lastDetectedText = previewText, isMatching = true))
        }

        scannerMatchJob?.cancel()
        scannerMatchJob = scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val lockedSets = s.cardScanner.lockedSetCodes
            // 1. Offline match first (locked sets -> set+collector for ANY language -> exact title -> typo-tolerant FTS4)
            var matched = repo.matchScannedCard(
                candidate = candidate,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
                lockedSetCodes = lockedSets,
            )

            // 2. Multilingual online fallback (for Italian / non-English cards when bottom set code wasn't legible)
            if (matched == null && scryfallLocalizedLookupClient != null) {
                val primaryTitle = candidate.titleCandidates.firstOrNull()
                if (primaryTitle != null && primaryTitle.count { it.isLetter() } >= 4) {
                    val localizedHit = scryfallLocalizedLookupClient.findByLocalizedTitle(
                        printedTitle = primaryTitle,
                        setCodeHint = candidate.setCodeHint ?: lockedSets.firstOrNull(),
                    )
                    if (localizedHit != null) {
                        matched = repo.resolveLocalizedHitToLocalDetail(
                            englishName = localizedHit.name,
                            setCode = localizedHit.set,
                            collectorNumber = localizedHit.collectorNumber,
                            store = s.priceStore,
                            metric = s.priceMetric,
                            displayCurrency = s.displayCurrency,
                            lockedSetCodes = lockedSets,
                        )
                    }
                }
            }

            val ownedCount = if (matched != null && collectionRepository != null) {
                collectionRepository.getOwnedQuantityForOracle(matched.oracleId)
            } else {
                0
            }

            val printingSpecificity = if (matched != null) {
                computePrintingSpecificity(candidate = candidate, matched = matched, lockedSets = lockedSets)
            } else {
                0
            }
            val afterUpdate = applyMatchedScannedCard(
                matched = matched,
                ownedCount = ownedCount,
                printingSpecificity = printingSpecificity,
            )
            if (afterUpdate != null) {
                scanSessionStore?.let { store ->
                    persistScannerItemsBlocking(store, afterUpdate.stagedItems, afterUpdate.sessionVersion)
                }
            }
        }
    }

    private fun computePrintingSpecificity(
        candidate: CardScanCandidate,
        matched: CatalogCardDetail,
        lockedSets: Set<String>,
    ): Int {
        val matchedSetLower = matched.setCode.trim().lowercase()
        val matchedColClean = matched.collectorNumber.trim().trimStart('0').lowercase()
        val setMatches = candidate.allSetCodeCandidates.any { it.trim().lowercase() == matchedSetLower } ||
            candidate.setCodeHint?.trim()?.lowercase() == matchedSetLower
        val collectorMatches = matchedColClean.isNotEmpty() && (
            candidate.allCollectorNumberCandidates.any {
                it.trim().trimStart('0').lowercase() == matchedColClean
            } || candidate.collectorNumberHint?.trim()?.trimStart('0')?.lowercase() == matchedColClean
            )
        val inLockedSet = lockedSets.any { it.trim().lowercase() == matchedSetLower }
        return when {
            (setMatches || inLockedSet) && collectorMatches -> 2
            setMatches || inLockedSet -> 1
            else -> 0
        }
    }

    /**
     * Applies a matched OCR card to the staging queue while preventing duplicate multi-printing scans:
     * - Deduplicates by `oracleId` while the same physical card remains in frame (or reappears within 2s after blur).
     * - If a subsequent sharper frame reads a more specific printing (e.g. exact set + collector #) for the same card,
     *   upgrades the just-added queue entry in-place instead of inserting a duplicate card.
     *
     * Returns the updated [CardScannerState] when `stagedItems` changed (so caller can persist), or null otherwise.
     */
    internal fun applyMatchedScannedCard(
        matched: CatalogCardDetail?,
        ownedCount: Int = 0,
        printingSpecificity: Int = 0,
        nowMs: Long = currentEpochMillis(),
    ): CardScannerState? {
        var didQueueChange = false
        val afterUpdate = _uiState.updateAndGet { state ->
            val sc = state.cardScanner
            if (!sc.isOpen || sc.isPaused || sc.isReviewOpen || sc.isCommitting) return@updateAndGet state
            if (matched != null) {
                val isSameCardInFrame = matched.oracleId == lastAutoQueuedOracleId
                val isSameCardInCooldown = !isSameCardInFrame &&
                    matched.oracleId == lastRecentOracleId &&
                    (nowMs - lastRecentOracleDetectedAtMs) < SAME_CARD_RESCAN_COOLDOWN_MS

                lastRecentOracleId = matched.oracleId
                lastRecentOracleDetectedAtMs = nowMs

                if (isSameCardInFrame || isSameCardInCooldown) {
                    lastAutoQueuedOracleId = matched.oracleId
                    val canUpgradePrintingInPlace = lastAutoQueuedWasNewItem &&
                        lastAutoQueuedItemId != null &&
                        matched.scryfallId != lastAutoQueuedScryfallId &&
                        printingSpecificity > lastAutoQueuedPrintingSpecificity &&
                        sc.stagedItems.any { it.id == lastAutoQueuedItemId }

                    if (canUpgradePrintingInPlace) {
                        val targetId = lastAutoQueuedItemId
                        val upgradedItems = sc.stagedItems.map { item ->
                            if (item.id == targetId) item.copy(card = matched) else item
                        }
                        lastAutoQueuedScryfallId = matched.scryfallId
                        lastAutoQueuedPrintingSpecificity = printingSpecificity
                        didQueueChange = true
                        state.copy(
                            cardScanner = sc.copy(
                                matchedCard = matched,
                                matchedCardOwnedCount = ownedCount,
                                isCardLockedInFrame = true,
                                isMatching = false,
                                stagedItems = upgradedItems,
                                sessionVersion = sc.sessionVersion + 1,
                                lastAddedLabel = "✓ Edizione rilevata: ${matched.name} (${matched.setCode})",
                            ),
                        )
                    } else {
                        state.copy(
                            cardScanner = sc.copy(
                                matchedCard = sc.matchedCard ?: matched,
                                matchedCardOwnedCount = ownedCount,
                                isCardLockedInFrame = true,
                                isMatching = false,
                            ),
                        )
                    }
                } else {
                    scannerRestoreJob?.cancel()
                    scannerRestoreJob = null
                    hasRestoredScanSessionFromDisk = true
                    val activeFinish = sc.defaultFinish
                    val activeBoard = sc.defaultBoard
                    val currentList = sc.stagedItems
                    val existingIdx = currentList.indexOfFirst {
                        it.card.scryfallId == matched.scryfallId &&
                            it.finish == activeFinish &&
                            it.board == activeBoard
                    }
                    val (updatedItems, itemId, wasNewItem) = if (existingIdx >= 0) {
                        val existing = currentList[existingIdx]
                        Triple(
                            currentList.mapIndexed { idx, item ->
                                if (idx == existingIdx) item.copy(quantity = item.quantity + 1, isSelected = true) else item
                            },
                            existing.id,
                            false,
                        )
                    } else {
                        scannerItemCounter++
                        val newId = "scan-$scannerItemCounter-${matched.scryfallId}"
                        Triple(
                            listOf(
                                ScannedSessionItem(
                                    id = newId,
                                    card = matched,
                                    quantity = 1,
                                    finish = activeFinish,
                                    board = activeBoard,
                                    isSelected = true,
                                ),
                            ) + currentList,
                            newId,
                            true,
                        )
                    }
                    lastAutoQueuedOracleId = matched.oracleId
                    lastAutoQueuedScryfallId = matched.scryfallId
                    lastAutoQueuedItemId = itemId
                    lastAutoQueuedWasNewItem = wasNewItem
                    lastAutoQueuedPrintingSpecificity = printingSpecificity
                    didQueueChange = true
                    state.copy(
                        cardScanner = sc.copy(
                            matchedCard = matched,
                            matchedCardOwnedCount = ownedCount,
                            isCardLockedInFrame = true,
                            isMatching = false,
                            stagedItems = updatedItems,
                            sessionVersion = sc.sessionVersion + 1,
                            lastAddedLabel = "✓ Aggiunta in coda: ${matched.name} (${matched.setCode})",
                        ),
                    )
                }
            } else {
                state.copy(
                    cardScanner = sc.copy(
                        isCardLockedInFrame = false,
                        isMatching = false,
                    ),
                )
            }
        }.cardScanner
        return if (didQueueChange) afterUpdate else null
    }

    fun selectScannedCardPrinting(scryfallId: String) {
        val repo = catalogRepository ?: return
        scannerMatchJob?.cancel()
        scannerMatchJob = scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val detail = repo.getCardDetail(
                scryfallId = scryfallId,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            )
            if (detail != null) {
                lastAutoQueuedOracleId = detail.oracleId
                lastAutoQueuedScryfallId = detail.scryfallId
                lastAutoQueuedPrintingSpecificity = 3
                val activeItemId = lastAutoQueuedItemId
                val afterUpdate = _uiState.updateAndGet { state ->
                    val updatedQueue = if (activeItemId != null) {
                        state.cardScanner.stagedItems.map { item ->
                            if (item.id == activeItemId) item.copy(card = detail) else item
                        }
                    } else {
                        state.cardScanner.stagedItems
                    }
                    state.copy(
                        cardScanner = state.cardScanner.copy(
                            matchedCard = detail,
                            stagedItems = updatedQueue,
                            sessionVersion = state.cardScanner.sessionVersion + 1,
                            lastAddedLabel = tr(
                                "Edizione aggiornata: ${detail.name} (${detail.setCode})",
                                "Printing updated: ${detail.name} (${detail.setCode})",
                            ),
                        ),
                    )
                }.cardScanner
                scanSessionStore?.let { store ->
                    persistScannerItemsBlocking(store, afterUpdate.stagedItems, afterUpdate.sessionVersion)
                }
            }
        }
    }

    /** Saves the currently recognized card into the temporary session queue (does NOT commit to DB yet). */
    fun stageMatchedCardToSession(
        finish: CardFinish = CardFinish.NONFOIL,
        board: DeckBoard = DeckBoard.MAIN,
    ) {
        val card = _uiState.value.cardScanner.matchedCard ?: return
        mutateScannerQueue { scanner ->
            val currentList = scanner.stagedItems
            val existingIdx = currentList.indexOfFirst {
                it.card.scryfallId == card.scryfallId && it.finish == finish && it.board == board
            }
            val updated = if (existingIdx >= 0) {
                currentList.mapIndexed { index, item ->
                    if (index == existingIdx) item.copy(quantity = item.quantity + 1, isSelected = true) else item
                }
            } else {
                scannerItemCounter++
                listOf(
                    ScannedSessionItem(
                        id = "scan-$scannerItemCounter-${card.scryfallId}",
                        card = card,
                        quantity = 1,
                        finish = finish,
                        board = board,
                        isSelected = true,
                    ),
                ) + currentList
            }
            scanner.copy(
                stagedItems = updated,
                lastAddedLabel = tr(
                    "+1 ${card.name} (${card.setCode}) salvata in coda",
                    "+1 ${card.name} (${card.setCode}) added to queue",
                ),
            )
        }
    }

    fun toggleStagedItemSelected(itemId: String) {
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.map { item ->
                    if (item.id == itemId) item.copy(isSelected = !item.isSelected) else item
                },
            )
        }
    }

    fun adjustStagedItemQuantity(itemId: String, delta: Int) {
        mutateScannerQueue { scanner ->
            val updated = scanner.stagedItems.mapNotNull { item ->
                if (item.id != itemId) {
                    item
                } else {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) {
                        if (lastAutoQueuedItemId == itemId) lastAutoQueuedItemId = null
                        null
                    } else {
                        item.copy(quantity = nextQty)
                    }
                }
            }
            scanner.copy(stagedItems = updated)
        }
    }

    fun removeStagedItem(itemId: String) {
        if (lastAutoQueuedItemId == itemId) lastAutoQueuedItemId = null
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.filterNot { it.id == itemId },
            )
        }
    }

    fun toggleStagedItemFinish(itemId: String) {
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.map { item ->
                    if (item.id == itemId) {
                        item.copy(finish = if (item.finish == CardFinish.FOIL) CardFinish.NONFOIL else CardFinish.FOIL)
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun cycleStagedItemBoard(itemId: String) {
        mutateScannerQueue { scanner ->
            scanner.copy(
                stagedItems = scanner.stagedItems.map { item ->
                    if (item.id == itemId) {
                        val next = when (item.board) {
                            DeckBoard.MAIN -> DeckBoard.SIDEBOARD
                            DeckBoard.SIDEBOARD -> DeckBoard.COMMANDER
                            DeckBoard.COMMANDER -> DeckBoard.MAYBEBOARD
                            DeckBoard.MAYBEBOARD, DeckBoard.COMPANION -> DeckBoard.MAIN
                        }
                        item.copy(board = next)
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun changeStagedItemPrinting(itemId: String, scryfallId: String) {
        val repo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            val s = _uiState.value
            val detail = repo.getCardDetail(
                scryfallId = scryfallId,
                store = s.priceStore,
                metric = s.priceMetric,
                displayCurrency = s.displayCurrency,
            ) ?: return@launch
            mutateScannerQueue { scanner ->
                scanner.copy(
                    stagedItems = scanner.stagedItems.map { item ->
                        if (item.id == itemId) item.copy(card = detail) else item
                    },
                )
            }
        }
    }

    fun commitStagedSessionToBinder(binderId: String) {
        val repo = collectionRepository ?: return
        val currentScanner = _uiState.value.cardScanner
        if (currentScanner.isCommitting) return
        val selected = currentScanner.stagedItems.filter { it.isSelected }
        if (selected.isEmpty()) return

        scannerMatchJob?.cancel()
        scannerRestoreJob?.cancel()
        scannerRestoreJob = null
        hasRestoredScanSessionFromDisk = true
        resetScannerTracking(clearCooldown = true)

        val committedIds = selected.map { it.id }.toSet()
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(isCommitting = true)) }
        scope.launch(Dispatchers.IO) {
            var totalCopies = 0
            selected.forEach { item ->
                repo.addToCollection(
                    AddToCollectionRequest(
                        binderId = binderId,
                        scryfallId = item.card.scryfallId,
                        oracleId = item.card.oracleId,
                        quantity = item.quantity,
                        finish = item.finish,
                    ),
                )
                totalCopies += item.quantity
            }
            val s = _uiState.value
            repo.recordDailyValuationSnapshots(s.priceStore, s.priceMetric, s.displayCurrency)
            refreshSelectedCardOwnedCount()
            val binderName = _uiState.value.collectionOverview.binders
                .firstOrNull { it.binder.id == binderId }?.binder?.name ?: tr("Collezione", "Collection")
            val nextVersion = _uiState.value.cardScanner.sessionVersion + 1
            val remaining = _uiState.value.cardScanner.stagedItems.filterNot { it.id in committedIds }
            // Persist/delete scan_session.json BEFORE closing the overlay so even an instant app kill never resurrects committed cards.
            scanSessionStore?.let { store ->
                persistScannerItemsBlocking(store, remaining, nextVersion)
            }
            _uiState.update { state ->
                val finalRemaining = state.cardScanner.stagedItems.filterNot { it.id in committedIds }
                state.copy(
                    cardScanner = state.cardScanner.copy(
                        isOpen = finalRemaining.isNotEmpty(),
                        isReviewOpen = finalRemaining.isNotEmpty(),
                        isCommitting = false,
                        stagedItems = finalRemaining,
                        sessionVersion = maxOf(state.cardScanner.sessionVersion + 1, nextVersion),
                        matchedCard = null,
                        lastAddedLabel = null,
                    ),
                    importStatusBanner = tr(
                        "Caricate $totalCopies carte in $binderName!",
                        "Added $totalCopies cards to $binderName!",
                    ),
                )
            }
        }
    }

    fun commitStagedSessionToDeck(deckId: String) {
        val repo = deckRepository ?: return
        val currentScanner = _uiState.value.cardScanner
        if (currentScanner.isCommitting) return
        val selected = currentScanner.stagedItems.filter { it.isSelected }
        if (selected.isEmpty()) return

        scannerMatchJob?.cancel()
        scannerRestoreJob?.cancel()
        scannerRestoreJob = null
        hasRestoredScanSessionFromDisk = true
        resetScannerTracking(clearCooldown = true)

        val committedIds = selected.map { it.id }.toSet()
        _uiState.update { it.copy(cardScanner = it.cardScanner.copy(isCommitting = true)) }
        scope.launch(Dispatchers.IO) {
            var totalCopies = 0
            selected.forEach { item ->
                repo.addCardToDeck(
                    deckId = deckId,
                    scryfallId = item.card.scryfallId,
                    oracleId = item.card.oracleId,
                    board = item.board,
                    quantity = item.quantity,
                )
                totalCopies += item.quantity
            }
            val deckName = _uiState.value.deckSummaries
                .firstOrNull { it.deck.id == deckId }?.deck?.name ?: tr("Mazzo", "Deck")
            val nextVersion = _uiState.value.cardScanner.sessionVersion + 1
            val remaining = _uiState.value.cardScanner.stagedItems.filterNot { it.id in committedIds }
            // Persist/delete scan_session.json BEFORE closing the overlay so even an instant app kill never resurrects committed cards.
            scanSessionStore?.let { store ->
                persistScannerItemsBlocking(store, remaining, nextVersion)
            }
            _uiState.update { state ->
                val finalRemaining = state.cardScanner.stagedItems.filterNot { it.id in committedIds }
                state.copy(
                    cardScanner = state.cardScanner.copy(
                        isOpen = finalRemaining.isNotEmpty(),
                        isReviewOpen = finalRemaining.isNotEmpty(),
                        isCommitting = false,
                        stagedItems = finalRemaining,
                        sessionVersion = maxOf(state.cardScanner.sessionVersion + 1, nextVersion),
                        matchedCard = null,
                        lastAddedLabel = null,
                    ),
                    importStatusBanner = tr(
                        "Caricate $totalCopies carte nel mazzo $deckName!",
                        "Added $totalCopies cards to deck $deckName!",
                    ),
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Fase 6: Supabase Auth & Multi-Device Cloud Sync
    // -------------------------------------------------------------------------

    fun saveSupabaseConfig(projectUrl: String, publishableKey: String) {
        cloudSyncEngine?.saveSupabaseConfig(projectUrl, publishableKey)
    }

    fun signInCloud(email: String, password: String) {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.signIn(email, password)
            result.onSuccess { msg -> showBannerMessage(msg) }
        }
    }

    fun signUpCloud(email: String, password: String, inviteCode: String = "") {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.signUp(email, password, inviteCode)
            result.onSuccess { msg -> showBannerMessage(msg) }
        }
    }

    fun requestPasswordResetCloud(email: String) {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.requestPasswordReset(email)
            result.onSuccess { msg -> showBannerMessage(msg) }
        }
    }

    fun completePasswordResetCloud(email: String, otpCode: String, newPassword: String) {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.completePasswordResetWithOtp(email, otpCode, newPassword)
            result.onSuccess { msg -> showBannerMessage(msg) }
        }
    }

    fun changePasswordCloud(newPassword: String) {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.changePassword(newPassword)
            result.onSuccess { msg -> showBannerMessage(msg) }
        }
    }

    fun deleteCloudAccount() {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.deleteCloudAccount()
            result.onSuccess { msg -> showBannerMessage(msg) }
        }
    }

    fun completeCloudMigration(choice: LocalMigrationChoice) {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            engine.completeMigration(choice)
            restartPriceSensitiveObservers()
        }
    }

    fun signOutCloud() {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            engine.signOut()
        }
    }

    fun syncCloudNow(forceFullUpload: Boolean = false) {
        val engine = cloudSyncEngine ?: return
        scope.launch(Dispatchers.IO) {
            val result = engine.syncNow(forceFullUpload = forceFullUpload)
            result.onSuccess { summary -> showBannerMessage(summary) }
        }
    }

    private fun scheduleDebouncedCloudSync() {
        val engine = cloudSyncEngine ?: return
        val status = engine.status.value
        if (!status.isSignedIn || status.pendingMigrationPrompt || status.isSyncing) return
        autoCloudSyncJob?.cancel()
        autoCloudSyncJob = scope.launch(Dispatchers.IO) {
            delay(2500L)
            val live = engine.status.value
            if (live.isSignedIn && !live.pendingMigrationPrompt && !live.isSyncing) {
                engine.syncNow(forceFullUpload = false)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Fase 7: Local JSON Backup Export & Restore
    // -------------------------------------------------------------------------

    suspend fun buildLocalBackupJsonExport(): Pair<String, String>? {
        val repo = localBackupRepository ?: return null
        return repo.exportBackup()
    }

    fun prepareLocalBackupRestore(fileName: String, rawJson: String) {
        val parsed = runCatching { LocalBackupCodec.decode(rawJson) }
        parsed.onSuccess { archive ->
            _uiState.update { it.copy(pendingLocalBackupRestore = fileName to archive) }
        }.onFailure { err ->
            showBannerMessage(tr("Errore backup: ${err.message ?: "file JSON non valido"}", "Backup error: ${err.message ?: "invalid JSON file"}"))
        }
    }

    fun dismissPendingLocalBackupRestore() {
        _uiState.update { it.copy(pendingLocalBackupRestore = null) }
    }

    fun confirmLocalBackupRestore(mergeWithExisting: Boolean) {
        val pending = _uiState.value.pendingLocalBackupRestore ?: return
        val repo = localBackupRepository ?: return
        _uiState.update { it.copy(pendingLocalBackupRestore = null, isImportProcessing = true) }
        scope.launch(Dispatchers.IO) {
            val result = repo.restoreBackup(pending.second, mergeWithExisting = mergeWithExisting)
            restartPriceSensitiveObservers()
            _uiState.update {
                it.copy(
                    isImportProcessing = false,
                    importStatusBanner = result.localizedSummary(),
                )
            }
        }
    }
}
