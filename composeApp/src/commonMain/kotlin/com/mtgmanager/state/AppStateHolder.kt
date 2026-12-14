package com.mtgmanager.state

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.model.AppDestination
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogSearchFilter
import com.mtgmanager.core.model.CatalogStats
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.ColorMatchMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.model.SyncConnectionState
import com.mtgmanager.core.sync.BackgroundSyncScheduler
import com.mtgmanager.core.sync.CatalogAndPriceSyncOrchestrator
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
import kotlinx.coroutines.launch

data class AppUiState(
    val currentDestination: AppDestination = AppDestination.CATALOG,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val priceStore: PriceStore = PriceStore.DEFAULT,
    val priceMetric: PriceMetric = PriceMetric.TREND,
    val displayCurrency: Currency = Currency.EUR,
    val syncState: SyncConnectionState = SyncConnectionState.LOCAL_ONLY,
    val legalityAlertCount: Int = 0,
    val catalogFilter: CatalogSearchFilter = CatalogSearchFilter(),
    val isDesktopTableView: Boolean = false,
    val availableSets: List<SetRecord> = emptyList(),
    val selectedCardId: String? = null,
    val isQuickSearchOpen: Boolean = false,
    val autoUpdateWifiOnly: Boolean = true,
    val legalityAlertsEnabled: Boolean = true,
    val catalogStats: CatalogStats = CatalogStats(),
    val catalogSyncProgress: CatalogSyncProgress = CatalogSyncProgress(),
    val catalogResults: List<CatalogCardSummary> = emptyList(),
    val selectedCatalogCardDetail: CatalogCardDetail? = null,
    val pendingOutboxCount: Long = 0L,
) {
    val searchQuery: String
        get() = catalogFilter.query
}

class AppStateHolder(
    private val userSettingsRepository: UserSettingsRepository? = null,
    private val catalogRepository: CatalogRepository? = null,
    private val syncOrchestrator: CatalogAndPriceSyncOrchestrator? = null,
    private val backgroundSyncScheduler: BackgroundSyncScheduler? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var detailJob: Job? = null

    init {
        if (userSettingsRepository != null) {
            scope.launch(Dispatchers.IO) {
                userSettingsRepository.ensureInitialized()
                val initial = userSettingsRepository.getCurrentSettings()
                backgroundSyncScheduler?.triggerStartupCheckIfStale(initial.autoUpdateWifiOnly)
            }

            scope.launch {
                userSettingsRepository.observeSettings().collectLatest { settings ->
                    _uiState.update {
                        it.copy(
                            themeMode = settings.themeMode,
                            priceStore = settings.priceProvider,
                            priceMetric = settings.priceMetric,
                            displayCurrency = settings.displayCurrency,
                            autoUpdateWifiOnly = settings.autoUpdateWifiOnly,
                            legalityAlertsEnabled = settings.legalityAlertsEnabled,
                        )
                    }
                    refreshCatalogResults(debounceMs = 0L)
                    _uiState.value.selectedCardId?.let(::loadCardDetail)
                }
            }

            scope.launch {
                userSettingsRepository.observePendingOutboxCount().collectLatest { count ->
                    _uiState.update { it.copy(pendingOutboxCount = count) }
                }
            }

            scope.launch {
                userSettingsRepository.observeUnreadLegalityAlertsCount().collectLatest { count ->
                    _uiState.update { it.copy(legalityAlertCount = count.toInt()) }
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
                    }
                }
            }
        }
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persistSettings { it.copy(themeMode = mode) }
    }

    fun updatePriceStore(store: PriceStore) {
        val nextCurrency = when (store) {
            PriceStore.CARDHOARDER -> Currency.TIX
            PriceStore.CARDMARKET -> Currency.EUR
            PriceStore.TCGPLAYER, PriceStore.CARD_KINGDOM -> Currency.USD
        }
        _uiState.update {
            it.copy(
                priceStore = store,
                displayCurrency = nextCurrency,
            )
        }
        persistSettings { it.copy(priceProvider = store, displayCurrency = nextCurrency) }
        refreshCatalogResults(debounceMs = 0L)
        _uiState.value.selectedCardId?.let(::loadCardDetail)
    }

    fun updateDisplayCurrency(currency: Currency) {
        _uiState.update { it.copy(displayCurrency = currency) }
        persistSettings { it.copy(displayCurrency = currency) }
        refreshCatalogResults(debounceMs = 0L)
        _uiState.value.selectedCardId?.let(::loadCardDetail)
    }

    fun updatePriceMetric(metric: PriceMetric) {
        _uiState.update { it.copy(priceMetric = metric) }
        persistSettings { it.copy(priceMetric = metric) }
        refreshCatalogResults(debounceMs = 0L)
        _uiState.value.selectedCardId?.let(::loadCardDetail)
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
        val currentQuery = _uiState.value.catalogFilter.query
        _uiState.update { it.copy(catalogFilter = CatalogSearchFilter(query = currentQuery)) }
        refreshCatalogResults(debounceMs = 0L)
    }

    fun toggleDesktopTableView(enabled: Boolean) {
        _uiState.update { it.copy(isDesktopTableView = enabled) }
    }

    fun selectCard(cardId: String?) {
        _uiState.update { it.copy(selectedCardId = cardId) }
        if (cardId != null) {
            loadCardDetail(cardId)
        } else {
            _uiState.update { it.copy(selectedCatalogCardDetail = null) }
        }
    }

    fun setQuickSearchOpen(open: Boolean) {
        _uiState.update { it.copy(isQuickSearchOpen = open) }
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
        val orchestrator = syncOrchestrator ?: return
        scope.launch(Dispatchers.IO) {
            orchestrator.syncAll(forceRefresh = forceRefresh)
        }
    }

    fun syncPricesOnly(forceRefresh: Boolean = false) {
        val orchestrator = syncOrchestrator ?: return
        scope.launch(Dispatchers.IO) {
            orchestrator.syncPricesAndFxOnly(forceRefresh = forceRefresh)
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

    private fun loadAvailableSets() {
        val repo = catalogRepository ?: return
        scope.launch(Dispatchers.IO) {
            val sets = repo.getAllSets()
            _uiState.update { it.copy(availableSets = sets) }
        }
    }

    private fun refreshCatalogResults(debounceMs: Long) {
        val repo = catalogRepository ?: return
        searchJob?.cancel()
        searchJob = scope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) delay(debounceMs)
            val snapshot = _uiState.value
            if (snapshot.catalogStats.cardCount == 0L) return@launch
            val results = repo.searchCards(
                filter = snapshot.catalogFilter,
                store = snapshot.priceStore,
                metric = snapshot.priceMetric,
                displayCurrency = snapshot.displayCurrency,
                limit = 150L,
            )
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
            _uiState.update { it.copy(selectedCatalogCardDetail = detail) }
        }
    }
}
