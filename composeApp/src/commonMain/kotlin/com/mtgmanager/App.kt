package com.mtgmanager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.mtgmanager.core.model.LocalMigrationChoice
import com.mtgmanager.core.ui.adaptive.AdaptiveAppScaffold
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.theme.MtgManagerTheme
import com.mtgmanager.images.buildMtgImageLoader
import com.mtgmanager.platform.getPlatformInfo
import com.mtgmanager.platform.pickBackupJsonFile
import com.mtgmanager.platform.rememberClipboardCopier
import com.mtgmanager.platform.rememberNotificationPermissionRequester
import com.mtgmanager.platform.saveExportTextFile
import com.mtgmanager.preview.Fase1PreviewCards
import com.mtgmanager.screens.BuildCollectionDeckDialog
import com.mtgmanager.screens.CardInspectorOverlayDialog
import com.mtgmanager.screens.CardScannerOverlay
import com.mtgmanager.screens.CatalogScreen
import com.mtgmanager.screens.CollectionDeckReconcileDialog
import com.mtgmanager.screens.CollectionScreen
import com.mtgmanager.screens.DecksScreen
import com.mtgmanager.screens.DisassembleCollectionDeckDialog
import com.mtgmanager.screens.ImportConfirmationDialog
import com.mtgmanager.platform.PlatformBackHandler
import com.mtgmanager.screens.ManualImportInputDialog
import com.mtgmanager.screens.SettingsSkeletonScreen
import com.mtgmanager.state.AppStateHolder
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
        stateHolder.showBannerMessage("Copiato: $name")
    }

    MtgManagerTheme(
        themeMode = uiState.themeMode,
        accentColor = uiState.accentColor,
    ) {
        // Root Android Back fallback: when on a secondary tab with no inner detail open, return to Catalogo before exiting.
        PlatformBackHandler(enabled = uiState.currentDestination != AppDestination.CATALOG) {
            stateHolder.selectDestination(AppDestination.CATALOG)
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
                    )

                    AppDestination.COLLECTION -> CollectionScreen(
                        overview = uiState.collectionOverview,
                        selectedBinderId = uiState.selectedBinderId,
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
                                        stateHolder.showBannerMessage("Esportato CSV: $savedPath")
                                    }
                                }
                            }
                        },
                        onNavigateToCatalog = { stateHolder.selectDestination(AppDestination.CATALOG) },
                        onInspectCollectionCard = stateHolder::openCollectionCardInspector,
                        onCopyCardName = copyCardName,
                        hasCameraScanner = platformInfo.hasCameraScanner,
                        onOpenScanner = { stateHolder.openCardScanner(ScannerTargetMode.COLLECTION) },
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
                        deckBracketAnalyses = uiState.deckBracketAnalyses,
                        deckAnalysisLoadingIds = uiState.deckAnalysisLoadingIds,
                        onRefreshDeckBracketAndCombos = stateHolder::refreshSelectedDeckBracketAndCombos,
                        edhrecCommanderProfiles = uiState.edhrecCommanderProfiles,
                        edhrecRecommendationsByDeck = uiState.edhrecRecommendationsByDeck,
                        edhrecLoadingIds = uiState.edhrecLoadingIds,
                        autoOpenEdhrecForDeckId = uiState.autoOpenEdhrecForDeckId,
                        onConsumeAutoOpenEdhrec = stateHolder::consumeAutoOpenEdhrecForDeck,
                        onRefreshEdhrecProfile = stateHolder::refreshSelectedDeckEdhrecProfile,
                        onSelectDeck = stateHolder::selectDeck,
                        onSaveDeck = stateHolder::createOrUpdateDeck,
                        onDuplicateDeck = stateHolder::duplicateDeck,
                        onCopyDeckListTxt = { deckId ->
                            uiScope.launch {
                                val exported = stateHolder.buildDeckTxtForClipboard(deckId)
                                if (exported != null) {
                                    copyToClipboard(exported.second)
                                    stateHolder.showBannerMessage("Lista copiata negli appunti: ${exported.first}")
                                } else {
                                    stateHolder.showBannerMessage("Questo mazzo è vuoto: nessuna carta da copiare.")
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
                                        stateHolder.showBannerMessage("Mazzo esportato: $savedPath")
                                    }
                                }
                            }
                        },
                        onInspectDeckCard = stateHolder::openDeckCardInspector,
                        onCopyCardName = copyCardName,
                        onCopyRule0Summary = { summary ->
                            copyToClipboard(summary)
                            stateHolder.showBannerMessage("Scheda Rule 0 copiata negli appunti!")
                        },
                        onOpenBuildCollectionDeck = stateHolder::openBuildCollectionDeckPlan,
                        onOpenReconcileCollectionDeck = stateHolder::openCollectionDeckDiff,
                        onOpenDisassembleCollectionDeck = stateHolder::openDisassembleCollectionDeck,
                        onOpenLinkedDeckBinder = stateHolder::openLinkedDeckBinder,
                        hasCameraScanner = platformInfo.hasCameraScanner,
                        onOpenScanner = { stateHolder.openCardScanner(ScannerTargetMode.DECK) },
                    )

                    AppDestination.SETTINGS -> SettingsSkeletonScreen(
                        uiState = uiState,
                        platformInfo = platformInfo,
                        onThemeModeSelected = stateHolder::updateThemeMode,
                        onAccentColorSelected = stateHolder::updateAccentColor,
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
                                        stateHolder.showBannerMessage("Backup salvato: $saved")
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

            // Desktop Drag & Drop Overlay
            if (uiState.isFileDragHovering) {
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
                                text = "Rilascia qui il file .txt o .csv",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Riconoscimento automatico di mazzi (Arena/Moxfield/Archidekt) e raccoglitori (ManaBox CSV).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                            Text("Analisi e corrispondenza carte nel catalogo offline…")
                        }
                    }
                }
            }

            // Status toast banner (auto-dismisses after a few seconds; X still closes immediately)
            LaunchedEffect(uiState.importStatusBanner) {
                val msg = uiState.importStatusBanner ?: return@LaunchedEffect
                val durationMs = if (msg.startsWith("Errore", ignoreCase = true)) 5500L else 3200L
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
                        .padding(20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Text(text = banner, style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = stateHolder::clearImportStatusBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Chiudi", modifier = Modifier.size(16.dp))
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
            val liveDeckEntry = if (inspector.origin == CardInspectorOrigin.DECK_CARD) {
                uiState.selectedDeckCards.firstOrNull { it.entry.id == inspector.entryId }?.entry
            } else {
                null
            }
            val liveCollectionEntry = if (inspector.origin == CardInspectorOrigin.COLLECTION_ENTRY) {
                uiState.selectedBinderEntries.firstOrNull { it.entry.id == inspector.entryId }?.entry
            } else {
                null
            }
            CardInspectorOverlayDialog(
                card = inspector.detail,
                isLoading = inspector.isLoading,
                deckCardEntry = liveDeckEntry,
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
                        CardInspectorOrigin.DECK_CARD -> stateHolder.adjustDeckCardQuantity(inspector.entryId, delta)
                        CardInspectorOrigin.COLLECTION_ENTRY -> stateHolder.adjustCollectionQuantity(inspector.entryId, delta)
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
                onDismiss = stateHolder::closeCardInspector,
            )
        }

        // ManaBox Collection Deck Dialogs (Build / Reconcile / Disassemble)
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
                ?: "Mazzo"
            DisassembleCollectionDeckDialog(
                deckName = deckName,
                regularBinders = uiState.collectionOverview.binders.filter { it.binder.isRegularBinder },
                onConfirm = { mode, targetBinderId ->
                    stateHolder.confirmDisassembleCollectionDeck(
                        deckId = deckId,
                        mode = mode,
                        targetBinderId = targetBinderId,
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
                title = { Text("Allineamento dati dispositivo ↔ Cloud") },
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
                                    text = "Su questo dispositivo: ${uiState.cloudSyncStatus.localDataSummary ?: "dati locali"}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                uiState.cloudSyncStatus.cloudDataSummary?.let { cloudInfo ->
                                    Text(
                                        text = "Sul Cloud: $cloudInfo",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Vuoi fondere (unire) i dati di questo dispositivo con quelli del Cloud, così da mantenere sia le carte dei raccoglitori che tutti i mazzi su entrambi?",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "In alternativa puoi scartare i dati locali e scaricare solo quelli del Cloud.",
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
                        Text("Unisci entrambi (Consigliato)")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            stateHolder.completeCloudMigration(LocalMigrationChoice.KEEP_CLOUD_ONLY)
                        },
                    ) {
                        Text("Usa solo Cloud")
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
                    Text("Aggiornamento disponibile (v${availableUpdate.versionName})")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = buildString {
                                append("È disponibile una nuova versione di MTGManager")
                                if (updateState.currentVersionName.isNotBlank()) {
                                    append(" (installata: v${updateState.currentVersionName} → nuova: v${availableUpdate.versionName}).")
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
                                    text = "Download APK in corso… $pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = "Download APK in corso…",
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
                        Text(if (platformInfo.isDesktop) "Scarica aggiornamento" else "Aggiorna ora")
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
                            Text("Più tardi")
                        }
                    }
                },
            )
        }

        uiState.pendingLocalBackupRestore?.let { (fileName, archive) ->
            AlertDialog(
                onDismissRequest = stateHolder::dismissPendingLocalBackupRestore,
                title = { Text("Ripristina Backup Locale") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("File: $fileName", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Contenuto: ${archive.summaryIt()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Scegli se unire i dati del backup con quelli attuali (consigliato) oppure sostituire completamente i dati locali.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { stateHolder.confirmLocalBackupRestore(mergeWithExisting = true) }) {
                        Text("Unisci")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = stateHolder::dismissPendingLocalBackupRestore) {
                            Text("Annulla")
                        }
                        TextButton(onClick = { stateHolder.confirmLocalBackupRestore(mergeWithExisting = false) }) {
                            Text("Sostituisci tutto", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
        }

        if (uiState.isQuickSearchOpen) {
            QuickSearchDialog(
                initialQuery = uiState.searchQuery,
                onDismiss = { stateHolder.setQuickSearchOpen(false) },
                onSubmitSearch = { query ->
                    stateHolder.updateSearchQuery(query)
                    stateHolder.selectDestination(AppDestination.CATALOG)
                    stateHolder.setQuickSearchOpen(false)
                },
                onSelectPreviewCard = { cardId, query ->
                    stateHolder.updateSearchQuery(query)
                    stateHolder.selectDestination(AppDestination.CATALOG)
                    stateHolder.selectCard(cardId)
                    stateHolder.setQuickSearchOpen(false)
                },
            )
        }
    }
}

@Composable
private fun QuickSearchDialog(
    initialQuery: String,
    onDismiss: () -> Unit,
    onSubmitSearch: (query: String) -> Unit,
    onSelectPreviewCard: (cardId: String, query: String) -> Unit,
) {
    var localQuery by remember { mutableStateOf(initialQuery) }
    val matches = remember(localQuery) {
        if (localQuery.isBlank()) {
            Fase1PreviewCards
        } else {
            val q = localQuery.trim().lowercase()
            Fase1PreviewCards.filter {
                it.name.lowercase().contains(q) || it.setCode.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ricerca Rapida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = localQuery,
                    onValueChange = { localQuery = it },
                    placeholder = { Text("Digita nome carta, testo Oracle o set…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                matches.forEach { card ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPreviewCard(card.id, localQuery) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 16.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${card.setCode} · ${card.typeLine}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmitSearch(localQuery) }) {
                Text("Cerca nel catalogo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Chiudi")
            }
        },
    )
}
