package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.ui.theme.MtgTheme

/**
 * Archidekt-style collapsible category header bar with:
 * - 4dp left vertical semantic accent bar
 * - Optional category icon
 * - Bold title + compact Qty pill
 * - Optional group price subtotal in amber metric highlight
 * - Optional collapse/expand chevron
 */
@Composable
fun ArchidektCategoryHeader(
    title: String,
    count: Int,
    subtotalValue: Double? = null,
    currency: Currency = Currency.EUR,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    collapsed: Boolean = false,
    onToggleCollapse: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val barColor = accentColor ?: ext.categoryAccent(title)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onToggleCollapse != null) {
                    Modifier.clickable(onClick = onToggleCollapse)
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(barColor),
            )
            Spacer(modifier = Modifier.width(10.dp))
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = barColor.copy(alpha = 0.16f),
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (subtotalValue != null && subtotalValue > 0.0) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = MoneyFormatter.format(subtotalValue, currency),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.metricHighlight,
                    maxLines = 1,
                )
            }
            if (onToggleCollapse != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}

/**
 * Archidekt's signature proportional horizontal color-identity strip.
 * Renders equal or weighted pastel WUBRG segments flush underneath deck art crops.
 */
@Composable
fun ProportionalColorBar(
    colorIdentityMask: Int,
    height: Dp = 6.dp,
    showSymbols: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val activeColors = ManaColor.entries.filter { (colorIdentityMask and it.bit) != 0 }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (activeColors.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(ext.manaColorless.copy(alpha = 0.72f)),
            ) {
                if (showSymbols) {
                    Text(
                        text = "C",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1A1A),
                    )
                }
            }
        } else {
            activeColors.forEach { mana ->
                val segColor = when (mana) {
                    ManaColor.WHITE -> ext.manaWhite
                    ManaColor.BLUE -> ext.manaBlue
                    ManaColor.BLACK -> ext.manaBlack
                    ManaColor.RED -> ext.manaRed
                    ManaColor.GREEN -> ext.manaGreen
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(segColor),
                ) {
                    if (showSymbols && height >= 14.dp) {
                        ManaPip(color = mana, size = (height - 4.dp).coerceAtLeast(10.dp))
                    }
                }
            }
        }
    }
}

/**
 * Subtle iridescent diagonal sheen overlay for Foil / Etched / Textured card finishes.
 */
@Composable
fun FoilShimmerOverlay(
    finish: CardFinish,
    modifier: Modifier = Modifier,
) {
    if (finish == CardFinish.NONFOIL) return
    val brush = when (finish) {
        CardFinish.ETCHED -> Brush.linearGradient(
            colors = listOf(
                Color(0x28FFD700),
                Color.Transparent,
                Color(0x22E3B354),
                Color.Transparent,
                Color(0x28C084FC),
            ),
            start = Offset.Zero,
            end = Offset(300f, 420f),
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color(0x1F56DC9C),
                Color(0x1A60A5FA),
                Color(0x24A78BFA),
                Color(0x1AF472B6),
                Color(0x1FFCD34D),
            ),
            start = Offset.Zero,
            end = Offset(300f, 420f),
        )
    }
    Box(modifier = modifier.background(brush))
}

/**
 * Unified modern empty state card replacing ad-hoc empty labels.
 */
@Composable
fun MtgEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.padding(24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

/**
 * Pure Kotlin parser for #RRGGBB or #AARRGGBB hex strings (KMP-safe, no android.graphics dependency).
 */
fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    return when (cleaned.length) {
        6 -> cleaned.toLongOrNull(16)?.let { Color(it or 0xFF000000L) }
        8 -> cleaned.toLongOrNull(16)?.let { Color(it) }
        else -> null
    }
}
