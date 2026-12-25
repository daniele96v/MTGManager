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
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.mtgmanager.core.model.ArchetypeMajor
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.ConstructedConsistencyReport
import com.mtgmanager.core.model.DeckArchetypeReport
import com.mtgmanager.core.model.DeckFingerprint
import com.mtgmanager.core.model.DeckPowerProfile
import com.mtgmanager.core.model.DriverSeverity
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.SaltFamily
import com.mtgmanager.core.model.SaltFamilyBreakdown
import com.mtgmanager.core.model.SaltTier
import com.mtgmanager.core.model.SaltyCardContribution
import com.mtgmanager.core.model.ScoreDriver
import com.mtgmanager.core.model.SubArchetypeId
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.CategoryStackedBar
import com.mtgmanager.core.ui.components.DeckRadarChart
import com.mtgmanager.core.ui.components.ManabaseGradesCard
import com.mtgmanager.core.ui.components.PowerSegmentBar
import com.mtgmanager.core.ui.components.ReportGradeTile
import com.mtgmanager.core.ui.components.StackedSegment
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.math.roundToInt

private enum class ReportSubTab(val labelIt: String, val labelEn: String) {
    OVERVIEW("Panoramica", "Overview"),
    SALT("Salt", "Salt"),
    MANABASE("Manabase", "Manabase"),
    ARCHETYPES("Archetipi", "Archetypes");

    fun localizedLabel(lang: com.mtgmanager.core.model.ResolvedAppLanguage): String =
        if (lang == com.mtgmanager.core.model.ResolvedAppLanguage.EN) labelEn else labelIt
}

