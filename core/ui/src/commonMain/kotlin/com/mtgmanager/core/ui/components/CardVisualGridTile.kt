package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardRarity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckCardOwnershipStatus
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.ui.adaptive.WindowWidthClass
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektCardShape
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.ArchidektMicroShape
import com.mtgmanager.core.ui.theme.MtgTheme

enum class CardGridSize(
    val label: String,
    val minCellWidth: Dp,
    val compactColumnCount: Int,
) {
    SMALL("S", 130.dp, 4),
    MEDIUM("M", 185.dp, 2),
    LARGE("L", 255.dp, 1);

    fun toGridCells(widthClass: WindowWidthClass): GridCells = when (widthClass) {
        WindowWidthClass.COMPACT -> GridCells.Fixed(compactColumnCount)
        WindowWidthClass.MEDIUM, WindowWidthClass.EXPANDED -> GridCells.Adaptive(minSize = minCellWidth)
    }

    fun gridHorizontalSpacing(widthClass: WindowWidthClass): Dp =
        if (widthClass == WindowWidthClass.COMPACT && this == SMALL) 5.dp else 10.dp

    fun gridVerticalSpacing(widthClass: WindowWidthClass): Dp =
        if (widthClass == WindowWidthClass.COMPACT && this == SMALL) 6.dp else 12.dp

    fun isCompactTile(widthClass: WindowWidthClass): Boolean =
        widthClass == WindowWidthClass.COMPACT && this == SMALL
}

/**
 * EDHREC / Archidekt-inspired visual card tile for image grids across Catalog, Collection, and Decks:
 * - Full 63:88 HD card image with top quantity pill & quick +/- controls
 * - Compact dark bottom metadata strip with selectable card name, 1-click copy, and price
 */
