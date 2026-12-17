package com.mtgmanager.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme

@Composable
fun ManaCurveChart(
    manaCurve: Map<Int, Int>,
    modifier: Modifier = Modifier,
) {
    val maxBucket = (manaCurve.values.maxOrNull() ?: 1).coerceAtLeast(1)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .padding(top = 8.dp),
    ) {
        (0..7).forEach { bucket ->
            val count = manaCurve[bucket] ?: 0
            val fraction = (count.toFloat() / maxBucket.toFloat()).coerceIn(0f, 1f)
            val label = if (bucket == 7) "7+" else bucket.toString()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Text(
                    text = if (count > 0) count.toString() else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .fillMaxHeight(fraction.coerceAtLeast(0.08f))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun ColorDistributionComparison(
    pipCounts: Map<ManaColor, Int>,
    sourceCounts: Map<ManaColor, Int>,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val totalPips = pipCounts.values.sum().coerceAtLeast(1)
    val totalSources = sourceCounts.values.sum().coerceAtLeast(1)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        ManaColor.entries.forEach { color ->
            val pips = pipCounts[color] ?: 0
            val sources = sourceCounts[color] ?: 0
            if (pips == 0 && sources == 0) return@forEach

            val pipPct = (pips * 100) / totalPips
            val srcPct = (sources * 100) / totalSources
            val barColor = when (color) {
                ManaColor.WHITE -> ext.manaWhite
                ManaColor.BLUE -> ext.manaBlue
                ManaColor.BLACK -> ext.manaBlack
                ManaColor.RED -> ext.manaRed
                ManaColor.GREEN -> ext.manaGreen
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ManaPip(color = color, size = 22.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${t("Simboli mana", "Mana pips")}: $pips ($pipPct%)",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = "${t("Fonti terre", "Land sources")}: $sources ($srcPct%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                    }
                    // Pips bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((pips.toFloat() / totalPips.toFloat()).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(barColor),
                        )
                    }
                    // Sources bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((sources.toFloat() / totalSources.toFloat()).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(barColor.copy(alpha = 0.52f)),
                        )
                    }
                }
            }
        }
        if (pipCounts.values.sum() == 0 && sourceCounts.values.sum() == 0) {
            Text(
                text = t(
                    "Aggiungi carte al mazzo per analizzare la distribuzione colori rispetto alle fonti di mana.",
                    "Add cards to the deck to analyze color distribution vs mana sources.",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
