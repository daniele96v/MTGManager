package com.mtgmanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToPhotos
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil3.compose.setSingletonImageLoaderFactory
import com.mtgmanager.core.model.AppDestination
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DesktopDragMode
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.LocalMigrationChoice
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.ResolvedAppLanguage
import com.mtgmanager.core.model.SavedCardViewMode
import com.mtgmanager.core.model.SavedGridSize
import com.mtgmanager.core.model.WebCardDropZoneResolver
import com.mtgmanager.core.ui.components.CardDisplayMode
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.adaptive.AdaptiveAppScaffold
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgManagerTheme
import com.mtgmanager.images.buildMtgImageLoader
import com.mtgmanager.platform.getPlatformInfo
import com.mtgmanager.platform.pickBackupJsonFile
import com.mtgmanager.platform.rememberClipboardCopier
import com.mtgmanager.platform.rememberNotificationPermissionRequester
import com.mtgmanager.platform.saveExportTextFile
import com.mtgmanager.preview.Fase1PreviewCards
import com.mtgmanager.screens.AddToDeckDialog
import com.mtgmanager.screens.BracketsReferenceScreen
import com.mtgmanager.screens.BuildCollectionDeckDialog
import com.mtgmanager.screens.CardInspectorOverlayDialog
import com.mtgmanager.screens.CardScannerOverlay
import com.mtgmanager.screens.CatalogScreen
import com.mtgmanager.screens.CollectionDeckReconcileDialog
import com.mtgmanager.screens.CollectionScreen
import com.mtgmanager.screens.DecksScreen
import com.mtgmanager.screens.DisassembleCollectionDeckDialog
import com.mtgmanager.screens.HomeScreen
import com.mtgmanager.screens.ImportConfirmationDialog
import com.mtgmanager.platform.PlatformBackHandler
import com.mtgmanager.screens.ManualImportInputDialog
import com.mtgmanager.screens.SettingsSkeletonScreen
import com.mtgmanager.screens.WebCardDropDestinationDialog
import com.mtgmanager.state.AppStateHolder
import com.mtgmanager.state.CardInspectorNavItem
import com.mtgmanager.state.CardInspectorOrigin
import com.mtgmanager.state.ScannerTargetMode

