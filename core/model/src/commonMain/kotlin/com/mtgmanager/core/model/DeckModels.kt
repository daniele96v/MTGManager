package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeckBoard(val dbKey: String, val labelIt: String, val sortOrder: Int) {
    COMMANDER("commander", "Comandante", 0),
    COMPANION("companion", "Compagno", 1),
    MAIN("main", "Mazzo Principale", 2),
    SIDEBOARD("sideboard", "Sideboard", 3),
    MAYBEBOARD("maybeboard", "Maybeboard", 4);

    val countsTowardPlayableDeck: Boolean
        get() = this == MAIN || this == COMMANDER

    val countsTowardLegality: Boolean
        get() = this != MAYBEBOARD

    companion object {
        fun fromDbKey(key: String): DeckBoard =
            entries.firstOrNull { it.dbKey == key } ?: MAIN
    }
}

@Serializable
data class DeckRecord(
    val id: String,
    val name: String,
    val format: MtgFormat,
    val description: String? = null,
    val coverScryfallId: String? = null,
    val colorIdentityMask: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deletedAt: Long? = null,
    val updatedByDevice: String = "local",
)

@Serializable
data class DeckCardRecord(
    val id: String,
    val deckId: String,
    val scryfallId: String,
    val oracleId: String,
    val board: DeckBoard = DeckBoard.MAIN,
    val quantity: Int = 1,
    val proxyQuantity: Int = 0,
    val finish: CardFinish = CardFinish.NONFOIL,
    val categoryTag: String? = null,
    val isProxy: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deletedAt: Long? = null,
    val updatedByDevice: String = "local",
) {
    val realQuantity: Int
        get() = if (isProxy && proxyQuantity == 0) 0 else quantity.coerceAtLeast(0)

    val effectiveProxyQuantity: Int
        get() = if (isProxy && proxyQuantity == 0) quantity.coerceAtLeast(0) else proxyQuantity.coerceAtLeast(0)

    val totalQuantity: Int
        get() = realQuantity + effectiveProxyQuantity

    val hasProxies: Boolean
        get() = effectiveProxyQuantity > 0
}

data class DeckCardView(
    val entry: DeckCardRecord,
    val cardName: String,
    val manaCost: String?,
    val cmc: Double,
    val typeLine: String,
    val oracleText: String? = null,
    val rarity: CardRarity = CardRarity.COMMON,
    val colorsMask: Int,
    val colorIdentityMask: Int,
    val setCode: String,
    val collectorNumber: String,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val unitPrice: Double?,
    val priceCurrency: Currency,
    val legalityStatus: LegalityStatus,
    val ownedQuantity: Int,
) {
    /** Proxies contribute 0.0 to economic valuation while real copies use unitPrice. */
    val totalPrice: Double?
        get() = if (entry.realQuantity == 0) 0.0 else unitPrice?.let { it * entry.realQuantity }

    val isLand: Boolean
        get() = typeLine.contains("Land", ignoreCase = true)

    val isBasicLand: Boolean
        get() = typeLine.contains("Basic", ignoreCase = true) && isLand
}

enum class ValidationSeverity { ERROR, WARNING }

data class DeckValidationIssue(
    val severity: ValidationSeverity,
    val code: String,
    val message: String,
    val cardScryfallId: String? = null,
)

data class DeckSummary(
    val deck: DeckRecord,
    val mainCardCount: Int,
    val commanderCount: Int,
    val sideboardCount: Int,
    val estimatedValue: Double,
    val currency: Currency,
    val coverImageUri: String?,
    val coverArtCropUri: String? = null,
    val isValid: Boolean,
    val errorCount: Int,
    val unreadAlertCount: Int,
    val linkedBinderId: String? = null,
    val collectionMismatchCount: Int = 0,
    val proxyCount: Int = 0,
    val estimatedBracket: CommanderBracket? = null,
) {
    val isBuiltInCollection: Boolean
        get() = linkedBinderId != null
}

data class DeckStats(
    val mainCount: Int = 0,
    val commanderCount: Int = 0,
    val sideboardCount: Int = 0,
    val maybeboardCount: Int = 0,
    val landCount: Int = 0,
    val nonLandCount: Int = 0,
    val averageCmc: Double = 0.0,
    val manaCurve: Map<Int, Int> = (0..7).associateWith { 0 },
    val colorPipCounts: Map<ManaColor, Int> = ManaColor.entries.associateWith { 0 },
    val manaSourceCounts: Map<ManaColor, Int> = ManaColor.entries.associateWith { 0 },
    val typeBreakdown: Map<String, Int> = emptyMap(),
    val estimatedValue: Double = 0.0,
    val currency: Currency = Currency.EUR,
)

