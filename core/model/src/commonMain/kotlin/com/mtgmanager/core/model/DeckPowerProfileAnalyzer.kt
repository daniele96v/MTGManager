package com.mtgmanager.core.model

import kotlin.math.roundToInt

/**
 * 6-axis normalized profile (0..100 each) for the Radar/Spider Chart inspired by Commander Salt.
 */
data class DeckRadarAxis(
    val id: String,
    val labelIt: String,
    val shortLabelIt: String,
    val score: Int,
    val labelEn: String = labelIt,
    val shortLabelEn: String = shortLabelIt,
) {
    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedShortLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) shortLabelEn else shortLabelIt
}

/**
 * Unified Commander Salt-style diagnostic report combining:
 * - Power Level (1.0 .. 10.0) aligned with WotC Commander Brackets
 * - 6-axis Radar Profile (Manabase, Speed, Consistency, Interaction, Synergy, Closing Power)
 * - Estimated Threat Turn
 * - Actionable Strengths & Improvements
 * - Shareable Pre-Game "Rule 0" Summary Card
 */
data class ConstructedConsistencyReport(
    val archetype: ConstructedArchetype,
    val playset4xCount: Int,
    val count3x: Int,
    val count2x: Int,
    val singleton1xCount: Int,
    val sideboardCount: Int,
    val recommendedSideboard: Int = 15,
    val recommendedLandsMin: Int,
    val recommendedLandsMax: Int,
    val openingHandPlayableLandProb: Double,
    val openingHandFourOfT1Prob: Double,
    val openingHandFourOfT3Prob: Double,
    val overallConstructedScore: Int,
)

enum class ReportLetterGrade(val code: String) {
    A_PLUS("A+"),
    A("A"),
    A_MINUS("A-"),
    B_PLUS("B+"),
    B("B"),
    B_MINUS("B-"),
    C_PLUS("C+"),
    C("C"),
    D("D"),
    F("F");

    companion object {
        fun fromScore(score: Int): ReportLetterGrade = when {
            score >= 92 -> A_PLUS
            score >= 85 -> A
            score >= 78 -> A_MINUS
            score >= 72 -> B_PLUS
            score >= 65 -> B
            score >= 58 -> B_MINUS
            score >= 50 -> C_PLUS
            score >= 42 -> C
            score >= 30 -> D
            else -> F
        }
    }
}

enum class PowerBand(
    val labelIt: String,
    val labelEn: String,
    val subtitleIt: String,
    val subtitleEn: String,
) {
    CASUAL("Casual", "Casual", "Tavolo rilassato e tematico", "Relaxed, theme-first table"),
    UPGRADED_CASUAL("Casual Potenziato", "Upgraded Casual", "Oltre il livello precon medio", "A step above average precons"),
    MID_POWER("Mid Power", "Mid Power", "Motori solidi e risposte mirate", "Cohesive engines and solid answers"),
    HIGH_POWER("High Power", "High Power", "Chiusure rapide e ottimizzazione alta", "Fast finishes and high optimization"),
    COMPETITIVE("Competitivo (cEDH)", "Competitive", "Velocità ed efficienza massime", "Maximum speed and efficiency");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedSubtitle(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) subtitleEn else subtitleIt

    companion object {
        fun fromPower(power: Double): PowerBand = when {
            power >= 9.0 -> COMPETITIVE
            power >= 7.6 -> HIGH_POWER
            power >= 6.5 -> MID_POWER
            power >= 5.0 -> UPGRADED_CASUAL
            else -> CASUAL
        }
    }
}

