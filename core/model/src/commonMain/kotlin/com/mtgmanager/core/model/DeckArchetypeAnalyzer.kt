package com.mtgmanager.core.model

import kotlin.math.roundToInt

enum class ArchetypeMajor(val labelIt: String, val labelEn: String) {
    COMBO("Combo", "Combo"),
    CONTROL("Control", "Control"),
    MIDRANGE("Midrange", "Midrange");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

enum class ArchetypeConfidence(val labelIt: String, val labelEn: String) {
    STRONG("Forte", "Strong"),
    MODERATE("Moderata", "Moderate"),
    MIXED("Mista", "Mixed");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

enum class SubArchetypeId(
    val major: ArchetypeMajor,
    val labelIt: String,
    val labelEn: String,
) {
    // Combo (7)
    INFINITE_MANA(ArchetypeMajor.COMBO, "Mana Infinito", "Infinite Mana"),
    STORM_SPELLSLINGER(ArchetypeMajor.COMBO, "Storm / Spellslinger", "Storm / Spellslinger"),
    ARISTOCRATS_SACRIFICE(ArchetypeMajor.COMBO, "Aristocrats / Sacrificio", "Aristocrats / Sacrifice"),
    REANIMATOR(ArchetypeMajor.COMBO, "Reanimator", "Reanimator"),
    ARTIFACT_COMBO(ArchetypeMajor.COMBO, "Combo Artefatti", "Artifact Combo"),
    EXILE_CASCADE_CHEAT(ArchetypeMajor.COMBO, "Esilio / Cascade / Cheat", "Exile / Cascade / Cheat"),
    MILL_SELF_MILL(ArchetypeMajor.COMBO, "Mill / Self-Mill", "Mill / Self-Mill"),

    // Control (7)
    STAX_PRISON(ArchetypeMajor.CONTROL, "Stax / Prison", "Stax / Prison"),
    COUNTER_DRAW_GO(ArchetypeMajor.CONTROL, "Counter / Draw-Go", "Counter / Draw-Go"),
    WRATH_BOARD_CONTROL(ArchetypeMajor.CONTROL, "Board Control / Wipe", "Board Control / Wipes"),
    THEFT_CLONE(ArchetypeMajor.CONTROL, "Furto / Clone", "Theft / Clone"),
    HAND_HATE_DISCARD(ArchetypeMajor.CONTROL, "Scarto / Hand Hate", "Discard / Hand Hate"),
    GROUP_SLUG_BURN(ArchetypeMajor.CONTROL, "Group Slug / Burn", "Group Slug / Burn"),
    PILLOWFORT_POLITICS(ArchetypeMajor.CONTROL, "Pillowfort / Politica", "Pillowfort / Politics"),

    // Midrange (10)
    RAMP_BIG_MANA(ArchetypeMajor.MIDRANGE, "Ramp / Big Mana", "Ramp / Big Mana"),
    TOKENS_GO_WIDE(ArchetypeMajor.MIDRANGE, "Token / Go-Wide", "Tokens / Go-Wide"),
    PLUS_ONE_COUNTERS(ArchetypeMajor.MIDRANGE, "Segnalini +1/+1", "+1/+1 Counters"),
    VOLTRON_EQUIPMENT(ArchetypeMajor.MIDRANGE, "Voltron / Equipaggiamenti", "Voltron / Equipment"),
    BLINK_ETB_VALUE(ArchetypeMajor.MIDRANGE, "Blink / Valore ETB", "Blink / ETB Value"),
    ENCHANTRESS(ArchetypeMajor.MIDRANGE, "Enchantress", "Enchantress"),
    LANDS_MATTER(ArchetypeMajor.MIDRANGE, "Lands Matter", "Lands Matter"),
    SUPERFRIENDS(ArchetypeMajor.MIDRANGE, "Superfriends", "Superfriends"),
    KINDRED_TYPAL(ArchetypeMajor.MIDRANGE, "Kindred / Tribale", "Kindred / Typal"),
    LIFEGAIN(ArchetypeMajor.MIDRANGE, "Lifegain", "Lifegain");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class SubArchetypeMarker(
    val subArchetype: SubArchetypeId,
    val major: ArchetypeMajor,
    val sharePercent: Double,
    val pieceCount: Int,
    val densityTierIt: String,
    val densityTierEn: String,
    val score: Double,
    val cards: List<DeckRoleCardRef>,
) {
    fun localizedDensityTier(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) densityTierEn else densityTierIt
}

data class TypalSignal(
    val creatureType: String,
    val cardCount: Int,
    val creatureSharePercent: Double,
    val payoffCount: Int,
)

data class DeckArchetypeReport(
    val primaryMajor: ArchetypeMajor = ArchetypeMajor.MIDRANGE,
    val secondaryMajor: ArchetypeMajor? = null,
    val majorShares: Map<ArchetypeMajor, Double> = mapOf(
        ArchetypeMajor.COMBO to 0.0,
        ArchetypeMajor.CONTROL to 0.0,
        ArchetypeMajor.MIDRANGE to 100.0,
    ),
    val confidence: ArchetypeConfidence = ArchetypeConfidence.MIXED,
    val concentrationLabelIt: String = "Misto",
    val concentrationLabelEn: String = "Mixed",
    val diversityScore: Int = 0,
    val activeMajors: Int = 1,
    val activeSubs: Int = 0,
    val topMarkers: List<SubArchetypeMarker> = emptyList(),
    val typalSignals: List<TypalSignal> = emptyList(),
    val whyTags: List<Pair<String, String>> = emptyList(),
    val preGameDisclosures: List<Pair<String, String>> = emptyList(),
    val tuningSuggestions: List<Pair<String, String>> = emptyList(),
) {
    fun localizedConcentration(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) concentrationLabelEn else concentrationLabelIt

    fun localizedFlavorProfile(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (secondaryMajor != null) {
            "${primaryMajor.localizedLabel(lang).uppercase()} / ${secondaryMajor.localizedLabel(lang).uppercase()}"
        } else {
            primaryMajor.localizedLabel(lang).uppercase()
        }
}

data class ManaRampBreakdown(
    val rocks: Int = 0,
    val dorks: Int = 0,
    val rituals: Int = 0,
    val treasure: Int = 0,
    val landRamp: Int = 0,
    val fastMana: Int = 0,
)

data class DeckFingerprint(
    val qualitativeTags: List<Pair<String, String>> = emptyList(),
    val nonLandCount: Int = 0,
    val permanentPercent: Int = 0,
    val typeCounts: Map<String, Int> = emptyMap(),
    val curveShapeIt: String = "Bilanciata",
    val curveShapeEn: String = "Balanced",
    val avgMv: Double = 0.0,
    val peakMv: Int = 0,
    val cheapSpellCount: Int = 0,
    val rampBreakdown: ManaRampBreakdown = ManaRampBreakdown(),
    val instantSpeedPercent: Int = 0,
    val instantCount: Int = 0,
    val sorceryCount: Int = 0,
    val counterCount: Int = 0,
    val removalCount: Int = 0,
    val wipeCount: Int = 0,
    val protectionCount: Int = 0,
    val graveyardHateCount: Int = 0,
    val staxCount: Int = 0,
    val taxCount: Int = 0,
    val discardCount: Int = 0,
    val etbCount: Int = 0,
    val repeatableEngineCount: Int = 0,
    val reanimationCount: Int = 0,
    val commanderRelianceLabelIt: String = "Shell generica",
    val commanderRelianceLabelEn: String = "Generic shell",
) {
    fun localizedCurveShape(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) curveShapeEn else curveShapeIt

    fun localizedCommanderReliance(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) commanderRelianceLabelEn else commanderRelianceLabelIt
}

/**
 * Pure Kotlin Commander archetype classifier (24 sub-archetypes across Combo / Control / Midrange)
 * and Deck Fingerprint telemetry builder inspired by Commander Salt.
 */
object DeckArchetypeAnalyzer {
    private val REMINDER_REGEX = Regex("""\([^)]*\)""")
    private val NON_CREATURE_TYPE_WORDS = setOf(
        "legendary", "basic", "snow", "world", "artifact", "creature", "enchantment",
        "instant", "sorcery", "land", "planeswalker", "battle", "kindred", "tribal", "token",
    )

    private val RITUAL_NAMES = setOf(
        "dark ritual", "cabal ritual", "jeska's will", "culling the weak", "songs of the damned",
        "seething song", "pyretic ritual", "desperate ritual", "mana geyser", "high tide",
        "bubbling muck", "simian spirit guide", "elvish spirit guide", "lotus petal", "rite of flame",
    )

    fun analyzeArchetypes(
        cards: List<DeckCardView>,
        roleAnalysis: DeckRoleAnalysis,
        bracketAnalysis: CommanderDeckAnalysis?,
        synergyReport: DeckSynergyReport,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): DeckArchetypeReport {
        val playable = cards.filter { it.entry.board.countsTowardPlayableDeck && it.entry.totalQuantity > 0 }
        if (playable.isEmpty()) return DeckArchetypeReport()

        val scores = mutableMapOf<SubArchetypeId, Double>()
        val matchedCards = mutableMapOf<SubArchetypeId, MutableList<DeckRoleCardRef>>()

        fun vote(sub: SubArchetypeId, card: DeckCardView, points: Double) {
            val boost = if (card.entry.board == DeckBoard.COMMANDER) 6.0 else 0.0
            scores[sub] = (scores[sub] ?: 0.0) + points + boost
            val list = matchedCards.getOrPut(sub) { mutableListOf() }
            if (list.none { it.deckCardId == card.entry.id }) {
                list += DeckRoleCardRef(
                    deckCardId = card.entry.id,
                    scryfallId = card.entry.scryfallId,
                    cardName = card.cardName,
                    quantity = card.entry.totalQuantity,
                    manaCost = card.manaCost,
                    typeLine = card.typeLine,
                    imageUriSmall = card.imageUriSmall,
                )
            }
        }

        val creatureTypeCounts = mutableMapOf<String, Int>()
        var totalCreatures = 0
        var planeswalkerCount = 0
        var enchantmentCount = 0
        var landMatterCount = 0
        var cheapDrawCount = 0

        playable.forEach { card ->
            val qty = card.entry.totalQuantity
            val typeLower = card.typeLine.lowercase()
            val oracle = card.oracleText.orEmpty().replace(REMINDER_REGEX, " ").lowercase()
            val nameLower = card.cardName.trim().lowercase()

            if (typeLower.contains("creature")) {
                totalCreatures += qty
                extractSubtypes(card.typeLine).forEach { st ->
                    creatureTypeCounts[st] = (creatureTypeCounts[st] ?: 0) + qty
                }
            }
            if (typeLower.contains("planeswalker")) {
                planeswalkerCount += qty
                vote(SubArchetypeId.SUPERFRIENDS, card, qty * 2.2)
            }
            if (typeLower.contains("enchantment")) enchantmentCount += qty
            if (oracle.contains("draw") && card.cmc <= 2.0 && !card.isLand) cheapDrawCount += qty

            // Combo votes
            if (oracle.contains("untap ") && (oracle.contains("mana") || oracle.contains("artifact") || oracle.contains("creature"))) {
                vote(SubArchetypeId.INFINITE_MANA, card, qty * 1.4)
            }
            if (oracle.contains("storm") || oracle.contains("whenever you cast an instant or sorcery") || oracle.contains("copy target instant") || nameLower in RITUAL_NAMES) {
                vote(SubArchetypeId.STORM_SPELLSLINGER, card, qty * 1.7)
            }
            if (oracle.contains("whenever a creature dies") || oracle.contains("whenever another creature dies") || oracle.contains("sacrifice a creature") || oracle.contains("sacrifice another creature")) {
                vote(SubArchetypeId.ARISTOCRATS_SACRIFICE, card, qty * 1.8)
            }
            if ((oracle.contains("return target creature card from your graveyard to the battlefield") || nameLower in setOf("reanimate", "animate dead", "necromancy", "exhume", "entomb", "buried alive", "dread return"))) {
                vote(SubArchetypeId.REANIMATOR, card, qty * 2.1)
            }
            if (typeLower.contains("artifact") && (oracle.contains("sacrifice an artifact") || oracle.contains("untap") || oracle.contains("artifact enters"))) {
                vote(SubArchetypeId.ARTIFACT_COMBO, card, qty * 1.4)
            }
            if (oracle.contains("cascade") || oracle.contains("discover ") || oracle.contains("without paying its mana cost") || oracle.contains("from exile")) {
                vote(SubArchetypeId.EXILE_CASCADE_CHEAT, card, qty * 1.8)
            }
            if (oracle.contains("mill ") || oracle.contains("mills ") || oracle.contains("put the top") && oracle.contains("into your graveyard") || nameLower in setOf("thassa's oracle", "laboratory maniac")) {
                vote(SubArchetypeId.MILL_SELF_MILL, card, qty * 1.8)
            }

            // Control votes
            if (oracle.contains("can't ") || oracle.contains("don't untap") || oracle.contains("doesn't untap") || oracle.contains("skip") || oracle.contains("nonbasic lands are")) {
                vote(SubArchetypeId.STAX_PRISON, card, qty * 2.0)
            }
            if (oracle.contains("counter target spell") || oracle.contains("counter target noncreature")) {
                vote(SubArchetypeId.COUNTER_DRAW_GO, card, qty * 1.7)
            }
            if (oracle.contains("destroy all creatures") || oracle.contains("exile all creatures") || oracle.contains("return all nonland permanents")) {
                vote(SubArchetypeId.WRATH_BOARD_CONTROL, card, qty * 1.7)
            }
            if (oracle.contains("gain control of target") || oracle.contains("copy of target") || oracle.contains("enters as a copy of")) {
                vote(SubArchetypeId.THEFT_CLONE, card, qty * 1.9)
            }
            if (oracle.contains("discards a card") || oracle.contains("discards their hand") || oracle.contains("discard their hand")) {
                vote(SubArchetypeId.HAND_HATE_DISCARD, card, qty * 1.8)
            }
            if (oracle.contains("each opponent loses") || oracle.contains("deals damage to each") || oracle.contains("whenever an opponent casts")) {
                vote(SubArchetypeId.GROUP_SLUG_BURN, card, qty * 1.5)
            }
            if (oracle.contains("can't attack you") || oracle.contains("unless its controller pays") || oracle.contains("goad") || oracle.contains("monarch")) {
                vote(SubArchetypeId.PILLOWFORT_POLITICS, card, qty * 1.9)
            }

            // Midrange votes
            if (card.cmc >= 6.0 && !card.isLand || oracle.contains("search your library for a land") || oracle.contains("additional land")) {
                vote(SubArchetypeId.RAMP_BIG_MANA, card, qty * 1.1)
            }
            if (oracle.contains("create ") && oracle.contains("token") && !oracle.contains("treasure token")) {
                vote(SubArchetypeId.TOKENS_GO_WIDE, card, qty * 1.6)
            }
            if (oracle.contains("+1/+1 counter") || oracle.contains("proliferate")) {
                vote(SubArchetypeId.PLUS_ONE_COUNTERS, card, qty * 1.7)
            }
            if (typeLower.contains("equipment") || (typeLower.contains("aura") && oracle.contains("enchant creature"))) {
                vote(SubArchetypeId.VOLTRON_EQUIPMENT, card, qty * 1.8)
            }
            if (oracle.contains("exile target") && oracle.contains("return") && oracle.contains("battlefield")) {
                vote(SubArchetypeId.BLINK_ETB_VALUE, card, qty * 1.9)
            }
            if (oracle.contains("whenever you cast an enchantment") || oracle.contains("whenever an enchantment enters")) {
                vote(SubArchetypeId.ENCHANTRESS, card, qty * 2.5)
            }
            if (oracle.contains("landfall") || oracle.contains("whenever a land enters") || oracle.contains("play lands from your graveyard")) {
                landMatterCount += qty
                vote(SubArchetypeId.LANDS_MATTER, card, qty * 2.1)
            }
            if (oracle.contains("whenever you gain life") || oracle.contains("gain ") && oracle.contains("life")) {
                vote(SubArchetypeId.LIFEGAIN, card, qty * 1.3)
            }
        }

        // Spellbook combo signal boosts Combo major
        val twoCardCombos = bracketAnalysis?.twoCardCombos?.size ?: 0
        val totalCombos = bracketAnalysis?.includedCombos?.size ?: 0
        if (twoCardCombos > 0) {
            scores[SubArchetypeId.ARTIFACT_COMBO] = (scores[SubArchetypeId.ARTIFACT_COMBO] ?: 0.0) + twoCardCombos * 8.0
        }
        if (totalCombos > twoCardCombos) {
            scores[SubArchetypeId.INFINITE_MANA] = (scores[SubArchetypeId.INFINITE_MANA] ?: 0.0) + (totalCombos - twoCardCombos) * 3.0
        }

        // Special Commander Salt thresholds
        val typalSignals = creatureTypeCounts.entries
            .filter { it.value >= 5 }
            .sortedByDescending { it.value }
            .take(3)
            .map { (type, count) ->
                val payoffs = playable.count { card ->
                    card.oracleText.orEmpty().lowercase().contains(type.lowercase())
                }
                TypalSignal(
                    creatureType = type.replaceFirstChar { it.uppercase() },
                    cardCount = count,
                    creatureSharePercent = if (totalCreatures > 0) round1(count.toDouble() / totalCreatures * 100.0) else 0.0,
                    payoffCount = payoffs,
                )
            }

        typalSignals.firstOrNull()?.let { top ->
            if (top.cardCount > 10) {
                scores[SubArchetypeId.KINDRED_TYPAL] = (scores[SubArchetypeId.KINDRED_TYPAL] ?: 0.0) + top.cardCount * 1.5 + top.payoffCount * 1.2
            }
        }
        if (planeswalkerCount >= 5) {
            scores[SubArchetypeId.SUPERFRIENDS] = (scores[SubArchetypeId.SUPERFRIENDS] ?: 0.0) + 12.0
        }
        if ((matchedCards[SubArchetypeId.STAX_PRISON]?.size ?: 0) >= 8) {
            scores[SubArchetypeId.STAX_PRISON] = (scores[SubArchetypeId.STAX_PRISON] ?: 0.0) + 10.0
        }
        if (enchantmentCount >= 14) {
            scores[SubArchetypeId.ENCHANTRESS] = (scores[SubArchetypeId.ENCHANTRESS] ?: 0.0) + 8.0
        }
        if (landMatterCount >= 10) {
            scores[SubArchetypeId.LANDS_MATTER] = (scores[SubArchetypeId.LANDS_MATTER] ?: 0.0) + 10.0
        }
        val fastManaCount = bracketAnalysis?.permanentFastMana?.size ?: 0
        if (cheapDrawCount >= 10 && fastManaCount >= 2) {
            scores[SubArchetypeId.STORM_SPELLSLINGER] = (scores[SubArchetypeId.STORM_SPELLSLINGER] ?: 0.0) + 10.0
        }

        val totalSubScore = scores.values.sum()
        val majorRaw = ArchetypeMajor.entries.associateWith { major ->
            scores.entries.filter { it.key.major == major }.sumOf { it.value }
        }
        val totalMajorRaw = majorRaw.values.sum()
        val majorShares: Map<ArchetypeMajor, Double> = if (totalMajorRaw > 0.0) {
            val c = round1((majorRaw[ArchetypeMajor.COMBO] ?: 0.0) / totalMajorRaw * 100.0)
            val ctrl = round1((majorRaw[ArchetypeMajor.CONTROL] ?: 0.0) / totalMajorRaw * 100.0)
            val mid = round1((100.0 - c - ctrl).coerceAtLeast(0.0))
            mapOf(
                ArchetypeMajor.COMBO to c,
                ArchetypeMajor.CONTROL to ctrl,
                ArchetypeMajor.MIDRANGE to mid,
            )
        } else {
            mapOf(
                ArchetypeMajor.COMBO to 0.0,
                ArchetypeMajor.CONTROL to 0.0,
                ArchetypeMajor.MIDRANGE to 100.0,
            )
        }

        val sortedMajors = majorShares.entries.sortedByDescending { it.value }
        val primaryMajor = sortedMajors.first().key
        val primaryShare = sortedMajors.first().value
        val secondEntry = sortedMajors.getOrNull(1)
        val secondaryMajor = secondEntry?.takeIf { it.value >= 20.0 }?.key
        val lead = primaryShare - (secondEntry?.value ?: 0.0)

        val confidence = when {
            primaryShare >= 50.0 && lead >= 20.0 -> ArchetypeConfidence.STRONG
            lead >= 10.0 -> ArchetypeConfidence.MODERATE
            else -> ArchetypeConfidence.MIXED
        }

        val activeMajors = majorShares.values.count { it >= 10.0 }.coerceAtLeast(1)
        val activeSubs = scores.count { it.value >= 5.0 }
        val concentrationPair = when {
            primaryShare >= 62.0 -> "Focus singolo" to "Single focus"
            primaryShare >= 46.0 -> "Ibrido focalizzato" to "Focused hybrid"
            else -> "Strategia mista" to "Blended strategy"
        }
        val diversityScore = ((activeSubs / 10.0).coerceIn(0.0, 1.0) * 100.0).roundToInt()

        val topMarkers = scores.entries
            .filter { it.value >= 3.5 && (matchedCards[it.key]?.size ?: 0) >= 2 }
            .sortedByDescending { it.value }
            .take(8)
            .map { (sub, sc) ->
                val cardsForSub = matchedCards[sub].orEmpty()
                val share = if (totalSubScore > 0.0) round1(sc / totalSubScore * 100.0) else 0.0
                val (tierIt, tierEn) = when {
                    cardsForSub.size >= 10 -> "Core" to "Core"
                    cardsForSub.size >= 6 -> "Solido" to "Solid"
                    else -> "Supporto" to "Support"
                }
                SubArchetypeMarker(
                    subArchetype = sub,
                    major = sub.major,
                    sharePercent = share,
                    pieceCount = cardsForSub.size,
                    densityTierIt = tierIt,
                    densityTierEn = tierEn,
                    score = round1(sc),
                    cards = cardsForSub.take(12),
                )
            }

        val whyTags = mutableListOf<Pair<String, String>>()
        topMarkers.take(3).forEach { m ->
            whyTags += "${m.subArchetype.labelIt} (${m.pieceCount} carte)" to "${m.subArchetype.labelEn} (${m.pieceCount} cards)"
        }
        if (twoCardCombos > 0) {
            whyTags += "$twoCardCombos combo da 2 carte" to "$twoCardCombos two-card combo(s)"
        }
        typalSignals.firstOrNull()?.takeIf { it.cardCount >= 8 }?.let { ts ->
            whyTags += "Tema ${ts.creatureType} (${ts.cardCount})" to "${ts.creatureType} theme (${ts.cardCount})"
        }

        val disclosures = mutableListOf<Pair<String, String>>()
        if (twoCardCombos > 0) {
            disclosures += "Contiene chiusure combo da 2 carte." to "Contains 2-card combo finishes."
        }
        if ((matchedCards[SubArchetypeId.STAX_PRISON]?.size ?: 0) >= 6) {
            disclosures += "Forte componente Stax / restrizioni." to "Significant Stax / restriction package."
        }
        if (synergyReport.commanderCentricity == CommanderSynergyCentricity.DOMINANT) {
            disclosures += "Piano fortemente centrato sul Comandante." to "Gameplan heavily anchored to the Commander."
        }

        val tuning = mutableListOf<Pair<String, String>>()
        if (confidence == ArchetypeConfidence.MIXED && activeSubs >= 5) {
            tuning += "Piano molto dispersivo: concentra gli slot sui 2 sottotemi principali." to "Spread gameplan: tighten slots around your top 2 sub-themes."
        }
        if (roleAnalysis.buckets.any { it.role == DeckCardRole.CARD_DRAW && it.status == RoleTargetStatus.LOW }) {
            tuning += "Aggiungi motori di pesca coerenti con ${primaryMajor.labelIt}." to "Add card-draw engines aligned with ${primaryMajor.labelEn}."
        }
        if (topMarkers.isEmpty()) {
            tuning += "Aggiungi carte payoff per definire chiaramente l'identità del mazzo." to "Add payoff pieces to clarify the deck's archetype identity."
        }

        return DeckArchetypeReport(
            primaryMajor = primaryMajor,
            secondaryMajor = secondaryMajor,
            majorShares = majorShares,
            confidence = confidence,
            concentrationLabelIt = concentrationPair.first,
            concentrationLabelEn = concentrationPair.second,
            diversityScore = diversityScore,
            activeMajors = activeMajors,
            activeSubs = activeSubs,
            topMarkers = topMarkers,
            typalSignals = typalSignals,
            whyTags = whyTags,
            preGameDisclosures = disclosures,
            tuningSuggestions = tuning,
        )
    }

    fun buildFingerprint(
        cards: List<DeckCardView>,
        stats: DeckStats,
        roleAnalysis: DeckRoleAnalysis,
        bracketAnalysis: CommanderDeckAnalysis?,
        synergyReport: DeckSynergyReport,
        archetypeReport: DeckArchetypeReport?,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): DeckFingerprint {
        val playable = cards.filter { it.entry.board.countsTowardPlayableDeck && it.entry.totalQuantity > 0 }
        val nonLand = playable.filter { !it.isLand }
        val nonLandCount = nonLand.sumOf { it.entry.totalQuantity }

        var permanents = 0
        var instants = 0
        var sorceries = 0
        var flashSpells = 0
        var cheapSpells = 0
        var rocks = 0
        var dorks = 0
        var rituals = 0
        var treasure = 0
        var landRamp = 0
        var graveyardHate = 0
        var staxCount = 0
        var taxCount = 0
        var discardCount = 0
        var etbCount = 0
        var repeatableCount = 0
        var reanimCount = 0

        nonLand.forEach { card ->
            val qty = card.entry.totalQuantity
            val typeLower = card.typeLine.lowercase()
            val oracle = card.oracleText.orEmpty().replace(REMINDER_REGEX, " ").lowercase()
            val nameLower = card.cardName.trim().lowercase()

            val isInst = typeLower.contains("instant")
            val isSorc = typeLower.contains("sorcery")
            if (isInst) instants += qty
            if (isSorc) sorceries += qty
            if (!isInst && !isSorc) permanents += qty
            if (!isInst && oracle.contains("flash")) flashSpells += qty
            if (card.cmc <= 2.0) cheapSpells += qty

            if (typeLower.contains("artifact") && oracle.contains("add ")) rocks += qty
            if (typeLower.contains("creature") && oracle.contains("add ")) dorks += qty
            if (nameLower in RITUAL_NAMES) rituals += qty
            if (oracle.contains("treasure token")) treasure += qty
            if (oracle.contains("search your library for a") && oracle.contains("land")) landRamp += qty

            if (oracle.contains("exile") && oracle.contains("graveyard")) graveyardHate += qty
            if (oracle.contains("can't ") || oracle.contains("don't untap") || oracle.contains("doesn't untap")) staxCount += qty
            if (oracle.contains("unless") && oracle.contains("pay") || oracle.contains("costs {1} more") || oracle.contains("costs {2} more")) taxCount += qty
            if (oracle.contains("discard")) discardCount += qty
            if (oracle.contains("enters ") || oracle.contains("enters the battlefield")) etbCount += qty
            if (oracle.contains("whenever ") || oracle.contains("at the beginning of")) repeatableCount += qty
            if (oracle.contains("return target creature card from your graveyard to the battlefield")) reanimCount += qty
        }

        val roleCount = { role: DeckCardRole -> roleAnalysis.buckets.firstOrNull { it.role == role }?.count ?: 0 }
        val permPct = if (nonLandCount > 0) ((permanents.toDouble() / nonLandCount) * 100.0).roundToInt() else 0
        val instantSpeedPct = if (nonLandCount > 0) (((instants + flashSpells).toDouble() / nonLandCount) * 100.0).roundToInt() else 0
        val peakMv = stats.manaCurve.maxByOrNull { it.value }?.key ?: 0
        val avgMv = round1(stats.averageCmc)

        val (curveIt, curveEn) = when {
            avgMv <= 2.6 || (nonLandCount > 0 && cheapSpells.toDouble() / nonLandCount >= 0.48) -> "Curva bassa / esplosiva" to "Bottom-heavy"
            avgMv >= 3.6 -> "Curva alta / top-heavy" to "Top-heavy"
            else -> "Bilanciata" to "Balanced"
        }

        val fastMana = bracketAnalysis?.permanentFastMana?.size ?: 0
        val cmdReliance = when (synergyReport.commanderCentricity) {
            CommanderSynergyCentricity.DOMINANT -> "Dipendente dal Comandante" to "Commander-dependent"
            CommanderSynergyCentricity.CENTRAL -> "Ancorato al Comandante" to "Commander-anchored"
            CommanderSynergyCentricity.INVOLVED -> "Sinergia bilanciata" to "Balanced reliance"
            CommanderSynergyCentricity.LOW, CommanderSynergyCentricity.NONE -> "Shell generica" to "Generic shell"
        }

        val qualTags = mutableListOf<Pair<String, String>>()
        if (instantSpeedPct >= 28) qualTags += "Reattivo / Instant-speed" to "Instant-speed shell"
        if (staxCount >= 6) qualTags += "Prison / Stax" to "Prison / Stax"
        if (reanimCount >= 4) qualTags += "Reanimator" to "Reanimator"
        if (avgMv <= 2.5) qualTags += "Veloce & snello" to "Fast & lean"
        if ((bracketAnalysis?.nonlandTutors?.size ?: 0) >= 4) qualTags += "Forte tutoraggio" to "Heavily tutored"
        if ((bracketAnalysis?.twoCardCombos?.size ?: 0) > 0) qualTags += "Chiusura a 2 carte" to "Two-card combo line"
        if (synergyReport.webShape == SynergyWebShape.MESH) qualTags += "Rete sinergica fitta" to "Dense synergy mesh"
        archetypeReport?.typalSignals?.firstOrNull()?.takeIf { it.cardCount >= 10 }?.let { ts ->
            qualTags += "Tribale ${ts.creatureType}" to "Leans ${ts.creatureType}"
        }
        if (qualTags.isEmpty()) {
            qualTags += "Shell valore generica" to "Generic value shell"
        }

        return DeckFingerprint(
            qualitativeTags = qualTags.take(7),
            nonLandCount = nonLandCount,
            permanentPercent = permPct,
            typeCounts = roleAnalysis.typeCounts,
            curveShapeIt = curveIt,
            curveShapeEn = curveEn,
            avgMv = avgMv,
            peakMv = peakMv,
            cheapSpellCount = cheapSpells,
            rampBreakdown = ManaRampBreakdown(
                rocks = rocks,
                dorks = dorks,
                rituals = rituals,
                treasure = treasure,
                landRamp = landRamp,
                fastMana = fastMana,
            ),
            instantSpeedPercent = instantSpeedPct,
            instantCount = instants,
            sorceryCount = sorceries,
            counterCount = nonLand.count { it.oracleText.orEmpty().lowercase().contains("counter target spell") },
            removalCount = roleCount(DeckCardRole.SPOT_REMOVAL),
            wipeCount = roleCount(DeckCardRole.BOARD_WIPES),
            protectionCount = roleCount(DeckCardRole.PROTECTION_COUNTER),
            graveyardHateCount = graveyardHate,
            staxCount = staxCount,
            taxCount = taxCount,
            discardCount = discardCount,
            etbCount = etbCount,
            repeatableEngineCount = repeatableCount,
            reanimationCount = reanimCount,
            commanderRelianceLabelIt = cmdReliance.first,
            commanderRelianceLabelEn = cmdReliance.second,
        )
    }

    private fun extractSubtypes(typeLine: String): Set<String> {
        val front = typeLine.substringBefore(" // ")
        if (!front.contains("—")) return emptySet()
        return front.substringAfter("—")
            .lowercase()
            .split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.length >= 3 && it !in NON_CREATURE_TYPE_WORDS }
            .toSet()
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
}
