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
import com.mtgmanager.state.CardScannerState
import com.mtgmanager.state.ScannerTargetMode

@Composable
actual fun CardScannerOverlay(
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
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Scanner Fotocamera") },
        text = {
            Text(
                "Lo scanner fotocamera è disponibile su Android. Da PC puoi importare rapidamente carte trascinando file .txt o .csv direttamente nella finestra.",
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Chiudi")
            }
        },
    )
}
