package com.mtgmanager.core.model

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Land speed & fixing classification inspired by Commander Salt's Manabase Rating.
 */
enum class LandSpeedCategory(val labelIt: String, val labelEn: String) {
    UNTAPPED("Stappata", "Untapped"),
    CONDITIONAL_UNTAPPED("Stappata (condiz.)", "Untapped (cond.)"),
    ALWAYS_TAPPED("Sempre Tappata", "Always Tapped"),
    FETCH_OR_ANY_COLOR("Fetch / Arcobaleno", "Fetch / Rainbow"),
    UTILITY("Utility / Incolore", "Utility / Colorless");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class LandClassification(
    val card: DeckCardView,
    val category: LandSpeedCategory,
    val entersTappedAlways: Boolean,
    val producedColors: Set<ManaColor>,
    val producesColorless: Boolean,
)

data class ColorSourceBreakdown(
    val color: ManaColor,
    val pipCount: Int,
    val weightedPipDemand: Double,
    val landSources: Int,
    val effectiveSources: Double,
    val recommendedSources: Int,
    val supportScore: Int,
    val pipRequirementSharePercent: Double = 0.0,
    val sourceProductionSharePercent: Double = 0.0,
    val productionToRequirementRatio: Double = 0.0,
    val commanderPips: Int = 0,
    val basicCount: Int = 0,
    val fetchCount: Int = 0,
    val nonLandSourceCount: Int = 0,
    val isSurplus: Boolean = true,
)

data class OnCurveTurnPoint(
    val turn: Int,
    val expectedCastablePercent: Double,
    val actualCastablePercent: Double,
)

data class OpeningHandSourceOdds(
    val id: String,
    val labelIt: String,
    val labelEn: String,
    val manaColor: ManaColor? = null,
    val sourceCount: Int,
    val probAtLeastOne: Double,
    val probAtLeastTwo: Double,
) {
    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class CommanderCastabilityReport(
    val commanderName: String,
    val cmc: Int,
    val onCurveTurn: Int,
    val onCurveProbability: Double,
    val plusOneTurnProbability: Double,
    val efficiencyPercent: Int,
    val isFlaggedUncastable: Boolean,
)

data class ManaSourceBreakdown(
    val lands: Int = 0,
    val basicLands: Int = 0,
    val nonBasicLands: Int = 0,
    val multicolorLands: Int = 0,
    val rainbowLands: Int = 0,
    val fetchLands: Int = 0,
    val utilityLands: Int = 0,
    val mdfcLands: Int = 0,
    val manaRocks: Int = 0,
    val manaDorks: Int = 0,
    val rituals: Int = 0,
    val treasureProducers: Int = 0,
    val landRampSpells: Int = 0,
    val fastManaSources: Int = 0,
    val totalManaSources: Int = 0,
    val expectedLandsTarget: Int = 36,
    val expectedSourcesTarget: Int = 37,
)

data class LandDropTurnOdds(
    val turn: Int,
    val onThePlayProbability: Double,
    val onTheDrawProbability: Double,
)

data class ColorScrewRiskCard(
    val card: DeckCardView,
    val targetTurn: Int,
    val totalManaProbability: Double,
    val colorCastProbability: Double,
    val combinedOnTimeProbability: Double,
    val bottleneckColor: ManaColor?,
    val additionalSourcesNeeded: Int,
)

/**
 * Complete Commander Salt-inspired mathematical manabase analysis report.
 * All three sub-grades (`colorSupportScore`, `landQualityScore`, `onTimeCastScore`) and
 * `overallManabaseScore` are normalized on a 0..100 scale.
 */
data class ManabaseAnalysisReport(
    val librarySize: Int = 0,
    val totalLands: Int = 0,
    val untappedLands: Int = 0,
    val conditionalUntappedLands: Int = 0,
    val alwaysTappedLands: Int = 0,
    val fetchOrAnyColorLands: Int = 0,
    val utilityLands: Int = 0,
    val lowCmcManaRampCount: Int = 0,
    val colorBreakdowns: List<ColorSourceBreakdown> = emptyList(),
    val colorlessSources: Double = 0.0,
    val landDropOdds: List<LandDropTurnOdds> = emptyList(),
    val onTimeCastableCount: Int = 0,
    val totalEvaluatedSpells: Int = 0,
    val averageOnTimeProbability: Double = 0.0,
    val colorScrewRisks: List<ColorScrewRiskCard> = emptyList(),
    val colorSupportScore: Int = 0,
    val landQualityScore: Int = 0,
    val onTimeCastScore: Int = 0,
    val overallManabaseScore: Int = 0,
    val mdfcLandCount: Int = 0,
    val sourceBreakdown: ManaSourceBreakdown = ManaSourceBreakdown(),
    val onCurveCastability: List<OnCurveTurnPoint> = emptyList(),
    val openingHandOdds: List<OpeningHandSourceOdds> = emptyList(),
    val commanderCastability: CommanderCastabilityReport? = null,
    val verdictLabelIt: String = "",
    val verdictLabelEn: String = "",
    val nutritionTotal300: Int = 0,
    val earlyAccelerationBonus: Int = 0,
) {
    fun localizedVerdictLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) verdictLabelEn else verdictLabelIt
    val landRatioPercent: Double
        get() = if (librarySize > 0) (totalLands.toDouble() / librarySize.toDouble()) * 100.0 else 0.0

    val onTimeCastPercent: Double
        get() = if (totalEvaluatedSpells > 0) {
            (onTimeCastableCount.toDouble() / totalEvaluatedSpells.toDouble()) * 100.0
        } else {
            0.0
        }
}

/**
 * Pure Kotlin domain analyzer for MTG manabases using exact Hypergeometric Distribution math.
 *
 * Implements Commander Salt's core 3-grade manabase framework:
 * 1. **Color Support (0–100)**: compares weighted colored pip demand against actual land + early ramp sources.
 * 2. **Land Quality (0–100)**: evaluates untapped speed, fetch/rainbow fixing density, and tapped-land drag.
 * 3. **On-Time Casting (0–100)**: computes exact hypergeometric odds of casting every spell on curve
 *    (a spell is considered "on-time" if its combined mana + color probability is >= 60%).
 */
object ManabaseAnalyzer {
    const val ON_TIME_PROBABILITY_THRESHOLD = 0.60
    private const val EARLY_RAMP_COLOR_WEIGHT = 0.50
    private const val EARLY_RAMP_MANA_WEIGHT = 0.45