enum class DriverSeverity(val labelIt: String, val labelEn: String) {
    MAJOR("Maggiore", "Major"),
    NOTABLE("Notevole", "Notable"),
    MINOR("Minore", "Minor");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class ScoreDriver(
    val labelIt: String,
    val labelEn: String,
    val detailIt: String,
    val detailEn: String,
    val impact: Double,
    val severity: DriverSeverity,
    val isPositive: Boolean,
) {
    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedDetail(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) detailEn else detailIt
}

data class PowerPillarComparison(
    val id: String,
    val labelIt: String,
    val labelEn: String,
    val score: Int,
    val casualBaseline: Int,
    val cedhBaseline: Int,
) {
    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class ReportCardGrades(
    val saltinessGrade: ReportLetterGrade = ReportLetterGrade.C,
    val interactionGrade: ReportLetterGrade = ReportLetterGrade.C,
    val winconsGrade: ReportLetterGrade = ReportLetterGrade.C,
    val synergyGrade: ReportLetterGrade = ReportLetterGrade.C,
    val manabaseGrade: ReportLetterGrade = ReportLetterGrade.C,
)

data class DeckPowerProfile(
    val powerLevel: Double,
    val radarAxes: List<DeckRadarAxis>,
    val estimatedThreatTurn: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val manabaseReport: ManabaseAnalysisReport,
    val saltReport: DeckSaltReport,
    val rule0SummaryText: String,
    val isConstructedMode: Boolean = false,
    val constructedReport: ConstructedConsistencyReport? = null,
    val powerBand: PowerBand = PowerBand.fromPower(powerLevel),
    val decimalBracket: Double? = null,
    val practicalBracket: CommanderBracket? = null,
    val bracketSyncLabelIt: String? = null,
    val bracketSyncLabelEn: String? = null,
    val reportCardGrades: ReportCardGrades = ReportCardGrades(),
    val pillarComparisons: List<PowerPillarComparison> = emptyList(),
    val scoreDriversUp: List<ScoreDriver> = emptyList(),
    val scoreDriversDown: List<ScoreDriver> = emptyList(),
    val synergyReport: DeckSynergyReport = DeckSynergyReport(),
    val archetypeReport: DeckArchetypeReport? = null,
    val deckFingerprint: DeckFingerprint = DeckFingerprint(),
    val comboReport: DeckComboReport? = null,
) {
    fun localizedBracketSyncLabel(lang: ResolvedAppLanguage = AppLocalization.current): String? =
        if (lang == ResolvedAppLanguage.EN) bracketSyncLabelEn else bracketSyncLabelIt
}

object DeckPowerProfileAnalyzer {

    fun analyze(
        deckName: String,
        format: MtgFormat,
        cards: List<DeckCardView>,
        stats: DeckStats,
        roleAnalysis: DeckRoleAnalysis,
        bracketAnalysis: CommanderDeckAnalysis?,
        edhrecProfile: EdhrecCommanderProfile? = null,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): DeckPowerProfile {
        val manabase = ManabaseAnalyzer.analyze(
            cards = cards,
            commanderMultiplayerDrawOnT1 = format == MtgFormat.COMMANDER,
        )
        val salt = CommanderSaltAnalyzer.analyze(
            cards = cards,
            bracketAnalysis = bracketAnalysis,
            edhrecCommanderSalt = edhrecProfile?.salt,
            lang = lang,
        )
        val synergyReport = DeckSynergyAnalyzer.analyze(
            cards = cards,
            lang = lang,
        )

        if (!format.usesCommander) {
            return analyzeConstructed(
                deckName = deckName,
                format = format,
                cards = cards,
                stats = stats,
                roleAnalysis = roleAnalysis,
                manabase = manabase,
                salt = salt,
                synergyReport = synergyReport,
                lang = lang,
            )
        }

        val effectiveBracket = bracketAnalysis ?: OfflineCommanderBracketEstimator.estimate(cards)
        val archetypeReport = DeckArchetypeAnalyzer.analyzeArchetypes(
            cards = cards,
            roleAnalysis = roleAnalysis,
            bracketAnalysis = effectiveBracket,
            synergyReport = synergyReport,
            lang = lang,
        )
        val deckFingerprint = DeckArchetypeAnalyzer.buildFingerprint(
            cards = cards,
            stats = stats,
            roleAnalysis = roleAnalysis,
            bracketAnalysis = effectiveBracket,
            synergyReport = synergyReport,
            archetypeReport = archetypeReport,
            lang = lang,
        )
        val comboReport = DeckComboAnalyzer.analyze(
            cards = cards,
            analysis = effectiveBracket,
            lang = lang,
        )
        val roleCount = { role: DeckCardRole ->
            roleAnalysis.buckets.firstOrNull { it.role == role }?.count ?: 0
        }
        val rampCount = roleCount(DeckCardRole.RAMP)
        val drawCount = roleCount(DeckCardRole.CARD_DRAW)
        val removalCount = roleCount(DeckCardRole.SPOT_REMOVAL)
        val wipeCount = roleCount(DeckCardRole.BOARD_WIPES)
        val protectionCount = roleCount(DeckCardRole.PROTECTION_COUNTER)
        val tutorCount = maxOf(roleCount(DeckCardRole.TUTORS), effectiveBracket.nonlandTutors.size)
        val recursionCount = roleCount(DeckCardRole.RECURSION)

        // 1. Manabase axis (0..100)
        val manabaseAxis = manabase.overallManabaseScore

        // 2. Speed & Ramp axis (0..100): avg CMC + early ramp + Permanent Fast Mana + untapped speed
        val avgCmc = stats.averageCmc
        val cmcSpeedPoints = when {
            stats.nonLandCount == 0 -> 0.0
            avgCmc <= 2.2 -> 48.0
            avgCmc <= 2.7 -> 42.0
            avgCmc <= 3.1 -> 35.0
            avgCmc <= 3.6 -> 27.0
            avgCmc <= 4.2 -> 19.0
            else -> 12.0
        }
        val rampPoints = ((rampCount / 12.0).coerceIn(0.0, 1.15) * 28.0) +
            ((manabase.lowCmcManaRampCount / 8.0).coerceIn(0.0, 1.0) * 10.0)
        val fastManaPoints = (effectiveBracket.permanentFastMana.size * 5.5).coerceAtMost(18.0)
        val speedAxis = (cmcSpeedPoints + rampPoints + fastManaPoints).roundToInt().coerceIn(0, 100)

        // 3. Consistency axis (0..100): Card Draw + Tutors + Recursion + T3 Land Drop odds
        val drawPoints = ((drawCount / 11.0).coerceIn(0.0, 1.15) * 44.0)
        val tutorPoints = (tutorCount * 5.0).coerceAtMost(28.0)
        val t3LandProb = manabase.landDropOdds.firstOrNull { it.turn == 3 }?.onTheDrawProbability ?: 0.0
        val landStabilityPoints = ((t3LandProb / 0.85).coerceIn(0.0, 1.0) * 20.0)
        val recursionPoints = (recursionCount * 2.0).coerceAtMost(10.0)
        val consistencyAxis = (drawPoints + tutorPoints + landStabilityPoints + recursionPoints)
            .roundToInt()
            .coerceIn(0, 100)

        // 4. Interaction & Protection axis (0..100)
        val spotPoints = ((removalCount / 10.0).coerceIn(0.0, 1.15) * 42.0)
        val wipePoints = ((wipeCount / 4.0).coerceIn(0.0, 1.1) * 26.0)
        val protPoints = ((protectionCount / 6.0).coerceIn(0.0, 1.15) * 32.0)
        val interactionAxis = (spotPoints + wipePoints + protPoints).roundToInt().coerceIn(0, 100)

        // 5. Synergy axis (0..100): EDHREC commander synergy overlap + core synergy density + role balance
        val playableNamesLower = cards
            .filter { it.entry.board.countsTowardPlayableDeck && !it.isLand }
            .map { it.cardName.trim().lowercase() }
            .toSet()
        val edhrecOverlapScore = if (edhrecProfile != null && edhrecProfile.recommendationSections.isNotEmpty()) {
            val recommendedNames = edhrecProfile.recommendationSections
                .flatMap { it.cards }
                .map { it.name.trim().lowercase() }
                .toSet()
            val matches = playableNamesLower.count { it in recommendedNames }
            ((matches / 28.0).coerceIn(0.0, 1.0) * 40.0)
        } else {
            // Offline fallback: evaluate healthy core-synergy density (22–38 engine cards)
            val coreRatio = (roleAnalysis.coreSynergyCount / 30.0).coerceIn(0.0, 1.0)
            coreRatio * 34.0
        }
        val optimalRolesCount = roleAnalysis.buckets.count { it.status == RoleTargetStatus.OPTIMAL }
        val roleHarmonyPoints = (optimalRolesCount * 8.0).coerceAtMost(40.0)
        val gcSynergyBonus = (effectiveBracket.gameChangers.size * 3.5).coerceAtMost(20.0)
        val edhrecRoleSynergy = (edhrecOverlapScore + roleHarmonyPoints + gcSynergyBonus).coerceIn(0.0, 100.0)
        val synergyAxis = (synergyReport.normalizedScore * 0.65 + edhrecRoleSynergy * 0.35)
            .roundToInt()
            .coerceIn(0, 100)

        // 6. Closing Power / Wincon axis (0..100)
        val twoCardComboPoints = (effectiveBracket.twoCardCombos.size * 24.0).coerceAtMost(48.0)
        val otherComboPoints = ((effectiveBracket.includedCombos.size - effectiveBracket.twoCardCombos.size).coerceAtLeast(0) * 10.0)
            .coerceAtMost(24.0)
        val finisherBase = when (effectiveBracket.calculatedBracket) {
            CommanderBracket.EXHIBITION -> 30.0
            CommanderBracket.BATTLECRUISER -> 46.0
            CommanderBracket.CLASH -> 60.0
            CommanderBracket.HIGH_POWER -> 74.0
            CommanderBracket.UNLIMITED -> 88.0
        }
        val tutorClosingSynergy = if (effectiveBracket.includedCombos.isNotEmpty()) {
            (tutorCount * 2.5).coerceAtMost(14.0)
        } else {
            (tutorCount * 1.5).coerceAtMost(8.0)
        }
        val closingAxis = (finisherBase * 0.55 + twoCardComboPoints + otherComboPoints + tutorClosingSynergy)
            .roundToInt()
            .coerceIn(0, 100)

        val radarAxes = listOf(
            DeckRadarAxis("manabase", "Manabase & Fixing", "Manabase", manabaseAxis, "Manabase & Fixing", "Manabase"),
            DeckRadarAxis("speed", "Velocità & Ramp", "Velocità", speedAxis, "Speed & Ramp", "Speed"),
            DeckRadarAxis("consistency", "Consistenza", "Consistenza", consistencyAxis, "Consistency", "Consistency"),
            DeckRadarAxis("interaction", "Interazione", "Interazione", interactionAxis, "Interaction", "Interaction"),
            DeckRadarAxis("synergy", "Sinergia", "Sinergia", synergyAxis, "Synergy", "Synergy"),
            DeckRadarAxis("closing", "Chiusura & Wincon", "Chiusura", closingAxis, "Closing & Wincon", "Closing"),
        )

        // Composite Power Level (1.0 .. 10.0) harmonizing the 6 axes with the WotC Bracket floor/ceiling
        val weightedAxisAvg = (
            manabaseAxis * 0.17 +
                speedAxis * 0.21 +
                consistencyAxis * 0.18 +
                interactionAxis * 0.14 +
                synergyAxis * 0.13 +
                closingAxis * 0.17
            ) / 100.0

        val bracketBase = when (effectiveBracket.calculatedBracket) {
            CommanderBracket.EXHIBITION -> 2.4
            CommanderBracket.BATTLECRUISER -> 4.3
            CommanderBracket.CLASH -> 5.8
            CommanderBracket.HIGH_POWER -> 7.4
            CommanderBracket.UNLIMITED -> 8.6
        }
        val bracketSpan = when (effectiveBracket.calculatedBracket) {
            CommanderBracket.EXHIBITION -> 2.0
            CommanderBracket.BATTLECRUISER -> 1.8
            CommanderBracket.CLASH -> 1.8
            CommanderBracket.HIGH_POWER -> 1.7
            CommanderBracket.UNLIMITED -> 1.4
        }
        val rawPower = (bracketBase + weightedAxisAvg * bracketSpan).coerceIn(1.0, 10.0)
        val powerLevel = (rawPower * 10.0).roundToInt() / 10.0

        val estimatedThreatTurn = when {
            powerLevel >= 9.0 -> tr("Turni 2–4 (cEDH)", "Turns 2–4 (cEDH)", lang)
            powerLevel >= 7.8 -> tr("Turni 4–6", "Turns 4–6", lang)
            powerLevel >= 6.4 -> tr("Turni 6–8", "Turns 6–8", lang)
            powerLevel >= 4.8 -> tr("Turni 8–10", "Turns 8–10", lang)
            else -> tr("Turni 10+", "Turns 10+", lang)
        }

        val strengths = buildStrengths(
            manabase = manabase,
            radarAxes = radarAxes,
            bracket = effectiveBracket,
            rampCount = rampCount,
            drawCount = drawCount,
            interactionCount = removalCount + wipeCount + protectionCount,
            lang = lang,
        )
        val improvements = buildImprovements(
            manabase = manabase,
            stats = stats,
            rampCount = rampCount,
            drawCount = drawCount,
            removalCount = removalCount,
            wipeCount = wipeCount,
            lang = lang,
        )

        val commanderNames = cards
            .filter { it.entry.board == DeckBoard.COMMANDER }
            .map { it.cardName }
            .distinct()
            .joinToString(" & ")
            .ifBlank { tr("Nessun Comandante", "No Commander", lang) }

        val rule0Text = buildRule0SummaryText(
            deckName = deckName,
            commanderNames = commanderNames,
            format = format,
            bracket = effectiveBracket,
            powerLevel = powerLevel,
            estimatedThreatTurn = estimatedThreatTurn,
            manabase = manabase,
            salt = salt,
            synergyReport = synergyReport,
            archetypeReport = archetypeReport,
            lang = lang,
        )

        val powerBand = PowerBand.fromPower(powerLevel)
        val decimalOffset = ((powerLevel - bracketBase) / bracketSpan).coerceIn(0.0, 0.9)
        val decimalBracket = ((effectiveBracket.calculatedBracket.level + decimalOffset) * 10.0).roundToInt() / 10.0
        val powerMappedBracket = when {
            powerLevel >= 9.0 -> CommanderBracket.UNLIMITED
            powerLevel >= 7.6 -> CommanderBracket.HIGH_POWER
            powerLevel >= 5.0 -> CommanderBracket.CLASH
            else -> CommanderBracket.BATTLECRUISER
        }
        val practicalBracket = if (powerMappedBracket.level > effectiveBracket.calculatedBracket.level) {
            powerMappedBracket
        } else {
            effectiveBracket.calculatedBracket
        }
        val (syncIt, syncEn) = when {
            practicalBracket.level > effectiveBracket.calculatedBracket.level ->
                "Gioca sopra la fascia WotC" to "Plays above WotC floor"
            powerLevel < bracketBase + 0.3 && effectiveBracket.calculatedBracket.level >= 3 ->
                "Sotto la media del Bracket" to "Below bracket average"
            else -> "In linea" to "In sync"
        }

        val pillarComparisons = listOf(
            PowerPillarComparison("consistency", "Consistenza", "Consistency", consistencyAxis, 52, 88),
            PowerPillarComparison("efficiency", "Efficienza & Ramp", "Efficiency", speedAxis, 50, 90),
            PowerPillarComparison("interaction", "Interazione", "Interaction", interactionAxis, 48, 86),
            PowerPillarComparison("wincons", "Condizioni di Vittoria", "Win Conditions", closingAxis, 46, 92),
        )

        val driversUp = mutableListOf<ScoreDriver>()
        val driversDown = mutableListOf<ScoreDriver>()
        if (effectiveBracket.permanentFastMana.isNotEmpty()) {
            driversUp += ScoreDriver(
                "Permanent Fast Mana",
                "Permanent Fast Mana",
                "${effectiveBracket.permanentFastMana.size} fonti di accelerazione esplosiva nei primi turni.",
                "${effectiveBracket.permanentFastMana.size} explosive early-turn mana source(s).",
                effectiveBracket.permanentFastMana.size * 5.0,
                if (effectiveBracket.permanentFastMana.size >= 2) DriverSeverity.MAJOR else DriverSeverity.NOTABLE,
                true,
            )
        }
        if (effectiveBracket.twoCardCombos.isNotEmpty()) {
            driversUp += ScoreDriver(
                "Combo da 2 carte",
                "Two-card combos",
                "${effectiveBracket.twoCardCombos.size} chiusura/e compatte da 2 carte.",
                "${effectiveBracket.twoCardCombos.size} compact 2-card finish(es).",
                effectiveBracket.twoCardCombos.size * 6.0,
                DriverSeverity.MAJOR,
                true,
            )
        }
        if (tutorCount >= 3) {
            driversUp += ScoreDriver(
                "Densità di tutori",
                "Tutor density",
                "$tutorCount tutori non-terra aumentano la consistenza delle chiusure.",
                "$tutorCount nonland tutors increase closing consistency.",
                tutorCount * 1.8,
                if (tutorCount >= 5) DriverSeverity.MAJOR else DriverSeverity.NOTABLE,
                true,
            )
        }
        if (synergyReport.normalizedScore >= 70) {
            driversUp += ScoreDriver(
                "Rete sinergica forte",
                "Strong synergy web",
                "Sinergia ${synergyReport.normalizedScore}/100 (${synergyReport.totalSynergyScore} pts raw).",
                "Synergy ${synergyReport.normalizedScore}/100 (${synergyReport.totalSynergyScore} raw pts).",
                (synergyReport.normalizedScore - 50) * 0.25,
                if (synergyReport.normalizedScore >= 82) DriverSeverity.MAJOR else DriverSeverity.NOTABLE,
                true,
            )
        }
        if (manabase.overallManabaseScore >= 78) {
            driversUp += ScoreDriver(
                "Manabase ottimizzata",
                "Tuned manabase",
                "${manabase.overallManabaseScore}/100 · ${manabase.onTimeCastPercent.roundToInt()}% castabile in curva.",
                "${manabase.overallManabaseScore}/100 · ${manabase.onTimeCastPercent.roundToInt()}% castable on curve.",
                (manabase.overallManabaseScore - 65) * 0.2,
                DriverSeverity.MINOR,
                true,
            )
        }

        if (manabase.commanderCastability?.isFlaggedUncastable == true) {
            driversDown += ScoreDriver(
                "Comandante difficile da lanciare",
                "Uncastable commander",
                "Meno del 50% di probabilità di lanciare ${manabase.commanderCastability.commanderName} entro MV+1.",
                "Less than 50% chance to cast ${manabase.commanderCastability.commanderName} by MV+1.",
                -8.0,
                DriverSeverity.MAJOR,
                false,
            )
        }
        if (manabase.totalLands > 0 && manabase.alwaysTappedLands.toDouble() / manabase.totalLands >= 0.30) {
            driversDown += ScoreDriver(
                "Troppe terre tappate",
                "Tapped-land drag",
                "${manabase.alwaysTappedLands}/${manabase.totalLands} terre entrano sempre tappate.",
                "${manabase.alwaysTappedLands}/${manabase.totalLands} lands always enter tapped.",
                -5.0,
                DriverSeverity.NOTABLE,
                false,
            )
        }
        if (rampCount < 8 && stats.mainCount >= 60) {
            driversDown += ScoreDriver(
                "Ramp insufficiente",
                "Light ramp",
                "Solo $rampCount fonti di accelerazione (target 10–12).",
                "Only $rampCount ramp sources (target 10–12).",
                -4.5,
                DriverSeverity.NOTABLE,
                false,
            )
        }
        if (drawCount < 8 && stats.mainCount >= 60) {
            driversDown += ScoreDriver(
                "Pesca scarsa",
                "Low card draw",
                "Solo $drawCount motori di vantaggio carte (target 10–12).",
                "Only $drawCount card-draw sources (target 10–12).",
                -4.5,
                DriverSeverity.NOTABLE,
                false,
            )
        }
        if (removalCount + wipeCount + protectionCount < 10 && stats.mainCount >= 60) {
            driversDown += ScoreDriver(
                "Interazione limitata",
                "Light interaction",
                "${removalCount + wipeCount + protectionCount} risposte totali nel mazzo.",
                "${removalCount + wipeCount + protectionCount} total interaction pieces.",
                -3.5,
                DriverSeverity.MINOR,
                false,
            )
        }

        val reportCardGrades = ReportCardGrades(
            saltinessGrade = ReportLetterGrade.fromScore(salt.rageMeterPercent.coerceIn(10, 100)),
            interactionGrade = ReportLetterGrade.fromScore(interactionAxis),
            winconsGrade = ReportLetterGrade.fromScore(closingAxis),
            synergyGrade = synergyReport.letterGrade,
            manabaseGrade = ReportLetterGrade.fromScore(manabase.overallManabaseScore),
        )

        return DeckPowerProfile(
            powerLevel = powerLevel,
            radarAxes = radarAxes,
            estimatedThreatTurn = estimatedThreatTurn,
            strengths = strengths,
            improvements = improvements,
            manabaseReport = manabase,
            saltReport = salt,
            rule0SummaryText = rule0Text,
            powerBand = powerBand,
            decimalBracket = decimalBracket,
            practicalBracket = practicalBracket,
            bracketSyncLabelIt = syncIt,
            bracketSyncLabelEn = syncEn,
            reportCardGrades = reportCardGrades,
            pillarComparisons = pillarComparisons,
            scoreDriversUp = driversUp.sortedByDescending { it.impact }.take(5),
            scoreDriversDown = driversDown.sortedBy { it.impact }.take(5),
            synergyReport = synergyReport,
            archetypeReport = archetypeReport,
            deckFingerprint = deckFingerprint,
            comboReport = comboReport,
        )
    }

    private fun analyzeConstructed(
        deckName: String,
        format: MtgFormat,
        cards: List<DeckCardView>,
        stats: DeckStats,
        roleAnalysis: DeckRoleAnalysis,
        manabase: ManabaseAnalysisReport,
        salt: DeckSaltReport,
        synergyReport: DeckSynergyReport,
        lang: ResolvedAppLanguage,
    ): DeckPowerProfile {
        val mainPlayable = cards.filter { it.entry.board == DeckBoard.MAIN && it.entry.totalQuantity > 0 }
        val nonLandMainByOracle = mainPlayable
            .filter { !it.isLand }
            .groupBy { it.entry.oracleId }
            .mapValues { (_, list) -> list.sumOf { it.entry.totalQuantity } }
        val playset4x = nonLandMainByOracle.values.count { it >= 4 }
        val count3x = nonLandMainByOracle.values.count { it == 3 }
        val count2x = nonLandMainByOracle.values.count { it == 2 }
        val singleton1x = nonLandMainByOracle.values.count { it == 1 }
        val totalDistinctSpells = nonLandMainByOracle.size.coerceAtLeast(1)
        val librarySize = mainPlayable.sumOf { it.entry.totalQuantity }.coerceAtLeast(stats.mainCount)
        val lands = stats.landCount
        val sideboardCount = stats.sideboardCount
        val targetSideboard = if (format == MtgFormat.CASUAL) 0 else 15

        val roleCount = { role: DeckCardRole ->
            roleAnalysis.buckets.firstOrNull { it.role == role }?.count ?: 0
        }
        val rampCount = roleCount(DeckCardRole.RAMP)
        val drawCount = roleCount(DeckCardRole.CARD_DRAW)
        val removalCount = roleCount(DeckCardRole.SPOT_REMOVAL)
        val wipeCount = roleCount(DeckCardRole.BOARD_WIPES)
        val protectionCount = roleCount(DeckCardRole.PROTECTION_COUNTER)
        val tutorCount = roleCount(DeckCardRole.TUTORS)
        val interactionCount = removalCount + wipeCount + protectionCount

        val archetype = roleAnalysis.detectedArchetype ?: DeckRoleAnalyzer.detectConstructedArchetype(
            totalPlayable = librarySize,
            creatureCount = roleAnalysis.typeCounts["Creature"] ?: 0,
            landCount = lands,
            avgCmc = stats.averageCmc,
            roleCounts = DeckCardRole.entries.associateWith { roleCount(it) },
        )
        val (recLandsMin, recLandsMax) = DeckRoleAnalyzer.constructedRoleTarget(DeckCardRole.LANDS, archetype) ?: (20 to 24)

        val openingPlayableLandProb = if (librarySize >= 7) {
            (2..4).sumOf { k -> HypergeometricMath.probabilityExactly(librarySize, lands, 7, k) }
        } else {
            0.0
        }
        val fourOfT1Prob = if (librarySize >= 7) {
            HypergeometricMath.probabilityAtLeast(librarySize, 4, 7, 1)
        } else {
            0.0
        }
        val fourOfT3Prob = if (librarySize >= 9) {
            HypergeometricMath.probabilityAtLeast(librarySize, 4, HypergeometricMath.cardsSeenByTurn(3, onTheDraw = false), 1)
        } else {
            0.0
        }

        // 1. Manabase axis
        val manabaseAxis = manabase.overallManabaseScore

        // 2. Curve & Tempo axis
        val curveScore = when {
            stats.nonLandCount == 0 -> 0
            archetype == ConstructedArchetype.AGGRO && stats.averageCmc <= 2.1 -> 92
            archetype == ConstructedArchetype.TEMPO && stats.averageCmc <= 2.3 -> 90
            stats.averageCmc <= 2.4 -> 84
            stats.averageCmc <= 2.8 -> 76
            stats.averageCmc <= 3.3 -> 64
            stats.averageCmc <= 3.9 -> 48
            else -> 34
        }
        val landFitPenalty = when {
            lands < recLandsMin -> ((recLandsMin - lands) * 5).coerceAtMost(25)
            lands > recLandsMax -> ((lands - recLandsMax) * 5).coerceAtMost(20)
            else -> 0
        }
        val curveAxis = (curveScore - landFitPenalty).coerceIn(0, 100)

        // 3. Consistency (4x / 3x playsets + opening hand land odds + draw/tutors)
        val playsetRatio = (playset4x * 1.0 + count3x * 0.72 + count2x * 0.35) / totalDistinctSpells.toDouble()
        val copyScore = (playsetRatio * 60.0).coerceIn(0.0, 60.0)
        val handScore = (openingPlayableLandProb / 0.72).coerceIn(0.0, 1.0) * 25.0
        val cantripBonus = ((drawCount + tutorCount) / 8.0).coerceIn(0.0, 1.0) * 15.0
        val consistencyAxis = (copyScore + handScore + cantripBonus).roundToInt().coerceIn(0, 100)

        // 4. Interaction axis (calibrated for 60-card formats)
        val targetInteraction = when (archetype) {
            ConstructedArchetype.CONTROL -> 18.0
            ConstructedArchetype.TEMPO -> 14.0
            ConstructedArchetype.MIDRANGE -> 12.0
            ConstructedArchetype.COMBO -> 8.0
            ConstructedArchetype.RAMP -> 6.0
            ConstructedArchetype.AGGRO -> 6.0
        }
        val interactionAxis = ((interactionCount / targetInteraction).coerceIn(0.0, 1.15) * 88.0).roundToInt().coerceIn(0, 100)

        // 5. Game Plan axis (role balance + healthy deck size + optimal archetype roles)
        val sizeScore = when {
            librarySize == format.minDeckSize -> 40.0
            librarySize in format.minDeckSize..(format.minDeckSize + 2) -> 32.0
            librarySize > format.minDeckSize + 2 -> 18.0
            else -> ((librarySize.toDouble() / format.minDeckSize.coerceAtLeast(1)) * 25.0)
        }
        val targetedRoles = roleAnalysis.buckets.filter { it.targetMin != null && it.targetMax != null }
        val optimalRatio = if (targetedRoles.isNotEmpty()) {
            targetedRoles.count { it.status == RoleTargetStatus.OPTIMAL }.toDouble() / targetedRoles.size.toDouble()
        } else {
            0.5
        }
        val gamePlanAxis = (sizeScore + optimalRatio * 48.0 + if (playset4x >= 4) 12.0 else 4.0)
            .roundToInt()
            .coerceIn(0, 100)

        // 6. Sideboard axis
        val sideboardAxis = when {
            format == MtgFormat.CASUAL -> 80
            sideboardCount == 15 -> 100
            sideboardCount in 12..14 -> 82
            sideboardCount in 8..11 -> 62
            sideboardCount in 1..7 -> 38
            else -> 0
        }

        val radarAxes = listOf(
            DeckRadarAxis("manabase", "Manabase & Fixing", "Manabase", manabaseAxis, "Manabase & Fixing", "Manabase"),
            DeckRadarAxis("curve", "Curva & Tempo", "Curva", curveAxis, "Curve & Tempo", "Curve"),
            DeckRadarAxis("consistency", "Consistenza 4x", "Consistenza", consistencyAxis, "4x Consistency", "Consistency"),
            DeckRadarAxis("interaction", "Interazione", "Interazione", interactionAxis, "Interaction", "Interaction"),
            DeckRadarAxis("gameplan", "Piano di Gioco", "Piano", gamePlanAxis, "Game Plan", "Game Plan"),
            DeckRadarAxis("sideboard", "Sideboard", "Sideboard", sideboardAxis, "Sideboard", "Sideboard"),
        )

        val overallScore = (
            manabaseAxis * 0.22 +
                curveAxis * 0.18 +
                consistencyAxis * 0.22 +
                interactionAxis * 0.14 +
                gamePlanAxis * 0.14 +
                sideboardAxis * 0.10
            ).roundToInt().coerceIn(0, 100)

        val powerLevel = ((overallScore / 10.0).coerceIn(1.0, 10.0) * 10.0).roundToInt() / 10.0

        val estimatedThreatTurn = when (archetype) {
            ConstructedArchetype.AGGRO -> tr("Turni 3–5", "Turns 3–5", lang)
            ConstructedArchetype.COMBO -> tr("Turni 2–4", "Turns 2–4", lang)
            ConstructedArchetype.TEMPO -> tr("Turni 4–6", "Turns 4–6", lang)
            ConstructedArchetype.RAMP -> tr("Turni 4–7", "Turns 4–7", lang)
            ConstructedArchetype.MIDRANGE -> tr("Turni 5–7", "Turns 5–7", lang)
            ConstructedArchetype.CONTROL -> tr("Turni 7+", "Turns 7+", lang)
        }

        val strengths = mutableListOf<String>()
        if (manabase.overallManabaseScore >= 78) {
            strengths += tr(
                "Manabase affidabile (${manabase.overallManabaseScore}/100) con ${(openingPlayableLandProb * 100).roundToInt()}% di mani iniziali con 2–4 terre.",
                "Reliable manabase (${manabase.overallManabaseScore}/100) with ${(openingPlayableLandProb * 100).roundToInt()}% chance of 2–4 lands in opening hand.",
                lang,
            )
        }
        if (playset4x >= 6) {
            strengths += tr(
                "Ottima consistenza: $playset4x playset 4x in main deck.",
                "Strong consistency: $playset4x 4-of playsets in main deck.",
                lang,
            )
        }
        if (format != MtgFormat.CASUAL && sideboardCount == 15) {
            strengths += tr(
                "Sideboard completa (15/15) pronta per i match best-of-3.",
                "Complete sideboard (15/15) ready for best-of-3 matches.",
                lang,
            )
        }
        if (strengths.isEmpty()) {
            val bestAxis = radarAxes.maxByOrNull { it.score }
            if (bestAxis != null && bestAxis.score >= 50) {
                strengths += tr(
                    "Punto di forza principale: ${bestAxis.localizedLabel(lang)} (${bestAxis.score}/100).",
                    "Main strength: ${bestAxis.localizedLabel(lang)} (${bestAxis.score}/100).",
                    lang,
                )
            }
        }

        val improvements = mutableListOf<String>()
        if (lands < recLandsMin && librarySize >= 40) {
            improvements += tr(
                "Conteggio terre basso per ${archetype.localizedLabel(lang)} ($lands): valuta di salire a $recLandsMin–$recLandsMax terre.",
                "Low land count for ${archetype.localizedLabel(lang)} ($lands): consider $recLandsMin–$recLandsMax lands.",
                lang,
            )
        } else if (lands > recLandsMax && librarySize >= 40) {
            improvements += tr(
                "Conteggio terre alto per ${archetype.localizedLabel(lang)} ($lands): potresti tagliare verso $recLandsMin–$recLandsMax.",
                "High land count for ${archetype.localizedLabel(lang)} ($lands): consider trimming toward $recLandsMin–$recLandsMax.",
                lang,
            )
        }
        if (format != MtgFormat.CASUAL && librarySize > format.minDeckSize) {
            improvements += tr(
                "Mazzo sopra le ${format.minDeckSize} carte ($librarySize): ridurlo a ${format.minDeckSize} migliora la probabilità di pescare le carte migliori.",
                "Deck is over ${format.minDeckSize} cards ($librarySize): trimming to ${format.minDeckSize} improves draw consistency.",
                lang,
            )
        }
        if (singleton1x >= 6 && totalDistinctSpells >= 10) {
            improvements += tr(
                "Molte carte in 1x ($singleton1x): consolidare in copie 3x–4x aumenta la coerenza nelle partite.",
                "Many 1-of copies ($singleton1x): consolidating into 3x–4x copies improves consistency.",
                lang,
            )
        }
        if (format != MtgFormat.CASUAL && sideboardCount < 15) {
            improvements += tr(
                "Sideboard incompleta ($sideboardCount/15): completa gli ultimi slot con risposte ai matchup difficili.",
                "Incomplete sideboard ($sideboardCount/15): fill the remaining slots for tough matchups.",
                lang,
            )
        }
        if (manabase.totalLands > 0 && manabase.alwaysTappedLands.toDouble() / manabase.totalLands >= 0.35) {
            improvements += tr(
                "Molte terre sempre tappate (${manabase.alwaysTappedLands}/${manabase.totalLands}): valuta più terre stappate se vuoi mantenere il ritmo.",
                "Many always-tapped lands (${manabase.alwaysTappedLands}/${manabase.totalLands}): consider more untapped lands for tempo.",
                lang,
            )
        }

        val constructedReport = ConstructedConsistencyReport(
            archetype = archetype,
            playset4xCount = playset4x,
            count3x = count3x,
            count2x = count2x,
            singleton1xCount = singleton1x,
            sideboardCount = sideboardCount,
            recommendedSideboard = targetSideboard,
            recommendedLandsMin = recLandsMin,
            recommendedLandsMax = recLandsMax,
            openingHandPlayableLandProb = openingPlayableLandProb,
            openingHandFourOfT1Prob = fourOfT1Prob,
            openingHandFourOfT3Prob = fourOfT3Prob,
            overallConstructedScore = overallScore,
        )

        val summaryText = buildString {
            appendLine(tr("📋 Report ${format.displayName} — $deckName", "📋 ${format.displayName} Report — $deckName", lang))
            appendLine("🎯 ${tr("Archetipo", "Archetype", lang)}: ${archetype.localizedLabel(lang)} · ${tr("Punteggio", "Score", lang)}: $overallScore/100")
            appendLine("🃏 Main: $librarySize/${format.minDeckSize}" + if (format != MtgFormat.CASUAL) " · Sideboard: $sideboardCount/15" else "")
            appendLine("🎲 4x: $playset4x · 3x: $count3x · 2x: $count2x · 1x: $singleton1x")
            appendLine(
                "✋ ${tr("Mano iniziale (2–4 terre)", "Opening hand (2–4 lands)", lang)}: ${(openingPlayableLandProb * 100).roundToInt()}% · " +
                    "4x T1: ${(fourOfT1Prob * 100).roundToInt()}% · 4x T3: ${(fourOfT3Prob * 100).roundToInt()}%",
            )
            append(
                "🌍 Manabase: ${manabase.overallManabaseScore}/100 " +
                    "(${tr("Colori", "Colors", lang)} ${manabase.colorSupportScore} · ${tr("Terre", "Lands", lang)} ${manabase.landQualityScore} · On-Time ${manabase.onTimeCastScore})",
            )
        }.trim()

        val fingerprint = DeckArchetypeAnalyzer.buildFingerprint(
            cards = cards,
            stats = stats,
            roleAnalysis = roleAnalysis,
            bracketAnalysis = null,
            synergyReport = synergyReport,
            archetypeReport = null,
            lang = lang,
        )
        return DeckPowerProfile(
            powerLevel = powerLevel,
            radarAxes = radarAxes,
            estimatedThreatTurn = estimatedThreatTurn,
            strengths = strengths.take(3),
            improvements = improvements.take(3),
            manabaseReport = manabase,
            saltReport = salt,
            rule0SummaryText = summaryText,
            isConstructedMode = true,
            constructedReport = constructedReport,
            synergyReport = synergyReport,
            deckFingerprint = fingerprint,
            reportCardGrades = ReportCardGrades(
                saltinessGrade = ReportLetterGrade.fromScore(salt.rageMeterPercent.coerceIn(10, 100)),
                interactionGrade = ReportLetterGrade.fromScore(interactionAxis),
                winconsGrade = ReportLetterGrade.fromScore(gamePlanAxis),
                synergyGrade = synergyReport.letterGrade,
                manabaseGrade = ReportLetterGrade.fromScore(manabase.overallManabaseScore),
            ),
        )
    }

    private fun buildStrengths(
        manabase: ManabaseAnalysisReport,
        radarAxes: List<DeckRadarAxis>,
        bracket: CommanderDeckAnalysis,
        rampCount: Int,
        drawCount: Int,
        interactionCount: Int,
        lang: ResolvedAppLanguage,
    ): List<String> {
        val list = mutableListOf<String>()
        if (manabase.overallManabaseScore >= 78) {
            list += tr(
                "Manabase solida (${manabase.overallManabaseScore}/100) con ${manabase.onTimeCastPercent.roundToInt()}% di magie lanciabili in curva.",
                "Solid manabase (${manabase.overallManabaseScore}/100) with ${manabase.onTimeCastPercent.roundToInt()}% of spells castable on curve.",
                lang,
            )
        }
        if (bracket.includedCombos.isNotEmpty()) {
            val label = if (bracket.twoCardCombos.isNotEmpty()) {
                tr("${bracket.twoCardCombos.size} combo da 2 carte", "${bracket.twoCardCombos.size} 2-card combo(s)", lang)
            } else {
                tr("${bracket.includedCombos.size} combo sinergiche", "${bracket.includedCombos.size} synergistic combo(s)", lang)
            }
            list += tr(
                "Chiusure ben definite: rilevata presenza di $label.",
                "Clear win conditions: detected $label.",
                lang,
            )
        }
        if (rampCount >= 10) {
            list += tr(
                "Ottima accelerazione iniziale ($rampCount carte di ramp/mana).",
                "Strong early acceleration ($rampCount ramp/mana sources).",
                lang,
            )
        }
        if (drawCount >= 10) {
            list += tr(
                "Motore di pescaggio affidabile ($drawCount fonti di vantaggio carte).",
                "Reliable card draw engine ($drawCount card-advantage sources).",
                lang,
            )
        }
        if (interactionCount >= 14) {
            list += tr(
                "Buon pacchetto interazione ($interactionCount risposte tra removal, wipe e protezioni).",
                "Healthy interaction suite ($interactionCount answers across removal, wipes, and protection).",
                lang,
            )
        }
        if (list.isEmpty()) {
            val bestAxis = radarAxes.maxByOrNull { it.score }
            if (bestAxis != null && bestAxis.score >= 50) {
                list += tr(
                    "Punto di forza principale: ${bestAxis.localizedLabel(lang)} (${bestAxis.score}/100).",
                    "Main strength: ${bestAxis.localizedLabel(lang)} (${bestAxis.score}/100).",
                    lang,
                )
            }
        }
        return list.take(3)
    }

    private fun buildImprovements(
        manabase: ManabaseAnalysisReport,
        stats: DeckStats,
        rampCount: Int,
        drawCount: Int,
        removalCount: Int,
        wipeCount: Int,
        lang: ResolvedAppLanguage,
    ): List<String> {
        val list = mutableListOf<String>()
        val topRisk = manabase.colorScrewRisks.firstOrNull()
        if (topRisk != null) {
            val colHint = topRisk.bottleneckColor?.let {
                tr(
                    "aggiungi +${topRisk.additionalSourcesNeeded.coerceAtLeast(1)} fonti ${it.localizedLabel(lang)}",
                    "add +${topRisk.additionalSourcesNeeded.coerceAtLeast(1)} ${it.localizedLabel(lang)} sources",
                    lang,
                )
            } ?: tr("aumenta il numero di terre o ramp precoce", "increase land count or early fixing/ramp", lang)
            list += tr(
                "Rischio Color Screw su ${topRisk.card.cardName} (${(topRisk.combinedOnTimeProbability * 100).roundToInt()}% al T${topRisk.targetTurn}): $colHint.",
                "Color screw risk on ${topRisk.card.cardName} (${(topRisk.combinedOnTimeProbability * 100).roundToInt()}% on T${topRisk.targetTurn}): $colHint.",
                lang,
            )
        }
        if (manabase.totalLands > 0 && manabase.alwaysTappedLands.toDouble() / manabase.totalLands >= 0.30) {
            list += tr(
                "Troppe terre sempre tappate (${manabase.alwaysTappedLands}/${manabase.totalLands}): sostituiscile con terre stappate o check/bond lands.",
                "Too many always-tapped lands (${manabase.alwaysTappedLands}/${manabase.totalLands}): swap in untapped, check, or bond lands.",
                lang,
            )
        }
        if (manabase.totalLands in 1..33 && stats.mainCount >= 80) {
            list += tr(
                "Conteggio terre basso (${manabase.totalLands}): considera di salire a 35–37 terre per land drop regolari.",
                "Low land count (${manabase.totalLands}): consider going up to 35–37 lands for consistent land drops.",
                lang,
            )
        }
        if (rampCount < 8 && stats.mainCount >= 60) {
            list += tr(
                "Ramp sotto soglia ($rampCount carte): punta a 10–12 fonti di accelerazione (es. Signet, Talisman, Rampant Growth).",
                "Low ramp count ($rampCount cards): aim for 10–12 acceleration sources (e.g., Signet, Talisman, Rampant Growth).",
                lang,
            )
        }
        if (drawCount < 8 && stats.mainCount >= 60) {
            list += tr(
                "Vantaggio carte scarso ($drawCount motori di pesca): aggiungi 2–4 peschini continui per non finire al topdeck.",
                "Low card advantage ($drawCount draw sources): add 2–4 repeatable draw engines to avoid running out of gas.",
                lang,
            )
        }
        if (removalCount < 6 && stats.mainCount >= 60) {
            list += tr(
                "Poche rimozioni mirate ($removalCount): aggiungi risposte istantanee versatili (target 8–12).",
                "Light on spot removal ($removalCount): add versatile instant-speed answers (target 8–12).",
                lang,
            )
        }
        if (wipeCount < 2 && stats.mainCount >= 60) {
            list += tr(
                "Quasi nessun Board Wipe ($wipeCount): 3–4 reset aiutano a rientrare contro board esplosivi.",
                "Almost no board wipes ($wipeCount): 3–4 sweepers help stabilize against explosive boards.",
                lang,
            )
        }
        return list.take(3)
    }

    private fun buildRule0SummaryText(
        deckName: String,
        commanderNames: String,
        format: MtgFormat,
        bracket: CommanderDeckAnalysis,
        powerLevel: Double,
        estimatedThreatTurn: String,
        manabase: ManabaseAnalysisReport,
        salt: DeckSaltReport,
        synergyReport: DeckSynergyReport,
        archetypeReport: DeckArchetypeReport,
        lang: ResolvedAppLanguage,
    ): String = buildString {
        appendLine(tr("📋 Scheda Rule 0 — $deckName", "📋 Rule 0 Card — $deckName", lang))
        if (format.usesCommanderBrackets) {
            appendLine(tr("👑 Comandante: $commanderNames", "👑 Commander: $commanderNames", lang))
            appendLine("🏆 ${tr("Bracket WotC", "WotC Bracket", lang)}: ${bracket.calculatedBracket.localizedLabel(lang)} · Power Level: $powerLevel / 10")
        } else if (format == MtgFormat.DUEL_COMMANDER) {
            appendLine(tr("👑 Comandante: $commanderNames", "👑 Commander: $commanderNames", lang))
            appendLine(
                tr(
                    "🏆 Formato: Duel Commander (1v1 · 20 PV) · Power Level: $powerLevel / 10",
                    "🏆 Format: Duel Commander (1v1 · 20 Life) · Power Level: $powerLevel / 10",
                    lang,
                ),
            )
        } else {
            appendLine("🏆 ${tr("Formato", "Format", lang)}: ${format.displayName} · Power Level: $powerLevel / 10")
        }
        appendLine("🎯 ${tr("Archetipo", "Archetype", lang)}: ${archetypeReport.localizedFlavorProfile(lang)} · ${tr("Sinergia", "Synergy", lang)}: ${synergyReport.totalSynergyScore} (${synergyReport.normalizedScore}/100 · ${synergyReport.letterGrade.code})")
        appendLine("⏱️ ${tr("Velocità stimata", "Estimated speed", lang)}: $estimatedThreatTurn")
        appendLine("🧂 Salt Score: ${salt.totalSaltScore} (${salt.tier.localizedLabel(lang)}) — \"${salt.personality.localizedTitle(lang)}\"")
        appendLine(
            "🌍 Manabase: ${manabase.overallManabaseScore}/100 " +
                "(${tr("Colori", "Colors", lang)} ${manabase.colorSupportScore} · ${tr("Terre", "Lands", lang)} ${manabase.landQualityScore} · On-Time ${manabase.onTimeCastScore})",
        )
        if (format.usesCommanderBrackets) {
            appendLine(
                "⚡ Game Changers: ${bracket.gameChangers.size} · Fast Mana: ${bracket.permanentFastMana.size} · " +
                    "Combo: ${bracket.includedCombos.size} (${bracket.twoCardCombos.size} ${tr("da 2 carte", "2-card", lang)}) · MLD: ${bracket.massLandDenial.size}",
            )
        } else if (format == MtgFormat.DUEL_COMMANDER && bracket.includedCombos.isNotEmpty()) {
            appendLine(
                "⚡ ${tr("Combo rilevate", "Combos detected", lang)}: ${bracket.includedCombos.size} (${bracket.twoCardCombos.size} ${tr("da 2 carte", "2-card", lang)})",
            )
        }
        salt.loudestCard?.let { loudest ->
            append("🔥 ${tr("Carta più salty", "Loudest card", lang)}: ${loudest.cardName} (${loudest.saltScore})")
        }
    }.trim()
}
