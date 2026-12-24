package com.mtgmanager.screens

import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.BuildCollectionDeckPlan
import com.mtgmanager.core.model.CollectionDeckDiff
import com.mtgmanager.core.model.DisassembleDeckMode
import com.mtgmanager.core.ui.theme.MtgTheme

@Composable
fun BuildCollectionDeckDialog(
    plan: BuildCollectionDeckPlan,
    onConfirm: (includeOtherDecks: Boolean, createMissingCards: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var includeOtherDecks by remember { mutableStateOf(false) }
    var createMissingCards by remember { mutableStateOf(plan.missingCount > 0) }
    val ext = MtgTheme.extendedColors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (plan.existingDeckBinderId != null) t("Sincronizza in Collezione", "Sync in Collection") else t("Monta Mazzo in Collezione", "Build Deck in Collection"),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = t("Mazzo: ${plan.deckName} (${plan.totalRequiredCards} carte richieste)", "Deck: ${plan.deckName} (${plan.totalRequiredCards} cards required)"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        BucketSummaryRow(t("Già in questo mazzo", "Already in this deck"), plan.alreadyInDeckCount, ext.legalFg)
                        BucketSummaryRow(t("Da spostare dai raccoglitori", "Move from binders"), plan.fromBindersCount, MaterialTheme.colorScheme.primary)
                        BucketSummaryRow(t("Presenti in altri mazzi", "In other decks"), plan.fromOtherDecksCount, ext.restrictedFg)
                        BucketSummaryRow(t("Mancanti in collezione", "Missing from collection"), plan.missingCount, MaterialTheme.colorScheme.error)
                    }
                }

                if (plan.fromOtherDecksCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(t("Preleva anche da altri mazzi", "Also pull from other decks"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                t("Sposta le ${plan.fromOtherDecksCount} carte già montate in altri mazzi.", "Moves the ${plan.fromOtherDecksCount} cards already built into other decks."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = includeOtherDecks, onCheckedChange = { includeOtherDecks = it })
                    }
                }

                if (plan.missingCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(t("Crea carte mancanti in collezione", "Create missing cards in collection"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                t("Aggiunge le ${plan.missingCount} carte mancanti direttamente nel mazzo fisico.", "Adds the ${plan.missingCount} missing cards directly into the physical deck."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = createMissingCards, onCheckedChange = { createMissingCards = it })
                    }
                }

                Text(
                    text = t("Ogni carta spostata ricorda il proprio raccoglitore di origine, così potrai smontare il mazzo con un solo tap.", "Every moved card remembers its origin binder, so you can disassemble the deck in one tap."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
        confirmButton = {
            Button(onClick = { onConfirm(includeOtherDecks, createMissingCards) }) {
                Text(if (plan.existingDeckBinderId != null) t("Sincronizza", "Sync") else t("Monta Mazzo", "Build Deck"))
            }
        },
    )
}

@Composable
private fun BucketSummaryRow(
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "${count}x",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (count > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun CollectionDeckReconcileDialog(
    diff: CollectionDeckDiff,
    onSyncDeckToCollection: () -> Unit,
    onSyncCollectionToDeck: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = MtgTheme.extendedColors
    val onlyInDecklist = remember(diff.mismatches) { diff.mismatches.filter { it.delta > 0 } }
    val onlyInCollection = remember(diff.mismatches) { diff.mismatches.filter { it.delta < 0 } }
    val totalMismatchCopies = diff.missingInCollectionCount + diff.extraInCollectionCount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Riconcilia Mazzo ↔ Collezione", "Reconcile Deck ↔ Collection")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = if (diff.isInSync) {
                        t("Il mazzo \"${diff.deckName}\" è perfettamente sincronizzato con la Collezione!", "Deck \"${diff.deckName}\" is fully in sync with your Collection!")
                    } else {
                        t("Trovate $totalMismatchCopies differenze tra la decklist di \"${diff.deckName}\" e le carte fisiche in Collezione.", "Found $totalMismatchCopies differences between \"${diff.deckName}\" decklist and physical cards in Collection.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )

                if (onlyInDecklist.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = t("Solo in Decklist (mancano nel mazzo fisico)", "Decklist Only (missing from physical deck)"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            onlyInDecklist.take(10).forEach { item ->
                                Text(
                                    text = t("• ${item.cardName}: decklist ${item.deckQuantity}x vs collezione ${item.collectionDeckQuantity}x", "• ${item.cardName}: decklist ${item.deckQuantity}x vs collection ${item.collectionDeckQuantity}x"),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (onlyInDecklist.size > 10) {
                                Text(
                                    text = t("… e altre ${onlyInDecklist.size - 10} carte", "… and ${onlyInDecklist.size - 10} more cards"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                if (onlyInCollection.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = t("Solo nel Mazzo Fisico (non più in decklist)", "Physical Deck Only (not in decklist)"),
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.restrictedFg,
                            )
                            onlyInCollection.take(10).forEach { item ->
                                Text(
                                    text = t("• ${item.cardName}: collezione ${item.collectionDeckQuantity}x vs decklist ${item.deckQuantity}x", "• ${item.cardName}: collection ${item.collectionDeckQuantity}x vs decklist ${item.deckQuantity}x"),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (onlyInCollection.size > 10) {
                                Text(
                                    text = t("… e altre ${onlyInCollection.size - 10} carte", "… and ${onlyInCollection.size - 10} more cards"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                if (!diff.isInSync) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSyncDeckToCollection,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(t("Sincronizza Mazzo → Collezione", "Sync Deck → Collection"))
                        }
                        OutlinedButton(
                            onClick = onSyncCollectionToDeck,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(t("Aggiorna Decklist ← Collezione", "Update Decklist ← Collection"))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisassembleCollectionDeckDialog(
    deckName: String,
    regularBinders: List<BinderSummary>,
    initialDeleteDeckAfter: Boolean = false,
    onConfirm: (mode: DisassembleDeckMode, targetBinderId: String?, deleteDeckAfter: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf(DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS) }
    var deleteDeckAfter by remember(deckName, initialDeleteDeckAfter) { mutableStateOf(initialDeleteDeckAfter) }
    var targetBinderId by remember(regularBinders) {
        mutableStateOf(regularBinders.firstOrNull()?.binder?.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (deleteDeckAfter) {
                    t("Smonta ed elimina mazzo", "Disassemble & delete deck")
                } else {
                    t("Smonta Mazzo dalla Collezione", "Disassemble Deck from Collection")
                },
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (deleteDeckAfter) {
                        t(
                            "\"$deckName\" è ancora montato in collezione. Scegli dove spostare le carte fisiche prima di eliminare definitivamente la decklist.",
                            "\"$deckName\" is still built in your collection. Choose what to do with the physical cards before permanently deleting the decklist.",
                        )
                    } else {
                        t(
                            "Smontando \"$deckName\" la decklist rimarrà intatta nella scheda Mazzi, mentre le carte fisiche usciranno dal contenitore del mazzo.",
                            "Disassembling \"$deckName\" keeps your decklist intact in the Decks tab while returning physical cards out of the deck container.",
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DisassembleOptionRow(
                    selected = mode == DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS,
                    title = t("Restituisci ai raccoglitori di origine (1-tap)", "Return to origin binders (1-tap)"),
                    subtitle = t("Ogni carta torna nel raccoglitore da cui era stata prelevata.", "Each card goes back to the binder it was taken from."),
                    onClick = { mode = DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS },
                )
                DisassembleOptionRow(
                    selected = mode == DisassembleDeckMode.MOVE_ALL_TO_BINDER,
                    title = t("Sposta tutte le carte in un raccoglitore", "Move all cards to a binder"),
                    subtitle = t("Scegli un singolo raccoglitore di destinazione.", "Choose a single destination binder."),
                    onClick = { mode = DisassembleDeckMode.MOVE_ALL_TO_BINDER },
                )
                DisassembleOptionRow(
                    selected = mode == DisassembleDeckMode.DELETE_FROM_COLLECTION,
                    title = t("Rimuovi carte dalla collezione", "Remove cards from collection"),
                    subtitle = t("Elimina le carte fisiche dall'inventario (irreversibile).", "Deletes the physical cards from inventory (irreversible)."),
                    onClick = { mode = DisassembleDeckMode.DELETE_FROM_COLLECTION },
                )

                if (mode != DisassembleDeckMode.DELETE_FROM_COLLECTION && regularBinders.isNotEmpty()) {
                    Text(
                        text = if (mode == DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS) {
                            t("Raccoglitore di fallback (per carte create senza origine):", "Fallback binder (for cards created without origin):")
                        } else {
                            t("Raccoglitore di destinazione:", "Destination binder:")
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        regularBinders.forEach { summary ->
                            FilterChip(
                                selected = targetBinderId == summary.binder.id,
                                onClick = { targetBinderId = summary.binder.id },
                                label = { Text(summary.binder.name) },
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = t("Elimina anche la decklist dopo lo smontaggio", "Also delete the decklist after disassembling"),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = deleteDeckAfter,
                        onCheckedChange = { deleteDeckAfter = it },
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(mode, targetBinderId, deleteDeckAfter) },
                colors = if (deleteDeckAfter || mode == DisassembleDeckMode.DELETE_FROM_COLLECTION) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(
                    if (deleteDeckAfter) {
                        t("Smonta ed elimina", "Disassemble & delete")
                    } else {
                        t("Smonta Mazzo", "Disassemble Deck")
                    },
                )
            }
        },
    )
}

@Composable
private fun DisassembleOptionRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(10.dp),
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Non-destructive dialog to add missing deck cards into a chosen regular binder.
 * Never mutates the decklist or any other deck.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMissingDeckCardsDialog(
    deckName: String,
    missingCardCount: Int,
    sharedCardCount: Int,
    regularBinders: List<BinderSummary>,
    onConfirm: (targetBinderId: String, includeSharedShortfall: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var targetBinderId by remember(regularBinders) {
        mutableStateOf(
            regularBinders.firstOrNull { it.binder.type == com.mtgmanager.core.model.BinderType.COLLECTION }?.binder?.id
                ?: regularBinders.firstOrNull()?.binder?.id,
        )
    }
    var includeSharedShortfall by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Aggiungi carte mancanti alla collezione", "Add missing cards to collection")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = t(
                        "Le carte mancanti di \"$deckName\" ($missingCardCount) verranno aggiunte al raccoglitore scelto. La decklist e gli altri mazzi non verranno mai modificati.",
                        "Missing cards from \"$deckName\" ($missingCardCount) will be added to the selected binder. Your decklist and other decks will never be modified.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = t("Raccoglitore di destinazione:", "Destination binder:"),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    regularBinders.forEach { summary ->
                        FilterChip(
                            selected = targetBinderId == summary.binder.id,
                            onClick = { targetBinderId = summary.binder.id },
                            label = { Text(summary.binder.name) },
                        )
                    }
                }

                if (sharedCardCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Aggiungi anche copie extra per carte condivise", "Also add extra copies for shared cards"),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = t(
                                    "$sharedCardCount carte di questo mazzo sono condivise con altri mazzi.",
                                    "$sharedCardCount cards in this deck are shared with other decks.",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = includeSharedShortfall,
                            onCheckedChange = { includeSharedShortfall = it },
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
        confirmButton = {
            Button(
                enabled = targetBinderId != null,
                onClick = {
                    val chosen = targetBinderId ?: return@Button
                    onConfirm(chosen, includeSharedShortfall)
                },
            ) {
                Text(t("Aggiungi in collezione", "Add to collection"))
            }
        },
    )
}