@Composable
fun MtgManagerApp(
    stateHolder: AppStateHolder = remember { AppStateHolder() },
) {
    // Configure Coil 3 persistent disk cache + Scryfall User-Agent once across Android & Desktop
    setSingletonImageLoaderFactory { context -> buildMtgImageLoader(context) }

    val uiState by stateHolder.uiState.collectAsState()
    val platformInfo = remember { getPlatformInfo() }
    val uiScope = rememberCoroutineScope()
    val copyToClipboard = rememberClipboardCopier()
    val requestNotificationsThenRun = rememberNotificationPermissionRequester()
    val copyCardName: (String) -> Unit = { name ->
        copyToClipboard(name)
        val copiedPrefix = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
            "Copied"
        } else {
            "Copiato"
        }
        stateHolder.showBannerMessage("$copiedPrefix: $name")
    }

    MtgManagerTheme(
        themeMode = uiState.themeMode,
        accentColor = uiState.accentColor,
        language = uiState.appLanguage.resolve(),
    ) {
        // Root Android Back fallback: when on a secondary tab with no inner detail open, return to Home before exiting.
        PlatformBackHandler(enabled = uiState.currentDestination != AppDestination.HOME) {
            stateHolder.selectDestination(AppDestination.HOME)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AdaptiveAppScaffold(
                currentDestination = uiState.currentDestination,
                onDestinationSelected = stateHolder::selectDestination,
                onDestinationReselected = stateHolder::onDestinationReselected,
                legalityAlertCount = if (uiState.legalityAlertsEnabled) uiState.legalityAlertCount else 0,
                syncState = uiState.syncState,
                activeStore = uiState.priceStore,
                activeCurrency = uiState.displayCurrency,
                shortcutHint = platformInfo.quickSearchShortcutHint,
                onQuickSearchClick = { stateHolder.setQuickSearchOpen(true) },
            ) {
                when (uiState.currentDestination) {
                    AppDestination.HOME -> HomeScreen(
                        catalogStats = uiState.catalogStats,
                        syncProgress = uiState.catalogSyncProgress,
                        appUpdate = uiState.appUpdate,
                        recentSets = uiState.homeRecentSets,
                        featuredSet = uiState.homeFeaturedSet,
                        featuredCards = uiState.homeFeaturedCards,
                        deckSummaries = uiState.deckSummaries,
                        collectionOverview = uiState.collectionOverview,
                        hasCameraScanner = platformInfo.hasCameraScanner,
                        onSearchSubmit = stateHolder::searchFromHome,
                        onBrowseSet = stateHolder::browseSet,
                        onOpenCard = stateHolder::openHomeCardInCatalog,
                        onOpenDeck = stateHolder::openHomeDeck,
                        onNavigateToCatalog = { stateHolder.selectDestination(AppDestination.CATALOG) },
                        onNavigateToCollection = { stateHolder.selectDestination(AppDestination.COLLECTION) },
                        onNavigateToDecks = { stateHolder.selectDestination(AppDestination.DECKS) },
                        onOpenImport = { stateHolder.setManualImportOpen(true) },
                        onOpenScanner = { stateHolder.openCardScanner(ScannerTargetMode.COLLECTION) },
                        onDownloadCatalog = {
                            requestNotificationsThenRun { stateHolder.syncCatalogAndPrices(forceRefresh = false) }
                        },
                        onOpenAppUpdate = { stateHolder.selectDestination(AppDestination.SETTINGS) },
                    )

                    AppDestination.CATALOG -> CatalogScreen(
                        filter = uiState.catalogFilter,
                        isDesktopTableView = uiState.isDesktopTableView,
                        availableSets = uiState.availableSets,
                        selectedCardId = uiState.selectedCardId,
                        activeStore = uiState.priceStore,
                        priceMetric = uiState.priceMetric,
                        displayCurrency = uiState.displayCurrency,
                        catalogStats = uiState.catalogStats,
                        syncProgress = uiState.catalogSyncProgress,
                        dbCards = uiState.catalogResults,
                        selectedDbDetail = uiState.selectedCatalogCardDetail,
                        selectedCardOwnedCount = uiState.selectedCardOwnedCount,
                        binders = uiState.collectionOverview.binders,
                        decks = uiState.deckSummaries,
                        onSearchQueryChange = stateHolder::updateSearchQuery,
                        onToggleColor = stateHolder::toggleColorFilter,
                        onToggleColorless = stateHolder::toggleColorlessFilter,
                        onFilterApply = { updated -> stateHolder.updateCatalogFilter { updated } },
                        onResetFilters = stateHolder::resetCatalogFilters,
                        onToggleTableView = stateHolder::toggleDesktopTableView,
                        onCardSelected = stateHolder::selectCard,
                        onDownloadCatalogClick = {
                            requestNotificationsThenRun { stateHolder.syncCatalogAndPrices(forceRefresh = false) }
                        },
                        onAddToCollection = stateHolder::addToCollection,
                        onAddToDeck = { deckId, scryfallId, oracleId, board, qty, tag ->
                            stateHolder.addCardToDeck(
                                deckId = deckId,
                                scryfallId = scryfallId,
                                oracleId = oracleId,
                                board = board,
                                quantity = qty,
                                categoryTag = tag,
                            )
                        },
                        onCopyCardName = copyCardName,
                        onBrowseSet = stateHolder::browseSet,
                        onBrowseArtist = stateHolder::browseArtist,
                        hasCameraScanner = platformInfo.hasCameraScanner,
                        onOpenScanner = { stateHolder.openCardScanner(ScannerTargetMode.COLLECTION) },
                        displayMode = uiState.uiViewPrefs.catalogViewMode.toCardDisplayMode(),
                        gridSize = uiState.uiViewPrefs.catalogGridSize.toCardGridSize(),
                        onDisplayModeChange = { mode -> stateHolder.updateCatalogViewPrefs(mode = mode.toSavedCardViewMode()) },
                        onGridSizeChange = { size -> stateHolder.updateCatalogViewPrefs(gridSize = size.toSavedGridSize()) },
                    )

                    AppDestination.COLLECTION -> CollectionScreen(
                        overview = uiState.collectionOverview,
                        selectedBinderId = uiState.selectedBinderId,
                        smartShoppingOverview = uiState.smartShoppingOverview,
                        selectedSmartBinder = uiState.selectedSmartBinder,
                        onSelectSmartBinder = stateHolder::selectSmartBinder,
                        onQuickAddShoppingItem = stateHolder::quickAddShoppingItemToCollection,
                        onCopySmartShoppingTxt = { type, deckFilterId ->
                            val export = stateHolder.buildSmartShoppingListTxt(type, deckFilterId)
                            if (export != null) {
                                copyToClipboard(export.second)
                                val msg = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                    "Shopping list copied: ${export.first}"
                                } else {
                                    "Lista acquisti copiata: ${export.first}"
                                }
                                stateHolder.showBannerMessage(msg)
                            }
                        },
                        onExportSmartShoppingTxt = { type, deckFilterId ->
                            val export = stateHolder.buildSmartShoppingListTxt(type, deckFilterId)
                            if (export != null) {
                                uiScope.launch {
                                    val savedPath = saveExportTextFile(export.first, export.second)
                                    if (savedPath != null) {
                                        val prefix = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                            "Exported TXT"
                                        } else {
                                            "Esportato TXT"
                                        }
                                        stateHolder.showBannerMessage("$prefix: $savedPath")
                                    }
                                }
                            }
                        },
                        onInspectPreviewCard = stateHolder::openPreviewCardInspector,
                        binderEntries = uiState.selectedBinderEntries,
                        totalValuationHistory = uiState.totalValuationHistory,
                        valuationHistory = uiState.valuationHistory,
                        activeStore = uiState.priceStore,
                        displayCurrency = uiState.displayCurrency,
                        onSelectBinder = stateHolder::selectBinder,
                        onSaveBinder = stateHolder::createOrUpdateBinder,
                        onDeleteBinder = stateHolder::deleteBinder,
                        onAdjustQuantity = stateHolder::adjustCollectionQuantity,
                        onUpdateEntry = stateHolder::updateCollectionEntry,
                        onMoveEntryToBinder = stateHolder::moveCollectionEntryToBinder,
                        onDeleteEntry = stateHolder::deleteCollectionEntry,
                        onOpenLinkedDeck = stateHolder::openLinkedDeckFromBinder,
                        onOpenDeckReconcile = stateHolder::openCollectionDeckDiff,
                        onOpenDeckDisassemble = stateHolder::openDisassembleCollectionDeck,
                        onOpenImport = { stateHolder.setManualImportOpen(true) },
                        onExportSelectedBinder = {
                            val export = stateHolder.buildSelectedBinderCsvExport()
                            if (export != null) {
                                uiScope.launch {
                                    val savedPath = saveExportTextFile(export.first, export.second)
                                    if (savedPath != null) {
                                        val prefix = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                            "Exported CSV"
                                        } else {
                                            "Esportato CSV"
                                        }
                                        stateHolder.showBannerMessage("$prefix: $savedPath")
                                    }
                                }
                            }
                        },
                        onNavigateToCatalog = { stateHolder.selectDestination(AppDestination.CATALOG) },
                        onInspectCollectionCard = stateHolder::openCollectionCardInspector,
                        onInspectCardList = stateHolder::openCardInspectorFromList,
                        onCopyCardName = copyCardName,
                        quickAddQuery = uiState.collectionQuickAddQuery,
                        quickAddResults = uiState.collectionQuickAddResults,
                        onQuickAddQueryChange = stateHolder::updateCollectionQuickAddQuery,
                        onQuickAddCard = stateHolder::quickAddCardToBinder,
                        onAddToCollectionDetailed = stateHolder::addToCollection,
                        hasCameraScanner = platformInfo.hasCameraScanner,
                        onOpenScanner = { stateHolder.openCardScanner(ScannerTargetMode.COLLECTION) },
                        isGridView = uiState.uiViewPrefs.collectionViewMode == SavedCardViewMode.GRID,
                        gridSize = uiState.uiViewPrefs.collectionGridSize.toCardGridSize(),
                        onToggleGridView = { isGrid ->
                            stateHolder.updateCollectionViewPrefs(
                                mode = if (isGrid) SavedCardViewMode.GRID else SavedCardViewMode.LIST,
                            )
                        },
                        onGridSizeChange = { size ->
                            stateHolder.updateCollectionViewPrefs(gridSize = size.toSavedGridSize())
                        },
                    )

                    AppDestination.DECKS -> DecksScreen(
                        deckSummaries = uiState.deckSummaries,
                        selectedDeckId = uiState.selectedDeckId,
                        selectedDeckCards = uiState.selectedDeckCards,
                        legalityAlerts = if (uiState.legalityAlertsEnabled) uiState.legalityAlerts else emptyList(),
                        activeStore = uiState.priceStore,
                        displayCurrency = uiState.displayCurrency,
                        deckCardSearchQuery = uiState.deckCardSearchQuery,
                        deckCardSearchResults = uiState.deckCardSearchResults,
                        deckCardSearchScope = uiState.deckCardSearchScope,
                        deckSearchOnlyLegal = uiState.deckSearchOnlyLegal,
                        deckSearchMatchColorIdentity = uiState.deckSearchMatchColorIdentity,
                        deckCardSearchHits = uiState.deckCardSearchHits,
                        onDeckCardSearchScopeChange = stateHolder::updateDeckCardSearchScope,
                        onToggleDeckSearchOnlyLegal = stateHolder::toggleDeckSearchOnlyLegal,
                        onToggleDeckSearchMatchColorIdentity = stateHolder::toggleDeckSearchMatchColorIdentity,
                        onCommanderSearchChange = { query -> stateHolder.updateDeckCardSearchQuery(query, forCommanderPicker = true) },
                        deckBracketAnalyses = uiState.deckBracketAnalyses,
                        deckAnalysisLoadingIds = uiState.deckAnalysisLoadingIds,
                        onRefreshDeckBracketAndCombos = stateHolder::refreshSelectedDeckBracketAndCombos,
                        lastLegalitySyncAt = uiState.catalogStats.lastLegalitySyncAt,
                        edhrecCommanderProfiles = uiState.edhrecCommanderProfiles,
                        edhrecRecommendationsByDeck = uiState.edhrecRecommendationsByDeck,
                        edhrecLoadingIds = uiState.edhrecLoadingIds,
                        autoOpenEdhrecForDeckId = uiState.autoOpenEdhrecForDeckId,
                        onConsumeAutoOpenEdhrec = stateHolder::consumeAutoOpenEdhrecForDeck,
                        onRefreshEdhrecProfile = stateHolder::refreshSelectedDeckEdhrecProfile,
                        onSelectDeck = stateHolder::selectDeck,
                        onSaveDeck = stateHolder::createOrUpdateDeck,
                        onDuplicateDeck = stateHolder::duplicateDeck,
                        onUpdateDeckCover = stateHolder::updateDeckCover,
                        onCopyDeckListTxt = { deckId ->
                            uiScope.launch {
                                val exported = stateHolder.buildDeckTxtForClipboard(deckId)
                                if (exported != null) {
                                    copyToClipboard(exported.second)
                                    val msg = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                        "Decklist copied to clipboard: ${exported.first}"
                                    } else {
                                        "Lista copiata negli appunti: ${exported.first}"
                                    }
                                    stateHolder.showBannerMessage(msg)
                                } else {
                                    val msg = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                        "This deck is empty: nothing to copy."
                                    } else {
                                        "Questo mazzo è vuoto: nessuna carta da copiare."
                                    }
                                    stateHolder.showBannerMessage(msg)
                                }
                            }
                        },
                        onDeleteDeck = stateHolder::deleteDeck,
                        onAddCardToDeck = { deckId, scryfallId, oracleId, board ->
                            stateHolder.addCardToDeck(deckId, scryfallId, oracleId, board)
                        },
                        onAdjustDeckCardQty = stateHolder::adjustDeckCardQuantity,
                        onMoveDeckCardBoard = stateHolder::moveDeckCardBoard,
                        onDeckCardSearchChange = stateHolder::updateDeckCardSearchQuery,
                        onCheckLegalityNow = stateHolder::checkDecksLegalityNow,
                        onDismissAlert = stateHolder::dismissLegalityAlert,
                        onDismissAllAlerts = stateHolder::dismissAllLegalityAlerts,
                        onOpenImport = { stateHolder.setManualImportOpen(true) },
                        onExportSelectedDeck = {
                            val export = stateHolder.buildSelectedDeckTxtExport()
                            if (export != null) {
                                uiScope.launch {
                                    val savedPath = saveExportTextFile(export.first, export.second)
                                    if (savedPath != null) {
                                        val prefix = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                            "Deck exported"
                                        } else {
                                            "Mazzo esportato"
                                        }
                                        stateHolder.showBannerMessage("$prefix: $savedPath")
                                    }
                                }
                            }
                        },
                        onInspectDeckCard = stateHolder::openDeckCardInspector,
                        onInspectPreviewCard = stateHolder::openPreviewCardInspector,
                        onInspectPreviewCardByName = stateHolder::openPreviewCardInspectorByName,
                        onInspectCardList = stateHolder::openCardInspectorFromList,
                        onCopyCardName = copyCardName,
                        onCopyRule0Summary = { summary ->
                            copyToClipboard(summary)
                            val msg = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                "Report copied to clipboard!"
                            } else {
                                "Report copiato negli appunti!"
                            }
                            stateHolder.showBannerMessage(msg)
                        },
                        onOpenBuildCollectionDeck = stateHolder::openBuildCollectionDeckPlan,
                        onOpenReconcileCollectionDeck = stateHolder::openCollectionDeckDiff,
                        onOpenDisassembleCollectionDeck = { stateHolder.openDisassembleCollectionDeck(it, deleteDeckAfter = false) },
                        onOpenDisassembleAndDeleteDeck = { stateHolder.openDisassembleCollectionDeck(it, deleteDeckAfter = true) },
                        onOpenLinkedDeckBinder = stateHolder::openLinkedDeckBinder,
                        regularBinders = uiState.collectionOverview.binders.filter { it.binder.isRegularBinder },
                        onAddMissingDeckCardsToCollection = stateHolder::addMissingDeckCardsToCollection,
                        onOpenSmartShoppingBinder = stateHolder::openSmartShoppingBinder,
                        hasCameraScanner = platformInfo.hasCameraScanner,
                        onOpenScanner = { stateHolder.openCardScanner(ScannerTargetMode.DECK) },
                        displayMode = uiState.uiViewPrefs.deckViewMode.toCardDisplayMode(),
                        gridSize = uiState.uiViewPrefs.deckGridSize.toCardGridSize(),
                        onDisplayModeChange = { mode ->
                            stateHolder.updateDeckViewPrefs(mode = mode.toSavedCardViewMode())
                        },
                        onGridSizeChange = { size ->
                            stateHolder.updateDeckViewPrefs(gridSize = size.toSavedGridSize())
                        },
                    )

                    AppDestination.BRACKETS -> BracketsReferenceScreen(
                        snapshot = uiState.bracketReference,
                        isLoading = uiState.isBracketReferenceLoading,
                        lastLegalitySyncAt = uiState.catalogStats.lastLegalitySyncAt,
                        onRefreshLive = { stateHolder.refreshBracketReference(showToastOnComplete = true) },
                        onRefreshLegality = {
                            requestNotificationsThenRun { stateHolder.syncLegalitiesOnly(forceRefresh = true) }
                        },
                        onInspectCard = stateHolder::openPreviewCardInspectorByName,
                        onInspectCardList = stateHolder::openCardInspectorFromList,
                        onCopyCardName = copyCardName,
                    )

                    AppDestination.SETTINGS -> SettingsSkeletonScreen(
                        uiState = uiState,
                        platformInfo = platformInfo,
                        onThemeModeSelected = stateHolder::updateThemeMode,
                        onAccentColorSelected = stateHolder::updateAccentColor,
                        onLanguageSelected = stateHolder::updateAppLanguage,
                        onPriceStoreSelected = stateHolder::updatePriceStore,
                        onCurrencySelected = stateHolder::updateDisplayCurrency,
                        onPriceMetricSelected = stateHolder::updatePriceMetric,
                        onWifiOnlyChanged = stateHolder::toggleWifiOnly,
                        onLegalityAlertsChanged = stateHolder::toggleLegalityAlerts,
                        onSyncAllClick = {
                            requestNotificationsThenRun { stateHolder.syncCatalogAndPrices(forceRefresh = false) }
                        },
                        onSyncPricesOnlyClick = {
                            requestNotificationsThenRun { stateHolder.syncPricesOnly(forceRefresh = false) }
                        },
                        onSyncLegalitiesOnlyClick = {
                            requestNotificationsThenRun { stateHolder.syncLegalitiesOnly(forceRefresh = true) }
                        },
                        onCancelSyncClick = stateHolder::cancelCatalogSync,
                        onSaveSupabaseConfig = stateHolder::saveSupabaseConfig,
                        onSignInCloud = stateHolder::signInCloud,
                        onSignUpCloud = stateHolder::signUpCloud,
                        onRequestPasswordReset = stateHolder::requestPasswordResetCloud,
                        onCompletePasswordReset = stateHolder::completePasswordResetCloud,
                        onChangePassword = stateHolder::changePasswordCloud,
                        onDeleteCloudAccount = stateHolder::deleteCloudAccount,
                        onSignOutCloud = stateHolder::signOutCloud,
                        onSyncCloudNow = stateHolder::syncCloudNow,
                        onExportLocalBackup = {
                            uiScope.launch {
                                val export = stateHolder.buildLocalBackupJsonExport()
                                if (export != null) {
                                    val saved = saveExportTextFile(export.first, export.second)
                                    if (saved != null) {
                                        val prefix = if (uiState.appLanguage.resolve() == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                            "Backup saved"
                                        } else {
                                            "Backup salvato"
                                        }
                                        stateHolder.showBannerMessage("$prefix: $saved")
                                    }
                                }
                            }
                        },
                        onRestoreLocalBackup = {
                            uiScope.launch {
                                val picked = pickBackupJsonFile()
                                if (picked != null) {
                                    stateHolder.prepareLocalBackupRestore(picked.fileName, picked.content)
                                }
                            }
                        },
                        onCheckForUpdatesClick = { stateHolder.checkForAppUpdates(silent = false) },
                    )
                }
            }

            // Desktop Drag & Drop Overlay (Files & Web Cards from EDHREC / Browser)
            when (uiState.desktopDragMode) {
                DesktopDragMode.NONE -> Unit

                DesktopDragMode.FILE_IMPORT -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(32.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.UploadFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp),
                                )
                                Text(
                                    text = t("Rilascia qui il file .txt o .csv", "Drop .txt or .csv file here"),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = t(
                                        "Riconoscimento automatico di mazzi (Arena/Moxfield/Archidekt) e raccoglitori (CSV).",
                                        "Automatic detection of decklists (Arena/Moxfield/Archidekt) and binders (Collection CSV).",
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                DesktopDragMode.WEB_CARD -> {
                    val openDeck = if (uiState.currentDestination == AppDestination.DECKS && uiState.selectedDeckId != null) {
                        uiState.deckSummaries.firstOrNull { it.deck.id == uiState.selectedDeckId }
                    } else {
                        null
                    }
                    if (openDeck != null) {
                        val supportsCommander = openDeck.deck.format.usesCommander
                        val hovered = uiState.hoveredDropBoard
                        val bottomBoards = if (supportsCommander) {
                            listOf(DeckBoard.MAYBEBOARD, DeckBoard.SIDEBOARD, DeckBoard.COMMANDER)
                        } else {
                            listOf(DeckBoard.MAYBEBOARD, DeckBoard.SIDEBOARD)
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(18.dp),
                        ) {
                            val mainActive = hovered == DeckBoard.MAIN
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (mainActive) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                                },
                                border = BorderStroke(
                                    width = if (mainActive) 3.dp else 1.5.dp,
                                    color = if (mainActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(WebCardDropZoneResolver.MAIN_ZONE_HEIGHT_FRACTION),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Style,
                                        contentDescription = null,
                                        tint = if (mainActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(52.dp),
                                    )
                                    Text(
                                        text = t("Mazzo Principale", "Main Deck"),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = if (mainActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = t(
                                            "Rilascia qui per aggiungere +1 a \"${openDeck.deck.name}\"",
                                            "Drop here to add +1 to \"${openDeck.deck.name}\"",
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (mainActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f - WebCardDropZoneResolver.MAIN_ZONE_HEIGHT_FRACTION),
                            ) {
                                bottomBoards.forEach { board ->
                                    val isActive = hovered == board
                                    val zoneIcon = when (board) {
                                        DeckBoard.MAYBEBOARD -> Icons.Outlined.BookmarkBorder
                                        DeckBoard.SIDEBOARD -> Icons.Outlined.SwapHoriz
                                        DeckBoard.COMMANDER -> Icons.Outlined.Shield
                                        else -> Icons.Outlined.Style
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                                        },
                                        border = BorderStroke(
                                            width = if (isActive) 3.dp else 1.5.dp,
                                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                            modifier = Modifier.fillMaxSize().padding(16.dp),
                                        ) {
                                            Icon(
                                                imageVector = zoneIcon,
                                                contentDescription = null,
                                                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(34.dp),
                                            )
                                            Text(
                                                text = board.localizedLabel(currentAppLanguage()),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(32.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddToPhotos,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        text = t("Rilascia la carta dal browser", "Drop card from browser"),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = t(
                                            "Scegli se aggiungerla a un Mazzo o alla Collezione.",
                                            "Choose whether to add it to a Deck or Collection.",
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Import processing indicator
            if (uiState.isImportProcessing) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(20.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text(
                                t(
                                    "Analisi e corrispondenza carte nel catalogo offline…",
                                    "Parsing and matching cards against the offline catalog…",
                                ),
                            )
                        }
                    }
                }
            }

            // Status toast banner (auto-dismisses after a few seconds; X still closes immediately)
            LaunchedEffect(uiState.importStatusBanner) {
                val msg = uiState.importStatusBanner ?: return@LaunchedEffect
                val durationMs = when {
                    msg.length > 80 -> 6500L
                    msg.startsWith("Errore", ignoreCase = true) ||
                        msg.startsWith("Error", ignoreCase = true) -> 5500L
                    else -> 3200L
                }
                delay(durationMs)
                if (uiState.importStatusBanner == msg) {
                    stateHolder.clearImportStatusBanner()
                }
            }

            uiState.importStatusBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(20.dp)
                        .widthIn(max = 560.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        IconButton(onClick = stateHolder::clearImportStatusBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Chiudi", "Close"), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Full-screen Android Camera Card Scanner Overlay + Staging Session Review
            if (uiState.cardScanner.isOpen) {
                CardScannerOverlay(
                    scannerState = uiState.cardScanner,
                    catalogCardCount = uiState.catalogStats.cardCount,
                    availableSets = uiState.availableSets,
                    binders = uiState.collectionOverview.binders,
                    selectedBinderId = uiState.selectedBinderId,
                    decks = uiState.deckSummaries,
                    selectedDeckId = uiState.selectedDeckId,
                    activeStore = uiState.priceStore,
                    priceMetric = uiState.priceMetric,
                    displayCurrency = uiState.displayCurrency,
                    eurToUsdRate = uiState.catalogStats.eurToUsdRate,
                    onCandidateDetected = stateHolder::onScannerCandidateDetected,
                    onFrameEmpty = stateHolder::onScannerFrameEmpty,
                    onTogglePause = stateHolder::setScannerPaused,
                    onSetReviewOpen = stateHolder::setScannerReviewOpen,
                    onTargetModeChange = stateHolder::setScannerTargetMode,
                    onDefaultFinishChange = stateHolder::setScannerDefaultFinish,
                    onDefaultBoardChange = stateHolder::setScannerDefaultBoard,
                    onToggleSound = stateHolder::toggleScannerSound,
                    onToggleLockedSet = stateHolder::toggleScannerLockedSet,
                    onClearLockedSets = stateHolder::clearScannerLockedSets,
                    onRescanLockedCard = stateHolder::rescanLockedCardBackToBack,
                    onSelectMatchedPrinting = stateHolder::selectScannedCardPrinting,
                    onClearMatch = stateHolder::clearScannedCard,
                    onStageMatchedCard = stateHolder::stageMatchedCardToSession,
                    onToggleStagedSelected = stateHolder::toggleStagedItemSelected,
                    onSelectAllStaged = stateHolder::selectAllStagedItems,
                    onBulkUpdateStagedFinish = stateHolder::bulkUpdateStagedFinish,
                    onBulkUpdateStagedBoard = stateHolder::bulkUpdateStagedBoard,
                    onAdjustStagedQuantity = stateHolder::adjustStagedItemQuantity,
                    onRemoveStagedItem = stateHolder::removeStagedItem,
                    onToggleStagedFinish = stateHolder::toggleStagedItemFinish,
                    onCycleStagedBoard = stateHolder::cycleStagedItemBoard,
                    onChangeStagedPrinting = stateHolder::changeStagedItemPrinting,
                    onCommitToBinder = stateHolder::commitStagedSessionToBinder,
                    onCommitToDeck = stateHolder::commitStagedSessionToDeck,
                    onKeepInMemoryAndClose = stateHolder::keepScannerSessionInMemoryAndClose,
                    onDiscardSessionAndClose = stateHolder::discardScannerSessionAndClose,
                    onDownloadCatalogClick = {
                        requestNotificationsThenRun { stateHolder.syncCatalogAndPrices(forceRefresh = false) }
                    },
                )
            }
        }

        if (uiState.isManualImportOpen) {
            ManualImportInputDialog(
                isDesktop = platformInfo.isDesktop,
                onSubmitText = stateHolder::prepareImportFromText,
                onSubmitUrl = stateHolder::importDeckFromUrl,
                onDismiss = { stateHolder.setManualImportOpen(false) },
            )
        }

        uiState.pendingImportReport?.let { report ->
            ImportConfirmationDialog(
                report = report,
                currentDestination = uiState.currentDestination,
                binders = uiState.collectionOverview.binders,
                selectedBinderId = uiState.selectedBinderId,
                decks = uiState.deckSummaries,
                selectedDeckId = uiState.selectedDeckId,
                onConfirmToBinder = stateHolder::confirmImportToBinder,
                onConfirmToDeck = stateHolder::confirmImportToDeck,
                onDismiss = stateHolder::dismissPendingImport,
            )
        }

        uiState.cardInspector?.let { inspector ->
            val liveDeckView = if (inspector.origin == CardInspectorOrigin.DECK_CARD) {
                uiState.selectedDeckCards.firstOrNull { it.entry.id == inspector.entryId }
            } else {
                null
            }
            val liveDeckEntry = liveDeckView?.entry
            val liveCollectionEntry = if (inspector.origin == CardInspectorOrigin.COLLECTION_ENTRY) {
                uiState.selectedBinderEntries.firstOrNull { it.entry.id == inspector.entryId }?.entry
            } else {
                null
            }
            CardInspectorOverlayDialog(
                card = inspector.detail,
                isLoading = inspector.isLoading,
                deckCardEntry = liveDeckEntry,
                deckCardView = liveDeckView,
                isCurrentDeckCover = liveDeckView != null && uiState.deckSummaries
                    .firstOrNull { it.deck.id == liveDeckView.entry.deckId }
                    ?.deck?.coverScryfallId == inspector.detail?.scryfallId,
                onSetAsDeckCover = if (liveDeckView != null && inspector.detail != null) {
                    { stateHolder.updateDeckCover(liveDeckView.entry.deckId, inspector.detail.scryfallId) }
                } else {
                    null
                },
                onQuickAddDeckCardToCollection = liveDeckView?.let { dv ->
                    {
                        val targetBinder = uiState.collectionOverview.binders
                            .firstOrNull { it.binder.type == com.mtgmanager.core.model.BinderType.COLLECTION }
                            ?.binder
                            ?: uiState.collectionOverview.binders.firstOrNull { it.binder.isRegularBinder }?.binder
                        if (targetBinder != null) {
                            stateHolder.addToCollection(
                                com.mtgmanager.core.model.AddToCollectionRequest(
                                    binderId = targetBinder.id,
                                    scryfallId = dv.entry.scryfallId,
                                    oracleId = dv.entry.oracleId,
                                    quantity = 1,
                                    finish = dv.entry.finish,
                                ),
                            )
                            stateHolder.showBannerMessage("+1x ${dv.cardName} → ${targetBinder.name}")
                        }
                    }
                },
                collectionEntry = liveCollectionEntry,
                activeStore = uiState.priceStore,
                priceMetric = uiState.priceMetric,
                displayCurrency = uiState.displayCurrency,
                eurToUsdRate = uiState.catalogStats.eurToUsdRate,
                onSelectPrinting = stateHolder::changeInspectedCardPrinting,
                onBrowseSet = stateHolder::browseSet,
                onBrowseArtist = stateHolder::browseArtist,
                onCopyCardName = copyCardName,
                onAdjustQuantity = { delta ->
                    when (inspector.origin) {
                        CardInspectorOrigin.DECK_CARD -> {
                            val shouldClose = delta < 0 && (liveDeckEntry?.realQuantity ?: 0) <= 1 && (liveDeckEntry?.effectiveProxyQuantity ?: 0) == 0
                            stateHolder.adjustDeckCardQuantity(inspector.entryId, delta)
                            if (shouldClose) stateHolder.closeCardInspector()
                        }
                        CardInspectorOrigin.COLLECTION_ENTRY -> {
                            val shouldClose = delta < 0 && (liveCollectionEntry?.quantity ?: 0) <= 1
                            stateHolder.adjustCollectionQuantity(inspector.entryId, delta)
                            if (shouldClose) stateHolder.closeCardInspector()
                        }
                        CardInspectorOrigin.PREVIEW -> Unit
                    }
                },
                onAdjustDeckProxyQuantity = { delta ->
                    if (inspector.origin == CardInspectorOrigin.DECK_CARD) {
                        stateHolder.adjustDeckCardProxyQuantity(inspector.entryId, delta)
                    }
                },
                onChangeDeckBoard = { board ->
                    stateHolder.moveDeckCardBoard(inspector.entryId, board)
                },
                onUpdateCollectionEntry = stateHolder::updateCollectionEntry,
                hasPrevious = inspector.hasPrevious,
                hasNext = inspector.hasNext,
                positionLabel = if (inspector.siblingItems.size > 1 && inspector.currentIndex >= 0) {
                    "${inspector.currentIndex + 1} / ${inspector.siblingItems.size}"
                } else {
                    null
                },
                onNavigatePrevious = { stateHolder.stepCardInspector(-1) },
                onNavigateNext = { stateHolder.stepCardInspector(+1) },
                onDismiss = stateHolder::closeCardInspector,
            )
        }

        // Web Card Drag & Drop Destination Picker (when no deck is open)
        uiState.pendingWebCardDrop?.let { pending ->
            WebCardDropDestinationDialog(
                pending = pending,
                decks = uiState.deckSummaries,
                selectedDeckId = uiState.selectedDeckId,
                binders = uiState.collectionOverview.binders,
                selectedBinderId = uiState.selectedBinderId,
                onConfirmDeck = stateHolder::confirmPendingWebCardDropToDeck,
                onConfirmCollection = stateHolder::confirmPendingWebCardDropToCollection,
                onDismiss = stateHolder::dismissPendingWebCardDrop,
            )
        }

        // Banned / Illegal / Off-Color Deck Card Confirmation Popup
        uiState.pendingDeckCardAddWarning?.let { warning ->
            val reasons = buildList {
                if (warning.legalityStatus == LegalityStatus.BANNED) {
                    add(t("• ${warning.cardName} è BANDITA in ${warning.format.displayName}.", "• ${warning.cardName} is BANNED in ${warning.format.displayName}."))
                } else if (warning.legalityStatus == LegalityStatus.NOT_LEGAL) {
                    add(t("• ${warning.cardName} non è legale in ${warning.format.displayName}.", "• ${warning.cardName} is not legal in ${warning.format.displayName}."))
                }
                if (warning.isBannedAsCommander) {
                    add(t("• ${warning.cardName} è bandita come Comandante in ${warning.format.displayName}.", "• ${warning.cardName} is banned as Commander in ${warning.format.displayName}."))
                }
                if (warning.isOutsideColorIdentity) {
                    add(t("• ${warning.cardName} è fuori dall'identità colore del Comandante.", "• ${warning.cardName} is outside your Commander's color identity."))
                }
            }
            AlertDialog(
                onDismissRequest = stateHolder::dismissPendingDeckCardAddWarning,
                title = {
                    Text(t("Carta non legale in ${warning.format.displayName}", "Illegal card in ${warning.format.displayName}"))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        reasons.forEach { line ->
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = t(
                                "Vuoi comunque aggiungerla a \"${warning.deckName}\" (${warning.requestedBoard.localizedLabel()}) o spostarla in Maybeboard?",
                                "Do you still want to add it to \"${warning.deckName}\" (${warning.requestedBoard.localizedLabel()}) or move it to Maybeboard?",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = stateHolder::dismissPendingDeckCardAddWarning) {
                        Text(t("Annulla", "Cancel"))
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = stateHolder::confirmPendingDeckCardAddToMaybeboard) {
                            Text("Maybeboard")
                        }
                        Button(onClick = stateHolder::confirmPendingDeckCardAddAnyway) {
                            Text(t("Aggiungi comunque", "Add anyway"))
                        }
                    }
                },
            )
        }

        // Collection Deck Dialogs (Build / Reconcile / Disassemble)
        uiState.pendingBuildCollectionDeckPlan?.let { plan ->
            BuildCollectionDeckDialog(
                plan = plan,
                onConfirm = { includeOtherDecks, createMissing ->
                    stateHolder.confirmBuildOrSyncCollectionDeck(
                        deckId = plan.deckId,
                        includeOtherDecks = includeOtherDecks,
                        createMissingCards = createMissing,
                    )
                },
                onDismiss = stateHolder::dismissBuildCollectionDeckPlan,
            )
        }

        uiState.pendingCollectionDeckDiff?.let { diff ->
            CollectionDeckReconcileDialog(
                diff = diff,
                onSyncDeckToCollection = {
                    stateHolder.dismissCollectionDeckDiff()
                    stateHolder.openBuildCollectionDeckPlan(diff.deckId)
                },
                onSyncCollectionToDeck = {
                    stateHolder.syncDecklistFromCollectionDeck(diff.deckId)
                },
                onDismiss = stateHolder::dismissCollectionDeckDiff,
            )
        }

        uiState.pendingDisassembleDeckId?.let { deckId ->
            val deckName = uiState.deckSummaries.firstOrNull { it.deck.id == deckId }?.deck?.name
                ?: uiState.collectionOverview.binders.firstOrNull { it.binder.linkedDeckId == deckId }?.binder?.name
                ?: t("Mazzo", "Deck")
            DisassembleCollectionDeckDialog(
                deckName = deckName,
                regularBinders = uiState.collectionOverview.binders.filter { it.binder.isRegularBinder },
                initialDeleteDeckAfter = uiState.pendingDisassembleDeleteAfter,
                onConfirm = { mode, targetBinderId, deleteDeckAfter ->
                    stateHolder.confirmDisassembleCollectionDeck(
                        deckId = deckId,
                        mode = mode,
                        targetBinderId = targetBinderId,
                        deleteDeckAfter = deleteDeckAfter,
                    )
                },
                onDismiss = stateHolder::dismissDisassembleCollectionDeck,
            )
        }

        if (uiState.cloudSyncStatus.pendingMigrationPrompt) {
            AlertDialog(
                onDismissRequest = {
                    stateHolder.completeCloudMigration(LocalMigrationChoice.MERGE_LOCAL_AND_CLOUD)
                },
                title = { Text(t("Allineamento dati dispositivo ↔ Cloud", "Device ↔ Cloud Data Sync")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = "${t("Su questo dispositivo", "On this device")}: ${uiState.cloudSyncStatus.localDataSummary ?: t("dati locali", "local data")}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                uiState.cloudSyncStatus.cloudDataSummary?.let { cloudInfo ->
                                    Text(
                                        text = "${t("Sul Cloud", "In the Cloud")}: $cloudInfo",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = t(
                                "Vuoi fondere (unire) i dati di questo dispositivo con quelli del Cloud, così da mantenere sia le carte dei raccoglitori che tutti i mazzi su entrambi?",
                                "Do you want to merge this device's data with the Cloud so both your binders and decks stay on all devices?",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = t(
                                "In alternativa puoi scartare i dati locali e scaricare solo quelli del Cloud.",
                                "Alternatively, you can discard local data and download only Cloud data.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            stateHolder.completeCloudMigration(LocalMigrationChoice.MERGE_LOCAL_AND_CLOUD)
                        },
                    ) {
                        Text(t("Unisci entrambi (Consigliato)", "Merge both (Recommended)"))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            stateHolder.completeCloudMigration(LocalMigrationChoice.KEEP_CLOUD_ONLY)
                        },
                    ) {
                        Text(t("Usa solo Cloud", "Use Cloud only"))
                    }
                },
            )
        }

        // Automatic / Manual App Update Available Dialog
        val updateState = uiState.appUpdate
        val availableUpdate = updateState.availableUpdate
        if (updateState.isDialogVisible && availableUpdate != null) {
            AlertDialog(
                onDismissRequest = {
                    if (!updateState.isDownloading) stateHolder.dismissAppUpdateDialog()
                },
                title = {
                    Text(t("Aggiornamento disponibile (v${availableUpdate.versionName})", "Update available (v${availableUpdate.versionName})"))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = buildString {
                                append(t("È disponibile una nuova versione di MTGManager", "A new version of MTGManager is available"))
                                if (updateState.currentVersionName.isNotBlank()) {
                                    append(
                                        t(
                                            " (installata: v${updateState.currentVersionName} → nuova: v${availableUpdate.versionName}).",
                                            " (installed: v${updateState.currentVersionName} → new: v${availableUpdate.versionName}).",
                                        ),
                                    )
                                } else {
                                    append(".")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        availableUpdate.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        if (updateState.isDownloading) {
                            val prog = updateState.downloadProgress
                            if (prog != null) {
                                val pct = (prog * 100f).toInt().coerceIn(0, 100)
                                LinearProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = "${t("Download APK in corso…", "Downloading APK…")} $pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = t("Download APK in corso…", "Downloading APK…"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            updateState.statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            updateState.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !updateState.isDownloading,
                        onClick = stateHolder::startAppUpdateInstall,
                    ) {
                        Text(if (platformInfo.isDesktop) t("Scarica aggiornamento", "Download update") else t("Aggiorna ora", "Update now"))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!platformInfo.isDesktop) {
                            TextButton(
                                enabled = !updateState.isDownloading,
                                onClick = stateHolder::openAppUpdateInBrowser,
                            ) {
                                Text("Browser")
                            }
                        }
                        TextButton(
                            enabled = !updateState.isDownloading,
                            onClick = stateHolder::dismissAppUpdateDialog,
                        ) {
                            Text(t("Più tardi", "Later"))
                        }
                    }
                },
            )
        }

        uiState.pendingLocalBackupRestore?.let { (fileName, archive) ->
            val lang = currentAppLanguage()
            AlertDialog(
                onDismissRequest = stateHolder::dismissPendingLocalBackupRestore,
                title = { Text(t("Ripristina Backup Locale", "Restore Local Backup")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("File: $fileName", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${t("Contenuto", "Contents")}: ${archive.localizedSummary(lang)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = t(
                                "Scegli se unire i dati del backup con quelli attuali (consigliato) oppure sostituire completamente i dati locali.",
                                "Choose whether to merge backup data with existing local data (recommended) or replace all local data.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { stateHolder.confirmLocalBackupRestore(mergeWithExisting = true) }) {
                        Text(t("Unisci", "Merge"))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = stateHolder::dismissPendingLocalBackupRestore) {
                            Text(t("Annulla", "Cancel"))
                        }
                        TextButton(onClick = { stateHolder.confirmLocalBackupRestore(mergeWithExisting = false) }) {
                            Text(t("Sostituisci tutto", "Replace all"), color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
        }

        var quickSearchDeckPickerCard by remember { mutableStateOf<CatalogCardSummary?>(null) }

        if (uiState.isQuickSearchOpen) {
            val binderCountByOracle = remember(uiState.selectedBinderEntries) {
                uiState.selectedBinderEntries.groupBy { it.entry.oracleId }
                    .mapValues { (_, list) -> list.sumOf { it.entry.quantity } }
            }
            val deckCountByOracle = remember(uiState.selectedDeckCards) {
                uiState.selectedDeckCards.groupBy { it.entry.oracleId }
                    .mapValues { (_, list) -> list.sumOf { it.entry.totalQuantity } }
            }
            QuickSearchDialog(
                query = uiState.globalQuickSearchQuery,
                results = uiState.globalQuickSearchResults,
                binderCountByOracleId = binderCountByOracle,
                deckCountByOracleId = if (uiState.selectedDeckId != null) deckCountByOracle else emptyMap(),
                onQueryChange = stateHolder::updateGlobalQuickSearchQuery,
                onDismiss = { stateHolder.setQuickSearchOpen(false) },
                onSubmitSearch = { query ->
                    stateHolder.updateSearchQuery(query)
                    stateHolder.selectDestination(AppDestination.CATALOG)
                    stateHolder.setQuickSearchOpen(false)
                },
                onSelectCard = { cardId ->
                    stateHolder.selectDestination(AppDestination.CATALOG)
                    stateHolder.selectCard(cardId)
                    stateHolder.setQuickSearchOpen(false)
                },
                onQuickAddToCollection = stateHolder::addCardToPrimaryCollectionQuick,
                onQuickAddToDeck = { card ->
                    val openDeckId = uiState.selectedDeckId
                    if (uiState.currentDestination == AppDestination.DECKS && openDeckId != null) {
                        val deckName = uiState.deckSummaries.firstOrNull { it.deck.id == openDeckId }?.deck?.name.orEmpty()
                        val banner = if (uiState.appLanguage.resolve() == ResolvedAppLanguage.EN) {
                            "+1 ${card.name} (${card.setCode}) → $deckName · Main Deck"
                        } else {
                            "+1 ${card.name} (${card.setCode}) → $deckName · Mazzo Principale"
                        }
                        stateHolder.addCardToDeck(
                            deckId = openDeckId,
                            scryfallId = card.scryfallId,
                            oracleId = card.oracleId,
                            board = DeckBoard.MAIN,
                            quantity = 1,
                            confirmationBanner = banner,
                        )
                    } else {
                        quickSearchDeckPickerCard = card
                    }
                },
            )
        }

        quickSearchDeckPickerCard?.let { card ->
            AddToDeckDialog(
                cardName = card.name,
                decks = uiState.deckSummaries,
                initialDeckId = uiState.selectedDeckId,
                onConfirm = { deckId, board, qty, tag ->
                    val deckName = uiState.deckSummaries.firstOrNull { it.deck.id == deckId }?.deck?.name.orEmpty()
                    val lang = uiState.appLanguage.resolve()
                    val banner = "+$qty ${card.name} (${card.setCode}) → $deckName · ${board.localizedLabel(lang)}"
                    stateHolder.addCardToDeck(
                        deckId = deckId,
                        scryfallId = card.scryfallId,
                        oracleId = card.oracleId,
                        board = board,
                        quantity = qty,
                        categoryTag = tag,
                        confirmationBanner = banner,
                    )
                    quickSearchDeckPickerCard = null
                },
                onDismiss = { quickSearchDeckPickerCard = null },
            )
        }
    }
}

@Composable
private fun QuickSearchDialog(
    query: String,
    results: List<CatalogCardSummary>,
    binderCountByOracleId: Map<String, Int> = emptyMap(),
    deckCountByOracleId: Map<String, Int> = emptyMap(),
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmitSearch: (query: String) -> Unit,
    onSelectCard: (cardId: String) -> Unit,
    onQuickAddToCollection: (CatalogCardSummary) -> Unit,
    onQuickAddToDeck: (CatalogCardSummary) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Ricerca Rapida", "Quick Search")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(t("Digita nome carta, testo Oracle o set…", "Type card name, Oracle text, or set…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = t("Pulisci", "Clear"))
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (results.isEmpty()) {
                    Text(
                        text = t("Nessuna carta trovata nel catalogo locale.", "No cards found in local catalog."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        items(results, key = { "global-qs-${it.scryfallId}" }) { card ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectCard(card.scryfallId) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                            ) {
                                CardThumbnail(
                                    imageUrl = card.imageUriSmall ?: card.imageUriNormal,
                                    contentDescription = card.name,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier.width(32.dp),
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = card.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                                            ManaCostRow(manaCost = mc, symbolSize = 13.dp, spacing = 1.5.dp)
                                        }
                                        Text(
                                            text = "${card.setCode} · ${MoneyFormatter.format(card.primaryPrice, card.priceCurrency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                val inBinder = binderCountByOracleId[card.oracleId] ?: 0
                                val inDeck = deckCountByOracleId[card.oracleId] ?: 0
                                FilledTonalButton(
                                    onClick = { onQuickAddToCollection(card) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (inBinder > 0) "+Coll ($inBinder)" else "+Coll",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onQuickAddToDeck(card) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (inDeck > 0) t("+Mazzo ($inDeck)", "+Deck ($inDeck)") else t("+Mazzo", "+Deck"),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmitSearch(query) }) {
                Text(t("Cerca nel catalogo", "Search catalog"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("Chiudi", "Close"))
            }
        },
    )
}

private fun SavedCardViewMode.toCardDisplayMode(): CardDisplayMode = when (this) {
    SavedCardViewMode.STACKS -> CardDisplayMode.STACKS
    SavedCardViewMode.GRID -> CardDisplayMode.GRID
    SavedCardViewMode.LIST -> CardDisplayMode.LIST
    SavedCardViewMode.TABLE -> CardDisplayMode.TABLE
}

private fun CardDisplayMode.toSavedCardViewMode(): SavedCardViewMode = when (this) {
    CardDisplayMode.STACKS -> SavedCardViewMode.STACKS
    CardDisplayMode.GRID -> SavedCardViewMode.GRID
    CardDisplayMode.LIST -> SavedCardViewMode.LIST
    CardDisplayMode.TABLE -> SavedCardViewMode.TABLE
}

private fun SavedGridSize.toCardGridSize(): CardGridSize = when (this) {
    SavedGridSize.SMALL -> CardGridSize.SMALL
    SavedGridSize.MEDIUM -> CardGridSize.MEDIUM
    SavedGridSize.LARGE -> CardGridSize.LARGE
}

private fun CardGridSize.toSavedGridSize(): SavedGridSize = when (this) {
    CardGridSize.SMALL -> SavedGridSize.SMALL
    CardGridSize.MEDIUM -> SavedGridSize.MEDIUM
    CardGridSize.LARGE -> SavedGridSize.LARGE
}
