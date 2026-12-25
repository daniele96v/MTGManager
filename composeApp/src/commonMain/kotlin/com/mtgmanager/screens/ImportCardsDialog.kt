package com.mtgmanager.screens

import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AppDestination
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.ImportResolutionReport
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.platform.pickImportTextFile
import kotlinx.coroutines.launch

enum class ImportTargetKind(val labelIt: String, val labelEn: String) {
    DECK("Mazzo", "Deck"),
    BINDER("Raccoglitore", "Binder"),
    ;

    val label: String get() = com.mtgmanager.core.model.tr(labelIt, labelEn)
}

@Composable
fun ManualImportInputDialog(
    isDesktop: Boolean,
    onSubmitText: (fileName: String, content: String) -> Unit,
    onSubmitUrl: (url: String) -> Unit = { url -> onSubmitText("url.txt", url) },
    onDismiss: () -> Unit,
) {
    var deckUrl by remember { mutableStateOf("") }
    var pastedText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Importa Carte (TXT / CSV / URL)", "Import Cards (TXT / CSV / URL)")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = if (isDesktop) {
                        t("Scegli un file .txt/.csv, trascinalo sulla finestra, incolla un link pubblico Archidekt/Moxfield oppure incolla la lista qui sotto.", "Choose a .txt/.csv file, drag and drop it onto the window, paste a public Archidekt/Moxfield link, or paste the list below.")
                    } else {
                        t("Scegli un file .txt/.csv, incolla un link pubblico Archidekt/Moxfield oppure incolla qui una lista carte.", "Choose a .txt/.csv file, paste a public Archidekt/Moxfield link, or paste a card list below.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val picked = pickImportTextFile()
                            if (picked != null) {
                                onSubmitText(picked.fileName, picked.content)
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(t("Scegli file .txt / .csv…", "Choose .txt / .csv file…"))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = deckUrl,
                        onValueChange = { deckUrl = it },
                        label = { Text(t("URL Archidekt / Moxfield", "Archidekt / Moxfield URL")) },
                        placeholder = { Text("https://archidekt.com/decks/…") },
                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        enabled = deckUrl.trim().startsWith("http", ignoreCase = true),
                        onClick = {
                            onSubmitUrl(deckUrl.trim())
                            onDismiss()
                        },
                    ) {
                        Text(t("Scarica", "Fetch"))
                    }
                }

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text(t("Oppure incolla qui la lista", "Or paste your list here")) },
                    placeholder = {
                        Text(
                            "Commander\n1 Atraxa, Grand Unifier (ONE)\n\nMainboard\n4 Lightning Bolt (2X2) 117",
                        )
                    },
                    minLines = 5,
                    maxLines = 10,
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
                enabled = pastedText.isNotBlank() || deckUrl.trim().startsWith("http", ignoreCase = true),
                onClick = {
                    if (pastedText.isNotBlank()) {
                        onSubmitText("lista_incollata.txt", pastedText)
                    } else {
                        onSubmitUrl(deckUrl.trim())
                    }
                    onDismiss()
                },
            ) {
                Text(t("Analizza lista", "Parse list"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportConfirmationDialog(
    report: ImportResolutionReport,
    currentDestination: AppDestination,
    binders: List<BinderSummary>,
    selectedBinderId: String?,
    decks: List<DeckSummary>,
    selectedDeckId: String?,
    onConfirmToBinder: (binderId: String?, newBinderName: String?) -> Unit,
    onConfirmToDeck: (deckId: String?, newDeckName: String?, newDeckFormat: MtgFormat) -> Unit,
    onDismiss: () -> Unit,
) {
    val ext = MtgTheme.extendedColors
    val lang = currentAppLanguage()
    val suggestedName = remember(report.fileName, lang) {
        report.fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { com.mtgmanager.core.model.tr("Lista Importata", "Imported List", lang) }
    }

    var targetKind by remember(report.fileName) {
        mutableStateOf(
            if (currentDestination == AppDestination.COLLECTION) ImportTargetKind.BINDER else ImportTargetKind.DECK,
        )
    }
    var createNewTarget by remember(report.fileName, targetKind) {
        mutableStateOf(
            when (targetKind) {
                ImportTargetKind.DECK -> decks.isEmpty() || selectedDeckId == null
                ImportTargetKind.BINDER -> binders.isEmpty()
            },
        )
    }
    val selectableBinders = remember(binders) { binders.filter { !it.binder.isDeckBinder }.ifEmpty { binders } }
    var chosenBinderId by remember(selectableBinders, selectedBinderId) {
        mutableStateOf(
            selectedBinderId?.takeIf { id -> selectableBinders.any { it.binder.id == id } }
                ?: selectableBinders.firstOrNull()?.binder?.id.orEmpty(),
        )
    }
    var chosenDeckId by remember(decks, selectedDeckId) {
        mutableStateOf(selectedDeckId ?: decks.firstOrNull()?.deck?.id.orEmpty())
    }
    var newName by remember(suggestedName) { mutableStateOf(suggestedName) }
    var newDeckFormat by remember { mutableStateOf(MtgFormat.COMMANDER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Importa ${report.fileName} (${report.detectedFormat})", "Import ${report.fileName} (${report.detectedFormat})")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Summary Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (report.resolved.isNotEmpty()) ext.legalBg else ext.bannedBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = t("${report.resolved.size} carte riconosciute (${report.totalResolvedCopies} copie totali)", "${report.resolved.size} cards recognized (${report.totalResolvedCopies} total copies)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (report.resolved.isNotEmpty()) ext.legalFg else ext.bannedFg,
                        )
                        if (report.unresolved.isNotEmpty()) {
                            Text(
                                text = t("${report.unresolved.size} righe non trovate nel catalogo locale (assicurati di aver scaricato il catalogo Scryfall).", "${report.unresolved.size} lines not found in local catalog (make sure you have downloaded the Scryfall catalog)."),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Target selector: Deck vs Binder
                Text(t("Dove vuoi importare queste carte?", "Where do you want to import these cards?"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImportTargetKind.entries.forEach { kind ->
                        FilterChip(
                            selected = targetKind == kind,
                            onClick = { targetKind = kind },
                            label = { Text(t(kind.labelIt, kind.labelEn)) },
                        )
                    }
                }

                // Existing vs Create New
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hasExisting = if (targetKind == ImportTargetKind.DECK) decks.isNotEmpty() else binders.isNotEmpty()
                    if (hasExisting) {
                        FilterChip(
                            selected = !createNewTarget,
                            onClick = { createNewTarget = false },
                            label = { Text(t("Esistente", "Existing")) },
                        )
                    }
                    FilterChip(
                        selected = createNewTarget,
                        onClick = { createNewTarget = true },
                        label = { Text(if (targetKind == ImportTargetKind.DECK) t("Nuovo mazzo", "New deck") else t("Nuovo raccoglitore", "New binder")) },
                    )
                }

                if (createNewTarget) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(if (targetKind == ImportTargetKind.DECK) t("Nome nuovo mazzo", "New deck name") else t("Nome nuovo raccoglitore", "New binder name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (targetKind == ImportTargetKind.DECK) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MtgFormat.entries.forEach { f ->
                                FilterChip(
                                    selected = newDeckFormat == f,
                                    onClick = { newDeckFormat = f },
                                    label = { Text(f.displayName) },
                                )
                            }
                        }
                    }
                } else if (targetKind == ImportTargetKind.DECK) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        decks.forEach { d ->
                            FilterChip(
                                selected = chosenDeckId == d.deck.id,
                                onClick = { chosenDeckId = d.deck.id },
                                label = { Text("${d.deck.name} (${d.deck.format.displayName})") },
                            )
                        }
                    }
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectableBinders.forEach { b ->
                            FilterChip(
                                selected = chosenBinderId == b.binder.id,
                                onClick = { chosenBinderId = b.binder.id },
                                label = { Text(b.binder.name) },
                            )
                        }
                    }
                }

                if (report.resolved.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(t("Anteprima carte riconosciute", "Recognized cards preview"), style = MaterialTheme.typography.labelLarge)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(8.dp),
                        ) {
                            report.resolved.take(25).forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    CardThumbnail(
                                        imageUrl = item.imageUriSmall,
                                        contentDescription = item.resolvedName,
                                        cornerRadius = 4.dp,
                                        modifier = Modifier.width(24.dp),
                                    )
                                    Text(
                                        text = "${item.parsed.quantity}x ${item.resolvedName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${item.resolvedSetCode} · ${item.parsed.board.localizedLabel(currentAppLanguage())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (report.resolved.size > 25) {
                                Text(
                                    text = t("… e altre ${report.resolved.size - 25} carte", "… and ${report.resolved.size - 25} more cards"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                if (report.unresolved.isNotEmpty()) {
                    Text(
                        text = t("Non trovate: ", "Not found: ") + report.unresolved.take(5).joinToString(", ") { it.cardName.ifBlank { it.rawLine } } +
                            if (report.unresolved.size > 5) " (+${report.unresolved.size - 5})" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
        confirmButton = {
            val canConfirm = report.resolved.isNotEmpty() && (
                (createNewTarget && newName.trim().isNotEmpty()) ||
                    (!createNewTarget && ((targetKind == ImportTargetKind.DECK && chosenDeckId.isNotBlank()) ||
                        (targetKind == ImportTargetKind.BINDER && chosenBinderId.isNotBlank())))
                )
            Button(
                enabled = canConfirm,
                onClick = {
                    if (targetKind == ImportTargetKind.DECK) {
                        onConfirmToDeck(
                            if (createNewTarget) null else chosenDeckId,
                            if (createNewTarget) newName.trim() else null,
                            newDeckFormat,
                        )
                    } else {
                        onConfirmToBinder(
                            if (createNewTarget) null else chosenBinderId,
                            if (createNewTarget) newName.trim() else null,
                        )
                    }
                },
            ) {
                Text(t("Importa ${report.totalResolvedCopies} carte", "Import ${report.totalResolvedCopies} cards"))
            }
        },
    )
}
