package com.mtgmanager.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.math.roundToInt

/**
 * Archidekt-inspired interactive Mana Curve chart:
 * - Optional Avg MV / Total MV callouts
 * - Subtle horizontal guide line
 * - Animated amber/primary rounded bars
 * - Optional tap-to-focus bucket selection
 */
@Composable
fun ManaCurveChart(
    manaCurve: Map<Int, Int>,
    averageCmc: Double? = null,
    totalManaValue: Double? = null,
    selectedBucket: Int? = null,
    onSelectBucket: ((Int?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val maxBucket = (manaCurve.values.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (averageCmc != null || totalManaValue != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                averageCmc?.let { avg ->
                    val rounded = (avg * 100.0).roundToInt() / 100.0
                    Text(
                        text = t("MV medio: ", "Avg MV: ") + "$rounded",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = ext.metricHighlight,
                    )
                }
                totalManaValue?.let { total ->
                    Text(
                        text = t("MV totale: ", "Total MV: ") + "${total.roundToInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(152.dp)) {
            // Subtle horizontal guide lines
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .padding(top = 6.dp),
            ) {
                (0..7).forEach { bucket ->
                    val count = manaCurve[bucket] ?: 0
                    val targetFraction = if (count > 0) (count.toFloat() / maxBucket.toFloat()).coerceIn(0.08f, 1f) else 0f
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = tween(durationMillis = 360),
                    )
                    val isSelected = selectedBucket == bucket
                    val label = if (bucket == 7) "7+" else bucket.toString()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (onSelectBucket != null && count > 0) {
                                    Modifier.clickable {
                                        onSelectBucket(if (isSelected) null else bucket)
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Text(
                            text = if (count > 0) count.toString() else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        .fillMaxWidth(0.76f)
                                        .fillMaxHeight(animatedFraction)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(if (isSelected) ext.metricHighlight else ext.metricHighlight.copy(alpha = 0.86f))
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.onSurface,
                                                    RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                                                )
                                            } else {
                                                Modifier
                                            },
                                        ),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.76f)
                                        .height(2.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected) ext.metricHighlight else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Archidekt-inspired WUBRG Cost vs Production analytics:
 * - Dual pastel proportional stacked bars at top (Cost vs Production)
 * - Responsive WUBRG cards grid underneath (inactive colors cleanly dimmed)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorDistributionComparison(
    pipCounts: Map<ManaColor, Int>,
    sourceCounts: Map<ManaColor, Int>,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val lang = currentAppLanguage()
    val totalPips = pipCounts.values.sum()
    val totalSources = sourceCounts.values.sum()

    if (totalPips == 0 && totalSources == 0) {
        Text(
            text = t(
                "Aggiungi carte al mazzo per analizzare la distribuzione colori rispetto alle fonti di mana.",
                "Add cards to the deck to analyze color distribution vs mana sources.",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }

    fun colorFor(mana: ManaColor): Color = when (mana) {
        ManaColor.WHITE -> ext.manaWhite
        ManaColor.BLUE -> ext.manaBlue
        ManaColor.BLACK -> ext.manaBlack
        ManaColor.RED -> ext.manaRed
        ManaColor.GREEN -> ext.manaGreen
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        // 1. Stacked Cost vs Production Bars
        if (totalPips > 0) {
            ColorProportionStrip(
                label = t("Costo", "Cost"),
                counts = pipCounts,
                total = totalPips,
                colorFor = ::colorFor,
            )
        }
        if (totalSources > 0) {
            ColorProportionStrip(
                label = t("Fonti", "Production"),
                counts = sourceCounts,
                total = totalSources,
                colorFor = ::colorFor,
            )
        }

        // 2. WUBRG Card Grid
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ManaColor.entries.forEach { mana ->
                val pips = pipCounts[mana] ?: 0
                val sources = sourceCounts[mana] ?: 0
                val isActive = pips > 0 || sources > 0
                val pipPct = if (totalPips > 0) ((pips * 100.0) / totalPips).roundToInt() else 0
                val srcPct = if (totalSources > 0) ((sources * 100.0) / totalSources).roundToInt() else 0
                val barColor = colorFor(mana)

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 126.dp)
                        .alpha(if (isActive) 1f else 0.40f),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ManaPip(color = mana, size = 18.dp)
                            Text(
                                text = mana.localizedLabel(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        ColorMiniBar(label = t("Costo", "Cost"), pct = pipPct, raw = pips, color = barColor)
                        ColorMiniBar(label = t("Fonti", "Prod."), pct = srcPct, raw = sources, color = barColor.copy(alpha = 0.72f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorProportionStrip(
    label: String,
    counts: Map<ManaColor, Int>,
    total: Int,
    colorFor: (ManaColor) -> Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 66.dp),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            ManaColor.entries.forEach { mana ->
                val c = counts[mana] ?: 0
                if (c <= 0) return@forEach
                val pct = ((c * 100.0) / total).roundToInt()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(c.toFloat())
                        .fillMaxHeight()
                        .background(colorFor(mana)),
                ) {
                    if (pct >= 12) {
                        val onSegColor = if (!MtgTheme.extendedColors.isDark && mana != ManaColor.WHITE) Color.White else Color(0xFF141414)
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = onSegColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorMiniBar(
    label: String,
    pct: Int,
    raw: Int,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "$pct% ($raw)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (pct > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(color),
                )
            }
        }
    }
}
