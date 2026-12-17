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
data class DeckPowerProfile(
    val powerLevel: Double,
    val radarAxes: List<DeckRadarAxis>,
    val estimatedThreatTurn: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val manabaseReport: ManabaseAnalysisReport,
    val saltReport: DeckSaltReport,
    val rule0SummaryText: String,
)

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

        val effectiveBracket = bracketAnalysis ?: OfflineCommanderBracketEstimator.estimate(cards)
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
        val synergyAxis = (edhrecOverlapScore + roleHarmonyPoints + gcSynergyBonus)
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
            lang = lang,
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
