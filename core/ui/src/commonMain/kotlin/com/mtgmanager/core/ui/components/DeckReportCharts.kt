package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.model.ColorScrewRiskCard
import com.mtgmanager.core.model.ColorSourceBreakdown
import com.mtgmanager.core.model.DeckRadarAxis
import com.mtgmanager.core.model.LandDropTurnOdds
import com.mtgmanager.core.model.ManaSourceBreakdown
import com.mtgmanager.core.model.ManabaseAnalysisReport
import com.mtgmanager.core.model.OnCurveTurnPoint
import com.mtgmanager.core.model.OpeningHandSourceOdds
import com.mtgmanager.core.model.ReportLetterGrade
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Compose Canvas 6-axis Radar (Spider) Chart visualizing a deck's power profile
 * (Manabase, Speed, Consistency, Interaction, Synergy, Closing Power) with an accessible
 * numeric breakdown beside/below it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckRadarChart(
    axes: List<DeckRadarAxis>,
    modifier: Modifier = Modifier,
) {
    if (axes.size < 3) return
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceDot = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    val lang = currentAppLanguage()
    val axisColors = axes.map { gradeColorForScore(it.score) }
    val labelStyle = TextStyle(
        color = onSurfaceColor,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
    val scoreStyle = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
    )
    val ringTextStyle = TextStyle(
        color = mutedColor.copy(alpha = 0.70f),
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium,
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
            ) {
                val count = axes.size
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = minOf(size.width * 0.25f, size.height * 0.33f).coerceAtLeast(52f)
                val stepAngle = (2.0 * PI) / count.toDouble()
                val startAngle = -PI / 2.0

                fun pointAt(index: Int, fraction: Float): Offset {
                    val angle = startAngle + index * stepAngle
                    val r = maxRadius * fraction
                    return Offset(
                        x = center.x + (r * cos(angle)).toFloat(),
                        y = center.y + (r * sin(angle)).toFloat(),
                    )
                }

                // 4 concentric rings (25%, 50%, 75%, 100%)
                listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { ring ->
                    val ringPath = Path().apply {
                        for (i in 0 until count) {
                            val pt = pointAt(i, ring)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(
                        path = ringPath,
                        color = gridColor.copy(alpha = if (ring == 1.0f) 0.9f else 0.5f),
                        style = Stroke(width = if (ring == 1.0f) 1.6f else 1f),
                    )
                }

                // Subtle 50 / 100 scale ticks along the top vertical spoke
                listOf(0.50f to "50", 1.0f to "100").forEach { (ring, tick) ->
                    val measured = textMeasurer.measure(tick, ringTextStyle)
                    val yTick = center.y - maxRadius * ring - measured.size.height / 2f
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(center.x + 5f, yTick),
                    )
                }

                // Radial spokes
                for (i in 0 until count) {
                    val outer = pointAt(i, 1.0f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.60f),
                        start = center,
                        end = outer,
                        strokeWidth = 1.1f,
                    )
                }

                // Filled score polygon
                val scorePoints = axes.mapIndexed { idx, axis ->
                    pointAt(idx, (axis.score / 100f).coerceIn(0.06f, 1f))
                }
                val scorePath = Path().apply {
                    scorePoints.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
                drawPath(path = scorePath, color = primaryColor.copy(alpha = 0.26f))
                drawPath(path = scorePath, color = primaryColor, style = Stroke(width = 2.6f))

                // Vertex dots (color-coded by each axis grade)
                scorePoints.forEachIndexed { idx, pt ->
                    val dotColor = axisColors[idx]
                    drawCircle(color = surfaceDot, radius = 6f, center = pt)
                    drawCircle(color = dotColor, radius = 4.3f, center = pt)
                }

                // Axis name + numeric score directly at each of the 6 vertices
                val labelPad = 12f
                axes.forEachIndexed { idx, axis ->
                    val angle = startAngle + idx * stepAngle
                    val cosA = cos(angle).toFloat()
                    val sinA = sin(angle).toFloat()
                    val outer = pointAt(idx, 1.0f)

                    val nameLayout = textMeasurer.measure(axis.localizedShortLabel(lang), labelStyle)
                    val scoreLayout = textMeasurer.measure("${axis.score}/100", scoreStyle.copy(color = axisColors[idx]))
                    val blockW = maxOf(nameLayout.size.width, scoreLayout.size.width).toFloat()
                    val blockH = (nameLayout.size.height + scoreLayout.size.height + 2).toFloat()

                    val anchorX = outer.x + cosA * labelPad
                    val anchorY = outer.y + sinA * labelPad

                    val rawLeft = when {
                        cosA > 0.25f -> anchorX
                        cosA < -0.25f -> anchorX - blockW
                        else -> anchorX - blockW / 2f
                    }
                    val rawTop = when {
                        sinA < -0.65f -> anchorY - blockH
                        sinA > 0.65f -> anchorY
                        else -> anchorY - blockH / 2f
                    }

                    val blockLeft = rawLeft.coerceIn(4f, (size.width - blockW - 4f).coerceAtLeast(4f))
                    val blockTop = rawTop.coerceIn(4f, (size.height - blockH - 4f).coerceAtLeast(4f))

                    // Align score neatly under label (centered for top/bottom, left for right side, right for left side)
                    val nameOffsetX = when {
                        cosA > 0.25f -> 0f
                        cosA < -0.25f -> blockW - nameLayout.size.width
                        else -> (blockW - nameLayout.size.width) / 2f
                    }
                    val scoreOffsetX = when {
                        cosA > 0.25f -> 0f
                        cosA < -0.25f -> blockW - scoreLayout.size.width
                        else -> (blockW - scoreLayout.size.width) / 2f
                    }

                    drawText(
                        textLayoutResult = nameLayout,
                        topLeft = Offset(blockLeft + nameOffsetX, blockTop),
                    )
                    drawText(
                        textLayoutResult = scoreLayout,
                        topLeft = Offset(blockLeft + scoreOffsetX, blockTop + nameLayout.size.height + 2f),
                    )
                }
            }
        }

        // Clean 6-axis numeric pills for quick scanning
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            axes.forEachIndexed { idx, axis ->
                val toneColor = axisColors[idx]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, toneColor.copy(alpha = 0.35f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(toneColor),
                        )
                        Text(
                            text = axis.localizedShortLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${axis.score}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = toneColor,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Commander Salt-inspired Manabase Rating Card:
 * - 3 grades out of 100 (Color Support, Land Quality, On-Time Casting)
 * - Land speed composition pills
 * - Exact Hypergeometric Land Drop Odds (T1..T6)
 * - Per-color support comparison
 * - Clickable Color Screw Risk list
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManabaseGradesCard(
    report: ManabaseAnalysisReport,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            // Header + Overall Grade
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = t("Analisi Matematica Manabase", "Mathematical Manabase Analysis"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val verdictPrefix = report.localizedVerdictLabel(currentAppLanguage()).takeIf { it.isNotBlank() }?.let { "$it · " }.orEmpty()
                    Text(
                        text = t(
                            "${verdictPrefix}${report.nutritionTotal300}/300 · ${report.totalLands}/${report.sourceBreakdown.expectedLandsTarget} terre (${report.landRatioPercent.roundToInt()}%) + ${report.lowCmcManaRampCount} ramp ≤2",
                            "${verdictPrefix}${report.nutritionTotal300}/300 · ${report.totalLands}/${report.sourceBreakdown.expectedLandsTarget} lands (${report.landRatioPercent.roundToInt()}%) + ${report.lowCmcManaRampCount} ramp ≤2",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ScoreGradePill(score = report.overallManabaseScore, suffix = "/100")
            }

            // Commander Castability Warning / Status Banner
            report.commanderCastability?.let { cmd ->
                val bannerColor = if (cmd.isFlaggedUncastable) {
                    MtgTheme.extendedColors.bannedFg
                } else if (cmd.onCurveProbability >= 0.70) {
                    MtgTheme.extendedColors.legalFg
                } else {
                    MtgTheme.extendedColors.restrictedFg
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bannerColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Castabilità Comandante: ${cmd.commanderName}", "Commander Castability: ${cmd.commanderName}"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = bannerColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = t(
                                    "Turno ${cmd.onCurveTurn}: ${(cmd.onCurveProbability * 100).roundToInt()}% · Turno ${cmd.onCurveTurn + 1}: ${(cmd.plusOneTurnProbability * 100).roundToInt()}%",
                                    "Turn ${cmd.onCurveTurn}: ${(cmd.onCurveProbability * 100).roundToInt()}% · Turn ${cmd.onCurveTurn + 1}: ${(cmd.plusOneTurnProbability * 100).roundToInt()}%",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${cmd.efficiencyPercent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = bannerColor,
                        )
                    }
                }
            }

            // 3 Pillar Score Bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ManabaseGradeBar(
                    label = t("Supporto Colori", "Color Support"),
                    subtitle = t("Copertura pip colorati vs fonti reali", "Colored pip demand vs actual sources"),
                    score = report.colorSupportScore,
                )
                ManabaseGradeBar(
                    label = t("Qualità Terre", "Land Quality"),
                    subtitle = t("Velocità stappate, fetch e fixing", "Untapped speed, fetches, and fixing"),
                    score = report.landQualityScore,
                )
                ManabaseGradeBar(
                    label = t("Castabilità On-Time (≥60%)", "On-Time Castability (≥60%)"),
                    subtitle = t(
                        "${report.onTimeCastableCount}/${report.totalEvaluatedSpells} magie in curva (${report.onTimeCastPercent.roundToInt()}%)",
                        "${report.onTimeCastableCount}/${report.totalEvaluatedSpells} spells castable on curve (${report.onTimeCastPercent.roundToInt()}%)",
                    ),
                    score = report.onTimeCastScore,
                )
            }

            // Land Speed Composition Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CompactCountChip(t("Stappate", "Untapped"), report.untappedLands)
                CompactCountChip(t("Condizionali", "Conditional"), report.conditionalUntappedLands)
                CompactCountChip(t("Fetch/Arcobaleno", "Fetch/Rainbow"), report.fetchOrAnyColorLands)
                CompactCountChip(t("Sempre Tappate", "Always Tapped"), report.alwaysTappedLands, warn = report.totalLands > 0 && report.alwaysTappedLands * 3 >= report.totalLands)
                if (report.utilityLands > 0) {
                    CompactCountChip("Utility", report.utilityLands)
                }
                if (report.mdfcLandCount > 0) {
                    CompactCountChip("MDFC", report.mdfcLandCount)
                }
                if (report.earlyAccelerationBonus > 0) {
                    CompactCountChip(t("Accel. Bonus", "Accel. Bonus"), report.earlyAccelerationBonus)
                }
            }

            // On-Curve Castability Chart (T1..T8)
            if (report.onCurveCastability.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OnCurveCastabilityChart(points = report.onCurveCastability)
            }

            // Opening Hand Source Odds (7 cards)
            if (report.openingHandOdds.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OpeningHandOddsStrip(odds = report.openingHandOdds)
            }

            // Mana Source Breakdown
            if (report.sourceBreakdown.totalManaSources > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ManaSourceBreakdownSection(breakdown = report.sourceBreakdown)
            }

            // Land Drop Turn Odds (T1..T6)
            if (report.landDropOdds.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = t("Probabilità Land Drop per Turno (Ipergeometrica)", "Land Drop Odds by Turn (Hypergeometric)"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LandDropOddsStrip(odds = report.landDropOdds)
                }
            }

            // Per-Color Support Breakdown
            if (report.colorBreakdowns.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = t("Supporto per Colore (Fonti Effettive vs Consigliate)", "Per-Color Support (Effective vs Recommended Sources)"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    report.colorBreakdowns.forEach { breakdown ->
                        ColorSupportRow(breakdown = breakdown)
                    }
                }
            }

            // Color Screw Risk Cards
            if (report.colorScrewRisks.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MtgTheme.extendedColors.restrictedFg,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${t("Carte a Rischio Color Screw", "Color Screw Risk Cards")} (${report.colorScrewRisks.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    report.colorScrewRisks.take(6).forEach { risk ->
                        ColorScrewRiskRow(
                            risk = risk,
                            onClick = { onInspectDeckCard(risk.card.entry.id, risk.card.entry.scryfallId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreGradePill(score: Int, suffix: String) {
    val color = gradeColorForScore(score)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Text(
            text = "$score$suffix",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ManabaseGradeBar(
    label: String,
    subtitle: String,
    score: Int,
) {
    val color = gradeColorForScore(score)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "$score/100",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = color,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((score / 100f).coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun CompactCountChip(label: String, count: Int, warn: Boolean = false) {
    val bg = if (warn) MtgTheme.extendedColors.restrictedBg else MaterialTheme.colorScheme.surfaceContainerLow
    val fg = if (warn) MtgTheme.extendedColors.restrictedFg else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, if (warn) MtgTheme.extendedColors.restrictedFg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (warn) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun LandDropOddsStrip(odds: List<LandDropTurnOdds>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
    ) {
        odds.forEach { item ->
            val pct = (item.onTheDrawProbability * 100.0).roundToInt()
            val barColor = gradeColorForScore(pct)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight((pct / 100f).coerceIn(0.05f, 1f))
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor.copy(alpha = 0.85f)),
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "T${item.turn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ColorSupportRow(breakdown: ColorSourceBreakdown) {
    val lang = currentAppLanguage()
    val effFormatted = ((breakdown.effectiveSources * 10.0).roundToInt() / 10.0).toString()
    val color = gradeColorForScore(breakdown.supportScore)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ManaPip(color = breakdown.color, size = 18.dp)
            Text(
                text = breakdown.color.localizedLabel(lang),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.width(64.dp),
            )
            Text(
                text = t(
                    "$effFormatted / ${breakdown.recommendedSources} fonti · ${breakdown.pipCount} pip",
                    "$effFormatted / ${breakdown.recommendedSources} sources · ${breakdown.pipCount} pips",
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${breakdown.supportScore}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = color,
            )
        }
        val statusLabel = if (breakdown.isSurplus) t("Surplus", "Surplus") else t("Deficit", "Deficit")
        Text(
            text = "Req ${breakdown.pipRequirementSharePercent}% · Prod ${breakdown.sourceProductionSharePercent}% · $statusLabel · B:${breakdown.basicCount} F:${breakdown.fetchCount} R/D:${breakdown.nonLandSourceCount}" +
                if (breakdown.commanderPips > 0) " · Cmd:${breakdown.commanderPips} pip" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 28.dp),
        )
    }
}

@Composable
private fun ColorScrewRiskRow(
    risk: ColorScrewRiskCard,
    onClick: () -> Unit,
) {
    val lang = currentAppLanguage()
    val pct = (risk.combinedOnTimeProbability * 100.0).roundToInt()
    val bottleneck = risk.bottleneckColor
    val hint = if (bottleneck != null) {
        "+${risk.additionalSourcesNeeded.coerceAtLeast(1)} ${t("fonti", "sources")} ${bottleneck.localizedLabel(lang)}"
    } else {
        "+${risk.additionalSourcesNeeded.coerceAtLeast(1)} ${t("terre/ramp", "lands/ramp")}"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            CardThumbnail(
                imageUrl = risk.card.imageUriSmall ?: risk.card.imageUriNormal,
                contentDescription = risk.card.cardName,
                modifier = Modifier.width(30.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = risk.card.cardName,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    risk.card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                        ManaCostRow(manaCost = mc, symbolSize = 13.dp, spacing = 1.5.dp)
                    }
                    Text(
                        text = "${t("Turno", "Turn")} ${risk.targetTurn} · ${t("Consigliato", "Suggested")}: $hint",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = gradeColorForScore(pct),
            )
        }
    }
}

@Composable
internal fun gradeColorForScore(score: Int): Color {
    val ext = MtgTheme.extendedColors
    return when {
        score >= 78 -> ext.legalFg
        score >= 58 -> ext.restrictedFg
        else -> ext.bannedFg
    }
}

@Composable
fun PowerSegmentBar(
    powerLevel: Double,
    modifier: Modifier = Modifier,
) {
    val filled = powerLevel.roundToInt().coerceIn(0, 10)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth().height(8.dp),
    ) {
        for (i in 1..10) {
            val segColor = when {
                i <= 3 -> Color(0xFF4CC38A)
                i <= 5 -> Color(0xFFA3D95B)
                i <= 7 -> Color(0xFFE6B83E)
                i <= 8 -> Color(0xFFFF8A4C)
                else -> Color(0xFFE05252)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= filled) segColor else MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

@Composable
fun ReportGradeTile(
    label: String,
    grade: ReportLetterGrade,
    rawValue: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = grade.code,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                )
                Text(
                    text = rawValue,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun OnCurveCastabilityChart(
    points: List<OnCurveTurnPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val actualColor = MtgTheme.extendedColors.metricHighlight
    val expectedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = t("Castabilità in Curva (T1–T8)", "On-Curve Castability (T1–T8)"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(actualColor, t("Attuale", "Actual"))
                LegendDot(expectedColor, t("Atteso", "Expected"))
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
        ) {
            val padLeft = 32f
            val padBottom = 22f
            val padTop = 10f
            val padRight = 10f
            val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            listOf(0, 50, 100).forEach { pct ->
                val y = padTop + chartH * (1f - pct / 100f)
                drawLine(gridColor.copy(alpha = 0.5f), Offset(padLeft, y), Offset(size.width - padRight, y), strokeWidth = 1f)
                val lbl = textMeasurer.measure("$pct%", axisStyle)
                drawText(lbl, topLeft = Offset(0f, y - lbl.size.height / 2f))
            }

            fun xAt(i: Int): Float = padLeft + chartW * (i.toFloat() / (points.size - 1).coerceAtLeast(1))
            fun yAt(pct: Double): Float = padTop + chartH * (1f - (pct.toFloat().coerceIn(0f, 100f) / 100f))

            val expPath = Path()
            val actPath = Path()
            val areaPath = Path()

            points.forEachIndexed { idx, pt ->
                val x = xAt(idx)
                val ye = yAt(pt.expectedCastablePercent)
                val ya = yAt(pt.actualCastablePercent)
                if (idx == 0) {
                    expPath.moveTo(x, ye)
                    actPath.moveTo(x, ya)
                    areaPath.moveTo(x, padTop + chartH)
                    areaPath.lineTo(x, ya)
                } else {
                    expPath.lineTo(x, ye)
                    actPath.lineTo(x, ya)
                    areaPath.lineTo(x, ya)
                }
                val tLbl = textMeasurer.measure("T${pt.turn}", axisStyle)
                drawText(tLbl, topLeft = Offset(x - tLbl.size.width / 2f, padTop + chartH + 4f))
            }
            areaPath.lineTo(xAt(points.lastIndex), padTop + chartH)
            areaPath.close()

            drawPath(areaPath, actualColor.copy(alpha = 0.16f))
            drawPath(
                path = expPath,
                color = expectedColor,
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
            )
            drawPath(actPath, actualColor, style = Stroke(width = 2.6f))
            points.forEachIndexed { idx, pt ->
                drawCircle(actualColor, radius = 3.5f, center = Offset(xAt(idx), yAt(pt.actualCastablePercent)))
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun OpeningHandOddsStrip(
    odds: List<OpeningHandSourceOdds>,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        Text(
            text = t("Probabilità Fonti in Mano Iniziale (7 carte)", "Opening Hand Source Odds (7 cards)"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        odds.forEach { item ->
            val p1 = (item.probAtLeastOne * 100.0).roundToInt().coerceIn(0, 100)
            val p2 = (item.probAtLeastTwo * 100.0).roundToInt().coerceIn(0, 100)
            val color = gradeColorForScore(p1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (item.manaColor != null) {
                    ManaPip(color = item.manaColor!!, size = 16.dp)
                } else {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)))
                }
                Text(
                    text = "${item.localizedLabel(lang)} (${item.sourceCount})",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(105.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((p1 / 100f).coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(color),
                    )
                }
                Text(
                    text = "≥1: $p1% · ≥2: $p2%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    modifier = Modifier.width(92.dp),
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
fun ManaSourceBreakdownSection(
    breakdown: ManaSourceBreakdown,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        t("Terre", "Lands") to breakdown.lands,
        t("Artefatti (Rocks)", "Mana Rocks") to breakdown.manaRocks,
        t("Creature (Dorks)", "Mana Dorks") to breakdown.manaDorks,
        t("Rituali", "Rituals") to breakdown.rituals,
        t("Tesori", "Treasure") to breakdown.treasureProducers,
        t("Land Ramp", "Land Ramp") to breakdown.landRampSpells,
        t("Fast Mana", "Fast Mana") to breakdown.fastManaSources,
    ).filter { it.second > 0 }
    val maxVal = rows.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = t("Composizione Fonti di Mana", "Mana Source Breakdown"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = t(
                    "Totale: ${breakdown.totalManaSources} / target ${breakdown.expectedSourcesTarget}",
                    "Total: ${breakdown.totalManaSources} / target ${breakdown.expectedSourcesTarget}",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        rows.forEach { (lbl, count) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(lbl, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(115.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((count.toFloat() / maxVal.toFloat()).coerceIn(0.03f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                    )
                }
                Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp), textAlign = TextAlign.End)
            }
        }
    }
}