data class DeckLegalityAlertModel(
    val id: String,
    val deckId: String,
    val deckName: String,
    val oracleId: String,
    val cardName: String,
    val format: MtgFormat,
    val previousStatus: LegalityStatus,
    val newStatus: LegalityStatus,
    val detectedAt: Long,
    val isRead: Boolean,
)

/**
 * Pure domain validator for Magic: The Gathering deck construction rules across formats.
 */
object DeckRuleValidator {
    private val UNLIMITED_BASIC_NAMES = setOf(
        "plains", "island", "swamp", "mountain", "forest", "wastes",
        "snow-covered plains", "snow-covered island", "snow-covered swamp",
        "snow-covered mountain", "snow-covered forest", "snow-covered wastes",
        "relentless rats", "shadowborn apostle", "rat colony", "persistent petitioners",
        "dragon's approach", "slime against humanity", "hare apparent", "tempest hawk",
    )

    /**
     * Official Duel Commander "Restricted (Banned as a Commander Only)" list (mtgdc.info / Scryfall `duel:restricted`).
     * These cards are illegal in the Command Zone in Duel Commander, but remain legal inside the 99.
     * Checked alongside live Scryfall `LegalityStatus.RESTRICTED` so validation works both online and offline.
     */
    val DUEL_COMMANDER_BANNED_AS_COMMANDER: Set<String> = setOf(
        "ajani, nacatl pariah",
        "ajani, nacatl pariah // ajani, nacatl avenger",
        "arahbo, roar of the world",
        "derevi, empyrial tactician",
        "dihada, binder of wills",
        "edgar markov",
        "edric, spymaster of trest",
        "eris, roar of the storm",
        "ezio auditore da firenze",
        "hogaak, arisen necropolis",
        "inalla, archmage ritualist",
        "krark, the thumbless",
        "lumra, bellow of the woods",
        "minsc & boo, timeless heroes",
        "old stickfingers",
        "oloro, ageless ascetic",
        "omnath, locus of creation",
        "prime speaker vannifar",
        "raffine, scheming seer",
        "rograkh, son of rohgahh",
        "shorikai, genesis engine",
        "spider-man 2099",
        "tamiyo, inquisitive student",
        "tamiyo, inquisitive student // tamiyo, seasoned scholar",
        "the fantasticar",
        "urza, lord high artificer",
        "vial smasher the fierce",
        "yuriko, the tiger's shadow",
    )

    fun isBannedAsDuelCommander(card: DeckCardView): Boolean {
        if (card.legalityStatus == LegalityStatus.RESTRICTED) return true
        val norm = card.cardName.trim().lowercase()
        val frontFace = norm.substringBefore(" // ").trim()
        return norm in DUEL_COMMANDER_BANNED_AS_COMMANDER ||
            frontFace in DUEL_COMMANDER_BANNED_AS_COMMANDER
    }

    fun validate(format: MtgFormat, cards: List<DeckCardView>): List<DeckValidationIssue> {
        val issues = mutableListOf<DeckValidationIssue>()
        val playableCards = cards.filter { it.entry.board.countsTowardPlayableDeck }
        val commanders = cards.filter { it.entry.board == DeckBoard.COMMANDER }
        val sideboard = cards.filter { it.entry.board == DeckBoard.SIDEBOARD }
        val legalChecked = cards.filter { it.entry.board.countsTowardLegality }

        val playableCount = playableCards.sumOf { it.entry.totalQuantity }
        val sideboardCount = sideboard.sumOf { it.entry.totalQuantity }

        // 1. Deck size check
        if (format == MtgFormat.COMMANDER || format == MtgFormat.DUEL_COMMANDER || format == MtgFormat.BRAWL) {
            if (playableCount != format.minDeckSize) {
                issues += DeckValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "DECK_SIZE",
                    message = "${format.displayName} richiede esattamente ${format.minDeckSize} carte (attuali: $playableCount).",
                )
            }
        } else if (playableCount < format.minDeckSize) {
            issues += DeckValidationIssue(
                severity = ValidationSeverity.ERROR,
                code = "DECK_SIZE",
                message = "${format.displayName} richiede almeno ${format.minDeckSize} carte (attuali: $playableCount).",
            )
        }

