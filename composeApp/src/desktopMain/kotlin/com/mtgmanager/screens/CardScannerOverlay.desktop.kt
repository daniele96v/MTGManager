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
import com.mtgmanager.core.ui.i18n.t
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
    onCommitToBinder: (binderId: String) -> Unit,
    onCommitToDeck: (deckId: String) -> Unit,
    onKeepInMemoryAndClose: () -> Unit,
    onDiscardSessionAndClose: () -> Unit,
    onDownloadCatalogClick: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepInMemoryAndClose,
        title = { Text(t("Scanner Fotocamera", "Camera Scanner")) },
        text = {
            Text(
                t(
                    "Lo scanner fotocamera è disponibile su Android. Da PC puoi importare rapidamente carte trascinando file .txt o .csv direttamente nella finestra.",
                    "Camera scanner is available on Android. On Desktop you can quickly import cards by dragging and dropping .txt or .csv files directly into the window.",
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onKeepInMemoryAndClose) {
                Text(t("Chiudi", "Close"))
            }
        },
    )
}
