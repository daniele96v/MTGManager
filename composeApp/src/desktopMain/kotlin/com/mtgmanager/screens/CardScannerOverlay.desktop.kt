package com.mtgmanager.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardScanCandidate
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.state.CardScannerState
import com.mtgmanager.state.ScannerTargetMode

@Composable
actual fun CardScannerOverlay(
    scannerState: CardScannerState,
    catalogCardCount: Long,
    availableSets: List<SetRecord>,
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
    onDefaultFinishChange: (CardFinish) -> Unit,
    onDefaultBoardChange: (DeckBoard) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleLockedSet: (String) -> Unit,
    onClearLockedSets: () -> Unit,
    onRescanLockedCard: () -> Unit,
    onSelectMatchedPrinting: (String) -> Unit,
    onClearMatch: () -> Unit,
    onStageMatchedCard: (finish: CardFinish, board: DeckBoard) -> Unit,
    onToggleStagedSelected: (itemId: String) -> Unit,
    onSelectAllStaged: (Boolean) -> Unit,
    onBulkUpdateStagedFinish: (CardFinish) -> Unit,
    onBulkUpdateStagedBoard: (DeckBoard) -> Unit,
    onAdjustStagedQuantity: (itemId: String, delta: Int) -> Unit,
    onRemoveStagedItem: (itemId: String) -> Unit,
    onToggleStagedFinish: (itemId: String) -> Unit,
    onCycleStagedBoard: (itemId: String) -> Unit,
    onChangeStagedPrinting: (itemId: String, scryfallId: String) -> Unit,
    onExportSessionJson: () -> String,
    onRestoreSessionJson: (String) -> Unit,
    onCommitToBinder: (binderId: String) -> Unit,
    onCommitToDeck: (deckId: String) -> Unit,
    onKeepInMemoryAndClose: () -> Unit,
    onDiscardSessionAndClose: () -> Unit,
    onDownloadCatalogClick: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepInMemoryAndClose,
        title = { Text("Scanner Fotocamera") },
        text = {
            Text(
                "Lo scanner fotocamera è disponibile su Android. Da PC puoi importare rapidamente carte trascinando file .txt o .csv direttamente nella finestra.",
            )
        },
        confirmButton = {
            TextButton(onClick = onKeepInMemoryAndClose) {
                Text("Chiudi")
            }
        },
    )
}