@Composable
fun CardVisualGridTile(
    cardName: String,
    imageUrl: String?,
    subtitle: String,
    priceAmount: Double?,
    priceCurrency: Currency,
    selected: Boolean = false,
    quantity: Int? = null,
    proxyCount: Int = 0,
    isCommander: Boolean = false,
    onToggleCommander: (() -> Unit)? = null,
    legalityWarning: LegalityStatus? = null,
    ownershipStatus: DeckCardOwnershipStatus? = null,
    onCardClick: () -> Unit,
    onCopyName: () -> Unit,
    onIncrement: (() -> Unit)? = null,
    onDecrement: (() -> Unit)? = null,
    compactTile: Boolean = false,
    finish: CardFinish = CardFinish.NONFOIL,
    rarity: CardRarity? = null,
    isGameChanger: Boolean = false,
    footerSlot: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val border = when {
        selected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        isCommander -> BorderStroke(1.5.dp, Color(0xFFF59E0B))
        legalityWarning == LegalityStatus.BANNED || legalityWarning == LegalityStatus.NOT_LEGAL ->
            BorderStroke(1.5.dp, ext.bannedFg.copy(alpha = 0.7f))
        isHovered -> BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    if (compactTile) {
        Surface(
            shape = ArchidektControlShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = border,
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onCardClick),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    CardThumbnail(
                        imageUrl = imageUrl,
                        contentDescription = cardName,
                        cornerRadius = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(2.dp),
                    )
                    if (quantity != null || proxyCount > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp),
                        ) {
                            if (quantity != null) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = Color.Black.copy(alpha = 0.80f),
                                ) {
                                    Text(
                                        text = "${quantity}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            if (proxyCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = ext.restrictedBg.copy(alpha = 0.94f),
                                ) {
                                    Text(
                                        text = "${proxyCount}P",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.restrictedFg,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (onToggleCommander != null) {
                        CommanderCrownButton(
                            isCommander = isCommander,
                            onClick = onToggleCommander,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp),
                        )
                    }
                    if (ownershipStatus != null) {
                        val dotColor = when (ownershipStatus) {
                            DeckCardOwnershipStatus.OWNED -> ext.legalFg
                            DeckCardOwnershipStatus.SHARED -> ext.restrictedFg
                            DeckCardOwnershipStatus.MISSING -> ext.bannedFg
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = cardName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = MoneyFormatter.format(priceAmount, priceCurrency),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.metricHighlight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        return
    }

    Surface(
        shape = ArchidektCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .hoverable(interactionSource),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Image + clean floating overlay pills
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCardClick),
            ) {
                CardThumbnail(
                    imageUrl = imageUrl,
                    contentDescription = cardName,
                    cornerRadius = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                )
                FoilShimmerOverlay(
                    finish = finish,
                    modifier = Modifier
                        .matchParentSize()
                        .padding(3.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )

                // Quantity & optional Proxy pill (top-left)
                if (quantity != null || proxyCount > 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        if (quantity != null) {
                            Surface(
                                shape = ArchidektMicroShape,
                                color = Color.Black.copy(alpha = 0.80f),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                            ) {
                                Text(
                                    text = "${quantity}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (proxyCount > 0) {
                            Surface(
                                shape = ArchidektMicroShape,
                                color = ext.restrictedBg.copy(alpha = 0.94f),
                                border = BorderStroke(0.75.dp, ext.restrictedFg.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "${proxyCount}P",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.restrictedFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                // Top-right floating overlays: Commander crown button & optional legality alert pill
                val hasLegalityWarning = legalityWarning == LegalityStatus.BANNED || legalityWarning == LegalityStatus.NOT_LEGAL
                if (onToggleCommander != null || hasLegalityWarning) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        if (onToggleCommander != null) {
                            CommanderCrownButton(
                                isCommander = isCommander,
                                onClick = onToggleCommander,
                            )
                        }
                        if (legalityWarning == LegalityStatus.BANNED || legalityWarning == LegalityStatus.NOT_LEGAL) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.bannedBg.copy(alpha = 0.92f),
                            ) {
                                Text(
                                    text = legalityWarning.localizedLabel(currentAppLanguage()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.bannedFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                // EDHREC-inspired protruding Game Changer flag tab on right edge
                if (isGameChanger) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp),
                        color = ext.gameChangerAccent,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = if (onToggleCommander != null) 42.dp else 10.dp)
                            .size(width = 22.dp, height = 20.dp),
                    ) {
                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.StarOutline,
                                contentDescription = "Game Changer",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
                if (ownershipStatus != null) {
                    val (pillBg, pillFg) = when (ownershipStatus) {
                        DeckCardOwnershipStatus.OWNED -> ext.legalBg to ext.legalFg
                        DeckCardOwnershipStatus.SHARED -> ext.restrictedBg to ext.restrictedFg
                        DeckCardOwnershipStatus.MISSING -> ext.bannedBg to ext.bannedFg
                    }
                    Surface(
                        shape = ArchidektMicroShape,
                        color = pillBg.copy(alpha = 0.94f),
                        border = BorderStroke(0.75.dp, pillFg.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = ownershipStatus.localizedLabel(currentAppLanguage()),
                            style = MaterialTheme.typography.labelSmall,
                            color = pillFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        )
                    }
                }
            }

            // Bottom EDHREC-style dark info bar (selectable name + copy button + price + quick +/-)
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cardName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onCopyName,
                        modifier = Modifier.size(22.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = t("Copia nome carta", "Copy card name"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = MoneyFormatter.format(priceAmount, priceCurrency),
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.metricHighlight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            rarity?.let { RarityBadge(rarity = it, compact = true) }
                            FinishBadge(finish = finish)
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (onDecrement != null && onIncrement != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(onClick = onDecrement),
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = t("Diminuisci", "Decrease"), modifier = Modifier.size(14.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(onClick = onIncrement),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = t("Aumenta", "Increase"), modifier = Modifier.size(14.dp))
                            }
                        }
                    } else if (onIncrement != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable(onClick = onIncrement),
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = t("Aggiungi in collezione", "Add to collection"),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
            if (footerSlot != null) {
                footerSlot()
            }
        }
    }
}

/**
 * Crisp vector royal crown toggle button for selecting/deselecting a Legendary card as Commander.
 */
@Composable
fun CommanderCrownButton(
    isCommander: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeGold = Color(0xFFFCD34D)
    val activeBg = Color(0xFF3E2912).copy(alpha = 0.94f)
    val activeBorder = Color(0xFFF59E0B)
    val inactiveBg = Color.Black.copy(alpha = 0.72f)
    val inactiveStroke = Color.White.copy(alpha = 0.85f)
    val desc = if (isCommander) {
        t("Rimuovi come Comandante", "Remove as Commander")
    } else {
        t("Imposta come Comandante", "Set as Commander")
    }

    Surface(
        shape = CircleShape,
        color = if (isCommander) activeBg else inactiveBg,
        border = BorderStroke(
            width = if (isCommander) 1.5.dp else 1.dp,
            color = if (isCommander) activeBorder else Color.White.copy(alpha = 0.35f),
        ),
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .semantics { contentDescription = desc }
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                val crownPath = Path().apply {
                    moveTo(w * 0.10f, h * 0.78f)
                    lineTo(w * 0.16f, h * 0.30f)
                    lineTo(w * 0.36f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.64f, h * 0.54f)
                    lineTo(w * 0.84f, h * 0.30f)
                    lineTo(w * 0.90f, h * 0.78f)
                    close()
                }
                if (isCommander) {
                    drawPath(path = crownPath, color = activeGold, style = Fill)
                    drawLine(
                        color = activeGold,
                        start = Offset(w * 0.12f, h * 0.88f),
                        end = Offset(w * 0.88f, h * 0.88f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawPath(
                        path = crownPath,
                        color = inactiveStroke,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    drawLine(
                        color = inactiveStroke,
                        start = Offset(w * 0.14f, h * 0.88f),
                        end = Offset(w * 0.86f, h * 0.88f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/**
 * Compact EDHREC-style S / M / L grid size segmented control.
 */
@Composable
fun GridSizeSelector(
    selectedSize: CardGridSize,
    onSizeSelected: (CardGridSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(2.dp),
        ) {
            CardGridSize.entries.forEach { size ->
                val isSelected = size == selectedSize
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        )
                        .clickable { onSizeSelected(size) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = size.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
