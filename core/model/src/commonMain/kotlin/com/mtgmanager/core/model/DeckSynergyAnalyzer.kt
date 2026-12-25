package com.mtgmanager.core.model

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Mechanical synergy categories modeled on Commander Salt's causal rules-text parser.
 * Weights reflect how strongly each ability class scales when paired with supporting/enabling cards.
 */
enum class SynergyCategory(
    val weight: Double,
    val labelIt: String,
    val labelEn: String,
) {
    TRIGGERS(0.75, "Trigger", "Triggers"),
    ABILITIES(0.50, "Abilità", "Abilities"),
    STATICS(1.00, "Statiche", "Statics"),
    REPLACEMENTS(1.50, "Sostituzioni", "Replacements");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

enum class SynergyWebShape(
    val labelIt: String,
    val labelEn: String,
    val descriptionIt: String,
    val descriptionEn: String,
) {
    STAR(
        labelIt = "Stella",
        labelEn = "Star",
        descriptionIt = "Una singola carta chiave concentra gran parte della rete sinergica.",
        descriptionEn = "A single hub card concentrates a large share of the synergy web.",
    ),
    MESH(
        labelIt = "Rete",
        labelEn = "Mesh",
        descriptionIt = "Molti collegamenti incrociati tra carte diverse: sinergia distribuita e resiliente.",
        descriptionEn = "Dense cross-links across many cards: distributed and resilient synergy.",
    ),
    CHAIN(
        labelIt = "Catena",
        labelEn = "Chain",
        descriptionIt = "Collegamenti sequenziali moderati tra sottogruppi di carte.",
        descriptionEn = "Moderate sequential links connecting pockets of synergistic cards.",
    ),
    SPARSE(
        labelIt = "Sparsa",
        labelEn = "Sparse",
        descriptionIt = "Poche interazioni meccaniche dirette: il mazzo si affida a valore individuale.",
        descriptionEn = "Few direct mechanical links: the deck relies mostly on individual card quality.",
    );

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedDescription(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) descriptionEn else descriptionIt
}

enum class CommanderSynergyCentricity(
    val labelIt: String,
    val labelEn: String,
) {
    DOMINANT("Dominante", "Dominant"),
    CENTRAL("Centrale", "Central"),
    INVOLVED("Coinvolto", "Involved"),
    LOW("Basso", "Low"),
    NONE("Assente", "None");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class SynergyPartnerMatch(
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val imageUriSmall: String?,
    val isEnabler: Boolean,
    val weight: Double,
    val matchedTags: List<String>,
    val excerpt: String,
)

data class SynergyEntry(
    val id: String,
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val imageUriSmall: String?,
    val isCommander: Boolean,
    val category: SynergyCategory,
    val abilityText: String,
    val tags: List<String>,
    val score: Double,
    val supporters: List<SynergyPartnerMatch>,
    val enablers: List<SynergyPartnerMatch>,
) {
    val supporterCount: Int get() = supporters.size
    val enablerCount: Int get() = enablers.size
}

data class SynergyAnchorSummary(
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val imageUriSmall: String?,
    val totalScore: Double,
    val scoreSharePercent: Double,
    val entryCount: Int,
    val isCommander: Boolean,
)

data class SynergyHubSummary(
    val deckCardId: String,
    val scryfallId: String,
    val cardName: String,
    val imageUriSmall: String?,
    val referenceCount: Int,
    val asSupporterCount: Int,
    val asEnablerCount: Int,
)

data class SynergyGraphNode(
    val cardId: String,
    val scryfallId: String,
    val cardName: String,
    val score: Double,
    val entryCount: Int,
    val referenceCount: Int,
    val dominantCategory: SynergyCategory,
    val isCommander: Boolean,
    val imageUriSmall: String?,
)

data class SynergyGraphEdge(
    val sourceCardId: String,
    val targetCardId: String,
    val category: SynergyCategory,
    val weight: Double,
)

data class SynergyScoreComposition(
    val triggersPct: Double = 0.0,
    val staticsPct: Double = 0.0,
    val replacementsPct: Double = 0.0,
    val abilitiesPct: Double = 0.0,
    val enablersPct: Double = 0.0,
    val commanderPct: Double = 0.0,
)

data class DeckSynergyReport(
    val totalSynergyScore: Double = 0.0,
    val normalizedScore: Int = 0,
    val letterGrade: ReportLetterGrade = ReportLetterGrade.F,
    val totalEntries: Int = 0,
    val participatingCards: Int = 0,
    val totalNonLandCards: Int = 0,
    val orphanCards: Int = 0,
    val coveragePercent: Double = 0.0,
    val avgSupportersPerEntry: Double = 0.0,
    val avgEnablersPerEntry: Double = 0.0,
    val totalSupporterLinks: Int = 0,
    val totalEnablerLinks: Int = 0,
    val avgEntryScore: Double = 0.0,
    val headlineEntry: SynergyEntry? = null,
    val entryDensityByCategory: Map<SynergyCategory, Int> = SynergyCategory.entries.associateWith { 0 },
    val scoreComposition: SynergyScoreComposition = SynergyScoreComposition(),
    val webShape: SynergyWebShape = SynergyWebShape.SPARSE,
    val giniCoefficient: Double = 0.0,
    val topEntrySharePercent: Double = 0.0,
    val top5CardsSharePercent: Double = 0.0,
    val commanderCentricity: CommanderSynergyCentricity = CommanderSynergyCentricity.NONE,
    val commanderScoreSharePercent: Double = 0.0,
    val topAnchors: List<SynergyAnchorSummary> = emptyList(),
    val topHubs: List<SynergyHubSummary> = emptyList(),
    val topEntries: List<SynergyEntry> = emptyList(),
    val graphNodes: List<SynergyGraphNode> = emptyList(),
    val graphEdges: List<SynergyGraphEdge> = emptyList(),
    val verdictLabelIt: String = "Sinergia scarsa",
    val verdictLabelEn: String = "Sparse synergy",
    val verdictSummaryIt: String = "Aggiungi carte con interazioni meccaniche condivise per costruire un motore coeso.",
    val verdictSummaryEn: String = "Add cards with shared mechanical interactions to build a cohesive engine.",
    val characteristicTags: List<Pair<String, String>> = emptyList(),
) {
    fun localizedVerdictLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) verdictLabelEn else verdictLabelIt

    fun localizedVerdictSummary(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) verdictSummaryEn else verdictSummaryIt
}

/**
 * Pure Kotlin causal rules-text synergy analyzer inspired by Commander Salt Steps 3 & 5.
 * 100% offline, deterministic, and zero external dependencies.
 */
object DeckSynergyAnalyzer {
    private val REMINDER_TEXT_REGEX = Regex("""\([^)]*\)""")
    private val ACTIVATED_ABILITY_REGEX = Regex("""^[^.\n]{1,120}:\s+.+""")
    private val MANA_PRODUCER_REGEX = Regex(""":\s*add\s+|\badd\s+(\{[wubrgc0-9]+\}|one mana|two mana|three mana|an amount of mana|mana of any)""")
    private val TRIGGER_START_REGEX = Regex("""^(whenever|when|at the beginning of)\b""")
    private val REPLACEMENT_REGEX = Regex("""\b(instead|twice that many|double the number|double that|three times as much|additional\s+\{?[wubrgc0-9]|enters with an additional|additional\s+mana|would\s+[^.]{0,60},\s+[^.]{0,60}\s+instead)\b""")
    private val STATIC_REGEX = Regex("""\b(cost \{?\d+\}? less|costs? \{?\d+\}? less|get \+\d+/\+\d+|have \w+|can't |you may play an additional land|you may cast|don't untap|doesn't untap|whenever .* isn't|if you would|creatures you control|artifacts you control|enchantments you control|spells you cast)\b""")

    private val NON_CREATURE_TYPE_WORDS = setOf(
        "legendary", "basic", "snow", "world", "artifact", "creature", "enchantment",
        "instant", "sorcery", "land", "planeswalker", "battle", "kindred", "tribal", "token",
        "saga", "aura", "equipment", "vehicle", "food", "treasure", "clue", "blood",
        "plains", "island", "swamp", "mountain", "forest", "gate", "desert", "cave", "locus",
        "lair", "sphere", "tower", "mine", "power-plant", "urza's", "shrine", "background",
    )

    private data class ParsedAbility(
        val id: String,
        val category: SynergyCategory,
        val text: String,
        val consumedTags: Set<String>,
        val enablerNeeds: Set<String>,
        val typsMatched: Set<String>,
    )

    private data class CardProfile(
        val card: DeckCardView,
        val isCommander: Boolean,
        val isLand: Boolean,
        val cleanOracle: String,
        val producedTags: Set<String>,
        val enablerTags: Set<String>,
        val creatureSubtypes: Set<String>,
        val abilities: List<ParsedAbility>,
    )

    fun analyze(
        cards: List<DeckCardView>,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): DeckSynergyReport {
        val playable = cards.filter { it.entry.board.countsTowardPlayableDeck && it.entry.totalQuantity > 0 }
        if (playable.isEmpty()) return DeckSynergyReport()

        val commanderCount = playable.count { it.entry.board == DeckBoard.COMMANDER }
        val commanderBoost = when {
            commanderCount == 1 -> 1.50
            commanderCount >= 2 -> 1.25
            else -> 1.0
        }

        // First collect deck-wide creature subtypes so typal references match accurately
        val subtypeCounts = mutableMapOf<String, Int>()
        playable.forEach { card ->
            extractCreatureSubtypes(card.typeLine).forEach { st ->
                subtypeCounts[st] = (subtypeCounts[st] ?: 0) + card.entry.totalQuantity
            }
        }
        val activeTypalSubtypes = subtypeCounts.filterValues { it >= 2 }.keys

        val profiles = playable.map { card ->
            buildCardProfile(card, activeTypalSubtypes)
        }

        val entries = mutableListOf<SynergyEntry>()
        val cardScores = mutableMapOf<String, Double>()
        val cardEntryCounts = mutableMapOf<String, Int>()
        val cardCategoryScores = mutableMapOf<String, MutableMap<SynergyCategory, Double>>()
        val hubAsSupporter = mutableMapOf<String, Int>()
        val hubAsEnabler = mutableMapOf<String, Int>()
        val edgeWeights = mutableMapOf<Triple<String, String, SynergyCategory>, Double>()

        val categoryEntryCounts = SynergyCategory.entries.associateWith { 0 }.toMutableMap()
        val categoryScoreSums = SynergyCategory.entries.associateWith { 0.0 }.toMutableMap()
        var enablerScoreSum = 0.0
        var commanderScoreSum = 0.0
        var totalSupporterLinks = 0
        var totalEnablerLinks = 0

        val participatingIds = mutableSetOf<String>()

        for (source in profiles) {
            if (source.abilities.isEmpty()) continue
            val sourceId = source.card.entry.id

            for (ability in source.abilities) {
                val rawSupporters = mutableListOf<SynergyPartnerMatch>()
                val rawEnablers = mutableListOf<SynergyPartnerMatch>()

                for (other in profiles) {
                    if (other.card.entry.id == sourceId) continue
                    // Skip basic lands as generic noise unless specifically landfall/land subtype payoff
                    val otherIsBasic = other.card.isBasicLand
                    val matchedSupportTags = if (otherIsBasic) {
                        ability.consumedTags.intersect(setOf("land", "landfall")).intersect(other.producedTags)
                    } else {
                        ability.consumedTags.intersect(other.producedTags)
                    }
                    val matchedTypal = if (!other.isLand) {
                        ability.typsMatched.intersect(other.creatureSubtypes)
                    } else {
                        emptySet()
                    }
                    val combinedSupport = matchedSupportTags + matchedTypal.map { "typal:$it" }

                    if (combinedSupport.isNotEmpty()) {
                        val baseWeight = (1.0 + (combinedSupport.size - 1) * 0.35).coerceAtMost(2.0)
                        val qtyBonus = 1.0 + (other.card.entry.totalQuantity - 1) * 0.15
                        rawSupporters += SynergyPartnerMatch(
                            deckCardId = other.card.entry.id,
                            scryfallId = other.card.entry.scryfallId,
                            cardName = other.card.cardName,
                            imageUriSmall = other.card.imageUriSmall,
                            isEnabler = false,
                            weight = round2(baseWeight * qtyBonus),
                            matchedTags = combinedSupport.sorted().take(4),
                            excerpt = extractExcerpt(other.cleanOracle, combinedSupport),
                        )
                    }

                    val matchedEnablerTags = ability.enablerNeeds.intersect(other.enablerTags)
                    if (matchedEnablerTags.isNotEmpty() && !otherIsBasic) {
                        val enablerWeight = (1.4 + (matchedEnablerTags.size - 1) * 0.45).coerceAtMost(2.6)
                        val qtyBonus = 1.0 + (other.card.entry.totalQuantity - 1) * 0.15
                        rawEnablers += SynergyPartnerMatch(
                            deckCardId = other.card.entry.id,
                            scryfallId = other.card.entry.scryfallId,
                            cardName = other.card.cardName,
                            imageUriSmall = other.card.imageUriSmall,
                            isEnabler = true,
                            weight = round2(enablerWeight * qtyBonus),
                            matchedTags = matchedEnablerTags.sorted().take(4),
                            excerpt = extractExcerpt(other.cleanOracle, matchedEnablerTags),
                        )
                    }
                }

                if (rawSupporters.isEmpty() && rawEnablers.isEmpty()) continue

                val sortedSupporters = rawSupporters.sortedByDescending { it.weight }
                val sortedEnablers = rawEnablers.sortedByDescending { it.weight }

                val supporterScore = scoreWithDiminishingReturns(sortedSupporters)
                val enablerScore = scoreWithDiminishingReturns(sortedEnablers) * 1.25
                val cmdMult = if (source.isCommander) commanderBoost else 1.0
                val entryScore = round2((supporterScore + enablerScore) * ability.category.weight * cmdMult)

                if (entryScore <= 0.05) continue

                val entry = SynergyEntry(
                    id = ability.id,
                    deckCardId = sourceId,
                    scryfallId = source.card.entry.scryfallId,
                    cardName = source.card.cardName,
                    imageUriSmall = source.card.imageUriSmall,
                    isCommander = source.isCommander,
                    category = ability.category,
                    abilityText = ability.text.take(260),
                    tags = (ability.consumedTags + ability.typsMatched.map { "typal:$it" }).sorted().take(5),
                    score = entryScore,
                    supporters = sortedSupporters,
                    enablers = sortedEnablers,
                )
                entries += entry

                participatingIds += sourceId
                sortedSupporters.forEach { m ->
                    participatingIds += m.deckCardId
                    hubAsSupporter[m.deckCardId] = (hubAsSupporter[m.deckCardId] ?: 0) + 1
                    val key = Triple(sourceId, m.deckCardId, ability.category)
                    edgeWeights[key] = (edgeWeights[key] ?: 0.0) + m.weight * ability.category.weight
                }
                sortedEnablers.forEach { m ->
                    participatingIds += m.deckCardId
                    hubAsEnabler[m.deckCardId] = (hubAsEnabler[m.deckCardId] ?: 0) + 1
                    val key = Triple(sourceId, m.deckCardId, ability.category)
                    edgeWeights[key] = (edgeWeights[key] ?: 0.0) + m.weight * ability.category.weight * 1.25
                }

                totalSupporterLinks += sortedSupporters.size
                totalEnablerLinks += sortedEnablers.size
                categoryEntryCounts[ability.category] = (categoryEntryCounts[ability.category] ?: 0) + 1
                categoryScoreSums[ability.category] = (categoryScoreSums[ability.category] ?: 0.0) + entryScore

                val rawTotal = supporterScore + enablerScore
                if (rawTotal > 0.0) {
                    enablerScoreSum += entryScore * (enablerScore / rawTotal)
                }
                if (source.isCommander) {
                    commanderScoreSum += entryScore
                }

                cardScores[sourceId] = (cardScores[sourceId] ?: 0.0) + entryScore
                cardEntryCounts[sourceId] = (cardEntryCounts[sourceId] ?: 0) + 1
                val catMap = cardCategoryScores.getOrPut(sourceId) { mutableMapOf() }
                catMap[ability.category] = (catMap[ability.category] ?: 0.0) + entryScore
            }
        }

        val nonLandProfiles = profiles.filter { !it.isLand }
        val totalNonLandCards = nonLandProfiles.size
        val participatingNonLand = nonLandProfiles.count { it.card.entry.id in participatingIds }
        val orphanCards = (totalNonLandCards - participatingNonLand).coerceAtLeast(0)
        val coveragePercent = if (totalNonLandCards > 0) {
            round1((participatingNonLand.toDouble() / totalNonLandCards.toDouble()) * 100.0)
        } else {
            0.0
        }

        val totalScore = round1(entries.sumOf { it.score })
        val totalEntries = entries.size
        val avgSupporters = if (totalEntries > 0) round1(totalSupporterLinks.toDouble() / totalEntries) else 0.0
        val avgEnablers = if (totalEntries > 0) round1(totalEnablerLinks.toDouble() / totalEntries) else 0.0
        val avgEntryScore = if (totalEntries > 0) round1(totalScore / totalEntries) else 0.0

        val sortedEntries = entries.sortedByDescending { it.score }
        val headlineEntry = sortedEntries.firstOrNull()
        val topEntrySharePercent = if (totalScore > 0.0 && headlineEntry != null) {
            round1((headlineEntry.score / totalScore) * 100.0)
        } else {
            0.0
        }

        val profilesById = profiles.associateBy { it.card.entry.id }
        val anchors = cardScores.entries
            .sortedByDescending { it.value }
            .take(8)
            .mapNotNull { (cardId, sc) ->
                val p = profilesById[cardId] ?: return@mapNotNull null
                SynergyAnchorSummary(
                    deckCardId = cardId,
                    scryfallId = p.card.entry.scryfallId,
                    cardName = p.card.cardName,
                    imageUriSmall = p.card.imageUriSmall,
                    totalScore = round1(sc),
                    scoreSharePercent = if (totalScore > 0.0) round1((sc / totalScore) * 100.0) else 0.0,
                    entryCount = cardEntryCounts[cardId] ?: 0,
                    isCommander = p.isCommander,
                )
            }

        val top5CardsSharePercent = if (totalScore > 0.0) {
            val top5Sum = cardScores.values.sortedDescending().take(5).sum()
            round1((top5Sum / totalScore) * 100.0)
        } else {
            0.0
        }

        val allHubIds = (hubAsSupporter.keys + hubAsEnabler.keys).toSet()
        val hubs = allHubIds
            .mapNotNull { cardId ->
                val p = profilesById[cardId] ?: return@mapNotNull null
                val sup = hubAsSupporter[cardId] ?: 0
                val ena = hubAsEnabler[cardId] ?: 0
                SynergyHubSummary(
                    deckCardId = cardId,
                    scryfallId = p.card.entry.scryfallId,
                    cardName = p.card.cardName,
                    imageUriSmall = p.card.imageUriSmall,
                    referenceCount = sup + ena,
                    asSupporterCount = sup,
                    asEnablerCount = ena,
                )
            }
            .sortedByDescending { it.referenceCount }
            .take(6)

        val gini = computeGini(
            nonLandProfiles.map { cardScores[it.card.entry.id] ?: 0.0 },
        )

        val topCardShare = anchors.firstOrNull()?.scoreSharePercent ?: 0.0
        val linksPerCard = if (participatingNonLand > 0) {
            (totalSupporterLinks + totalEnablerLinks).toDouble() / participatingNonLand.toDouble()
        } else {
            0.0
        }
        val webShape = when {
            totalEntries == 0 || totalScore < 5.0 -> SynergyWebShape.SPARSE
            topCardShare >= 45.0 -> SynergyWebShape.STAR
            linksPerCard >= 2.2 -> SynergyWebShape.MESH
            linksPerCard >= 1.2 -> SynergyWebShape.CHAIN
            else -> SynergyWebShape.SPARSE
        }

        val commanderScoreShare = if (totalScore > 0.0 && commanderCount > 0) {
            round1((commanderScoreSum / totalScore) * 100.0)
        } else {
            0.0
        }
        val commanderCentricity = when {
            commanderCount == 0 -> CommanderSynergyCentricity.NONE
            commanderScoreShare >= 70.0 -> CommanderSynergyCentricity.DOMINANT
            commanderScoreShare >= 45.0 -> CommanderSynergyCentricity.CENTRAL
            commanderScoreShare >= 15.0 -> CommanderSynergyCentricity.INVOLVED
            else -> CommanderSynergyCentricity.LOW
        }

        val scoreComposition = if (totalScore > 0.0) {
            val trig = (categoryScoreSums[SynergyCategory.TRIGGERS] ?: 0.0) / totalScore * 100.0
            val stat = (categoryScoreSums[SynergyCategory.STATICS] ?: 0.0) / totalScore * 100.0
            val repl = (categoryScoreSums[SynergyCategory.REPLACEMENTS] ?: 0.0) / totalScore * 100.0
            val abil = (categoryScoreSums[SynergyCategory.ABILITIES] ?: 0.0) / totalScore * 100.0
            val enab = (enablerScoreSum / totalScore * 100.0).coerceIn(0.0, 100.0)
            SynergyScoreComposition(
                triggersPct = round1(trig),
                staticsPct = round1(stat),
                replacementsPct = round1(repl),
                abilitiesPct = round1(abil),
                enablersPct = round1(enab),
                commanderPct = round1(commanderScoreShare),
            )
        } else {
            SynergyScoreComposition()
        }

        // Smooth saturating normalization to 0..100 for Radar & Letter Grade
        val normalizedScore = if (totalEntries == 0) {
            0
        } else {
            val magnitudePart = (1.0 - exp(-totalScore / 180.0)) * 70.0
            val coveragePart = (coveragePercent / 100.0) * 30.0
            (magnitudePart + coveragePart).roundToInt().coerceIn(0, 100)
        }

        val letterGrade = ReportLetterGrade.fromScore(normalizedScore)

        // Graph nodes & edges (top 36 cards by score + refs, top 90 strongest edges)
        val rankedNodeIds = participatingIds
            .sortedByDescending { id ->
                val sc = cardScores[id] ?: 0.0
                val refs = (hubAsSupporter[id] ?: 0) + (hubAsEnabler[id] ?: 0)
                val cmdBonus = if (profilesById[id]?.isCommander == true) 1000.0 else 0.0
                cmdBonus + sc + refs * 4.0
            }
            .take(36)
        val nodeIdSet = rankedNodeIds.toSet()
        val graphNodes = rankedNodeIds.mapNotNull { id ->
            val p = profilesById[id] ?: return@mapNotNull null
            val dominant = cardCategoryScores[id]
                ?.maxByOrNull { it.value }
                ?.key
                ?: p.abilities.firstOrNull()?.category
                ?: SynergyCategory.STATICS
            SynergyGraphNode(
                cardId = id,
                scryfallId = p.card.entry.scryfallId,
                cardName = p.card.cardName,
                score = round1(cardScores[id] ?: 0.0),
                entryCount = cardEntryCounts[id] ?: 0,
                referenceCount = (hubAsSupporter[id] ?: 0) + (hubAsEnabler[id] ?: 0),
                dominantCategory = dominant,
                isCommander = p.isCommander,
                imageUriSmall = p.card.imageUriSmall,
            )
        }
        val graphEdges = edgeWeights.entries
            .filter { (key, _) -> key.first in nodeIdSet && key.second in nodeIdSet && key.first != key.second }
            .sortedByDescending { it.value }
            .take(90)
            .map { (key, w) ->
                SynergyGraphEdge(
                    sourceCardId = key.first,
                    targetCardId = key.second,
                    category = key.third,
                    weight = round2(w),
                )
            }

        val (verdictIt, verdictEn, summaryIt, summaryEn) = buildVerdict(
            webShape = webShape,
            normalizedScore = normalizedScore,
            commanderCentricity = commanderCentricity,
            coveragePercent = coveragePercent,
            headlineCard = anchors.firstOrNull()?.cardName,
        )

        val tags = buildCharacteristicTags(
            scoreComposition = scoreComposition,
            webShape = webShape,
            avgSupporters = avgSupporters,
            avgEnablers = avgEnablers,
            commanderCentricity = commanderCentricity,
            top5Share = top5CardsSharePercent,
            coveragePercent = coveragePercent,
        )

        return DeckSynergyReport(
            totalSynergyScore = totalScore,
            normalizedScore = normalizedScore,
            letterGrade = letterGrade,
            totalEntries = totalEntries,
            participatingCards = participatingNonLand,
            totalNonLandCards = totalNonLandCards,
            orphanCards = orphanCards,
            coveragePercent = coveragePercent,
            avgSupportersPerEntry = avgSupporters,
            avgEnablersPerEntry = avgEnablers,
            totalSupporterLinks = totalSupporterLinks,
            totalEnablerLinks = totalEnablerLinks,
            avgEntryScore = avgEntryScore,
            headlineEntry = headlineEntry,
            entryDensityByCategory = categoryEntryCounts,
            scoreComposition = scoreComposition,
            webShape = webShape,
            giniCoefficient = gini,
            topEntrySharePercent = topEntrySharePercent,
            top5CardsSharePercent = top5CardsSharePercent,
            commanderCentricity = commanderCentricity,
            commanderScoreSharePercent = commanderScoreShare,
            topAnchors = anchors,
            topHubs = hubs,
            topEntries = sortedEntries.take(80),
            graphNodes = graphNodes,
            graphEdges = graphEdges,
            verdictLabelIt = verdictIt,
            verdictLabelEn = verdictEn,
            verdictSummaryIt = summaryIt,
            verdictSummaryEn = summaryEn,
            characteristicTags = tags,
        )
    }

    private fun buildCardProfile(
        card: DeckCardView,
        activeTypalSubtypes: Set<String>,
    ): CardProfile {
        val rawOracle = card.oracleText.orEmpty()
        val cleanOracle = rawOracle.replace(REMINDER_TEXT_REGEX, " ").lowercase()
        val typeLineLower = card.typeLine.lowercase()
        val isCommander = card.entry.board == DeckBoard.COMMANDER
        val isLand = card.isLand
        val subtypes = extractCreatureSubtypes(card.typeLine)

        val produced = mutableSetOf<String>()
        val enablerTags = mutableSetOf<String>()

        if (typeLineLower.contains("artifact")) produced += "artifact"
        if (typeLineLower.contains("enchantment")) produced += "enchantment"
        if (typeLineLower.contains("creature")) {
            produced += "creature"
            if (card.cmc <= 2.0) produced += "cheap_creature"
        }
        if (typeLineLower.contains("planeswalker")) produced += "planeswalker"
        if (typeLineLower.contains("instant")) produced += "instant_sorcery"
        if (typeLineLower.contains("sorcery")) produced += "instant_sorcery"
        if (isLand) produced += "land"

        if (cleanOracle.contains("create ") && cleanOracle.contains("token")) produced += "token"
        if (cleanOracle.contains("treasure token")) {
            produced += "treasure"
            produced += "artifact"
            produced += "token"
        }
        if (MANA_PRODUCER_REGEX.containsMatchIn(cleanOracle)) {
            produced += "mana_producer"
            if (typeLineLower.contains("creature")) produced += "mana_dork"
            if (typeLineLower.contains("artifact")) produced += "mana_rock"
            if (!isLand) produced += "nonland_mana"
        }
        if (cleanOracle.contains("untap ")) {
            produced += "untap"
            enablerTags += "untapper"
        }
        if (cleanOracle.contains("draw ") && cleanOracle.contains("card")) produced += "draw"
        if (cleanOracle.contains("sacrifice ")) {
            produced += "sacrifice"
            if (cleanOracle.contains("sacrifice a creature") || cleanOracle.contains("sacrifice another creature") || cleanOracle.contains("sacrifice a permanent")) {
                enablerTags += "sac_outlet"
            }
        }
        if (cleanOracle.contains("dies") || cleanOracle.contains("destroy ") || cleanOracle.contains("sacrifice ")) {
            produced += "death"
        }
        if (cleanOracle.contains("enters ") || cleanOracle.contains("enters the battlefield")) produced += "etb"
        if (cleanOracle.contains("mill ") || cleanOracle.contains("into your graveyard") || cleanOracle.contains("from your graveyard")) {
            produced += "graveyard"
        }
        if (cleanOracle.contains("return target") && cleanOracle.contains("from your graveyard")) {
            produced += "recursion"
            enablerTags += "recursion"
        }
        if (cleanOracle.contains("+1/+1 counter")) produced += "plus_one_counter"
        if (cleanOracle.contains("gain ") && cleanOracle.contains("life")) produced += "lifegain"
        if (cleanOracle.contains("search your library for a") && cleanOracle.contains("land")) produced += "landfall"
        if (cleanOracle.contains("play an additional land")) {
            produced += "landfall"
            enablerTags += "extra_land"
        }
        if (cleanOracle.contains("exile ") && cleanOracle.contains("return ") && cleanOracle.contains("battlefield")) {
            produced += "blink"
            enablerTags += "blink"
        }
        if (typeLineLower.contains("equipment") || typeLineLower.contains("aura")) produced += "equip_aura"
        if (cleanOracle.contains("discard ")) produced += "discard"
        if (cleanOracle.contains("deals combat damage") || cleanOracle.contains("double strike") || cleanOracle.contains("haste")) {
            produced += "combat"
        }
        if (cleanOracle.contains("cost") && cleanOracle.contains("less to cast")) {
            enablerTags += "cost_reducer"
        }
        if (ACTIVATED_ABILITY_REGEX.containsMatchIn(cleanOracle)) produced += "activated"
        if (cleanOracle.contains("double") || cleanOracle.contains("twice that many") || cleanOracle.contains("additional")) {
            if (cleanOracle.contains("mana")) enablerTags += "mana_doubler"
            if (cleanOracle.contains("token")) enablerTags += "token_doubler"
            if (cleanOracle.contains("counter")) enablerTags += "counter_doubler"
            if (cleanOracle.contains("trigger") || cleanOracle.contains("additional time")) enablerTags += "trigger_doubler"
        }
        if (cleanOracle.contains("hexproof") || cleanOracle.contains("indestructible") || cleanOracle.contains("ward ") || cleanOracle.contains("protection from")) {
            enablerTags += "protection"
        }
        if (cleanOracle.contains("search your library for a ") && !cleanOracle.contains("basic land")) {
            enablerTags += "tutor"
        }
        if (cleanOracle.contains("each opponent") && cleanOracle.contains("loses") && cleanOracle.contains("life")) {
            produced += "drain"
        }

        // Parse individual ability paragraphs
        val rawLines = rawOracle.split('\n')
            .map { it.trim() }
            .filter { it.length >= 12 }

        val abilities = rawLines.mapIndexedNotNull { idx, line ->
            val cleanLine = line.replace(REMINDER_TEXT_REGEX, " ").trim()
            val lower = cleanLine.lowercase()
            if (lower.isBlank()) return@mapIndexedNotNull null

            val category = classifyAbility(lower) ?: return@mapIndexedNotNull null
            val consumed = mutableSetOf<String>()
            val enablerNeeds = mutableSetOf<String>()
            val matchedSubtypes = mutableSetOf<String>()

            // Trigger / static / replacement consumer tags
            if (lower.contains("artifact")) consumed += "artifact"
            if (lower.contains("enchantment")) consumed += "enchantment"
            if (lower.contains("token")) consumed += "token"
            if (lower.contains("treasure")) consumed += "treasure"
            if (lower.contains("creature") && (category == SynergyCategory.TRIGGERS || category == SynergyCategory.STATICS || category == SynergyCategory.REPLACEMENTS)) {
                consumed += "creature"
            }
            if (lower.contains("nonland permanent") && lower.contains("mana")) {
                consumed += "nonland_mana"
                enablerNeeds += "mana_doubler"
                enablerNeeds += "untapper"
            }
            if (lower.contains("mana") && (lower.contains("additional") || lower.contains("double") || lower.contains("twice") || lower.contains("three times"))) {
                consumed += "nonland_mana"
                consumed += "mana_dork"
                consumed += "mana_rock"
                enablerNeeds += "untapper"
            }
            if (lower.contains("dies") || lower.contains("put into a graveyard from the battlefield")) {
                consumed += "death"
                consumed += "token"
                enablerNeeds += "sac_outlet"
                enablerNeeds += "recursion"
            }
            if (lower.contains("sacrifice")) {
                consumed += "sacrifice"
                consumed += "token"
                enablerNeeds += "token_doubler"
            }
            if (lower.contains("enters ") || lower.contains("enters the battlefield")) {
                consumed += "etb"
                enablerNeeds += "blink"
                enablerNeeds += "trigger_doubler"
            }
            if (lower.contains("draw ") && lower.contains("card")) {
                consumed += "draw"
            }
            if (lower.contains("graveyard") || lower.contains("mill ")) {
                consumed += "graveyard"
                enablerNeeds += "recursion"
            }
            if (lower.contains("+1/+1 counter") || lower.contains("proliferate")) {
                consumed += "plus_one_counter"
                enablerNeeds += "counter_doubler"
            }
            if (lower.contains("gain ") && lower.contains("life")) consumed += "lifegain"
            if (lower.contains("land enters") || lower.contains("whenever a land") || lower.contains("play a land")) {
                consumed += "landfall"
                enablerNeeds += "extra_land"
            }
            if (lower.contains("instant or sorcery") || lower.contains("noncreature spell")) {
                consumed += "instant_sorcery"
                enablerNeeds += "cost_reducer"
            }
            if (lower.contains("planeswalker") || lower.contains("loyalty")) consumed += "planeswalker"
            if (lower.contains("equipment") || lower.contains("aura") || lower.contains("equipped") || lower.contains("enchanted")) {
                consumed += "equip_aura"
                enablerNeeds += "protection"
            }
            if (lower.contains("discard")) consumed += "discard"
            if (lower.contains("combat damage") || lower.contains("attacks")) consumed += "combat"
            if (lower.contains("activated abilit")) consumed += "activated"
            if (category == SynergyCategory.ABILITIES && lower.contains("{t}")) {
                enablerNeeds += "untapper"
            }
            if (category == SynergyCategory.ABILITIES && Regex("""\{[3-9]\}""").containsMatchIn(lower)) {
                consumed += "nonland_mana"
                enablerNeeds += "mana_doubler"
            }
            if (lower.contains("create ") && lower.contains("token")) {
                enablerNeeds += "token_doubler"
            }
            if (lower.contains("cost") && lower.contains("less to cast")) {
                if (lower.contains("creature")) consumed += "creature"
                if (lower.contains("artifact")) consumed += "artifact"
                if (lower.contains("enchantment")) consumed += "enchantment"
                if (lower.contains("instant") || lower.contains("sorcery")) consumed += "instant_sorcery"
            }

            // Typal matches (when an ability text names a subtype shared by >=2 creatures in the deck)
            activeTypalSubtypes.forEach { st ->
                val regex = Regex("""\b${Regex.escape(st)}s?\b""")
                if (regex.containsMatchIn(lower)) {
                    matchedSubtypes += st
                }
            }

            if (consumed.isEmpty() && enablerNeeds.isEmpty() && matchedSubtypes.isEmpty()) {
                return@mapIndexedNotNull null
            }

            ParsedAbility(
                id = "${card.entry.id}_ab_$idx",
                category = category,
                text = cleanLine,
                consumedTags = consumed,
                enablerNeeds = enablerNeeds,
                typsMatched = matchedSubtypes,
            )
        }

        return CardProfile(
            card = card,
            isCommander = isCommander,
            isLand = isLand,
            cleanOracle = cleanOracle,
            producedTags = produced,
            enablerTags = enablerTags,
            creatureSubtypes = subtypes,
            abilities = abilities,
        )
    }

    private fun classifyAbility(lower: String): SynergyCategory? = when {
        REPLACEMENT_REGEX.containsMatchIn(lower) -> SynergyCategory.REPLACEMENTS
        TRIGGER_START_REGEX.containsMatchIn(lower) -> SynergyCategory.TRIGGERS
        ACTIVATED_ABILITY_REGEX.containsMatchIn(lower) -> SynergyCategory.ABILITIES
        STATIC_REGEX.containsMatchIn(lower) -> SynergyCategory.STATICS
        else -> null
    }

    private fun extractCreatureSubtypes(typeLine: String): Set<String> {
        val front = typeLine.substringBefore(" // ")
        if (!front.contains("—") && !front.contains("-")) return emptySet()
        val left = front.substringBefore("—").lowercase()
        if (!left.contains("creature") && !left.contains("kindred") && !left.contains("tribal")) {
            return emptySet()
        }
        val right = front.substringAfter("—", "").lowercase()
        if (right.isBlank()) return emptySet()
        return right.split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.length >= 3 && it !in NON_CREATURE_TYPE_WORDS }
            .toSet()
    }

    private fun scoreWithDiminishingReturns(sorted: List<SynergyPartnerMatch>): Double {
        var total = 0.0
        sorted.forEachIndexed { idx, match ->
            val decay = if (idx < 8) {
                1.0
            } else {
                0.35 / (1.0 + 0.15 * (idx - 8))
            }
            total += match.weight * decay
        }
        return total
    }

    private fun extractExcerpt(cleanOracle: String, tags: Set<String>): String {
        if (cleanOracle.isBlank()) return ""
        val lines = cleanOracle.split('\n').map { it.trim() }.filter { it.isNotBlank() }
        val firstKeyword = tags.firstOrNull()
            ?.removePrefix("typal:")
            ?.replace('_', ' ')
            ?.split(' ')
            ?.firstOrNull()
        val matchedLine = firstKeyword?.let { kw ->
            lines.firstOrNull { it.contains(kw, ignoreCase = true) }
        } ?: lines.firstOrNull()
        return (matchedLine ?: "").take(120)
    }

    private fun computeGini(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val sum = sorted.sum()
        if (sum <= 0.0) return 0.0
        val n = sorted.size.toDouble()
        var weightedSum = 0.0
        sorted.forEachIndexed { idx, v ->
            weightedSum += (2.0 * (idx + 1) - n - 1.0) * v
        }
        val gini = abs(weightedSum / (n * sum)).coerceIn(0.0, 1.0)
        return (gini * 100.0).roundToInt() / 100.0
    }

    private fun buildVerdict(
        webShape: SynergyWebShape,
        normalizedScore: Int,
        commanderCentricity: CommanderSynergyCentricity,
        coveragePercent: Double,
        headlineCard: String?,
    ): Quad<String, String, String, String> {
        val labelPair = when {
            normalizedScore >= 82 && webShape == SynergyWebShape.MESH ->
                "Rete sinergica ad alta densità" to "High-density synergy web"
            webShape == SynergyWebShape.STAR && headlineCard != null ->
                "Motore guidato da $headlineCard" to "One hub card drives the web"
            commanderCentricity == CommanderSynergyCentricity.DOMINANT ->
                "Sinergia centrata sul Comandante" to "Commander-centric synergy engine"
            normalizedScore >= 65 ->
                "Motore meccanico coeso" to "Cohesive mechanical engine"
            normalizedScore >= 40 ->
                "Sinergia moderata tra sottogruppi" to "Moderate pocket synergy"
            else ->
                "Sinergia sparsa / goodstuff" to "Sparse / goodstuff shell"
        }
        val summaryIt = "Copertura del ${coveragePercent.roundToInt()}% sulle magie non-terra · Struttura ${webShape.labelIt} · Comandante: ${commanderCentricity.labelIt}."
        val summaryEn = "${coveragePercent.roundToInt()}% nonland coverage · ${webShape.labelEn} web shape · Commander: ${commanderCentricity.labelEn}."
        return Quad(labelPair.first, labelPair.second, summaryIt, summaryEn)
    }

    private fun buildCharacteristicTags(
        scoreComposition: SynergyScoreComposition,
        webShape: SynergyWebShape,
        avgSupporters: Double,
        avgEnablers: Double,
        commanderCentricity: CommanderSynergyCentricity,
        top5Share: Double,
        coveragePercent: Double,
    ): List<Pair<String, String>> {
        val tags = mutableListOf<Pair<String, String>>()
        when {
            scoreComposition.triggersPct >= 45.0 ->
                tags += "Trainato dai trigger" to "Trigger-heavy engine"
            scoreComposition.staticsPct >= 40.0 ->
                tags += "Effetti statici portanti" to "Static effects carry the score"
            scoreComposition.replacementsPct >= 20.0 ->
                tags += "Moltiplicatori / sostituzioni" to "Replacement multipliers"
            scoreComposition.abilitiesPct >= 35.0 ->
                tags += "Forte su abilità attivate" to "Activated-ability focus"
        }
        if (avgEnablers >= 1.5) {
            tags += "Ricco di enabler" to "Leans on enablers"
        }
        if (avgSupporters >= 5.0) {
            tags += "Supporto ridondante" to "Redundant support"
        }
        if (webShape == SynergyWebShape.MESH && top5Share < 50.0) {
            tags += "Punteggio distribuito" to "Score spread across many pieces"
        }
        if (coveragePercent >= 65.0) {
            tags += "Alta copertura non-terra" to "High nonland participation"
        }
        if (commanderCentricity == CommanderSynergyCentricity.DOMINANT || commanderCentricity == CommanderSynergyCentricity.CENTRAL) {
            tags += "Comandante centrale" to "Commander anchors the web"
        }
        return tags.take(5)
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}