    private val MANA_SYMBOL_REGEX = Regex("\\{([^}]+)\\}")
    private val ADD_CLAUSE_REGEX = Regex("add\\s+([^.\\n;]+)", RegexOption.IGNORE_CASE)
    private val FETCH_SEARCH_REGEX = Regex(
        "search your library for (?:a|an|up to (?:one|two)) [^.]*?(?:basic land|land|plains|island|swamp|mountain|forest)[^.]*?card",
        RegexOption.IGNORE_CASE,
    )
    private val ANY_COLOR_REGEX = Regex(
        "add (?:one|two|three|\\d+|x) mana of any (?:one )?(?:color|type)|any color in your commander",
        RegexOption.IGNORE_CASE,
    )
    private val ENTERS_TAPPED_REGEX = Regex(
        "enters(?: the battlefield)? tapped",
        RegexOption.IGNORE_CASE,
    )
    private val CONDITIONAL_UNTAP_REGEX = Regex(
        "unless|you may pay|you may reveal|if you control|as long as|if an opponent",
        RegexOption.IGNORE_CASE,
    )

    private val BASIC_SUBTYPE_COLORS = listOf(
        "plains" to ManaColor.WHITE,
        "island" to ManaColor.BLUE,
        "swamp" to ManaColor.BLACK,
        "mountain" to ManaColor.RED,
        "forest" to ManaColor.GREEN,
    )

    private val KNOWN_TAPPED_FETCHES = setOf(
        "evolving wilds",
        "terramorphic expanse",
        "myriad landscape",
        "krosan verge",
        "brokers hideout",
        "cabaretti courtyard",
        "maestros theater",
        "obscura storefront",
        "riveteers overlook",
        "shire terrace",
        "promising vein",
        "escape tunnel",
    )

    private val KNOWN_UNTAPPED_RAINBOW_LANDS = setOf(
        "command tower",
        "city of brass",
        "mana confluence",
        "exotic orchard",
        "reflecting pool",
        "forbidden orchard",
        "cavern of souls",
        "plaza of heroes",
        "tarnished citadel",
        "gemstone caverns",
        "spire of industry",
        "unclaimed territory",
        "secluded courtyard",
    )

