package com.mtgmanager.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.DeckPowerProfile
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.SaltFamily
import com.mtgmanager.core.model.SaltFamilyBreakdown
import com.mtgmanager.core.model.SaltTier
import com.mtgmanager.core.model.SaltyCardContribution
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.DeckRadarChart
import com.mtgmanager.core.ui.components.ManabaseGradesCard
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme

/**
 * Commander Salt-inspired Deck Report & Rule 0 tab:
 * - Power Level (1.0–10.0), WotC Bracket, Estimated Threat Turn, Salt Score & Salt Personality
 * - 1-click "Copia Rule 0" summary export
 * - 6-Axis Radar Chart + Strengths / Actionable Improvements
 * - Expandable Salt Families Breakdown & Loudest Card
 * - Mathematical Hypergeometric Manabase Rating (3 grades / 100 + Land Drop T1–T6 + Color Screw Risks)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckSaltAndReportTab(
    format: MtgFormat,
    bracket: CommanderBracket?,
    profile: DeckPowerProfile,
    onCopyRule0Summary: (String) -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    onOpenBracketDetails: () -> Unit,
) {
    val salt = profile.saltReport
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    var expandedFamily by remember { mutableStateOf<SaltFamily?>(null) }

    val saltTierColor: Color = when (salt.tier) {
        SaltTier.LOW -> ext.legalFg
        SaltTier.MODERATE -> ext.restrictedFg
        SaltTier.HIGH -> Color(0xFFFF8A4C)
        SaltTier.EXTREME -> ext.bannedFg
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Hero Rule 0 Summary Card (Power Level + Bracket + Salt Personality + Copy Rule 0)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val lang = currentAppLanguage()
    Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val lang = currentAppLanguage()
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = t("Report & Scheda Rule 0", "Report & Rule 0 Card"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = t("Velocità stimata: ${profile.estimatedThreatTurn}", "Estimated speed: ${profile.estimatedThreatTurn}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { onCopyRule0Summary(profile.rule0SummaryText) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("Copia Rule 0", "Copy Rule 0"))
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReportMetricTile(
                        label = "Power Level",
                        value = "${profile.powerLevel} / 10",
                        accent = MaterialTheme.colorScheme.primary,
                    )
                    if (format.usesCommanderBrackets && bracket != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable(onClick = onOpenBracketDetails),
                        ) {
                            val lang = currentAppLanguage()
    Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Bracket WotC",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CommanderBracketBadge(bracket = bracket, compact = false)
                            }
                        }
                    }
                    ReportMetricTile(
                        label = "Salt Score",
                        value = "${salt.totalSaltScore} · ${salt.tier.localizedLabel(lang)}",
                        accent = saltTierColor,
                    )
                    ReportMetricTile(
                        label = "Manabase",
                        value = "${profile.manabaseReport.overallManabaseScore} / 100",
                        accent = when {
                            profile.manabaseReport.overallManabaseScore >= 78 -> ext.legalFg
                            profile.manabaseReport.overallManabaseScore >= 58 -> ext.restrictedFg
                            else -> ext.bannedFg
                        },
                    )
                }

                // Salt Personality Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = saltTierColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, saltTierColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = saltTierColor,
                            modifier = Modifier.size(22.dp),
                        )
                        val lang = currentAppLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = t("Personalità Salt: ${salt.personality.localizedTitle(lang)}", "Salt Personality: ${salt.personality.localizedTitle(lang)}"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = saltTierColor,
                            )
                            Text(
                                text = salt.personality.localizedSubtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // 2. 6-Axis Radar Chart + Strengths / Actionable Improvements
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val lang = currentAppLanguage()
    Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    text = t("Profilo Prestazioni a 6 Assi", "6-Axis Performance Profile"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                DeckRadarChart(axes = profile.radarAxes)

                if (profile.strengths.isNotEmpty() || profile.improvements.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                if (profile.strengths.isNotEmpty()) {
                    val lang = currentAppLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircleOutline,
                                contentDescription = null,
                                tint = ext.legalFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = t("Punti di Forza", "Strengths"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.legalFg,
                            )
                        }
                        profile.strengths.forEach { s ->
                            Text("• $s", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (profile.improvements.isNotEmpty()) {
                    val lang = currentAppLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TipsAndUpdates,
                                contentDescription = null,
                                tint = ext.restrictedFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = t("Suggerimenti di Miglioramento", "Suggested Improvements"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.restrictedFg,
                            )
                        }
                        profile.improvements.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 3. Salt Breakdown Card (Loudest Card + Expandable Salt Families)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val lang = currentAppLanguage()
    Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val lang = currentAppLanguage()
    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Analisi Salt & Famiglie di Frustrazione", "Salt Analysis & Frustration Families"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = t("${salt.saltyCardCount} carte rilevanti · Media ${salt.averageSaltScore} per carta · ${salt.tier.localizedSummary(lang)}", "${salt.saltyCardCount} relevant cards · Avg ${salt.averageSaltScore} per card · ${salt.tier.localizedSummary(lang)}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                salt.loudestCard?.let { loudest ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, saltTierColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInspectDeckCard(loudest.deckCardId, loudest.scryfallId) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            CardThumbnail(
                                imageUrl = loudest.imageUriSmall,
                                contentDescription = loudest.cardName,
                                modifier = Modifier.width(36.dp),
                            )
                            val lang = currentAppLanguage()
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = saltTierColor,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = t("Carta più Salty: ${loudest.cardName}", "Saltiest Card: ${loudest.cardName}"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = loudest.reasonIt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${loudest.saltScore}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = saltTierColor,
                            )
                        }
                    }
                }

                if (salt.familyBreakdowns.isEmpty()) {
                    Text(
                        text = t("Nessuna carta ad alto Salt Score rilevata in questo mazzo.", "No high Salt Score cards detected in this deck."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val maxFamilyScore = salt.familyBreakdowns.maxOf { it.totalScore }.coerceAtLeast(1.0)
                    salt.familyBreakdowns.forEach { familyBreakdown ->
                        val isExpanded = expandedFamily == familyBreakdown.family
                        SaltFamilyExpandableRow(
                            breakdown = familyBreakdown,
                            maxScore = maxFamilyScore,
                            accentColor = saltTierColor,
                            expanded = isExpanded,
                            onToggle = {
                                expandedFamily = if (isExpanded) null else familyBreakdown.family
                            },
                            onInspectDeckCard = onInspectDeckCard,
                        )
                    }
                }
            }
        }

        // 4. Mathematical Hypergeometric Manabase Analysis
        ManabaseGradesCard(
            report = profile.manabaseReport,
            onInspectDeckCard = onInspectDeckCard,
        )
    }
}

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        val lang = currentAppLanguage()
    Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

@Composable
private fun SaltFamilyExpandableRow(
    breakdown: SaltFamilyBreakdown,
    maxScore: Double,
    accentColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    val lang = currentAppLanguage()
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = breakdown.cards.isNotEmpty(), onClick = onToggle)
            .padding(vertical = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val lang = currentAppLanguage()
    Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = breakdown.family.localizedLabel(lang),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = t("${breakdown.cardCount} carte · ${breakdown.family.localizedDescription(lang)}", "${breakdown.cardCount} cards · ${breakdown.family.localizedDescription(lang)}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${breakdown.totalScore}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
                if (breakdown.cards.isNotEmpty()) {
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((breakdown.totalScore / maxScore).toFloat().coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor.copy(alpha = 0.85f)),
            )
        }

        AnimatedVisibility(visible = expanded) {
            val lang = currentAppLanguage()
    Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            ) {
                breakdown.cards.forEach { card: SaltyCardContribution ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onInspectDeckCard(card.deckCardId, card.scryfallId) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        CardThumbnail(
                            imageUrl = card.imageUriSmall,
                            contentDescription = card.cardName,
                            modifier = Modifier.width(26.dp),
                        )
                        val lang = currentAppLanguage()
    Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.cardName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = card.reasonIt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${card.saltScore}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                        )
                    }
                }
            }
        }
    }
}
