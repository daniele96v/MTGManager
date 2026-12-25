package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektControlShape

/**
 * A single jump target for [SectionJumpRail].
 *
 * @param title the section title as rendered in the list header (e.g. "Creature").
 * @param count number of cards in the section (shown in the tooltip).
 */
data class SectionJumpTarget(
    val title: String,
    val count: Int,
)

/**
 * EDHREC-style vertical quick-navigation rail: one icon per section of the list
 * (Creatures, Instants, Lands…) plus a "back to top" button. Tapping an entry
 * scrolls the list to that section header. On desktop a tooltip shows the full
 * section name on hover; on Android a long-press shows it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionJumpRail(
    targets: List<SectionJumpTarget>,
    activeTitle: String?,
    onJump: (index: Int) -> Unit,
    onScrollToTop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (targets.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp),
        modifier = modifier.width(42.dp).fillMaxHeight(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            targets.forEachIndexed { index, target ->
                RailButton(
                    tooltip = "${target.title} (${target.count})",
                    selected = target.title == activeTitle,
                    onClick = { onJump(index) },
                ) {
                    val icon = sectionIconFor(target.title)
                    if (icon != null) {
                        Icon(icon, contentDescription = target.title, modifier = Modifier.size(18.dp))
                    } else {
                        Text(
                            text = sectionShortLabel(target.title),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 4.dp),
            )
            val backToTopLabel = t("Torna su", "Back to top")
            RailButton(
                tooltip = backToTopLabel,
                selected = false,
                onClick = onScrollToTop,
            ) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = backToTopLabel, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RailButton(
    tooltip: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    @Suppress("DEPRECATION")
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        val colors = MaterialTheme.colorScheme
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(ArchidektControlShape)
                .background(if (selected) colors.primary.copy(alpha = 0.16f) else Color.Transparent)
                .clickable(onClick = onClick),
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(3.dp)
                        .height(22.dp)
                        .background(colors.primary),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides
                        if (selected) colors.primary else colors.onSurfaceVariant,
                ) {
                    content()
                }
            }
        }
    }
}

/** Icon for well-known section titles produced by `CardSortAndGroupEngine`. */
fun sectionIconFor(title: String): ImageVector? = when (title) {
    "Comandante", "Commander" -> Icons.Outlined.WorkspacePremium
    "Creature", "Creatures" -> Icons.Outlined.Pets
    "Planeswalker", "Planeswalkers" -> Icons.Outlined.Person
    "Istantanei", "Instants" -> Icons.Outlined.Bolt
    "Stregonerie", "Sorceries" -> Icons.Outlined.LocalFireDepartment
    "Artefatti", "Artifacts" -> Icons.Outlined.Build
    "Incantesimi", "Enchantments" -> Icons.Outlined.AutoAwesome
    "Battaglie", "Battles" -> Icons.Outlined.Shield
    "Terre", "Lands" -> Icons.Outlined.Landscape
    "Altro", "Other" -> Icons.Outlined.Category
    "Sideboard" -> Icons.Outlined.Inventory2
    "Maybeboard" -> Icons.Outlined.Star
    else -> null
}

/** Compact text fallback for sections without a dedicated icon (mana value, colour, rarity…). */
private fun sectionShortLabel(title: String): String = when {
    title.startsWith("Costo ") -> title.removePrefix("Costo ")
    title.startsWith("Cost ") -> title.removePrefix("Cost ")
    title == "Bianco" || title == "White" -> "W"
    title == "Blu" || title == "Blue" -> "U"
    title == "Nero" || title == "Black" -> "B"
    title == "Rosso" || title == "Red" -> "R"
    title == "Verde" || title == "Green" -> "G"
    title == "Multicolore" || title == "Multicolor" -> "M"
    title == "Incolore" || title == "Colorless" -> "C"
    title == "Mitica" || title == "Mythic" -> "M"
    title == "Rara" || title == "Rare" -> "R"
    title == "Non Comune" || title == "Uncommon" -> "U"
    title == "Comune" || title == "Common" -> "C"
    title.startsWith("Speciale") || title.startsWith("Special") -> "S"
    else -> title.take(2)
}