    fun analyze(
        cards: List<DeckCardView>,
        commanderMultiplayerDrawOnT1: Boolean = true,
    ): ManabaseAnalysisReport {
        val mainCards = cards.filter { it.entry.board == DeckBoard.MAIN }
        val commanders = cards.filter { it.entry.board == DeckBoard.COMMANDER }
        val playableCards = mainCards + commanders
        if (playableCards.isEmpty()) return ManabaseAnalysisReport()

        // Library size is the shuffled main deck (99 in Commander, 60 in Constructed).
        // Fall back to playable size if a partial list has only commanders.
        val librarySize = mainCards.sumOf { it.entry.totalQuantity }.takeIf { it > 0 }
            ?: playableCards.sumOf { it.entry.totalQuantity }

        val activeColors = detectActiveColors(playableCards)
        val lands = mainCards.filter { it.isLand }
        val nonLandMain = mainCards.filter { !it.isLand }
        val nonLandPlayable = playableCards.filter { !it.isLand }

        // Detect dual/triome basic land types so true fetchlands can credit fetchable off-colors accurately.
        val dualBasicTypesPresent = detectDualBasicLandTypes(lands)

        val classifiedLands = lands.map { land ->
            classifyLand(
                card = land,
                activeColors = activeColors,
                dualBasicTypesPresent = dualBasicTypesPresent,
            )
        }

        // Detect MDFC spells with a Land back face
        val mdfcLandCards = nonLandMain.filter { card ->
            card.typeLine.contains(" // ") &&
                card.typeLine.substringAfter(" // ").contains("Land", ignoreCase = true)
        }
        val mdfcLandCount = mdfcLandCards.sumOf { it.entry.totalQuantity }

        var totalLands = 0
        var basicLandsCount = 0
        var multicolorLandsCount = 0
        var rainbowLandsCount = 0
        var fetchLandsCount = 0
        var untappedLands = 0
        var conditionalUntappedLands = 0
        var alwaysTappedLands = 0
        var fetchOrAnyColorLands = 0
        var utilityLands = 0
        var totalAlwaysTappedCount = 0

        val landColorSources = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val effectiveColorSources = ManaColor.entries.associateWith { 0.0 }.toMutableMap()
        val basicSourcesByColor = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val fetchSourcesByColor = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val nonLandSourcesByColor = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val commanderPipCounts = ManaColor.entries.associateWith { 0 }.toMutableMap()
        var colorlessSources = 0.0

        classifiedLands.forEach { info ->
            val qty = info.card.entry.totalQuantity
            val nameLower = info.card.cardName.trim().lowercase()
            val oracleLower = info.card.oracleText.orEmpty().lowercase()
            totalLands += qty
            if (info.card.isBasicLand) {
                basicLandsCount += qty
                info.producedColors.forEach { c ->
                    basicSourcesByColor[c] = (basicSourcesByColor[c] ?: 0) + qty
                }
            }
            if (info.producedColors.size >= 2) {
                multicolorLandsCount += qty
            }
            val isRainbow = nameLower in KNOWN_UNTAPPED_RAINBOW_LANDS || ANY_COLOR_REGEX.containsMatchIn(oracleLower)
            val isFetch = nameLower in KNOWN_TAPPED_FETCHES || FETCH_SEARCH_REGEX.containsMatchIn(oracleLower)
            if (isRainbow) rainbowLandsCount += qty
            if (isFetch) {
                fetchLandsCount += qty
                info.producedColors.forEach { c ->
                    fetchSourcesByColor[c] = (fetchSourcesByColor[c] ?: 0) + qty
                }
            }
            when (info.category) {
                LandSpeedCategory.UNTAPPED -> untappedLands += qty
                LandSpeedCategory.CONDITIONAL_UNTAPPED -> conditionalUntappedLands += qty
                LandSpeedCategory.ALWAYS_TAPPED -> alwaysTappedLands += qty
                LandSpeedCategory.FETCH_OR_ANY_COLOR -> fetchOrAnyColorLands += qty
                LandSpeedCategory.UTILITY -> utilityLands += qty
            }
            if (info.entersTappedAlways) {
                totalAlwaysTappedCount += qty
            }

            // Tapped lands still provide color fixing, slightly discounted for on-curve speed.
            val speedFactor = if (info.entersTappedAlways) 0.85 else 1.0
            info.producedColors.forEach { color ->
                landColorSources[color] = (landColorSources[color] ?: 0) + qty
                effectiveColorSources[color] = (effectiveColorSources[color] ?: 0.0) + (qty * speedFactor)
            }
            if (info.producesColorless) {
                colorlessSources += qty * speedFactor
            }
        }

        // Credit MDFC back-face lands at reduced conditional weight (0.75)
        mdfcLandCards.forEach { card ->
            val qty = card.entry.totalQuantity
            val produced = extractProducedColorsFromNonLand(card, activeColors)
            produced.forEach { color ->
                effectiveColorSources[color] = (effectiveColorSources[color] ?: 0.0) + (qty * 0.75)
            }
        }

        // Include low-CMC (<= 2) mana rocks and mana dorks at reduced weight (Karsten / Commander Salt style)
        var lowCmcManaRampCount = 0
        var manaRocksCount = 0
        var manaDorksCount = 0
        var ritualsCount = 0
        var treasureCount = 0
        var landRampCount = 0
        var fastManaCount = 0
        val ritualNames = setOf(
            "dark ritual", "cabal ritual", "jeska's will", "culling the weak", "songs of the damned",
            "seething song", "pyretic ritual", "desperate ritual", "mana geyser", "high tide",
            "bubbling muck", "simian spirit guide", "elvish spirit guide", "lotus petal", "rite of flame",
        )
        nonLandMain.forEach { card ->
            val qty = card.entry.totalQuantity
            val typeLower = card.typeLine.lowercase()
            val oracleLower = card.oracleText.orEmpty().lowercase()
            val nameLower = card.cardName.trim().lowercase()
            val isManaProd = isLowCmcManaProducer(card) || (ADD_CLAUSE_REGEX.containsMatchIn(oracleLower) && !card.isLand)

            if (typeLower.contains("artifact") && isManaProd) manaRocksCount += qty
            if (typeLower.contains("creature") && isManaProd) manaDorksCount += qty
            if (nameLower in ritualNames) ritualsCount += qty
            if (oracleLower.contains("treasure token")) treasureCount += qty
            if (oracleLower.contains("search your library for a") && oracleLower.contains("land")) landRampCount += qty
            if (CommanderBracketKnowledge.isPermanentFastMana(card.cardName) || (isManaProd && card.cmc <= 1.0)) {
                fastManaCount += qty
            }

            if (card.cmc <= 2.0 && isLowCmcManaProducer(card)) {
                lowCmcManaRampCount += qty
                val produced = extractProducedColorsFromNonLand(card, activeColors)
                if (produced.isNotEmpty()) {
                    produced.forEach { color ->
                        effectiveColorSources[color] = (effectiveColorSources[color] ?: 0.0) + (qty * EARLY_RAMP_COLOR_WEIGHT)
                        nonLandSourcesByColor[color] = (nonLandSourcesByColor[color] ?: 0) + qty
                    }
                } else {
                    colorlessSources += qty * EARLY_RAMP_COLOR_WEIGHT
                }
            }
        }

        // 1. Land Drop Odds T1..T6 (pure hypergeometric on actual lands in library)
        val landDropOdds = (1..6).map { turn ->
            LandDropTurnOdds(
                turn = turn,
                onThePlayProbability = HypergeometricMath.probabilityAtLeast(
                    populationSize = librarySize,
                    successesInPopulation = totalLands,
                    sampleSize = HypergeometricMath.cardsSeenByTurn(turn, onTheDraw = false),
                    minSuccesses = turn,
                ),
                onTheDrawProbability = HypergeometricMath.probabilityAtLeast(
                    populationSize = librarySize,
                    successesInPopulation = totalLands,
                    sampleSize = HypergeometricMath.cardsSeenByTurn(turn, onTheDraw = true),
                    minSuccesses = turn,
                ),
            )
        }

        // 2. Count raw & curve-weighted colored pip demand across all playable non-land spells
        val rawPipCounts = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val weightedPipDemand = ManaColor.entries.associateWith { 0.0 }.toMutableMap()
        val maxRequiredSourcesByColor = ManaColor.entries.associateWith { 0 }.toMutableMap()

        // 3. Evaluate On-Time Casting Odds for every playable non-land spell
        val effectiveTotalManaSources = (
            totalLands +
                (mdfcLandCount * 0.75) +
                (lowCmcManaRampCount * EARLY_RAMP_MANA_WEIGHT) -
                (totalAlwaysTappedCount * 0.25)
            ).roundToInt().coerceIn(0, librarySize)

        var totalEvaluatedSpells = 0
        var onTimeCastableCount = 0
        var onTimeProbSum = 0.0
        val riskCandidates = mutableListOf<ColorScrewRiskCard>()
        val evaluatedTurnProbs = mutableListOf<Pair<Int, Double>>()
        val evaluatedQuantities = mutableListOf<Int>()

        commanders.forEach { cmd ->
            val cmdCost = parseSpellColorDemand(cmd.manaCost)
            cmdCost.strictPips.forEach { (c, n) ->
                commanderPipCounts[c] = (commanderPipCounts[c] ?: 0) + (n * cmd.entry.totalQuantity)
            }
        }

        nonLandPlayable.forEach { card ->
            val qty = card.entry.totalQuantity
            val parsedCost = parseSpellColorDemand(card.manaCost)
            val turn = card.cmc.toInt().coerceIn(0, 7)

            // Early-turn pips demand disproportionately more color sources than late-turn pips
            val turnWeight = when {
                turn <= 1 -> 1.8
                turn == 2 -> 1.5
                turn == 3 -> 1.25
                turn == 4 -> 1.0
                else -> 0.8
            }
            parsedCost.strictPips.forEach { (color, count) ->
                rawPipCounts[color] = (rawPipCounts[color] ?: 0) + (count * qty)
                weightedPipDemand[color] = (weightedPipDemand[color] ?: 0.0) + (count * turnWeight * qty)
            }
            parsedCost.hybridPairs.forEach { (c1, c2) ->
                rawPipCounts[c1] = (rawPipCounts[c1] ?: 0) + qty
                rawPipCounts[c2] = (rawPipCounts[c2] ?: 0) + qty
                weightedPipDemand[c1] = (weightedPipDemand[c1] ?: 0.0) + (0.5 * turnWeight * qty)
                weightedPipDemand[c2] = (weightedPipDemand[c2] ?: 0.0) + (0.5 * turnWeight * qty)
            }

            if (turn == 0) {
                // Free / 0-CMC spells are trivially castable on turn 1
                totalEvaluatedSpells += qty
                onTimeCastableCount += qty
                onTimeProbSum += 1.0 * qty
                return@forEach
            }

            val cardsSeen = HypergeometricMath.cardsSeenByTurn(turn, onTheDraw = commanderMultiplayerDrawOnT1)
                .coerceAtMost(librarySize)

            val totalManaProb = HypergeometricMath.probabilityAtLeast(
                populationSize = librarySize,
                successesInPopulation = effectiveTotalManaSources,
                sampleSize = cardsSeen,
                minSuccesses = turn,
            )

            var colorProb = 1.0
            var worstColor: ManaColor? = null
            var worstColorProb = 1.0
            var worstAdditionalNeeded = 0

            parsedCost.strictPips.forEach { (color, requiredPips) ->
                val available = (effectiveColorSources[color] ?: 0.0).roundToInt().coerceIn(0, librarySize)
                val pColor = HypergeometricMath.probabilityAtLeast(
                    populationSize = librarySize,
                    successesInPopulation = available,
                    sampleSize = cardsSeen,
                    minSuccesses = requiredPips,
                )
                colorProb *= pColor

                // Track Karsten/Commander Salt recommended sources for this color to reach 80% on-time
                val recForSpell = HypergeometricMath.minimumSourcesForProbability(
                    populationSize = librarySize,
                    sampleSize = cardsSeen,
                    minSuccesses = requiredPips,
                    targetProbability = 0.78,
                )
                if (recForSpell > (maxRequiredSourcesByColor[color] ?: 0)) {
                    maxRequiredSourcesByColor[color] = recForSpell
                }

                if (pColor < worstColorProb) {
                    worstColorProb = pColor
                    worstColor = color
                    val neededForThreshold = HypergeometricMath.minimumSourcesForProbability(
                        populationSize = librarySize,
                        sampleSize = cardsSeen,
                        minSuccesses = requiredPips,
                        targetProbability = ON_TIME_PROBABILITY_THRESHOLD,
                    )
                    worstAdditionalNeeded = (neededForThreshold - available).coerceAtLeast(0)
                }
            }

            parsedCost.hybridPairs.forEach { (c1, c2) ->
                val combinedAvail = ((effectiveColorSources[c1] ?: 0.0) + (effectiveColorSources[c2] ?: 0.0))
                    .roundToInt()
                    .coerceIn(0, librarySize)
                val pHybrid = HypergeometricMath.probabilityAtLeast(
                    populationSize = librarySize,
                    successesInPopulation = combinedAvail,
                    sampleSize = cardsSeen,
                    minSuccesses = 1,
                )
                colorProb *= pHybrid
            }

            // Positive correlation between colored lands and total lands makes min(totalManaProb, colorProb)
            // exact for monocolor and within ~1% of the exact joint distribution for multicolor decks.
            val combinedProb = minOf(totalManaProb, colorProb).coerceIn(0.0, 1.0)
            totalEvaluatedSpells += qty
            onTimeProbSum += combinedProb * qty
            repeat(qty) {
                evaluatedTurnProbs += turn to combinedProb
                evaluatedQuantities += 1
            }
            if (combinedProb >= ON_TIME_PROBABILITY_THRESHOLD) {
                onTimeCastableCount += qty
            } else {
                val bottleneck = if (colorProb < totalManaProb) worstColor else null
                val needed = if (colorProb < totalManaProb) {
                    worstAdditionalNeeded
                } else {
                    val neededTotal = HypergeometricMath.minimumSourcesForProbability(
                        populationSize = librarySize,
                        sampleSize = cardsSeen,
                        minSuccesses = turn,
                        targetProbability = ON_TIME_PROBABILITY_THRESHOLD,
                    )
                    (neededTotal - effectiveTotalManaSources).coerceAtLeast(0)
                }
                riskCandidates += ColorScrewRiskCard(
                    card = card,
                    targetTurn = turn,
                    totalManaProbability = totalManaProb,
                    colorCastProbability = colorProb,
                    combinedOnTimeProbability = combinedProb,
                    bottleneckColor = bottleneck,
                    additionalSourcesNeeded = needed,
                )
            }
        }

        // 4. Per-Color Support Breakdown & Color Support Grade (0..100)
        val totalWeightedDemand = activeColors.sumOf { weightedPipDemand[it] ?: 0.0 }
        val totalEffectiveColoredSources = activeColors.sumOf { effectiveColorSources[it] ?: 0.0 }

        val colorBreakdowns = activeColors.map { color ->
            val pips = rawPipCounts[color] ?: 0
            val wDemand = weightedPipDemand[color] ?: 0.0
            val landSrc = landColorSources[color] ?: 0
            val effSrc = effectiveColorSources[color] ?: 0.0
            val minNeededBySpells = maxRequiredSourcesByColor[color] ?: 0
            val proportionalTarget = if (totalWeightedDemand > 0.0 && totalLands > 0) {
                ((wDemand / totalWeightedDemand) * totalLands.toDouble()).roundToInt()
            } else {
                0
            }
            val minRecommended = if (pips > 0) minOf(6, librarySize) else 0
            val recommended = maxOf(minNeededBySpells, proportionalTarget)
                .coerceIn(minRecommended, librarySize.coerceAtLeast(minRecommended))

            val coverageRatio = if (recommended > 0) (effSrc / recommended.toDouble()).coerceIn(0.0, 1.15) else 1.0
            val sharePenalty = if (totalWeightedDemand > 0.0 && totalEffectiveColoredSources > 0.0) {
                val demandShare = wDemand / totalWeightedDemand
                val sourceShare = effSrc / totalEffectiveColoredSources
                (abs(demandShare - sourceShare) * 45.0).coerceAtMost(25.0)
            } else {
                0.0
            }
            val score = (coverageRatio.coerceAtMost(1.0) * 100.0 - sharePenalty).roundToInt().coerceIn(0, 100)

            val reqShare = if (totalWeightedDemand > 0.0) ((wDemand / totalWeightedDemand) * 100.0 * 10.0).roundToInt() / 10.0 else 0.0
            val prodShare = if (totalEffectiveColoredSources > 0.0) ((effSrc / totalEffectiveColoredSources) * 100.0 * 10.0).roundToInt() / 10.0 else 0.0
            val prodToReq = if (reqShare > 0.0) ((prodShare / reqShare) * 100.0).roundToInt() / 100.0 else 1.0

            ColorSourceBreakdown(
                color = color,
                pipCount = pips,
                weightedPipDemand = wDemand,
                landSources = landSrc,
                effectiveSources = effSrc,
                recommendedSources = recommended,
                supportScore = score,
                pipRequirementSharePercent = reqShare,
                sourceProductionSharePercent = prodShare,
                productionToRequirementRatio = prodToReq,
                commanderPips = commanderPipCounts[color] ?: 0,
                basicCount = basicSourcesByColor[color] ?: 0,
                fetchCount = fetchSourcesByColor[color] ?: 0,
                nonLandSourceCount = nonLandSourcesByColor[color] ?: 0,
                isSurplus = effSrc >= recommended.toDouble() * 0.95,
            )
        }

        val colorSupportScore = if (colorBreakdowns.isEmpty()) {
            // Colorless deck: evaluate based on total mana source density
            computeColorlessSupportScore(totalLands, lowCmcManaRampCount, librarySize)
        } else {
            val weightedAvg = if (totalWeightedDemand > 0.0) {
                colorBreakdowns.sumOf { it.supportScore * (it.weightedPipDemand.coerceAtLeast(1.0)) } /
                    colorBreakdowns.sumOf { it.weightedPipDemand.coerceAtLeast(1.0) }
            } else {
                colorBreakdowns.map { it.supportScore }.average()
            }
            val worstColorPenalty = (100 - (colorBreakdowns.minOfOrNull { it.supportScore } ?: 100)) * 0.20
            (weightedAvg - worstColorPenalty).roundToInt().coerceIn(0, 100)
        }

        // 5. Land Quality Grade (0..100)
        val landQualityScore = computeLandQualityScore(
            totalLands = totalLands,
            librarySize = librarySize,
            untappedLands = untappedLands,
            conditionalUntappedLands = conditionalUntappedLands,
            alwaysTappedLands = totalAlwaysTappedCount,
            fetchOrAnyColorLands = fetchOrAnyColorLands,
            utilityLands = utilityLands,
            activeColorCount = activeColors.size,
            multiColorFixingLands = classifiedLands.sumOf { info ->
                if (info.producedColors.size >= 2) info.card.entry.totalQuantity else 0
            },
        )

        // 6. On-Time Casting Grade (0..100)
        val avgOnTimeProb = if (totalEvaluatedSpells > 0) onTimeProbSum / totalEvaluatedSpells else 0.0
        val onTimeShare = if (totalEvaluatedSpells > 0) onTimeCastableCount.toDouble() / totalEvaluatedSpells else 0.0
        // Blend share of spells meeting the 60% threshold (60%) with mean on-time probability scaled to 85% ideal (40%)
        val onTimeCastScore = if (totalEvaluatedSpells == 0) {
            0
        } else {
            val scaledAvg = (avgOnTimeProb / 0.85).coerceIn(0.0, 1.0)
            ((onTimeShare * 0.60 + scaledAvg * 0.40) * 100.0).roundToInt().coerceIn(0, 100)
        }

        // Overall Manabase Rating: weighted average of the 3 pillars
        val overallScore = (
            onTimeCastScore * 0.42 +
                colorSupportScore * 0.33 +
                landQualityScore * 0.25
            ).roundToInt().coerceIn(0, 100)

        val sortedRisks = riskCandidates
            .distinctBy { it.card.entry.oracleId }
            .sortedBy { it.combinedOnTimeProbability }

        // On-Curve Castability T1..T8 (Expected vs Actual %)
        val onCurveCastability = (1..8).map { turn ->
            val eligible = evaluatedTurnProbs.filter { it.first <= turn }
            val actualPct = if (eligible.isNotEmpty()) {
                (eligible.count { it.second >= ON_TIME_PROBABILITY_THRESHOLD }.toDouble() / eligible.size * 100.0 * 10.0).roundToInt() / 10.0
            } else {
                100.0
            }
            val expectedPct = when (turn) {
                1 -> 72.0
                2 -> 78.0
                3 -> 82.0
                4 -> 85.0
                5 -> 88.0
                6 -> 90.0
                7 -> 91.0
                else -> 92.0
            }
            OnCurveTurnPoint(
                turn = turn,
                expectedCastablePercent = expectedPct,
                actualCastablePercent = actualPct,
            )
        }

        // 7-Card Opening Hand Source Odds
        val openingHandOdds = mutableListOf<OpeningHandSourceOdds>()
        val sample7 = 7.coerceAtMost(librarySize)
        activeColors.forEach { color ->
            val srcCount = (effectiveColorSources[color] ?: 0.0).roundToInt().coerceIn(0, librarySize)
            openingHandOdds += OpeningHandSourceOdds(
                id = "color_${color.code}",
                labelIt = color.labelIt,
                labelEn = color.labelEn,
                manaColor = color,
                sourceCount = srcCount,
                probAtLeastOne = HypergeometricMath.probabilityAtLeast(librarySize, srcCount, sample7, 1),
                probAtLeastTwo = HypergeometricMath.probabilityAtLeast(librarySize, srcCount, sample7, 2),
            )
        }
        if (rainbowLandsCount > 0) {
            val rbCount = rainbowLandsCount.coerceIn(0, librarySize)
            openingHandOdds += OpeningHandSourceOdds(
                id = "any_color",
                labelIt = "Qualsiasi",
                labelEn = "Any Color",
                sourceCount = rbCount,
                probAtLeastOne = HypergeometricMath.probabilityAtLeast(librarySize, rbCount, sample7, 1),
                probAtLeastTwo = HypergeometricMath.probabilityAtLeast(librarySize, rbCount, sample7, 2),
            )
        }
        if (fastManaCount > 0) {
            val fmCount = fastManaCount.coerceIn(0, librarySize)
            openingHandOdds += OpeningHandSourceOdds(
                id = "fast_mana",
                labelIt = "Fast Mana",
                labelEn = "Fast Mana",
                sourceCount = fmCount,
                probAtLeastOne = HypergeometricMath.probabilityAtLeast(librarySize, fmCount, sample7, 1),
                probAtLeastTwo = HypergeometricMath.probabilityAtLeast(librarySize, fmCount, sample7, 2),
            )
        }

        // Commander Castability Report
        val commanderCastability = commanders.firstOrNull()?.let { cmd ->
            val cmdTurn = cmd.cmc.toInt().coerceIn(1, 8)
            val cmdCost = parseSpellColorDemand(cmd.manaCost)
            fun probForTurn(turn: Int): Double {
                val seen = HypergeometricMath.cardsSeenByTurn(turn, onTheDraw = commanderMultiplayerDrawOnT1).coerceAtMost(librarySize)
                val manaP = HypergeometricMath.probabilityAtLeast(librarySize, effectiveTotalManaSources, seen, cmdTurn)
                var colP = 1.0
                cmdCost.strictPips.forEach { (c, req) ->
                    val avail = (effectiveColorSources[c] ?: 0.0).roundToInt().coerceIn(0, librarySize)
                    colP *= HypergeometricMath.probabilityAtLeast(librarySize, avail, seen, req)
                }
                return minOf(manaP, colP).coerceIn(0.0, 1.0)
            }
            val onCurveP = probForTurn(cmdTurn)
            val plusOneP = probForTurn((cmdTurn + 1).coerceAtMost(10))
            CommanderCastabilityReport(
                commanderName = cmd.cardName,
                cmc = cmdTurn,
                onCurveTurn = cmdTurn,
                onCurveProbability = onCurveP,
                plusOneTurnProbability = plusOneP,
                efficiencyPercent = (onCurveP * 100.0).roundToInt(),
                isFlaggedUncastable = plusOneP < 0.50,
            )
        }

        val avgNonLandMv = if (nonLandPlayable.isNotEmpty()) {
            val totalQty = nonLandPlayable.sumOf { it.entry.totalQuantity }.coerceAtLeast(1)
            nonLandPlayable.sumOf { it.cmc * it.entry.totalQuantity } / totalQty
        } else {
            0.0
        }
        val expectedLandsTarget = if (librarySize >= 80) {
            (37.0 + 2.0 * (avgNonLandMv - 3.0).coerceAtLeast(0.0)).roundToInt().coerceIn(32, 42)
        } else {
            (20.0 + 2.0 * (avgNonLandMv - 2.0).coerceAtLeast(0.0)).roundToInt().coerceIn(18, 28)
        }
        val expectedSourcesTarget = (expectedLandsTarget + if (librarySize >= 80) 8 else 2)
        val totalManaSources = totalLands + manaRocksCount + manaDorksCount + ritualsCount + treasureCount + mdfcLandCount

        val sourceBreakdown = ManaSourceBreakdown(
            lands = totalLands,
            basicLands = basicLandsCount,
            nonBasicLands = (totalLands - basicLandsCount).coerceAtLeast(0),
            multicolorLands = multicolorLandsCount,
            rainbowLands = rainbowLandsCount,
            fetchLands = fetchLandsCount,
            utilityLands = utilityLands,
            mdfcLands = mdfcLandCount,
            manaRocks = manaRocksCount,
            manaDorks = manaDorksCount,
            rituals = ritualsCount,
            treasureProducers = treasureCount,
            landRampSpells = landRampCount,
            fastManaSources = fastManaCount,
            totalManaSources = totalManaSources,
            expectedLandsTarget = expectedLandsTarget,
            expectedSourcesTarget = expectedSourcesTarget,
        )

        val (verdictIt, verdictEn) = when {
            fetchLandsCount >= 6 && overallScore >= 80 -> "Crucible di Fetch d'Élite" to "Fetch Crucible"
            overallScore >= 85 -> "Manabase Ottimizzata" to "Tuned Manabase"
            overallScore >= 72 -> "Manabase Solida" to "Reliable Manabase"
            overallScore >= 56 -> "Manabase Funzionale" to "Workable Manabase"
            else -> "Manabase da Rinforzare" to "Fragile Manabase"
        }

        val nutritionTotal300 = colorSupportScore + landQualityScore + onTimeCastScore
        val earlyAccelBonus = (fastManaCount * 6 + lowCmcManaRampCount * 2).coerceAtMost(40)

        return ManabaseAnalysisReport(
            librarySize = librarySize,
            totalLands = totalLands,
            untappedLands = untappedLands,
            conditionalUntappedLands = conditionalUntappedLands,
            alwaysTappedLands = alwaysTappedLands,
            fetchOrAnyColorLands = fetchOrAnyColorLands,
            utilityLands = utilityLands,
            lowCmcManaRampCount = lowCmcManaRampCount,
            colorBreakdowns = colorBreakdowns,
            colorlessSources = colorlessSources,
            landDropOdds = landDropOdds,
            onTimeCastableCount = onTimeCastableCount,
            totalEvaluatedSpells = totalEvaluatedSpells,
            averageOnTimeProbability = avgOnTimeProb,
            colorScrewRisks = sortedRisks,
            colorSupportScore = colorSupportScore,
            landQualityScore = landQualityScore,
            onTimeCastScore = onTimeCastScore,
            overallManabaseScore = overallScore,
            mdfcLandCount = mdfcLandCount,
            sourceBreakdown = sourceBreakdown,
            onCurveCastability = onCurveCastability,
            openingHandOdds = openingHandOdds,
            commanderCastability = commanderCastability,
            verdictLabelIt = verdictIt,
            verdictLabelEn = verdictEn,
            nutritionTotal300 = nutritionTotal300,
            earlyAccelerationBonus = earlyAccelBonus,
        )
    }

