package com.mtgmanager.screens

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
                text = if (plan.existingDeckBinderId != null) "Sincronizza in Collezione" else "Monta Mazzo in Collezione",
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
                    text = "Mazzo: ${plan.deckName} (${plan.totalRequiredCards} carte richieste)",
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
                        BucketSummaryRow("Già in questo mazzo", plan.alreadyInDeckCount, ext.legalFg)
                        BucketSummaryRow("Da spostare dai raccoglitori", plan.fromBindersCount, MaterialTheme.colorScheme.primary)
                        BucketSummaryRow("Presenti in altri mazzi", plan.fromOtherDecksCount, ext.restrictedFg)
                        BucketSummaryRow("Mancanti in collezione", plan.missingCount, MaterialTheme.colorScheme.error)
                    }
                }

                if (plan.fromOtherDecksCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Preleva anche da altri mazzi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "Sposta le ${plan.fromOtherDecksCount} carte già montate in altri mazzi.",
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
                            Text("Crea carte mancanti in collezione", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "Aggiunge le ${plan.missingCount} carte mancanti direttamente nel mazzo fisico.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = createMissingCards, onCheckedChange = { createMissingCards = it })
                    }
                }

                Text(
                    text = "Ogni carta spostata ricorda il proprio raccoglitore di origine, così potrai smontare il mazzo con un solo tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        },
        confirmButton = {
            Button(onClick = { onConfirm(includeOtherDecks, createMissingCards) }) {
                Text(if (plan.existingDeckBinderId != null) "Sincronizza" else "Monta Mazzo")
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
        title = { Text("Riconcilia Mazzo ↔ Collezione") },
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
                        "Il mazzo \"${diff.deckName}\" è perfettamente sincronizzato con la Collezione!"
                    } else {
                        "Trovate $totalMismatchCopies differenze tra la decklist di \"${diff.deckName}\" e le carte fisiche in Collezione."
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
                                text = "Solo in Decklist (mancano nel mazzo fisico)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            onlyInDecklist.take(10).forEach { item ->
                                Text(
                                    text = "• ${item.cardName}: decklist ${item.deckQuantity}x vs collezione ${item.collectionDeckQuantity}x",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (onlyInDecklist.size > 10) {
                                Text(
                                    text = "… e altre ${onlyInDecklist.size - 10} carte",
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
                                text = "Solo nel Mazzo Fisico (non più in decklist)",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.restrictedFg,
                            )
                            onlyInCollection.take(10).forEach { item ->
                                Text(
                                    text = "• ${item.cardName}: collezione ${item.collectionDeckQuantity}x vs decklist ${item.deckQuantity}x",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (onlyInCollection.size > 10) {
                                Text(
                                    text = "… e altre ${onlyInCollection.size - 10} carte",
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
                            Text("Sincronizza Mazzo → Collezione")
                        }
                        OutlinedButton(
                            onClick = onSyncCollectionToDeck,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Aggiorna Decklist ← Collezione")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Chiudi") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisassembleCollectionDeckDialog(
    deckName: String,
    regularBinders: List<BinderSummary>,
    onConfirm: (mode: DisassembleDeckMode, targetBinderId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf(DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS) }
    var targetBinderId by remember(regularBinders) {
        mutableStateOf(regularBinders.firstOrNull()?.binder?.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smonta Mazzo dalla Collezione") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Smontando \"$deckName\" la decklist rimarrà intatta nella scheda Mazzi, mentre le carte fisiche usciranno dal contenitore del mazzo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DisassembleOptionRow(
                    selected = mode == DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS,
                    title = "Restituisci ai raccoglitori di origine (1-tap)",
                    subtitle = "Ogni carta torna nel raccoglitore da cui era stata prelevata.",
                    onClick = { mode = DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS },
                )
                DisassembleOptionRow(
                    selected = mode == DisassembleDeckMode.MOVE_ALL_TO_BINDER,
                    title = "Sposta tutte le carte in un raccoglitore",
                    subtitle = "Scegli un singolo raccoglitore di destinazione.",
                    onClick = { mode = DisassembleDeckMode.MOVE_ALL_TO_BINDER },
                )
                DisassembleOptionRow(
                    selected = mode == DisassembleDeckMode.DELETE_FROM_COLLECTION,
                    title = "Rimuovi carte dalla collezione",
                    subtitle = "Elimina le carte fisiche dall'inventario (irreversibile).",
                    onClick = { mode = DisassembleDeckMode.DELETE_FROM_COLLECTION },
                )

                if (mode != DisassembleDeckMode.DELETE_FROM_COLLECTION && regularBinders.isNotEmpty()) {
                    Text(
                        text = if (mode == DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS) {
                            "Raccoglitore di fallback (per carte create senza origine):"
                        } else {
                            "Raccoglitore di destinazione:"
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
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(mode, targetBinderId) },
                colors = if (mode == DisassembleDeckMode.DELETE_FROM_COLLECTION) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text("Smonta Mazzo")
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
