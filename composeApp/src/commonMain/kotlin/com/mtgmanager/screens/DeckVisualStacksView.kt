package com.mtgmanager.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.WindowWidthClass
import com.mtgmanager.core.ui.components.ArchidektCategoryHeader
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.DeckOwnershipStatusBadge
import com.mtgmanager.core.ui.components.FinishBadge
import com.mtgmanager.core.ui.components.FoilShimmerOverlay
import com.mtgmanager.core.ui.components.MTG_CARD_ASPECT_RATIO
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.components.RarityBadge
import com.mtgmanager.core.ui.components.sectionIconFor
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.ArchidektMicroShape
import com.mtgmanager.core.ui.theme.MtgTheme

private val STACK_SLICE_HEIGHT = 38.dp
private val STACK_COLUMN_WIDTH = 228.dp

/**
 * Archidekt-inspired Visual Stacks view:
 * - Horizontal multi-column board on Desktop/Tablet, vertical collapsible stacks on Compact phones
 * - Overlapping vertical card cascade showing each card's top title + mana cost slice,
 *   while the final card in every stack displays its full 63:88 card artwork.
 */
@Composable
fun DeckVisualStacksView(
    sections: List<Pair<String, List<DeckCardView>>>,
    currency: Currency,
    collapsedSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val widthClass = LocalWindowWidthClass.current
    val isCompact = widthClass == WindowWidthClass.COMPACT

    if (isCompact) {
        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxSize(),
        ) {
            items(sections, key = { "stack-col-${it.first}" }) { (title, cards) ->
                DeckStackColumn(
                    title = title,
                    cards = cards,
                    currency = currency,
                    collapsed = title in collapsedSections,
                    onToggleCollapse = { onToggleSection(title) },
                    onInspectDeckCard = onInspectDeckCard,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            sections.forEach { (title, cards) ->
                DeckStackColumn(
                    title = title,
                    cards = cards,
                    currency = currency,
                    collapsed = title in collapsedSections,
                    onToggleCollapse = { onToggleSection(title) },
                    onInspectDeckCard = onInspectDeckCard,
                    modifier = Modifier.width(STACK_COLUMN_WIDTH),
                )
            }
        }
    }
}

@Composable
private fun DeckStackColumn(
    title: String,
    cards: List<DeckCardView>,
    currency: Currency,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalQty = cards.sumOf { it.entry.totalQuantity }
    val subtotal = cards.sumOf { it.totalPrice ?: 0.0 }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        ArchidektCategoryHeader(
            title = title,
            count = totalQty,
            subtotalValue = subtotal,
            currency = currency,
            icon = sectionIconFor(title),
            collapsed = collapsed,
            onToggleCollapse = onToggleCollapse,
        )

        AnimatedVisibility(visible = !collapsed) {
            Box(modifier = Modifier.fillMaxWidth()) {
                cards.forEachIndexed { idx, card ->
                    val interaction = remember { MutableInteractionSource() }
                    val isHovered by interaction.collectIsHoveredAsState()
                    val topOffset = STACK_SLICE_HEIGHT * idx

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isHovered) 1.5.dp else 1.dp,
                            color = if (isHovered) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Black.copy(alpha = 0.65f)
                            },
                        ),
                        shadowElevation = if (isHovered) 6.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = topOffset)
                            .zIndex(if (isHovered) (cards.size + 10).toFloat() else idx.toFloat())
                            .aspectRatio(MTG_CARD_ASPECT_RATIO)
                            .hoverable(interaction)
                            .clickable { onInspectDeckCard(card.entry.id, card.entry.scryfallId) },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            CardThumbnail(
                                imageUrl = card.imageUriNormal ?: card.imageUriSmall,
                                contentDescription = card.cardName,
                                modifier = Modifier.fillMaxSize(),
                            )
                            FoilShimmerOverlay(
                                finish = card.entry.finish,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (card.entry.totalQuantity > 1) {
                                Surface(
                                    shape = ArchidektMicroShape,
                                    color = Color(0xD9111215),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                ) {
                                    Text(
                                        text = "${card.entry.totalQuantity}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                    )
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
 * Archidekt / Moxfield-inspired ultra-compact Table / Text view grouped under collapsible headers.
 */
@Composable
fun DeckCompactTableView(
    sections: List<Pair<String, List<DeckCardView>>>,
    currency: Currency,
    collapsedSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        sections.forEach { (title, cards) ->
            val totalQty = cards.sumOf { it.entry.totalQuantity }
            val subtotal = cards.sumOf { it.totalPrice ?: 0.0 }
            val isCollapsed = title in collapsedSections

            item(key = "tbl-hdr-$title") {
                Spacer(modifier = Modifier.height(6.dp))
                ArchidektCategoryHeader(
                    title = title,
                    count = totalQty,
                    subtotalValue = subtotal,
                    currency = currency,
                    icon = sectionIconFor(title),
                    collapsed = isCollapsed,
                    onToggleCollapse = { onToggleSection(title) },
                )
            }

            if (!isCollapsed) {
                items(cards, key = { "tbl-${it.entry.id}" }) { card ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(ArchidektControlShape)
                            .clickable { onInspectDeckCard(card.entry.id, card.entry.scryfallId) }
                            .padding(horizontal = 6.dp),
                    ) {
                        // Compact qty stepper
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "−",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ext.bannedFg,
                                modifier = Modifier
                                    .clickable { onDecrement(card.entry.id) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                            Text(
                                text = "${card.entry.totalQuantity}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(18.dp),
                            )
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ext.legalFg,
                                modifier = Modifier
                                    .clickable { onIncrement(card.entry.id) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }

                        RarityBadge(rarity = card.rarity, compact = true)

                        Text(
                            text = card.cardName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        FinishBadge(finish = card.entry.finish)

                        card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                            ManaCostRow(manaCost = mc, symbolSize = 14.dp, spacing = 1.5.dp)
                        }

                        DeckOwnershipStatusBadge(status = card.ownershipStatus, compact = true)

                        Text(
                            text = card.totalPrice?.let { MoneyFormatter.format(it, card.priceCurrency) } ?: "—",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(56.dp),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