/**
 * Commander Salt-inspired Deck Report & Rule 0 tab:
 * - Hero Verdict (Power + 10-segment bar + Decimal Bracket + Salt + Synergy + Flavor Profile)
 * - 4 Letter Grade Report Card tiles (Saltiness, Interaction, Wincons, Synergy)
 * - Segmented Sub-Tabs: Overview / Salt / Manabase / Archetypes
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
    onOpenSynergyTab: () -> Unit = {},
) {
    if (profile.isConstructedMode && profile.constructedReport != null) {
        ConstructedDeckReportView(
            format = format,
            profile = profile,
            constructed = profile.constructedReport!!,
            onCopyReportSummary = onCopyRule0Summary,
            onInspectDeckCard = onInspectDeckCard,
        )
        return
    }

    val salt = profile.saltReport
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    var activeSubTab by remember { mutableStateOf(ReportSubTab.OVERVIEW) }
    var expandedFamily by remember { mutableStateOf<SaltFamily?>(null) }
    var baselineIsCedh by remember { mutableStateOf(false) }
    var expandedSubArchetype by remember { mutableStateOf<SubArchetypeId?>(null) }

    val saltTierColor: Color = when (salt.tier) {
        SaltTier.LOW -> ext.legalFg
        SaltTier.MODERATE -> ext.restrictedFg
        SaltTier.HIGH -> ext.metricHighlight
        SaltTier.EXTREME -> ext.bannedFg
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Hero Verdict & Report Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = t("Report & Scheda Rule 0", "Report & Rule 0 Card"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val flavorText = profile.archetypeReport?.localizedFlavorProfile(lang)
                            ?.let { " · $it" }.orEmpty()
                        Text(
                            text = t(
                                "${profile.powerBand.localizedLabel(lang)}$flavorText · ${profile.estimatedThreatTurn}",
                                "${profile.powerBand.localizedLabel(lang)}$flavorText · ${profile.estimatedThreatTurn}",
                            ),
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

                // 10-segment Power Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "POWER ${profile.powerLevel} / 10",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        profile.decimalBracket?.let { db ->
                            val sync = profile.localizedBracketSyncLabel(lang).orEmpty()
                            Text(
                                text = "Bracket $db" + if (sync.isNotBlank()) " · $sync" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    PowerSegmentBar(powerLevel = profile.powerLevel)
                }

                // Headline Tiles
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (format.usesCommanderBrackets && bracket != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable(onClick = onOpenBracketDetails),
                        ) {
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

                // 4 Letter-Grade Report Card Tiles
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val grades = profile.reportCardGrades
                    ReportGradeTile(
                        label = t("Salt", "Saltiness"),
                        grade = grades.saltinessGrade,
                        rawValue = "${salt.totalSaltScore}",
                        accent = saltTierColor,
                        onClick = { activeSubTab = ReportSubTab.SALT },
                    )
                    ReportGradeTile(
                        label = t("Interazione", "Interaction"),
                        grade = grades.interactionGrade,
                        rawValue = "${profile.radarAxes.firstOrNull { it.id == "interaction" }?.score ?: 0}/100",
                        accent = ext.priceTrendFg,
                    )
                    ReportGradeTile(
                        label = "Wincons",
                        grade = grades.winconsGrade,
                        rawValue = "${profile.radarAxes.firstOrNull { it.id == "closing" }?.score ?: 0}/100",
                        accent = ext.restrictedFg,
                    )
                    ReportGradeTile(
                        label = t("Sinergia", "Synergy"),
                        grade = grades.synergyGrade,
                        rawValue = "${profile.synergyReport.totalSynergyScore}",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenSynergyTab,
                    )
                }
            }
        }

        // Sub-Tab Selector
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ReportSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeSubTab == tab,
                    onClick = { activeSubTab = tab },
                    label = { Text(tab.localizedLabel(lang), fontWeight = FontWeight.SemiBold) },
                )
            }
        }

        when (activeSubTab) {
            ReportSubTab.OVERVIEW -> {
                // 6-Axis Radar Chart + Strengths / Improvements
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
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
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, tint = ext.legalFg, modifier = Modifier.size(18.dp))
                                    Text(t("Punti di Forza", "Strengths"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ext.legalFg)
                                }
                                profile.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                        if (profile.improvements.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.TipsAndUpdates, contentDescription = null, tint = ext.restrictedFg, modifier = Modifier.size(18.dp))
                                    Text(t("Suggerimenti di Miglioramento", "Suggested Improvements"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ext.restrictedFg)
                                }
                                profile.improvements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }

                // 4-Pillar Baseline Comparison (Casual vs cEDH)
                if (profile.pillarComparisons.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = t("Confronto 4 Pilastri", "4-Pillar Comparison"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(selected = !baselineIsCedh, onClick = { baselineIsCedh = false }, label = { Text("Casual", style = MaterialTheme.typography.labelSmall) })
                                    FilterChip(selected = baselineIsCedh, onClick = { baselineIsCedh = true }, label = { Text("cEDH", style = MaterialTheme.typography.labelSmall) })
                                }
                            }
                            profile.pillarComparisons.forEach { pillar ->
                                val baseline = if (baselineIsCedh) pillar.cedhBaseline else pillar.casualBaseline
                                val delta = pillar.score - baseline
                                val deltaColor = when {
                                    delta >= 5 -> ext.legalFg
                                    delta <= -5 -> ext.bannedFg
                                    else -> ext.restrictedFg
                                }
                                val arrow = when {
                                    delta >= 5 -> "▲ +$delta"
                                    delta <= -5 -> "▼ $delta"
                                    else -> "═ ${if (delta >= 0) "+$delta" else "$delta"}"
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(pillar.localizedLabel(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                        Text("${pillar.score} / $baseline  $arrow", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = deltaColor)
                                    }
                                    LinearProgressIndicator(
                                        progress = { (pillar.score / 100f).coerceIn(0f, 1f) },
                                        color = deltaColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    )
                                }
                            }
                        }
                    }
                }

                // Score Drivers Card
                if (profile.scoreDriversUp.isNotEmpty() || profile.scoreDriversDown.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = t("Fattori di Punteggio", "Score Drivers"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (profile.scoreDriversUp.isNotEmpty()) {
                                Text(t("▲ Spingono il punteggio in alto", "▲ Pushed the score up"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ext.legalFg)
                                profile.scoreDriversUp.forEach { DriverRow(it, ext.legalFg, lang) }
                            }
                            if (profile.scoreDriversDown.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(t("▼ Rallentano il punteggio", "▼ Pulled the score down"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ext.bannedFg)
                                profile.scoreDriversDown.forEach { DriverRow(it, ext.bannedFg, lang) }
                            }
                        }
                    }
                }

                // Deck Fingerprint Card
                DeckFingerprintCard(fingerprint = profile.deckFingerprint)
            }

            ReportSubTab.SALT -> {
                // Salt Personality Banner + Secondary Badges
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = saltTierColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, saltTierColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = saltTierColor, modifier = Modifier.size(22.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = t("Personalità Salt: ${salt.personality.localizedTitle(lang)}", "Salt Personality: ${salt.personality.localizedTitle(lang)}"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = saltTierColor,
                                )
                                Text(salt.personality.localizedSubtitle(lang), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (salt.secondaryBadges.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                salt.secondaryBadges.forEach { (itB, enB) ->
                                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surface) {
                                        Text(t(itB, enB), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Rage Meter Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(t("Rage Meter", "Rage Meter"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${salt.rageMeterPercent}% · ${salt.localizedRageVerdict(lang)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = saltTierColor)
                        }
                        LinearProgressIndicator(
                            progress = { (salt.rageMeterPercent / 100f).coerceIn(0f, 1f) },
                            color = saltTierColor,
                            trackColor = saltTierColor.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        )
                        salt.localizedCompoundingWarning(lang)?.let { warning ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = saltTierColor, modifier = Modifier.size(16.dp))
                                Text(warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Swap Impact ("Drop Top 3") Card
                if (salt.swapImpactDropTop3.topCards.isNotEmpty()) {
                    val swap = salt.swapImpactDropTop3
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(t("Impatto Rimozione Top 3", "Swap Impact (Drop Top 3)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("-${swap.totalSaltReduction} (-${swap.percentReduction}%)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ext.legalFg)
                            }
                            Text(
                                text = t(
                                    "Senza queste 3 carte il mazzo scende a ${swap.resultingSaltScore} (${swap.resultingTier.localizedLabel(lang)}).",
                                    "Without these 3 cards the deck drops to ${swap.resultingSaltScore} (${swap.resultingTier.localizedLabel(lang)}).",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            swap.topCards.forEach { card ->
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
                                    CardThumbnail(card.imageUriSmall, card.cardName, modifier = Modifier.width(26.dp))
                                    Text(card.cardName, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("-${card.saltScore}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ext.legalFg)
                                }
                            }
                        }
                    }
                }

                // Mellow Out & Rule 0 Disclosures
                if (salt.mellowOutSuggestions.isNotEmpty() || salt.ruleZeroDisclosures.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                            if (salt.mellowOutSuggestions.isNotEmpty()) {
                                Text(t("Come addolcire il mazzo", "How to mellow it out"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                salt.mellowOutSuggestions.forEach { (itS, enS) ->
                                    Text("• ${t(itS, enS)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (salt.ruleZeroDisclosures.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(t("Cosa dire al tavolo (Rule 0)", "Tell the pod first (Rule 0)"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                salt.ruleZeroDisclosures.forEach { (itD, enD) ->
                                    Text("• ${t(itD, enD)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Loudest Card + Expandable Salt Families
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                        Column {
                            Text(
                                text = t("Analisi Salt & Famiglie di Frustrazione", "Salt Analysis & Frustration Families"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = t(
                                    "${salt.saltyCardCount} carte rilevanti · Media ${salt.averageSaltScore} per carta · ${salt.tier.localizedSummary(lang)}",
                                    "${salt.saltyCardCount} relevant cards · Avg ${salt.averageSaltScore} per card · ${salt.tier.localizedSummary(lang)}",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        salt.loudestCard?.let { loudest ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, saltTierColor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().clickable { onInspectDeckCard(loudest.deckCardId, loudest.scryfallId) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    CardThumbnail(loudest.imageUriSmall, loudest.cardName, modifier = Modifier.width(36.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = saltTierColor, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = t("Carta più Salty: ${loudest.cardName}", "Saltiest Card: ${loudest.cardName}"),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = loudest.localizedReason(lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text("${loudest.saltScore}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = saltTierColor)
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
                                    onToggle = { expandedFamily = if (isExpanded) null else familyBreakdown.family },
                                    onInspectDeckCard = onInspectDeckCard,
                                )
                            }
                        }
                    }
                }
            }

            ReportSubTab.MANABASE -> {
                ManabaseGradesCard(
                    report = profile.manabaseReport,
                    onInspectDeckCard = onInspectDeckCard,
                )
            }

            ReportSubTab.ARCHETYPES -> {
                val arch = profile.archetypeReport
                if (arch != null) {
                    ArchetypesReportSection(
                        report = arch,
                        expandedSubArchetype = expandedSubArchetype,
                        onToggleSub = { sub -> expandedSubArchetype = if (expandedSubArchetype == sub) null else sub },
                        onInspectDeckCard = onInspectDeckCard,
                    )
                } else {
                    Text(
                        text = t("Analisi archetipi non disponibile.", "Archetype analysis unavailable."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverRow(driver: ScoreDriver, accent: Color, lang: com.mtgmanager.core.model.ResolvedAppLanguage) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(driver.localizedLabel(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(driver.localizedDetail(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.14f)) {
            Text(
                text = driver.severity.localizedLabel(lang).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckFingerprintCard(fingerprint: DeckFingerprint) {
    val lang = currentAppLanguage()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Text(t("Impronta del Mazzo (Fingerprint)", "Deck Fingerprint"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (fingerprint.qualitativeTags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fingerprint.qualitativeTags.forEach { (itT, enT) ->
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Text(t(itT, enT), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FingerprintChip(t("Permanenti", "Permanents"), "${fingerprint.permanentPercent}%")
                FingerprintChip(t("Curva", "Curve"), "${fingerprint.localizedCurveShape(lang)} (MV ${fingerprint.avgMv})")
                FingerprintChip(t("Picco MV", "Peak MV"), "${fingerprint.peakMv}")
                FingerprintChip(t("Instant-speed", "Instant-speed"), "${fingerprint.instantSpeedPercent}%")
                FingerprintChip(t("Rocks / Dorks", "Rocks / Dorks"), "${fingerprint.rampBreakdown.rocks} / ${fingerprint.rampBreakdown.dorks}")
                FingerprintChip(t("Counter / Removal", "Counters / Removal"), "${fingerprint.counterCount} / ${fingerprint.removalCount}")
                FingerprintChip(t("Wipe / Prot.", "Wipes / Prot."), "${fingerprint.wipeCount} / ${fingerprint.protectionCount}")
                FingerprintChip(t("Stax / Tasse", "Stax / Tax"), "${fingerprint.staxCount} / ${fingerprint.taxCount}")
                FingerprintChip(t("ETB / Ripetibili", "ETB / Repeatable"), "${fingerprint.etbCount} / ${fingerprint.repeatableEngineCount}")
                FingerprintChip(t("Dipendenza Cmd", "Cmd Reliance"), fingerprint.localizedCommanderReliance(lang))
            }
        }
    }
}

@Composable
private fun FingerprintChip(label: String, value: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchetypesReportSection(
    report: DeckArchetypeReport,
    expandedSubArchetype: SubArchetypeId?,
    onToggleSub: (SubArchetypeId) -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    val lang = currentAppLanguage()
    val comboShare = report.majorShares[ArchetypeMajor.COMBO] ?: 0.0
    val controlShare = report.majorShares[ArchetypeMajor.CONTROL] ?: 0.0
    val midrangeShare = report.majorShares[ArchetypeMajor.MIDRANGE] ?: 0.0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.localizedFlavorProfile(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "${report.localizedConcentration(lang)} · ${t("Confidenza", "Confidence")}: ${report.confidence.localizedLabel(lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("${report.activeSubs} ${t("sottotemi", "subs")}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            CategoryStackedBar(
                title = t("Ripartizione Archetipi", "Archetype Mix"),
                subtitle = null,
                segments = listOf(
                    StackedSegment("Combo", comboShare, "${comboShare.roundToInt()}%", MtgTheme.extendedColors.foilAccent),
                    StackedSegment("Control", controlShare, "${controlShare.roundToInt()}%", MtgTheme.extendedColors.priceTrendFg),
                    StackedSegment("Midrange", midrangeShare, "${midrangeShare.roundToInt()}%", MtgTheme.extendedColors.legalFg),
                ),
            )

            if (report.topMarkers.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(t("Marker Principali", "Top Markers"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                report.topMarkers.forEach { marker ->
                    val isExp = expandedSubArchetype == marker.subArchetype
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().clickable { onToggleSub(marker.subArchetype) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(marker.subArchetype.localizedLabel(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("${marker.pieceCount} ${t("carte", "cards")} · ${marker.localizedDensityTier(lang)} · ${marker.major.localizedLabel(lang)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${marker.sharePercent}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Icon(if (isExp) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                            AnimatedVisibility(visible = isExp) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    marker.cards.take(8).forEach { c ->
                                        Text(
                                            text = "• ${c.cardName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.fillMaxWidth().clickable { onInspectDeckCard(c.deckCardId, c.scryfallId) }.padding(vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (report.typalSignals.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(t("Segnali Tribali (Typal)", "Typal Signals"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.typalSignals.forEach { ts ->
                        FingerprintChip(ts.creatureType, "${ts.cardCount} (${ts.creatureSharePercent.roundToInt()}%) · ${ts.payoffCount} payoff")
                    }
                }
            }

            if (report.whyTags.isNotEmpty() || report.preGameDisclosures.isNotEmpty() || report.tuningSuggestions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (report.preGameDisclosures.isNotEmpty()) {
                    Text(t("Note pre-partita", "Pre-game disclosures"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    report.preGameDisclosures.forEach { (i, e) -> Text("• ${t(i, e)}", style = MaterialTheme.typography.bodySmall) }
                }
                if (report.tuningSuggestions.isNotEmpty()) {
                    Text(t("Suggerimenti di tuning", "Tuning suggestions"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    report.tuningSuggestions.forEach { (i, e) -> Text("• ${t(i, e)}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConstructedDeckReportView(
    format: MtgFormat,
    profile: DeckPowerProfile,
    constructed: ConstructedConsistencyReport,
    onCopyReportSummary: (String) -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    val mainCount = profile.manabaseReport.librarySize

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = t("Report Costruito · ${format.displayName}", "Constructed Report · ${format.displayName}"),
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
                        onClick = { onCopyReportSummary(profile.rule0SummaryText) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("Copia Report", "Copy Report"))
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricTile(t("Archetipo", "Archetype"), constructed.archetype.localizedLabel(lang), MaterialTheme.colorScheme.primary)
                    ReportMetricTile(
                        t("Punteggio", "Score"),
                        "${constructed.overallConstructedScore} / 100",
                        when {
                            constructed.overallConstructedScore >= 75 -> ext.legalFg
                            constructed.overallConstructedScore >= 55 -> ext.restrictedFg
                            else -> ext.bannedFg
                        },
                    )
                    ReportMetricTile(
                        "Manabase",
                        "${profile.manabaseReport.overallManabaseScore} / 100",
                        when {
                            profile.manabaseReport.overallManabaseScore >= 78 -> ext.legalFg
                            profile.manabaseReport.overallManabaseScore >= 58 -> ext.restrictedFg
                            else -> ext.bannedFg
                        },
                    )
                    ReportMetricTile("Main", "$mainCount / ${format.minDeckSize}", if (mainCount == format.minDeckSize) ext.legalFg else ext.restrictedFg)
                    if (format != MtgFormat.CASUAL) {
                        ReportMetricTile("Sideboard", "${constructed.sideboardCount} / 15", if (constructed.sideboardCount == 15) ext.legalFg else ext.restrictedFg)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                Text(t("Consistenza & Mano Iniziale (7 carte)", "Consistency & Opening Hand (7 cards)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportMetricTile("4x Playset", "${constructed.playset4xCount}", ext.legalFg)
                    ReportMetricTile("3x", "${constructed.count3x}", MaterialTheme.colorScheme.primary)
                    ReportMetricTile("2x", "${constructed.count2x}", ext.restrictedFg)
                    ReportMetricTile("1x", "${constructed.singleton1xCount}", MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ConstructedProbabilityBar(
                    label = t("2–4 terre nella mano iniziale (7 carte)", "2–4 lands in opening hand (7 cards)"),
                    probability = constructed.openingHandPlayableLandProb,
                    accent = if (constructed.openingHandPlayableLandProb >= 0.65) ext.legalFg else ext.restrictedFg,
                )
                ConstructedProbabilityBar(
                    label = t("Almeno 1 copia di un 4x al Turno 1", "At least 1 copy of a 4-of on Turn 1"),
                    probability = constructed.openingHandFourOfT1Prob,
                    accent = MaterialTheme.colorScheme.primary,
                )
                ConstructedProbabilityBar(
                    label = t("Almeno 1 copia di un 4x entro il Turno 3", "At least 1 copy of a 4-of by Turn 3"),
                    probability = constructed.openingHandFourOfT3Prob,
                    accent = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                Text(t("Profilo Prestazioni a 6 Assi", "6-Axis Performance Profile"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DeckRadarChart(axes = profile.radarAxes)
                if (profile.strengths.isNotEmpty() || profile.improvements.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (profile.strengths.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, tint = ext.legalFg, modifier = Modifier.size(18.dp))
                            Text(t("Punti di Forza", "Strengths"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ext.legalFg)
                        }
                        profile.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (profile.improvements.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.TipsAndUpdates, contentDescription = null, tint = ext.restrictedFg, modifier = Modifier.size(18.dp))
                            Text(t("Suggerimenti di Miglioramento", "Suggested Improvements"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ext.restrictedFg)
                        }
                        profile.improvements.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }

        DeckFingerprintCard(fingerprint = profile.deckFingerprint)

        ManabaseGradesCard(
            report = profile.manabaseReport,
            onInspectDeckCard = onInspectDeckCard,
        )
    }
}

@Composable
private fun ConstructedProbabilityBar(
    label: String,
    probability: Double,
    accent: Color,
) {
    val pct = (probability * 100.0).roundToInt().coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("$pct%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
        }
        LinearProgressIndicator(
            progress = { probability.toFloat().coerceIn(0f, 1f) },
            color = accent,
            trackColor = accent.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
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
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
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
            Column(modifier = Modifier.weight(1f)) {
                Text(breakdown.family.localizedLabel(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    text = t("${breakdown.cardCount} carte · ${breakdown.family.localizedDescription(lang)}", "${breakdown.cardCount} cards · ${breakdown.family.localizedDescription(lang)}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${breakdown.totalScore}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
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
                        CardThumbnail(card.imageUriSmall, card.cardName, modifier = Modifier.width(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.cardName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = card.localizedReason(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text("${card.saltScore}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accentColor)
                    }
                }
            }
        }
    }
}
