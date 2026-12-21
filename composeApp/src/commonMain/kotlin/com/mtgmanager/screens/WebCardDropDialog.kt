package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.PendingWebCardDropDestination
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

private enum class WebDropTargetMode {
    DECK,
    COLLECTION,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebCardDropDestinationDialog(
    pending: PendingWebCardDropDestination,
    decks: List<DeckSummary>,
    selectedDeckId: String?,
    binders: List<BinderSummary>,
    selectedBinderId: String?,
    onConfirmDeck: (deckId: String, board: DeckBoard, quantity: Int) -> Unit,
    onConfirmCollection: (AddToCollectionRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = currentAppLanguage()
    val card = pending.card
    val selectableBinders = remember(binders) {
        binders.filter { !it.binder.isDeckBinder }.ifEmpty { binders }
    }
    val initialMode = remember(pending, decks.size, selectableBinders.size) {
        when {
            pending.defaultToCollection && selectableBinders.isNotEmpty() -> WebDropTargetMode.COLLECTION
            decks.isEmpty() && selectableBinders.isNotEmpty() -> WebDropTargetMode.COLLECTION
            else -> WebDropTargetMode.DECK
        }
    }

    var targetMode by remember(pending) { mutableStateOf(initialMode) }
    var chosenDeckId by remember(pending, decks, selectedDeckId) {
        val preferred = decks.firstOrNull { it.deck.id == selectedDeckId }?.deck?.id
        mutableStateOf(preferred ?: decks.firstOrNull()?.deck?.id.orEmpty())
    }
    var chosenBoard by remember(pending) { mutableStateOf(DeckBoard.MAIN) }
    var chosenBinderId by remember(pending, selectableBinders, selectedBinderId) {
        val preferred = selectableBinders.firstOrNull { it.binder.id == selectedBinderId }?.binder?.id
        mutableStateOf(preferred ?: selectableBinders.firstOrNull()?.binder?.id.orEmpty())
    }
    var quantity by remember(pending) { mutableStateOf(1) }
    var finish by remember(pending) { mutableStateOf(CardFinish.NONFOIL) }
    var condition by remember(pending) { mutableStateOf(CardCondition.NEAR_MINT) }

    val availableFinishes = remember(card.availableFinishesMask) {
        CardFinish.entries.filter { (card.availableFinishesMask and it.bit) != 0 }
            .ifEmpty { listOf(CardFinish.NONFOIL) }
    }
    LaunchedEffect(availableFinishes) {
        if (finish !in availableFinishes) {
            finish = availableFinishes.first()
        }
    }

    val chosenDeckSummary = decks.firstOrNull { it.deck.id == chosenDeckId }
    val supportsCommander = chosenDeckSummary?.deck?.format?.usesCommander == true
    val availableBoards = remember(supportsCommander) {
        if (supportsCommander) {
            listOf(DeckBoard.MAIN, DeckBoard.MAYBEBOARD, DeckBoard.SIDEBOARD, DeckBoard.COMMANDER)
        } else {
            listOf(DeckBoard.MAIN, DeckBoard.MAYBEBOARD, DeckBoard.SIDEBOARD)
        }
    }
    LaunchedEffect(availableBoards) {
        if (chosenBoard !in availableBoards) {
            chosenBoard = DeckBoard.MAIN
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(t("Aggiungi carta trascinata", "Add dropped card"))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Card Preview Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val imgUrl = card.imageUriSmall ?: card.imageUriNormal
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(56.dp)
                            .height(78.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        if (!imgUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = imgUrl,
                                contentDescription = card.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = card.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${card.setCode} #${card.collectorNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            pending.sourceLabel?.takeIf { it.isNotBlank() }?.let { src ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = src,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Destination Mode Selector: Deck vs Collection
                Text(t("Destinazione", "Destination"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetMode == WebDropTargetMode.DECK,
                        onClick = { targetMode = WebDropTargetMode.DECK },
                        leadingIcon = {
                            Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(t("Mazzo", "Deck")) },
                    )
                    FilterChip(
                        selected = targetMode == WebDropTargetMode.COLLECTION,
                        onClick = { targetMode = WebDropTargetMode.COLLECTION },
                        leadingIcon = {
                            Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(t("Collezione", "Collection")) },
                    )
                }

                if (targetMode == WebDropTargetMode.DECK) {
                    if (decks.isEmpty()) {
                        Text(
                            text = t(
                                "Non hai ancora creato nessun mazzo. Crea un mazzo nella tab Mazzi oppure seleziona Collezione.",
                                "You haven't created any decks yet. Create a deck in the Decks tab or select Collection.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(t("Seleziona Mazzo", "Select Deck"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            decks.forEach { summary ->
                                FilterChip(
                                    selected = chosenDeckId == summary.deck.id,
                                    onClick = { chosenDeckId = summary.deck.id },
                                    label = { Text("${summary.deck.name} (${summary.deck.format.displayName})") },
                                )
                            }
                        }

                        Text(t("Sezione (Board)", "Board"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            availableBoards.forEach { b ->
                                FilterChip(
                                    selected = chosenBoard == b,
                                    onClick = { chosenBoard = b },
                                    label = { Text(b.localizedLabel(lang)) },
                                )
                            }
                        }
                    }
                } else {
                    if (selectableBinders.isEmpty()) {
                        Text(
                            text = t(
                                "Nessun raccoglitore disponibile nella collezione.",
                                "No binders available in your collection.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(t("Raccoglitore (Binder)", "Binder"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            selectableBinders.forEach { summary ->
                                FilterChip(
                                    selected = chosenBinderId == summary.binder.id,
                                    onClick = { chosenBinderId = summary.binder.id },
                                    label = { Text(summary.binder.name) },
                                )
                            }
                        }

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
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CardCondition.entries.forEach { cond ->
                                FilterChip(
                                    selected = condition == cond,
                                    onClick = { condition = cond },
                                    label = { Text("${cond.code} · ${cond.label}") },
                                )
                            }
                        }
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
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("Annulla", "Cancel"))
            }
        },
        confirmButton = {
            val canConfirm = if (targetMode == WebDropTargetMode.DECK) {
                chosenDeckId.isNotBlank()
            } else {
                chosenBinderId.isNotBlank()
            }
            Button(
                enabled = canConfirm,
                onClick = {
                    if (targetMode == WebDropTargetMode.DECK) {
                        onConfirmDeck(chosenDeckId, chosenBoard, quantity)
                    } else {
                        onConfirmCollection(
                            AddToCollectionRequest(
                                binderId = chosenBinderId,
                                scryfallId = card.scryfallId,
                                oracleId = card.oracleId,
                                quantity = quantity,
                                finish = finish,
                                condition = condition,
                            ),
                        )
                    }
                },
            ) {
                Text(t("Aggiungi", "Add"))
            }
        },
    )
}
