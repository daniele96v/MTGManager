package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.ui.theme.MtgTheme

enum class CardGridSize(val label: String, val minCellWidth: Dp) {
    SMALL("S", 136.dp),
    MEDIUM("M", 174.dp),
    LARGE("L", 216.dp),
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
    legalityWarning: LegalityStatus? = null,
    onCardClick: () -> Unit,
    onCopyName: () -> Unit,
    onIncrement: (() -> Unit)? = null,
    onDecrement: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val border = when {
        selected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        legalityWarning == LegalityStatus.BANNED || legalityWarning == LegalityStatus.NOT_LEGAL ->
            BorderStroke(1.5.dp, ext.bannedFg.copy(alpha = 0.7f))
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = border,
        modifier = modifier.fillMaxWidth(),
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
                                shape = RoundedCornerShape(7.dp),
                                color = Color.Black.copy(alpha = 0.76f),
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
                                shape = RoundedCornerShape(7.dp),
                                color = ext.restrictedBg.copy(alpha = 0.94f),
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

                // Legality alert pill (top-right)
                if (legalityWarning == LegalityStatus.BANNED || legalityWarning == LegalityStatus.NOT_LEGAL) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.bannedBg.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = legalityWarning.labelIt,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.bannedFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
                            contentDescription = "Copia nome carta",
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
                        Text(
                            text = MoneyFormatter.format(priceAmount, priceCurrency),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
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
                                Icon(Icons.Outlined.Remove, contentDescription = "Diminuisci", modifier = Modifier.size(14.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(onClick = onIncrement),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Aumenta", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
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
