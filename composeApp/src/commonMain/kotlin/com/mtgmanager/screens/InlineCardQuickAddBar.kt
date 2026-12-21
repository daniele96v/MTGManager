package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardSearchHit
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.LegalityBadge
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme

/**
 * Always-visible inline search bar for adding cards directly into a Collection binder
 * without navigating away to the Catalog. Uses an inline Surface panel (not DropdownMenu)
 * so keyboard focus is never stolen while typing.
 */
@Composable
fun CollectionInlineQuickAddBar(
    binderName: String,
    query: String,
    results: List<CatalogCardSummary>,
    existingCountByOracleId: Map<String, Int> = emptyMap(),
    onQueryChange: (String) -> Unit,
    onQuickAdd: (CatalogCardSummary) -> Unit,
    onOpenDetailedAdd: (CatalogCardSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = t("Aggiungi carta a $binderName…", "Add card to $binderName…"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = t("Pulisci", "Clear"))
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (query.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (results.isEmpty()) {
                    Text(
                        text = t(
                            "Nessuna carta trovata nel catalogo per \"$query\".",
                            "No cards found in catalog for \"$query\".",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                    ) {
                        items(results, key = { "coll-qa-${it.scryfallId}" }) { card ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                            ) {
                                CardThumbnail(
                                    imageUrl = card.imageUriSmall ?: card.imageUriNormal,
                                    contentDescription = card.name,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier.width(30.dp),
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = card.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                                            ManaCostRow(manaCost = mc, symbolSize = 13.dp, spacing = 1.5.dp)
                                        }
                                        Text(
                                            text = "${card.setCode} · ${MoneyFormatter.format(card.primaryPrice, card.priceCurrency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    }
                                }
                                val existingQty = existingCountByOracleId[card.oracleId] ?: 0
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (existingQty > 0) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                ) {
                                    Text(
                                        text = "${existingQty}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (existingQty > 0) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenDetailedAdd(card) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = t(
                                            "Scegli finitura/condizione/quantità",
                                            "Choose finish/condition/quantity",
                                        ),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onQuickAdd(card) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text("+1")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Always-visible inline search bar for adding cards directly inside an open Deck.
 * Uses an inline Surface panel so typing stays smooth without losing keyboard focus.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckInlineQuickAddBar(
    deckName: String,
    deckFormat: MtgFormat,
    hasCommander: Boolean,
    usesCommander: Boolean,
    query: String,
    onlyLegal: Boolean,
    matchColorIdentity: Boolean,
    results: List<CatalogCardSummary>,
    hits: List<DeckCardSearchHit>,
    existingCountByOracleId: Map<String, Int> = emptyMap(),
    onQueryChange: (String) -> Unit,
    onToggleOnlyLegal: () -> Unit,
    onToggleMatchColorIdentity: () -> Unit,
    onAddCard: (CatalogCardSummary, DeckBoard) -> Unit,
    onOpenFullSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    val availableBoards = remember(usesCommander) {
        if (usesCommander) {
            listOf(DeckBoard.MAIN, DeckBoard.MAYBEBOARD, DeckBoard.SIDEBOARD, DeckBoard.COMMANDER)
        } else {
            listOf(DeckBoard.MAIN, DeckBoard.SIDEBOARD, DeckBoard.MAYBEBOARD)
        }
    }
    var selectedBoard by remember(usesCommander) { mutableStateOf(DeckBoard.MAIN) }
    LaunchedEffect(availableBoards) {
        if (selectedBoard !in availableBoards) {
            selectedBoard = DeckBoard.MAIN
        }
    }

    val displayHits = if (hits.isNotEmpty() || results.isEmpty()) {
        hits
    } else {
        results.map { DeckCardSearchHit(card = it, formatLegality = LegalityStatus.LEGAL) }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = t("Aggiungi carta a $deckName…", "Add card to $deckName…"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Pulisci", "Clear"))
                        }
                    }
                    IconButton(onClick = onOpenFullSearch) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = t("Ricerca avanzata", "Advanced search"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (query.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        availableBoards.forEach { b ->
                            FilterChip(
                                selected = selectedBoard == b,
                                onClick = { selectedBoard = b },
                                label = { Text(b.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                        if (deckFormat != MtgFormat.CASUAL) {
                            FilterChip(
                                selected = onlyLegal,
                                onClick = onToggleOnlyLegal,
                                label = {
                                    Text(
                                        t("Legali", "Legal"),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                        if (deckFormat.usesCommander && hasCommander && selectedBoard != DeckBoard.COMMANDER) {
                            FilterChip(
                                selected = matchColorIdentity,
                                onClick = onToggleMatchColorIdentity,
                                label = {
                                    Text(
                                        t("Identità", "Identity"),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (displayHits.isEmpty()) {
                        Text(
                            text = t(
                                "Nessuna carta trovata per \"$query\".",
                                "No cards found for \"$query\".",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                        ) {
                            items(displayHits, key = { "deck-qa-${it.card.scryfallId}" }) { hit ->
                                val card = hit.card
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 3.dp),
                                ) {
                                    CardThumbnail(
                                        imageUrl = card.imageUriSmall ?: card.imageUriNormal,
                                        contentDescription = card.name,
                                        cornerRadius = 4.dp,
                                        modifier = Modifier.width(30.dp),
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = card.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                                                ManaCostRow(manaCost = mc, symbolSize = 13.dp, spacing = 1.5.dp)
                                            }
                                            Text(
                                                text = "${card.setCode} · ${card.typeLine}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                        }
                                        if (
                                            hit.formatLegality == LegalityStatus.BANNED ||
                                            hit.formatLegality == LegalityStatus.NOT_LEGAL ||
                                            hit.isBannedAsCommander ||
                                            hit.isOutsideColorIdentity ||
                                            hit.isGameChanger
                                        ) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                if (hit.formatLegality == LegalityStatus.BANNED || hit.formatLegality == LegalityStatus.NOT_LEGAL) {
                                                    LegalityBadge(status = hit.formatLegality)
                                                } else if (hit.isBannedAsCommander) {
                                                    Surface(shape = RoundedCornerShape(6.dp), color = ext.bannedBg) {
                                                        Text(
                                                            text = t("Bandita Cmd", "Banned Cmd"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ext.bannedFg,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                                if (hit.isOutsideColorIdentity) {
                                                    Surface(shape = RoundedCornerShape(6.dp), color = ext.restrictedBg) {
                                                        Text(
                                                            text = t("Fuori identità", "Off-color"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ext.restrictedFg,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                                if (hit.isGameChanger) {
                                                    Surface(shape = RoundedCornerShape(6.dp), color = ext.restrictedBg) {
                                                        Text(
                                                            text = "GC",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ext.restrictedFg,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    val existingQty = existingCountByOracleId[card.oracleId] ?: 0
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (existingQty > 0) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    ) {
                                        Text(
                                            text = "${existingQty}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (existingQty > 0) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onAddCard(card, selectedBoard) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text("+1")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
