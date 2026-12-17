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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CatalogSearchFilter
import com.mtgmanager.core.model.CatalogSortOption
import com.mtgmanager.core.model.ColorMatchMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.ui.components.ManaColorFilterRow

private val CommonCardTypes = listOf(
    "Creature",
    "Instant",
    "Sorcery",
    "Artifact",
    "Enchantment",
    "Planeswalker",
    "Land",
    "Legendary",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogFiltersDialog(
    currentFilter: CatalogSearchFilter,
    displayCurrency: Currency,
    availableSets: List<SetRecord>,
    onApply: (CatalogSearchFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }
    var minCmcText by remember(currentFilter) { mutableStateOf(currentFilter.minCmc?.toString().orEmpty()) }
    var maxCmcText by remember(currentFilter) { mutableStateOf(currentFilter.maxCmc?.toString().orEmpty()) }
    var minPriceText by remember(currentFilter) { mutableStateOf(currentFilter.minPrice?.toString().orEmpty()) }
    var maxPriceText by remember(currentFilter) { mutableStateOf(currentFilter.maxPrice?.toString().orEmpty()) }
    var setQuery by remember(currentFilter) { mutableStateOf(currentFilter.setCode.orEmpty()) }

    val matchingSets = remember(setQuery, availableSets) {
        if (setQuery.isBlank()) {
            availableSets.take(8)
        } else {
            val q = setQuery.trim().lowercase()
            availableSets.filter {
                it.code.lowercase().contains(q) || it.name.lowercase().contains(q)
            }.take(8)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Filtri Avanzati Catalogo", "Advanced Catalog Filters")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Colors & Match Mode
                Text(t("Colori & Identità Colore", "Colors & Color Identity"), style = MaterialTheme.typography.titleSmall)
                ManaColorFilterRow(
                    selectedColorsMask = draft.selectedColorsMask,
                    colorlessSelected = draft.colorMatchMode == ColorMatchMode.COLORLESS,
                    onToggleColor = { color ->
                        val nextMask = draft.selectedColorsMask xor color.bit
                        val nextMode = if (draft.colorMatchMode == ColorMatchMode.COLORLESS) {
                            ColorMatchMode.ANY
                        } else {
                            draft.colorMatchMode
                        }
                        draft = draft.copy(selectedColorsMask = nextMask, colorMatchMode = nextMode)
                    },
                    onToggleColorless = {
                        draft = if (draft.colorMatchMode == ColorMatchMode.COLORLESS) {
                            draft.copy(colorMatchMode = ColorMatchMode.ANY)
                        } else {
                            draft.copy(selectedColorsMask = 0, colorMatchMode = ColorMatchMode.COLORLESS)
                        }
                    },
                    iconSize = 38.dp,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorMatchMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draft.colorMatchMode == mode,
                            onClick = {
                                draft = if (mode == ColorMatchMode.COLORLESS) {
                                    draft.copy(selectedColorsMask = 0, colorMatchMode = mode)
                                } else {
                                    draft.copy(colorMatchMode = mode)
                                }
                            },
                            label = { Text(mode.localizedLabel(currentAppLanguage())) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Card Type
                Text(t("Tipo Carta", "Card Type"), style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = draft.typeContains,
                    onValueChange = { draft = draft.copy(typeContains = it) },
                    placeholder = { Text(t("Es. Dragon, Elf, Equipment…", "E.g. Dragon, Elf, Equipment…")) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommonCardTypes.forEach { type ->
                        FilterChip(
                            selected = draft.typeContains.equals(type, ignoreCase = true),
                            onClick = {
                                val next = if (draft.typeContains.equals(type, ignoreCase = true)) "" else type
                                draft = draft.copy(typeContains = next)
                            },
                            label = { Text(type) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Mana Value (CMC) & Price Range
                Text("Mana Value (CMC)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = minCmcText,
                        onValueChange = {
                            minCmcText = it
                            draft = draft.copy(minCmc = it.replace(",", ".").toDoubleOrNull())
                        },
                        label = { Text("CMC Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxCmcText,
                        onValueChange = {
                            maxCmcText = it
                            draft = draft.copy(maxCmc = it.replace(",", ".").toDoubleOrNull())
                        },
                        label = { Text("CMC Max") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(t("Fascia Prezzo (${displayCurrency.code})", "Price Range (${displayCurrency.code})"), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = minPriceText,
                        onValueChange = {
                            minPriceText = it
                            draft = draft.copy(minPrice = it.replace(",", ".").toDoubleOrNull())
                        },
                        label = { Text("Min ${displayCurrency.symbol}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = {
                            maxPriceText = it
                            draft = draft.copy(maxPrice = it.replace(",", ".").toDoubleOrNull())
                        },
                        label = { Text("Max ${displayCurrency.symbol}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Rarity
                Text(t("Rarità", "Rarity"), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(CardRarity.COMMON, CardRarity.UNCOMMON, CardRarity.RARE, CardRarity.MYTHIC).forEach { rarity ->
                        FilterChip(
                            selected = draft.rarity == rarity,
                            onClick = { draft = draft.copy(rarity = if (draft.rarity == rarity) null else rarity) },
                            label = { Text(rarity.localizedLabel(currentAppLanguage())) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Legal format
                Text(t("Formato Legale", "Format Legality"), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MtgFormat.entries.filter { it != MtgFormat.CASUAL }.forEach { format ->
                        FilterChip(
                            selected = draft.legalFormat == format,
                            onClick = { draft = draft.copy(legalFormat = if (draft.legalFormat == format) null else format) },
                            label = { Text(format.displayName) },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Set code
                Text(t("Espansione / Set", "Expansion / Set"), style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = setQuery,
                    onValueChange = {
                        setQuery = it
                        draft = draft.copy(setCode = it.trim().takeIf { s -> s.isNotEmpty() }?.lowercase())
                    },
                    placeholder = { Text(t("Codice set o nome (es. MH3, LTR, ONE)…", "Set code or name (e.g. MH3, LTR, ONE)…")) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (matchingSets.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingSets.forEach { set ->
                            FilterChip(
                                selected = draft.setCode.equals(set.code, ignoreCase = true),
                                onClick = {
                                    val next = if (draft.setCode.equals(set.code, ignoreCase = true)) null else set.code
                                    setQuery = next?.uppercase().orEmpty()
                                    draft = draft.copy(setCode = next)
                                },
                                label = { Text("${set.code.uppercase()} · ${set.name}") },
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Sort & Tokens
                Text(t("Ordinamento", "Sort By"), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CatalogSortOption.entries.forEach { option ->
                        FilterChip(
                            selected = draft.sortBy == option,
                            onClick = { draft = draft.copy(sortBy = option) },
                            label = { Text(option.localizedLabel(currentAppLanguage())) },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(t("Includi Token ed Emblemi", "Include Tokens & Emblems"), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.includeTokens,
                        onCheckedChange = { draft = draft.copy(includeTokens = it) },
                    )
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                ) {
                    Text(t("Ripristina", "Reset"))
                }
                TextButton(onClick = onDismiss) {
                    Text(t("Annulla", "Cancel"))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(draft)
                    onDismiss()
                },
            ) {
                Text(t("Applica filtri", "Apply filters"))
            }
        },
    )
}
