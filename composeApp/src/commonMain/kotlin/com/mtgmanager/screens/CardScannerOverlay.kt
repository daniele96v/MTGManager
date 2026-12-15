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
 * Full-screen camera card scanner overlay with temporary staging session & manual review menu:
 * - Android: live CameraX viewfinder + offline ML Kit Text Recognition + Review Queue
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
    onFrameEmpty: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onSetReviewOpen: (Boolean) -> Unit,
    onTargetModeChange: (ScannerTargetMode) -> Unit,
    onSelectMatchedPrinting: (String) -> Unit,
    onClearMatch: () -> Unit,
    onStageMatchedCard: (finish: CardFinish, board: DeckBoard) -> Unit,
    onToggleStagedSelected: (itemId: String) -> Unit,
    onAdjustStagedQuantity: (itemId: String, delta: Int) -> Unit,
    onRemoveStagedItem: (itemId: String) -> Unit,
    onToggleStagedFinish: (itemId: String) -> Unit,
    onCycleStagedBoard: (itemId: String) -> Unit,
    onChangeStagedPrinting: (itemId: String, scryfallId: String) -> Unit,
    onCommitToBinder: (binderId: String) -> Unit,
    onCommitToDeck: (deckId: String) -> Unit,
    onKeepInMemoryAndClose: () -> Unit,
    onDiscardSessionAndClose: () -> Unit,
    onDownloadCatalogClick: () -> Unit,
)
