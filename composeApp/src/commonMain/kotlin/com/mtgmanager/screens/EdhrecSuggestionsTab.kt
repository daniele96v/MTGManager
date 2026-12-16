package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.ResolvedEdhrecRecommendation
import com.mtgmanager.core.ui.components.CardThumbnail
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EdhrecSuggestionsTab(
    hasCommander: Boolean,
    commanderName: String?,
    edhrecProfile: EdhrecCommanderProfile?,
    recommendations: List<ResolvedEdhrecRecommendation>,
    currentDeckCards: List<DeckCardView>,
    isLoading: Boolean,
    onRefreshEdhrec: () -> Unit,
    onAddRecommendedCard: (scryfallId: String, oracleId: String) -> Unit,
    onOpenPickCommander: () -> Unit,
    onCopyCardName: (String) -> Unit,
) {
    val sections = edhrecProfile?.recommendationSections.orEmpty()
    var selectedSectionKey by remember(edhrecProfile?.slug) {
        mutableStateOf(sections.firstOrNull()?.key)
    }
    var onlyOwned by remember { mutableStateOf(false) }
    var hideAlreadyInDeck by remember { mutableStateOf(false) }

    val effectiveSectionKey = selectedSectionKey
        ?.takeIf { key -> sections.any { it.key == key } }
        ?: sections.firstOrNull()?.key

    val inDeckNormNames = remember(currentDeckCards) {
        currentDeckCards
            .filter { it.entry.board != DeckBoard.MAYBEBOARD }
            .map { CommanderBracketKnowledge.normalizeCardName(it.cardName) }
            .toSet()
    }
    val inDeckOracleIds = remember(currentDeckCards) {
        currentDeckCards
            .filter { it.entry.board != DeckBoard.MAYBEBOARD }
            .map { it.entry.oracleId }
            .toSet()
    }

    val visibleCards = remember(recommendations, effectiveSectionKey, onlyOwned, hideAlreadyInDeck, inDeckNormNames, inDeckOracleIds) {
        recommendations.filter { item ->
            val matchesSection = effectiveSectionKey == null || item.sectionKey == effectiveSectionKey
            val matchesOwned = !onlyOwned || item.ownedQuantity > 0
            val alreadyInDeck = (item.oracleId != null && item.oracleId in inDeckOracleIds) ||
                CommanderBracketKnowledge.normalizeCardName(item.recommendation.name) in inDeckNormNames
            val matchesHidden = !hideAlreadyInDeck || !alreadyInDeck
            matchesSection && matchesOwned && matchesHidden
        }
    }

    if (!hasCommander) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = "Scegli prima un Comandante",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Imposta una creatura leggendaria come Comandante per vedere subito le Top Cards, le carte ad Alta Sinergia e i consigli EDHREC pronti da aggiungere con un tocco.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(onClick = onOpenPickCommander) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Scegli Comandante")
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Header card
        item(key = "edhrec-header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Suggerimenti EDHREC",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            val subtitle = if (edhrecProfile != null) {
                                val decksFormatted = if (edhrecProfile.numDecks >= 1000) {
                                    val k = ((edhrecProfile.numDecks / 100.0).roundToInt()) / 10.0
                                    "${k}k mazzi"
                                } else {
                                    "${edhrecProfile.numDecks} mazzi"
                                }
                                "${edhrecProfile.commanderName} · $decksFormatted su EDHREC"
                            } else {
                                commanderName ?: "Comandante"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FilledTonalButton(
                            enabled = !isLoading,
                            onClick = onRefreshEdhrec,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.size(5.dp))
                            Text("Aggiorna")
                        }
                    }

                    // Section selector chips (Top Cards, Alta Sinergia, Nuove Carte, Creature, ...)
                    if (sections.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            sections.forEach { sec ->
                                FilterChip(
                                    selected = effectiveSectionKey == sec.key,
                                    onClick = { selectedSectionKey = sec.key },
                                    label = { Text("${sec.labelIt} (${sec.cards.size})") },
                                )
                            }
                        }
                    }

                    // Quick filters: Only owned / Hide already in deck
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = onlyOwned,
                            onClick = { onlyOwned = !onlyOwned },
                            label = { Text("Solo carte possedute") },
                        )
                        FilterChip(
                            selected = hideAlreadyInDeck,
                            onClick = { hideAlreadyInDeck = !hideAlreadyInDeck },
                            label = { Text("Nascondi già nel mazzo") },
                        )
                    }
                }
            }
        }

        if (isLoading && recommendations.isEmpty()) {
            item(key = "edhrec-loading") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Caricamento Top Cards da EDHREC…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (visibleCards.isEmpty()) {
            item(key = "edhrec-empty") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (recommendations.isEmpty()) {
                            "Nessun suggerimento EDHREC disponibile offline o per questo comandante. Premi \"Aggiorna\" con connessione internet."
                        } else {
                            "Nessuna carta corrisponde ai filtri attivi in questa categoria."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            itemsIndexed(
                items = visibleCards,
                key = { idx, item -> "${item.sectionKey}:${item.recommendation.name}:$idx" },
            ) { _, item ->
                val alreadyInDeck = (item.oracleId != null && item.oracleId in inDeckOracleIds) ||
                    CommanderBracketKnowledge.normalizeCardName(item.recommendation.name) in inDeckNormNames
                EdhrecRecommendationRow(
                    item = item,
                    alreadyInDeck = alreadyInDeck,
                    onAdd = {
                        val scryId = item.scryfallId
                        val oraId = item.oracleId
                        if (scryId != null && oraId != null) {
                            onAddRecommendedCard(scryId, oraId)
                        }
                    },
                    onCopyName = { onCopyCardName(item.recommendation.name) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EdhrecRecommendationRow(
    item: ResolvedEdhrecRecommendation,
    alreadyInDeck: Boolean,
    onAdd: () -> Unit,
    onCopyName: () -> Unit,
) {
    val rec = item.recommendation
    val canAdd = item.scryfallId != null && item.oracleId != null && !alreadyInDeck

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            CardThumbnail(
                imageUrl = item.imageUriSmall ?: item.imageUriNormal,
                contentDescription = rec.name,
                cornerRadius = 5.dp,
                modifier = Modifier.width(40.dp),
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = rec.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onCopyName, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copia nome",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                item.typeLine?.takeIf { it.isNotBlank() }?.let { tl ->
                    Text(
                        text = listOfNotNull(item.manaCost?.takeIf { it.isNotBlank() }, tl).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1B2B4B),
                        contentColor = Color(0xFF93C5FD),
                    ) {
                        Text(
                            text = "${rec.inclusionPercent}% mazzi",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (rec.synergyPercent != 0) {
                        val synSign = if (rec.synergyPercent > 0) "+" else ""
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (rec.synergyPercent > 0) Color(0xFF153429) else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (rec.synergyPercent > 0) Color(0xFF6EE7B7) else MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                text = "$synSign${rec.synergyPercent}% sin.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (item.ownedQuantity > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF3E2912),
                            contentColor = Color(0xFFFCD34D),
                        ) {
                            Text(
                                text = "Posseduta (${item.ownedQuantity}x)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (CommanderBracketKnowledge.isGameChanger(rec.name)) {
                        GameChangerBadge(cardName = rec.name)
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item.unitPrice?.let { price ->
                    Text(
                        text = MoneyFormatter.format(price, item.priceCurrency),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (alreadyInDeck) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF153429),
                        contentColor = Color(0xFF6EE7B7),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text("Nel mazzo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    FilledTonalButton(
                        enabled = canAdd,
                        onClick = onAdd,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.size(3.dp))
                        Text(if (canAdd) "Aggiungi" else "Offline", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