    // =========================================================================
    // Land & Mana Source Classification Helpers
    // =========================================================================

    private fun detectActiveColors(playableCards: List<DeckCardView>): List<ManaColor> {
        var mask = 0
        playableCards.forEach { card ->
            if (!card.isLand) {
                mask = mask or card.colorsMask or card.colorIdentityMask
            } else {
                mask = mask or card.colorIdentityMask
            }
        }
        return ManaColor.fromMask(mask)
    }

    private fun detectDualBasicLandTypes(lands: List<DeckCardView>): Map<ManaColor, Set<ManaColor>> {
        val adj = ManaColor.entries.associateWith { mutableSetOf<ManaColor>() }
        lands.forEach { land ->
            val typeLower = land.typeLine.lowercase()
            val present = BASIC_SUBTYPE_COLORS.filter { (subtype, _) -> typeLower.contains(subtype) }.map { it.second }
            if (present.size >= 2) {
                present.forEach { c1 ->
                    present.forEach { c2 ->
                        if (c1 != c2) adj[c1]?.add(c2)
                    }
                }
            }
        }
        return adj
    }

    internal fun classifyLand(
        card: DeckCardView,
        activeColors: List<ManaColor>,
        dualBasicTypesPresent: Map<ManaColor, Set<ManaColor>> = emptyMap(),
    ): LandClassification {
        val nameLower = card.cardName.trim().lowercase()
        val typeLower = card.typeLine.lowercase()
        val oracle = card.oracleText.orEmpty()
        val oracleLower = oracle.lowercase()

        val isBasic = card.isBasicLand
        val isFetch = !isBasic && (nameLower in KNOWN_TAPPED_FETCHES || FETCH_SEARCH_REGEX.containsMatchIn(oracleLower))
        val isRainbow = !isBasic && (nameLower in KNOWN_UNTAPPED_RAINBOW_LANDS || ANY_COLOR_REGEX.containsMatchIn(oracleLower))

        val hasEntersTapped = ENTERS_TAPPED_REGEX.containsMatchIn(oracleLower)
        val hasConditionalUntap = CONDITIONAL_UNTAP_REGEX.containsMatchIn(oracleLower)
        val entersTappedAlways = when {
            isBasic -> false
            nameLower in KNOWN_TAPPED_FETCHES -> true
            isFetch && oracleLower.contains("tapped") && !hasConditionalUntap -> true
            hasEntersTapped && !hasConditionalUntap -> true
            else -> false
        }

        val producedColors = mutableSetOf<ManaColor>()
        var producesColorless = false

        // 1. Basic land subtypes in type line (Plains, Island, Swamp, Mountain, Forest)
        BASIC_SUBTYPE_COLORS.forEach { (subtype, color) ->
            if (typeLower.contains(subtype)) producedColors += color
        }

        // 2. Rainbow lands produce every active color in the deck
        if (isRainbow) {
            producedColors += activeColors
        }

        // 3. Fetchlands
        if (isFetch) {
            val mentionedTypes = BASIC_SUBTYPE_COLORS.filter { (subtype, _) -> oracleLower.contains(subtype) }.map { it.second }
            if (mentionedTypes.isNotEmpty()) {
                producedColors += mentionedTypes
                // If the deck runs fetchable duals/shocks/triomes sharing that land type, fetch can also grab those colors!
                mentionedTypes.forEach { fetchedType ->
                    dualBasicTypesPresent[fetchedType]?.forEach { reachable ->
                        if (reachable in activeColors) producedColors += reachable
                    }
                }
            } else {
                // Generic basic land fetch (Prismatic Vista, Fabled Passage, Evolving Wilds)
                producedColors += activeColors
            }
        }

        // 4. Explicit "Add {X}" mana clauses in oracle text
        ADD_CLAUSE_REGEX.findAll(oracle).forEach { match ->
            val clause = match.groupValues[1]
            MANA_SYMBOL_REGEX.findAll(clause).forEach { sym ->
                when (sym.groupValues[1].uppercase()) {
                    "W" -> producedColors += ManaColor.WHITE
                    "U" -> producedColors += ManaColor.BLUE
                    "B" -> producedColors += ManaColor.BLACK
                    "R" -> producedColors += ManaColor.RED
                    "G" -> producedColors += ManaColor.GREEN
                    "C" -> producesColorless = true
                }
            }
        }

        // 5. Fallback to colorIdentityMask if oracleText is absent (e.g. partial test fixtures)
        if (producedColors.isEmpty() && oracle.isBlank()) {
            producedColors += ManaColor.fromMask(card.colorIdentityMask)
        }
        if (producedColors.isEmpty() && (oracleLower.contains("{c}") || typeLower.contains("wastes"))) {
            producesColorless = true
        }

        val category = when {
            isFetch || isRainbow -> LandSpeedCategory.FETCH_OR_ANY_COLOR
            entersTappedAlways -> LandSpeedCategory.ALWAYS_TAPPED
            hasEntersTapped && hasConditionalUntap -> LandSpeedCategory.CONDITIONAL_UNTAPPED
            !isBasic && producedColors.isEmpty() -> LandSpeedCategory.UTILITY
            else -> LandSpeedCategory.UNTAPPED
        }

        return LandClassification(
            card = card,
            category = category,
            entersTappedAlways = entersTappedAlways,
            producedColors = producedColors,
            producesColorless = producesColorless || (producedColors.isEmpty() && !isFetch),
        )
    }

