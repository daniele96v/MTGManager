package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.ResolvedEdhrecRecommendation
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.WindowWidthClass
import com.mtgmanager.core.ui.components.ArchidektTabItem
import com.mtgmanager.core.ui.components.ArchidektTabStrip
import com.mtgmanager.core.ui.components.ArchidektTagChip
import com.mtgmanager.core.ui.components.CardArtThumbnail
import com.mtgmanager.core.ui.components.CardDisplayMode
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.components.CardViewOptionsMenu
import com.mtgmanager.core.ui.components.CardVisualGridTile
import com.mtgmanager.core.ui.components.CardZoomLightbox
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektCardShape
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.state.CardInspectorNavItem
import com.mtgmanager.state.CardInspectorOrigin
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
    onInspectCard: (scryfallId: String) -> Unit = {},
    onInspectCardList: ((items: List<CardInspectorNavItem>, index: Int, onNotFound: () -> Unit) -> Unit)? = null,
) {
    val widthClass = LocalWindowWidthClass.current
    val sections = edhrecProfile?.recommendationSections.orEmpty()
    var selectedSectionKey by remember(edhrecProfile?.slug) {
        mutableStateOf(sections.firstOrNull()?.key)
    }
    var onlyOwned by remember { mutableStateOf(false) }
    var hideAlreadyInDeck by remember { mutableStateOf(false) }
    var isGridView by remember { mutableStateOf(false) }
    var gridSize by remember { mutableStateOf(CardGridSize.MEDIUM) }
    var fallbackZoomCard by remember { mutableStateOf<Pair<String, String>?>(null) }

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
    val navItems = remember(visibleCards) {
        visibleCards.mapIndexed { idx, item ->
            CardInspectorNavItem(
                origin = CardInspectorOrigin.PREVIEW,
                entryId = "edhrec-${item.sectionKey}-$idx",
                scryfallId = item.scryfallId,
                cardName = item.recommendation.name,
            )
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
                        text = t("Scegli prima un Comandante", "Choose a Commander first"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = t("Imposta una creatura leggendaria come Comandante per vedere subito le Top Cards, le carte ad Alta Sinergia e i consigli EDHREC pronti da aggiungere con un tocco.", "Set a legendary creature as Commander to immediately view Top Cards, High Synergy cards, and EDHREC recommendations ready to add in one tap."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(onClick = onOpenPickCommander) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Scegli Comandante", "Pick Commander"))
                    }
                }
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val hSpacing = gridSize.gridHorizontalSpacing(widthClass)
        val gridCols = if (widthClass == WindowWidthClass.COMPACT) {
            gridSize.compactColumnCount
        } else {
            ((maxWidth - 32.dp + hSpacing) / (gridSize.minCellWidth + hSpacing))
                .toInt()
                .coerceAtLeast(1)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
        // Header card
        item(key = "edhrec-header") {
            Surface(
                shape = ArchidektCardShape,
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
                                    text = t("Suggerimenti EDHREC", "EDHREC Suggestions"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            val subtitle = if (edhrecProfile != null) {
                                val decksFormatted = if (edhrecProfile.numDecks >= 1000) {
                                    val k = ((edhrecProfile.numDecks / 100.0).roundToInt()) / 10.0
                                    t("${k}k mazzi", "${k}k decks")
                                } else {
                                    t("${edhrecProfile.numDecks} mazzi", "${edhrecProfile.numDecks} decks")
                                }
                                t("${edhrecProfile.commanderName} · $decksFormatted su EDHREC", "${edhrecProfile.commanderName} · $decksFormatted on EDHREC")
                            } else {
                                commanderName ?: t("Comandante", "Commander")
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
                            Text(t("Aggiorna", "Refresh"))
                        }
                    }

                    // Section underline tabs (Top Cards, High Synergy, New Cards, Creatures, ...)
                    if (sections.isNotEmpty()) {
                        val lang = currentAppLanguage()
                        val tabItems = remember(sections, lang) {
                            sections.map { sec -> ArchidektTabItem(label = sec.localizedLabel(lang), count = sec.cards.size) }
                        }
                        val selectedIdx = sections.indexOfFirst { it.key == effectiveSectionKey }.coerceAtLeast(0)
                        ArchidektTabStrip(
                            tabs = tabItems,
                            selectedIndex = selectedIdx,
                            onSelect = { idx -> selectedSectionKey = sections[idx].key },
                        )
                    }

                    // Quick filters: View toggle / Only owned / Hide already in deck
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        CardViewOptionsMenu(
                            displayMode = if (isGridView) CardDisplayMode.GRID else CardDisplayMode.LIST,
                            gridSize = gridSize,
                            showTableOption = false,
                            onSelectDisplayMode = { mode -> isGridView = mode == CardDisplayMode.GRID },
                            onSelectGridSize = { gridSize = it },
                        )
                        ArchidektTagChip(
                            label = t("Solo carte possedute", "Owned cards only"),
                            selected = onlyOwned,
                            onClick = { onlyOwned = !onlyOwned },
                        )
                        ArchidektTagChip(
                            label = t("Nascondi già nel mazzo", "Hide cards already in deck"),
                            selected = hideAlreadyInDeck,
                            onClick = { hideAlreadyInDeck = !hideAlreadyInDeck },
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
                        text = t("Caricamento Top Cards da EDHREC…", "Loading Top Cards from EDHREC…"),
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
                            t("Nessun suggerimento EDHREC disponibile offline o per questo comandante. Premi \"Aggiorna\" con connessione internet.", "No EDHREC suggestions available offline or for this commander. Tap \"Refresh\" with an internet connection.")
                        } else {
                            t("Nessuna carta corrisponde ai filtri attivi in questa categoria.", "No cards match the active filters in this category.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else if (isGridView) {
            val isCompactTile = gridSize.isCompactTile(widthClass)
            val rows = visibleCards.chunked(gridCols)
            itemsIndexed(
                items = rows,
                key = { idx, row -> "edhrec-grid-$idx-${row.firstOrNull()?.recommendation?.name}" },
            ) { _, rowCards ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(hSpacing),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowCards.forEach { item ->
                        val rec = item.recommendation
                        val cardIdx = visibleCards.indexOf(item).coerceAtLeast(0)
                        val alreadyInDeck = (item.oracleId != null && item.oracleId in inDeckOracleIds) ||
                            CommanderBracketKnowledge.normalizeCardName(rec.name) in inDeckNormNames
                        val scryId = item.scryfallId
                        val oraId = item.oracleId
                        val canAdd = scryId != null && oraId != null && !alreadyInDeck
                        CardVisualGridTile(
                            cardName = rec.name,
                            imageUrl = item.imageUriNormal ?: item.imageUriSmall,
                            subtitle = "",
                            priceAmount = item.unitPrice,
                            priceCurrency = item.priceCurrency,
                            quantity = item.ownedQuantity.takeIf { it > 0 },
                            isGameChanger = CommanderBracketKnowledge.isGameChanger(rec.name),
                            footerSlot = if (!isCompactTile) {
                                {
                                    EdhrecStatPod(
                                        inclusionPercent = rec.inclusionPercent,
                                        synergyPercent = rec.synergyPercent,
                                        ownedQuantity = item.ownedQuantity,
                                        alreadyInDeck = alreadyInDeck,
                                    )
                                }
                            } else {
                                null
                            },
                            onCardClick = {
                                val zoomUrl = item.imageUriNormal ?: item.imageUriSmall
                                val onFallback: () -> Unit = {
                                    if (!zoomUrl.isNullOrBlank()) {
                                        fallbackZoomCard = zoomUrl to rec.name
                                    }
                                }
                                if (onInspectCardList != null) {
                                    onInspectCardList(navItems, cardIdx, onFallback)
                                } else if (!scryId.isNullOrBlank()) {
                                    onInspectCard(scryId)
                                } else {
                                    onFallback()
                                }
                            },
                            onCopyName = { onCopyCardName(rec.name) },
                            onIncrement = if (canAdd) {
                                { onAddRecommendedCard(scryId, oraId) }
                            } else {
                                null
                            },
                            compactTile = isCompactTile,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(gridCols - rowCards.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(
                items = visibleCards,
                key = { idx, item -> "${item.sectionKey}:${item.recommendation.name}:$idx" },
            ) { cardIdx, item ->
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
                    onInspect = {
                        val scryId = item.scryfallId
                        val zoomUrl = item.imageUriNormal ?: item.imageUriSmall
                        val onFallback: () -> Unit = {
                            if (!zoomUrl.isNullOrBlank()) {
                                fallbackZoomCard = zoomUrl to item.recommendation.name
                            }
                        }
                        if (onInspectCardList != null) {
                            onInspectCardList(navItems, cardIdx, onFallback)
                        } else if (!scryId.isNullOrBlank()) {
                            onInspectCard(scryId)
                        } else {
                            onFallback()
                        }
                    },
                )
            }
        }
        }
    }

    fallbackZoomCard?.let { (url, title) ->
        CardZoomLightbox(
            imageUrl = url,
            cardName = title,
            onDismiss = { fallbackZoomCard = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EdhrecRecommendationRow(
    item: ResolvedEdhrecRecommendation,
    alreadyInDeck: Boolean,
    onAdd: () -> Unit,
    onCopyName: () -> Unit,
    onInspect: () -> Unit,
) {
    val rec = item.recommendation
    val canAdd = item.scryfallId != null && item.oracleId != null && !alreadyInDeck

    Card(
        shape = ArchidektCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            EdhrecInclusionArcGauge(
                percent = rec.inclusionPercent,
                size = 42.dp,
            )

            CardArtThumbnail(
                artCropUrl = item.imageUriArtCrop,
                fallbackUrl = item.imageUriNormal ?: item.imageUriSmall,
                contentDescription = rec.name,
                modifier = Modifier
                    .width(84.dp)
                    .height(60.dp)
                    .clickable(onClick = onInspect),
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = rec.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    IconButton(onClick = onCopyName, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = t("Copia nome", "Copy name"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                item.typeLine?.takeIf { it.isNotBlank() }?.let { tl ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        item.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                            ManaCostRow(manaCost = mc, symbolSize = 13.dp, spacing = 1.5.dp)
                        }
                        Text(
                            text = tl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val ext = MtgTheme.extendedColors
                    if (rec.synergyPercent != 0) {
                        val synSign = if (rec.synergyPercent > 0) "+" else ""
                        val synBg = if (rec.synergyPercent > 0) ext.legalBg else ext.bannedBg
                        val synFg = if (rec.synergyPercent > 0) ext.legalFg else ext.bannedFg
                        Surface(
                            shape = ArchidektControlShape,
                            color = synBg,
                            contentColor = synFg,
                            border = BorderStroke(0.75.dp, synFg.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = t(
                                    "${if (rec.synergyPercent > 0) "▲" else "▼"} $synSign${rec.synergyPercent}% sin.",
                                    "${if (rec.synergyPercent > 0) "▲" else "▼"} $synSign${rec.synergyPercent}% syn.",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (item.ownedQuantity > 0) {
                        Surface(
                            shape = ArchidektControlShape,
                            color = ext.restrictedBg,
                            contentColor = ext.restrictedFg,
                            border = BorderStroke(0.75.dp, ext.restrictedFg.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = t("Posseduta (${item.ownedQuantity}x)", "Owned (${item.ownedQuantity}x)"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
                        fontWeight = FontWeight.Bold,
                        color = MtgTheme.extendedColors.metricHighlight,
                    )
                }

                if (alreadyInDeck) {
                    Surface(
                        shape = ArchidektControlShape,
                        color = MtgTheme.extendedColors.legalBg,
                        contentColor = MtgTheme.extendedColors.legalFg,
                        border = BorderStroke(0.75.dp, MtgTheme.extendedColors.legalFg.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text(t("Nel mazzo", "In deck"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    FilledTonalButton(
                        enabled = canAdd,
                        onClick = onAdd,
                        shape = ArchidektControlShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.size(3.dp))
                        Text(if (canAdd) t("Aggiungi", "Add") else "Offline", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * EDHREC-inspired 260° circular arc inclusion gauge.
 */
@Composable
private fun EdhrecInclusionArcGauge(
    percent: Int,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val clamped = percent.coerceIn(0, 100)
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val arcColor = when {
        clamped >= 50 -> ext.legalFg
        clamped >= 25 -> ext.metricHighlight
        else -> Color(0xFFEF4444)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.5.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = androidx.compose.ui.geometry.Size(
                width = this.size.width - strokeWidth,
                height = this.size.height - strokeWidth,
            )
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            if (clamped > 0) {
                drawArc(
                    color = arcColor,
                    startAngle = 140f,
                    sweepAngle = 260f * (clamped / 100f),
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = "$clamped%",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (size >= 40.dp) 10.sp else 9.sp,
                lineHeight = 10.sp,
            ),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * EDHREC-inspired 3-column stat footer pod tucked cleanly below grid card metadata.
 */
@Composable
private fun EdhrecStatPod(
    inclusionPercent: Int,
    synergyPercent: Int,
    ownedQuantity: Int,
    alreadyInDeck: Boolean,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val synColor = when {
        synergyPercent > 0 -> ext.legalFg
        synergyPercent < 0 -> ext.bannedFg
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val synText = when {
        synergyPercent > 0 -> "▲ +$synergyPercent%"
        synergyPercent < 0 -> "▼ $synergyPercent%"
        else -> "0%"
    }
    val statusText = when {
        alreadyInDeck -> t("Sì", "Yes")
        ownedQuantity > 0 -> "${ownedQuantity}×"
        else -> "—"
    }
    val statusLabel = if (alreadyInDeck) t("MAZZO", "DECK") else t("POSSED.", "OWNED")
    val statusColor = when {
        alreadyInDeck -> ext.legalFg
        ownedQuantity > 0 -> ext.restrictedFg
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 5.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f),
            ) {
                EdhrecInclusionArcGauge(percent = inclusionPercent, size = 30.dp)
                Text(
                    text = t("INCL.", "INCL."),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight())
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = synText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = synColor,
                    maxLines = 1,
                )
                Text(
                    text = t("SINERG.", "SYN."),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight())
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor,
                    maxLines = 1,
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