        // 2. Sideboard limit (standard 15 max in constructed; 0 in Commander & Duel Commander)
        val noOfficialSideboard = format == MtgFormat.COMMANDER || format == MtgFormat.DUEL_COMMANDER
        if (noOfficialSideboard && sideboardCount > 0) {
            issues += DeckValidationIssue(
                severity = ValidationSeverity.WARNING,
                code = "COMMANDER_SIDEBOARD",
                message = "${format.displayName} non prevede una sideboard ufficiale ($sideboardCount carte in Sideboard).",
            )
        } else if (format != MtgFormat.CASUAL && !noOfficialSideboard && sideboardCount > 15) {
            issues += DeckValidationIssue(
                severity = ValidationSeverity.ERROR,
                code = "SIDEBOARD_SIZE",
                message = "La sideboard può contenere al massimo 15 carte (attuali: $sideboardCount).",
            )
        }

        // 3. Commander rules, Duel Commander Command-Zone banlist & color identity
        if (format.usesCommander) {
            val commanderCount = commanders.sumOf { it.entry.totalQuantity }
            if (commanderCount == 0) {
                issues += DeckValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "MISSING_COMMANDER",
                    message = "Seleziona almeno un Comandante (board 'Comandante').",
                )
            } else if (commanderCount > 2) {
                issues += DeckValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "TOO_MANY_COMMANDERS",
                    message = "Troppi Comandanti selezionati ($commanderCount).",
                )
            }

            if (format == MtgFormat.DUEL_COMMANDER) {
                commanders.forEach { cmd ->
                    if (isBannedAsDuelCommander(cmd)) {
                        issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "BANNED_AS_COMMANDER",
                            message = "${cmd.cardName} è BANDITA come Comandante in Duel Commander (può essere giocata solo nelle 99).",
                            cardScryfallId = cmd.entry.scryfallId,
                        )
                    }
                }
                sideboard.forEach { sb ->
                    if (sb.cardName.trim().lowercase() == "lutri, the spellchaser") {
                        issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "BANNED_AS_COMPANION",
                            message = "Lutri, the Spellchaser è BANDITA come Compagno in Duel Commander.",
                            cardScryfallId = sb.entry.scryfallId,
                        )
                    }
                }
            }

            if (commanders.isNotEmpty()) {
                val commanderIdentity = commanders.fold(0) { acc, c -> acc or c.colorIdentityMask }
                legalChecked.forEach { card ->
                    if (!ManaColor.isSubsetOfIdentity(card.colorIdentityMask, commanderIdentity)) {
                        issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "COLOR_IDENTITY",
                            message = "${card.cardName} viola l'identità colore del Comandante.",
                            cardScryfallId = card.entry.scryfallId,
                        )
                    }
                }
            }
        }

        // 4. Copy limits (grouped by oracle_id across main + commander + sideboard)
        if (format != MtgFormat.CASUAL) {
            val byOracle = legalChecked.groupBy { it.entry.oracleId }
            byOracle.forEach { (_, group) ->
                val sample = group.first()
                val totalQty = group.sumOf { it.entry.totalQuantity }
                val isUnlimited = sample.isBasicLand || sample.cardName.lowercase() in UNLIMITED_BASIC_NAMES
                if (!isUnlimited) {
                    val allowedCopies = when (sample.legalityStatus) {
                        LegalityStatus.RESTRICTED -> 1
                        else -> format.maxCopies
                    }
                    if (totalQty > allowedCopies) {
                        issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "COPY_LIMIT",
                            message = "${sample.cardName}: $totalQty copie (massimo consentito in ${format.displayName}: $allowedCopies).",
                            cardScryfallId = sample.entry.scryfallId,
                        )
                    }
                }
            }
        }

        // 5. Format legality per card (Casual skips banlist)
        if (format != MtgFormat.CASUAL) {
            legalChecked
                .distinctBy { it.entry.oracleId }
                .forEach { card ->
                    when (card.legalityStatus) {
                        LegalityStatus.BANNED -> issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "BANNED",
                            message = "${card.cardName} è BANDITA in ${format.displayName}.",
                            cardScryfallId = card.entry.scryfallId,
                        )

                        LegalityStatus.NOT_LEGAL -> issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "NOT_LEGAL",
                            message = "${card.cardName} non è legale in ${format.displayName}.",
                            cardScryfallId = card.entry.scryfallId,
                        )

                        else -> Unit
                    }
                }
        }

        return issues
    }
}