    private fun isLowCmcManaProducer(card: DeckCardView): Boolean {
        val oracle = card.oracleText.orEmpty().lowercase()
        if (oracle.isBlank()) return false
        val isPermanent = card.typeLine.contains("Artifact", ignoreCase = true) ||
            card.typeLine.contains("Creature", ignoreCase = true) ||
            card.typeLine.contains("Enchantment", ignoreCase = true)
        if (!isPermanent) return false
        return oracle.contains("add {") || ANY_COLOR_REGEX.containsMatchIn(oracle)
    }

    private fun extractProducedColorsFromNonLand(
        card: DeckCardView,
        activeColors: List<ManaColor>,
    ): Set<ManaColor> {
        val oracle = card.oracleText.orEmpty()
        val oracleLower = oracle.lowercase()
        if (ANY_COLOR_REGEX.containsMatchIn(oracleLower)) {
            return activeColors.toSet()
        }
        val colors = mutableSetOf<ManaColor>()
        ADD_CLAUSE_REGEX.findAll(oracle).forEach { match ->
            MANA_SYMBOL_REGEX.findAll(match.groupValues[1]).forEach { sym ->
                when (sym.groupValues[1].uppercase()) {
                    "W" -> colors += ManaColor.WHITE
                    "U" -> colors += ManaColor.BLUE
                    "B" -> colors += ManaColor.BLACK
                    "R" -> colors += ManaColor.RED
                    "G" -> colors += ManaColor.GREEN
                }
            }
        }
        return colors
    }

