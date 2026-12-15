package com.mtgmanager.screens

import androidx.compose.runtime.Composable
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardScanCandidate
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.state.CardScannerState
import com.mtgmanager.state.ScannerTargetMode

/**
 * Full-screen camera card scanner overlay:
 * - Android: live CameraX viewfinder + offline ML Kit Text Recognition matched against local `catalog.db`.
 * - Desktop: graceful fallback dialog explaining camera scanning is available on Android.
 */
@Composable
expect fun CardScannerOverlay(
    scannerState: CardScannerState,
    catalogCardCount: Long,
    binders: List<BinderSummary>,
    selectedBinderId: String?,
    decks: List<DeckSummary>,
    selectedDeckId: String?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onCandidateDetected: (CardScanCandidate) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onTargetModeChange: (ScannerTargetMode) -> Unit,
    onSelectPrinting: (String) -> Unit,
    onClearMatch: () -> Unit,
    onAddToBinder: (binderId: String, finish: CardFinish) -> Unit,
    onAddToDeck: (deckId: String, board: DeckBoard) -> Unit,
    onDownloadCatalogClick: () -> Unit,
    onDismiss: () -> Unit,
)