/**
 * Pure domain analytics calculator for deck mana curve, color pips vs mana sources, and type breakdown.
 */
object DeckStatsCalculator {
    private val MANA_SYMBOL_REGEX = Regex("\\{([^}]+)\\}")

    fun calculate(cards: List<DeckCardView>, currency: Currency): DeckStats {
        val playable = cards.filter { it.entry.board.countsTowardPlayableDeck }
        val mainCount = cards.filter { it.entry.board == DeckBoard.MAIN }.sumOf { it.entry.totalQuantity }
        val commanderCount = cards.filter { it.entry.board == DeckBoard.COMMANDER }.sumOf { it.entry.totalQuantity }
        val sideboardCount = cards.filter { it.entry.board == DeckBoard.SIDEBOARD }.sumOf { it.entry.totalQuantity }
        val maybeboardCount = cards.filter { it.entry.board == DeckBoard.MAYBEBOARD }.sumOf { it.entry.totalQuantity }

        val curve = (0..7).associateWith { 0 }.toMutableMap()
        val pips = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val sources = ManaColor.entries.associateWith { 0 }.toMutableMap()
        val types = linkedMapOf(
            "Creature" to 0,
            "Instant" to 0,
            "Sorcery" to 0,
            "Artifact" to 0,
            "Enchantment" to 0,
            "Planeswalker" to 0,
            "Land" to 0,
            "Altro" to 0,
        )

        var landCount = 0
        var nonLandCount = 0
        var cmcSum = 0.0

        playable.forEach { card ->
            val qty = card.entry.totalQuantity
            if (card.isLand) {
                landCount += qty
                // Count each color in the land's color identity as a mana source
                ManaColor.fromMask(card.colorIdentityMask).forEach { color ->
                    sources[color] = (sources[color] ?: 0) + qty
                }
            } else {
                nonLandCount += qty
                cmcSum += card.cmc * qty
                val bucket = card.cmc.toInt().coerceIn(0, 7)
                curve[bucket] = (curve[bucket] ?: 0) + qty

                // Count mana cost pips
                val cost = card.manaCost.orEmpty()
                MANA_SYMBOL_REGEX.findAll(cost).forEach { match ->
                    val token = match.groupValues[1].uppercase()
                    ManaColor.entries.forEach { color ->
                        if (token.contains(color.code)) {
                            pips[color] = (pips[color] ?: 0) + qty
                        }
                    }
                }
            }

            val primaryType = when {
                card.typeLine.contains("Creature", ignoreCase = true) -> "Creature"
                card.typeLine.contains("Instant", ignoreCase = true) -> "Instant"
                card.typeLine.contains("Sorcery", ignoreCase = true) -> "Sorcery"
                card.typeLine.contains("Planeswalker", ignoreCase = true) -> "Planeswalker"
                card.typeLine.contains("Artifact", ignoreCase = true) -> "Artifact"
                card.typeLine.contains("Enchantment", ignoreCase = true) -> "Enchantment"
                card.typeLine.contains("Land", ignoreCase = true) -> "Land"
                else -> "Altro"
            }
            types[primaryType] = (types[primaryType] ?: 0) + qty
        }

        val estimatedValue = cards
            .filter { it.entry.board != DeckBoard.MAYBEBOARD }
            .sumOf { it.totalPrice ?: 0.0 }

        return DeckStats(
            mainCount = mainCount,
            commanderCount = commanderCount,
            sideboardCount = sideboardCount,
            maybeboardCount = maybeboardCount,
            landCount = landCount,
            nonLandCount = nonLandCount,
            averageCmc = if (nonLandCount > 0) cmcSum / nonLandCount else 0.0,
            manaCurve = curve,
            colorPipCounts = pips,
            manaSourceCounts = sources,
            typeBreakdown = types.filterValues { it > 0 },
            estimatedValue = estimatedValue,
            currency = currency,
        )
    }

    /**
     * Expands playable deck cards (excluding commanders) into a shuffled library for opening hand simulation.
     */
    fun buildShuffledLibrary(cards: List<DeckCardView>): List<DeckCardView> =
        cards
            .filter { it.entry.board == DeckBoard.MAIN }
            .flatMap { card -> List(card.entry.totalQuantity) { card } }
            .shuffled()
}