    private data class ParsedSpellColorDemand(
        val strictPips: Map<ManaColor, Int>,
        val hybridPairs: List<Pair<ManaColor, ManaColor>>,
    )

    private fun parseSpellColorDemand(manaCost: String?): ParsedSpellColorDemand {
        if (manaCost.isNullOrBlank()) return ParsedSpellColorDemand(emptyMap(), emptyList())
        val strict = mutableMapOf<ManaColor, Int>()
        val hybrids = mutableListOf<Pair<ManaColor, ManaColor>>()

        MANA_SYMBOL_REGEX.findAll(manaCost).forEach { match ->
            val token = match.groupValues[1].uppercase()
            // Phyrexian mana ({U/P}) can be paid with 2 life, so it isn't a strict color bottleneck
            if (token.contains("/P")) return@forEach
            if (token.contains("/")) {
                val parts = token.split("/")
                val c1 = ManaColor.entries.firstOrNull { it.code == parts.getOrNull(0) }
                val c2 = ManaColor.entries.firstOrNull { it.code == parts.getOrNull(1) }
                if (c1 != null && c2 != null) {
                    hybrids += c1 to c2
                } else if (c1 != null) {
                    // Twobrid {2/W}
                    strict[c1] = (strict[c1] ?: 0) + 1
                } else if (c2 != null) {
                    strict[c2] = (strict[c2] ?: 0) + 1
                }
            } else {
                val color = ManaColor.entries.firstOrNull { it.code == token }
                if (color != null) {
                    strict[color] = (strict[color] ?: 0) + 1
                }
            }
        }
        return ParsedSpellColorDemand(strict, hybrids)
    }

