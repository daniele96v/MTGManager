package com.mtgmanager.screens

import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckSummary

private val CommonLanguages = listOf(
    "en" to "EN",
    "it" to "IT",
    "de" to "DE",
    "fr" to "FR",
    "es" to "ES",
    "ja" to "JA",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddToCollectionDialog(
    cardName: String,
    scryfallId: String,
    oracleId: String,
    availableFinishesMask: Int,
    binders: List<BinderSummary>,
    displayCurrency: Currency,
    initialBinderId: String? = null,
    onConfirm: (AddToCollectionRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectableBinders = remember(binders) { binders.filter { !it.binder.isDeckBinder }.ifEmpty { binders } }
    var selectedBinderId by remember(selectableBinders, initialBinderId) {
        val preferred = selectableBinders.firstOrNull { it.binder.id == initialBinderId }?.binder?.id
        mutableStateOf(preferred ?: selectableBinders.firstOrNull()?.binder?.id.orEmpty())
    }
    var quantity by remember { mutableStateOf(1) }
    var finish by remember { mutableStateOf(CardFinish.NONFOIL) }
    var condition by remember { mutableStateOf(CardCondition.NEAR_MINT) }
    var language by remember { mutableStateOf("en") }
    var isAltered by remember { mutableStateOf(false) }
    var isSigned by remember { mutableStateOf(false) }
    var isMisprint by remember { mutableStateOf(false) }
    var isProxy by remember { mutableStateOf(false) }
    var purchasePriceText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val availableFinishes = remember(availableFinishesMask) {
        CardFinish.entries.filter { (availableFinishesMask and it.bit) != 0 }.ifEmpty { listOf(CardFinish.NONFOIL) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Aggiungi a Collezione", "Add to Collection")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = cardName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                Text(t("Raccoglitore (Binder)", "Binder"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectableBinders.forEach { summary ->
                        FilterChip(
                            selected = selectedBinderId == summary.binder.id,
                            onClick = { selectedBinderId = summary.binder.id },
                            label = { Text(summary.binder.name) },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(t("Quantità", "Quantity"), style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Outlined.Remove, contentDescription = t("Diminuisci", "Decrease"))
                        }
                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { quantity++ }) {
                            Icon(Icons.Outlined.Add, contentDescription = t("Aumenta", "Increase"))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(t("Finitura", "Finish"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableFinishes.forEach { f ->
                        FilterChip(
                            selected = finish == f,
                            onClick = { finish = f },
                            label = { Text(f.label) },
                        )
                    }
                }

                Text(t("Condizione (Cardmarket)", "Condition (Cardmarket)"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text("${cond.code} · ${cond.label}") },
                        )
                    }
                }

                Text(t("Lingua", "Language"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommonLanguages.forEach { (code, label) ->
                        FilterChip(
                            selected = language == code,
                            onClick = { language = code },
                            label = { Text(label) },
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = isProxy, onClick = { isProxy = !isProxy }, label = { Text(t("Proxy (valore 0)", "Proxy (0 value)")) })
                    FilterChip(selected = isSigned, onClick = { isSigned = !isSigned }, label = { Text(t("Firmata", "Signed")) })
                    FilterChip(selected = isAltered, onClick = { isAltered = !isAltered }, label = { Text(t("Alterata", "Altered")) })
                    FilterChip(selected = isMisprint, onClick = { isMisprint = !isMisprint }, label = { Text("Misprint") })
                }

                OutlinedTextField(
                    value = purchasePriceText,
                    onValueChange = { purchasePriceText = it },
                    label = { Text(t("Prezzo d'acquisto opzionale (${displayCurrency.symbol})", "Optional purchase price (${displayCurrency.symbol})")) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(t("Note opzionali", "Optional notes")) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
        confirmButton = {
            Button(
                enabled = selectedBinderId.isNotBlank(),
                onClick = {
                    val purchasePrice = purchasePriceText.replace(",", ".").toDoubleOrNull()
                    onConfirm(
                        AddToCollectionRequest(
                            binderId = selectedBinderId,
                            scryfallId = scryfallId,
                            oracleId = oracleId,
                            quantity = quantity,
                            finish = finish,
                            condition = condition,
                            language = language,
                            isAltered = isAltered,
                            isSigned = isSigned,
                            isMisprint = isMisprint,
                            isProxy = isProxy,
                            purchasePrice = purchasePrice,
                            purchaseCurrency = if (purchasePrice != null) displayCurrency else null,
                            notes = notes.takeIf { it.isNotBlank() },
                        ),
                    )
                    onDismiss()
                },
            ) {
                Text(t("Salva", "Save"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddToDeckDialog(
    cardName: String,
    decks: List<DeckSummary>,
    initialDeckId: String? = null,
    onConfirm: (deckId: String, board: DeckBoard, quantity: Int, categoryTag: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedDeckId by remember(decks, initialDeckId) {
        val preferred = decks.firstOrNull { it.deck.id == initialDeckId }?.deck?.id
        mutableStateOf(preferred ?: decks.firstOrNull()?.deck?.id.orEmpty())
    }
    var board by remember { mutableStateOf(DeckBoard.MAIN) }
    var quantity by remember { mutableStateOf(1) }
    var categoryTag by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Aggiungi a Mazzo", "Add to Deck")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = cardName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                if (decks.isEmpty()) {
                    Text(
                        text = t("Non hai ancora creato nessun mazzo. Vai nella sezione Mazzi per crearne uno!", "You haven't created any decks yet. Go to the Decks tab to create one!"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(t("Seleziona Mazzo", "Select Deck"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        decks.forEach { summary ->
                            FilterChip(
                                selected = selectedDeckId == summary.deck.id,
                                onClick = { selectedDeckId = summary.deck.id },
                                label = { Text("${summary.deck.name} (${summary.deck.format.displayName})") },
                            )
                        }
                    }

                    Text(t("Sezione (Board)", "Board"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DeckBoard.entries.forEach { b ->
                            FilterChip(
                                selected = board == b,
                                onClick = { board = b },
                                label = { Text(b.localizedLabel(currentAppLanguage())) },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(t("Copie", "Copies"), style = MaterialTheme.typography.labelLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (quantity > 1) quantity-- }) {
                                Icon(Icons.Outlined.Remove, contentDescription = t("Diminuisci", "Decrease"))
                            }
                            Text(quantity.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { quantity++ }) {
                                Icon(Icons.Outlined.Add, contentDescription = t("Aumenta", "Increase"))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = categoryTag,
                        onValueChange = { categoryTag = it },
                        label = { Text(t("Tag ruolo opzionale (es. Ramp, Removal, Draw)", "Optional role tag (e.g. Ramp, Removal, Draw)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
        },
        confirmButton = {
            if (decks.isNotEmpty()) {
                Button(
                    enabled = selectedDeckId.isNotBlank(),
                    onClick = {
                        onConfirm(selectedDeckId, board, quantity, categoryTag.takeIf { it.isNotBlank() })
                        onDismiss()
                    },
                ) {
                    Text(t("Aggiungi", "Add"))
                }
            }
        },
    )
}
