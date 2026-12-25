package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.ArchidektMenuShape
import com.mtgmanager.core.ui.theme.ArchidektMicroShape
import com.mtgmanager.core.ui.theme.MtgTheme

/**
 * Archidekt-inspired crisp popover dropdown menu with 4.dp corners and 1.dp hairline border.
 */
@Composable
fun ArchidektDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = ArchidektMenuShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
        content = content,
    )
}

/**
 * Compact muted section header inside an [ArchidektDropdownMenu].
 */
@Composable
fun ArchidektDropdownMenuHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/**
 * Archidekt's crisp 32.dp rectangular dropdown trigger button.
 */
@Composable
fun ArchidektMenuTriggerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showDropdownChevron: Boolean = true,
    selected: Boolean = false,
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    val fgColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = ArchidektControlShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(32.dp)
            .clip(ArchidektControlShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(
                start = if (leadingIcon != null) 8.dp else 10.dp,
                end = if (showDropdownChevron) 5.dp else 10.dp,
            ),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) fgColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (showDropdownChevron) {
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = if (selected) fgColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

/**
 * Crisp 4.dp rectangular Archidekt tag / filter chip replacing puffy Material3 FilterChips.
 */
@Composable
fun ArchidektTagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    count: Int? = null,
    accentColor: Color? = null,
) {
    val activeAccent = accentColor ?: MaterialTheme.colorScheme.primary
    val bgColor = if (selected) {
        activeAccent.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (selected) {
        activeAccent.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val fgColor = if (selected) activeAccent else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = ArchidektControlShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(30.dp)
            .clip(ArchidektControlShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (count != null) {
                Surface(
                    shape = ArchidektMicroShape,
                    color = if (selected) activeAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/**
 * Data item for [ArchidektTabStrip].
 */
data class ArchidektTabItem(
    val label: String,
    val count: Int? = null,
)

/**
 * Clean horizontal underline tab strip inspired by Archidekt & EDHREC.
 */
@Composable
fun ArchidektTabStrip(
    tabs: List<ArchidektTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
) {
    val activeAccent = accentColor ?: MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
        ) {
            tabs.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(ArchidektControlShape)
                        .clickable { onSelect(index) },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.count != null) {
                                Surface(
                                    shape = ArchidektMicroShape,
                                    color = if (isSelected) activeAccent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = item.count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (isSelected) activeAccent else Color.Transparent),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * Archidekt-style collapsible category header bar with:
 * - 3dp left vertical semantic accent bar
 * - Optional category icon
 * - Bold title + compact Qty badge
 * - Optional group price subtotal in amber metric highlight
 * - Hairline vertical divider + collapse/expand chevron cell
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
        shape = ArchidektControlShape,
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
                    .width(3.dp)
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
                shape = ArchidektMicroShape,
                color = barColor.copy(alpha = 0.16f),
                border = BorderStroke(0.75.dp, barColor.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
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
                Spacer(modifier = Modifier.width(8.dp))
                VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.fillMaxHeight(),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(32.dp)
                        .fillMaxHeight(),
                ) {
                    Icon(
                        imageVector = if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
    }
}

/**
 * Archidekt's signature proportional horizontal color-identity strip with slanted ~18° dividers.
 * Renders equal muted pastel WUBRG segments flush underneath deck art crops.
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (activeColors.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(ext.manaColorless.copy(alpha = 0.72f)),
            ) {
                if (showSymbols && height >= 14.dp) {
                    Text(
                        text = "C",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1A1A),
                    )
                }
            }
        } else {
            val segmentColors = activeColors.map { mana ->
                when (mana) {
                    ManaColor.WHITE -> ext.manaWhite
                    ManaColor.BLUE -> ext.manaBlue
                    ManaColor.BLACK -> ext.manaBlack
                    ManaColor.RED -> ext.manaRed
                    ManaColor.GREEN -> ext.manaGreen
                }
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val n = segmentColors.size
                val w = size.width
                val h = size.height
                if (n == 1) {
                    drawRect(color = segmentColors[0])
                } else {
                    val segW = w / n.toFloat()
                    // ~18° slant offset proportional to strip height, capped so narrow segments stay readable
                    val slant = (h * 0.32f).coerceAtMost(segW * 0.25f)
                    for (i in 0 until n) {
                        val x0 = i * segW
                        val x1 = (i + 1) * segW
                        val topLeft = if (i == 0) 0f else x0 + slant
                        val bottomLeft = if (i == 0) 0f else x0 - slant
                        val topRight = if (i == n - 1) w else x1 + slant
                        val bottomRight = if (i == n - 1) w else x1 - slant
                        val path = Path().apply {
                            moveTo(topLeft, 0f)
                            lineTo(topRight, 0f)
                            lineTo(bottomRight, h)
                            lineTo(bottomLeft, h)
                            close()
                        }
                        drawPath(path = path, color = segmentColors[i])
                    }
                    // Crisp dark hairline along each slanted seam
                    val dividerColor = Color(0xFF131417).copy(alpha = 0.55f)
                    for (i in 1 until n) {
                        val x = i * segW
                        drawLine(
                            color = dividerColor,
                            start = Offset(x + slant, 0f),
                            end = Offset(x - slant, h),
                            strokeWidth = 1.25f,
                        )
                    }
                }
            }
            if (showSymbols && height >= 14.dp) {
                Row(modifier = Modifier.fillMaxSize()) {
                    activeColors.forEach { mana ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            ManaPip(color = mana, size = (height - 4.dp).coerceAtLeast(10.dp))
                        }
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