    private fun computeColorlessSupportScore(totalLands: Int, lowCmcRamp: Int, librarySize: Int): Int {
        if (librarySize <= 0) return 0
        val effectiveRatio = (totalLands + lowCmcRamp * 0.5) / librarySize.toDouble()
        return ((effectiveRatio / 0.38).coerceIn(0.0, 1.0) * 100.0).roundToInt()
    }

    private fun computeLandQualityScore(
        totalLands: Int,
        librarySize: Int,
        untappedLands: Int,
        conditionalUntappedLands: Int,
        alwaysTappedLands: Int,
        fetchOrAnyColorLands: Int,
        utilityLands: Int,
        activeColorCount: Int,
        multiColorFixingLands: Int,
    ): Int {
        if (totalLands <= 0 || librarySize <= 0) return 0

        // 1. Speed score (0..55): untapped & untapped-fetches score full, conditional 0.85, always-tapped 0.30
        val effectiveUntappedFetch = (fetchOrAnyColorLands - (alwaysTappedLands - 0).coerceAtLeast(0)).coerceAtLeast(0)
        val tappedRatio = alwaysTappedLands.toDouble() / totalLands.toDouble()
        val conditionalRatio = conditionalUntappedLands.toDouble() / totalLands.toDouble()
        val speedFactor = (1.0 - tappedRatio * 0.72 - conditionalRatio * 0.14).coerceIn(0.15, 1.0)
        val speedPoints = speedFactor * 55.0

        // 2. Fixing density score (0..25): scales with number of colors in the deck
        val fixingPoints = when {
            activeColorCount <= 1 -> 25.0 // Monocolor / colorless doesn't need dual fixing
            else -> {
                val targetFixingRatio = when (activeColorCount) {
                    2 -> 0.35
                    3 -> 0.55
                    4 -> 0.70
                    else -> 0.80
                }
                val actualFixingRatio = (multiColorFixingLands.toDouble() / totalLands.toDouble()).coerceIn(0.0, 1.0)
                ((actualFixingRatio / targetFixingRatio).coerceIn(0.0, 1.0)) * 25.0
            }
        }

        // 3. Land count & utility balance score (0..20)
        val landRatio = totalLands.toDouble() / librarySize.toDouble()
        val countPoints = when {
            landRatio in 0.34..0.41 -> 20.0
            landRatio in 0.30..0.44 -> 15.0
            landRatio in 0.26..0.48 -> 10.0
            else -> 4.0
        }

        // Penalize excessive colorless-only utility lands in 3+ color decks
        val utilityRatio = utilityLands.toDouble() / totalLands.toDouble()
        val utilityPenalty = if (activeColorCount >= 3 && utilityRatio > 0.15) {
            ((utilityRatio - 0.15) * 40.0).coerceAtMost(12.0)
        } else {
            0.0
        }

        // Subtle bonus for clean untapped fetch/rainbow staples
        val stapleBonus = if (activeColorCount >= 2 && effectiveUntappedFetch > 0 && tappedRatio < 0.25) 3.0 else 0.0

        return (speedPoints + fixingPoints + countPoints + stapleBonus - utilityPenalty)
            .roundToInt()
            .coerceIn(0, 100)
    }
}
