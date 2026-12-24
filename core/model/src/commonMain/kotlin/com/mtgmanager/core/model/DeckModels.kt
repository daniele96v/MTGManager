package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeckBoard(val dbKey: String, val labelIt: String, val labelEn: String, val sortOrder: Int) {
    COMMANDER("commander", "Comandante", "Commander", 0),
    COMPANION("companion", "Compagno", "Companion", 1),
    MAIN("main", "Mazzo Principale", "Main Deck", 2),
    SIDEBOARD("sideboard", "Sideboard", "Sideboard", 3),
    MAYBEBOARD("maybeboard", "Maybeboard", "Maybeboard", 4);

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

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
    val imageUriArtCrop: String? = null,
    val unitPrice: Double?,
    val priceCurrency: Currency,
    val legalityStatus: LegalityStatus,
    val ownedQuantity: Int,
    val ownershipStatus: DeckCardOwnershipStatus = DeckCardOwnershipStatus.OWNED,
    val sharedWithDecks: List<DeckUsageEntry> = emptyList(),
    val totalDemandAcrossDecks: Int = 0,
) {
    /** Proxies contribute 0.0 to economic valuation while real copies use unitPrice. */
    val totalPrice: Double?
        get() = if (entry.realQuantity == 0) 0.0 else unitPrice?.let { it * entry.realQuantity }

    val isLand: Boolean
        get() = typeLine.substringBefore(" // ").contains("Land", ignoreCase = true)

    val isBasicLand: Boolean
        get() = typeLine.substringBefore(" // ").contains("Basic", ignoreCase = true) && isLand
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
    val ownedCardCount: Int = 0,
    val sharedCardCount: Int = 0,
    val missingCardCount: Int = 0,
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

data class DeckCardSearchHit(
    val card: CatalogCardSummary,
    val formatLegality: LegalityStatus,
    val isBannedAsCommander: Boolean = false,
    val isOutsideColorIdentity: Boolean = false,
    val isGameChanger: Boolean = false,
)

data class PendingDeckCardAddWarning(
    val deckId: String,
    val deckName: String,
    val format: MtgFormat,
    val cardName: String,
    val scryfallId: String,
    val oracleId: String,
    val requestedBoard: DeckBoard,
    val quantity: Int,
    val finish: CardFinish = CardFinish.NONFOIL,
    val categoryTag: String? = null,
    val legalityStatus: LegalityStatus,
    val isBannedAsCommander: Boolean = false,
    val isOutsideColorIdentity: Boolean = false,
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

    fun isBannedAsDuelCommanderName(cardName: String, legalityStatus: LegalityStatus): Boolean {
        if (legalityStatus == LegalityStatus.RESTRICTED) return true
        val norm = cardName.trim().lowercase()
        val frontFace = norm.substringBefore(" // ").trim()
        return norm in DUEL_COMMANDER_BANNED_AS_COMMANDER ||
            frontFace in DUEL_COMMANDER_BANNED_AS_COMMANDER
    }

    fun isBannedAsDuelCommander(card: DeckCardView): Boolean =
        isBannedAsDuelCommanderName(card.cardName, card.legalityStatus)

    fun validate(
        format: MtgFormat,
        cards: List<DeckCardView>,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): List<DeckValidationIssue> {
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
                    message = tr(
                        "${format.displayName} richiede esattamente ${format.minDeckSize} carte (attuali: $playableCount).",
                        "${format.displayName} requires exactly ${format.minDeckSize} cards (current: $playableCount).",
                        lang,
                    ),
                )
            }
        } else if (playableCount < format.minDeckSize) {
            issues += DeckValidationIssue(
                severity = ValidationSeverity.ERROR,
                code = "DECK_SIZE",
                message = tr(
                    "${format.displayName} richiede almeno ${format.minDeckSize} carte (attuali: $playableCount).",
                    "${format.displayName} requires at least ${format.minDeckSize} cards (current: $playableCount).",
                    lang,
                ),
            )
        }

        // 2. Sideboard limit (standard 15 max in constructed; 0 in Commander & Duel Commander)
        val noOfficialSideboard = format == MtgFormat.COMMANDER || format == MtgFormat.DUEL_COMMANDER
        if (noOfficialSideboard && sideboardCount > 0) {
            issues += DeckValidationIssue(
                severity = ValidationSeverity.WARNING,
                code = "COMMANDER_SIDEBOARD",
                message = tr(
                    "${format.displayName} non prevede una sideboard ufficiale ($sideboardCount carte in Sideboard).",
                    "${format.displayName} does not have an official sideboard ($sideboardCount cards in Sideboard).",
                    lang,
                ),
            )
        } else if (format != MtgFormat.CASUAL && !noOfficialSideboard && sideboardCount > 15) {
            issues += DeckValidationIssue(
                severity = ValidationSeverity.ERROR,
                code = "SIDEBOARD_SIZE",
                message = tr(
                    "La sideboard può contenere al massimo 15 carte (attuali: $sideboardCount).",
                    "Sideboard can contain at most 15 cards (current: $sideboardCount).",
                    lang,
                ),
            )
        }

        // 3. Commander rules, Duel Commander Command-Zone banlist & color identity
        if (format.usesCommander) {
            val commanderCount = commanders.sumOf { it.entry.totalQuantity }
            if (commanderCount == 0) {
                issues += DeckValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "MISSING_COMMANDER",
                    message = tr(
                        "Seleziona almeno un Comandante (board 'Comandante').",
                        "Select at least one Commander ('Commander' board).",
                        lang,
                    ),
                )
            } else if (commanderCount > 2) {
                issues += DeckValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    code = "TOO_MANY_COMMANDERS",
                    message = tr(
                        "Troppi Comandanti selezionati ($commanderCount).",
                        "Too many Commanders selected ($commanderCount).",
                        lang,
                    ),
                )
            }

            if (format == MtgFormat.DUEL_COMMANDER) {
                commanders.forEach { cmd ->
                    if (isBannedAsDuelCommander(cmd)) {
                        issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "BANNED_AS_COMMANDER",
                            message = tr(
                                "${cmd.cardName} è BANDITA come Comandante in Duel Commander (può essere giocata solo nelle 99).",
                                "${cmd.cardName} is BANNED as Commander in Duel Commander (only legal in the 99).",
                                lang,
                            ),
                            cardScryfallId = cmd.entry.scryfallId,
                        )
                    }
                }
                sideboard.forEach { sb ->
                    if (sb.cardName.trim().lowercase() == "lutri, the spellchaser") {
                        issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "BANNED_AS_COMPANION",
                            message = tr(
                                "Lutri, the Spellchaser è BANDITA come Compagno in Duel Commander.",
                                "Lutri, the Spellchaser is BANNED as Companion in Duel Commander.",
                                lang,
                            ),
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
                            message = tr(
                                "${card.cardName} viola l'identità colore del Comandante.",
                                "${card.cardName} violates the Commander's color identity.",
                                lang,
                            ),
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
                            message = tr(
                                "${sample.cardName}: $totalQty copie (massimo consentito in ${format.displayName}: $allowedCopies).",
                                "${sample.cardName}: $totalQty copies (max allowed in ${format.displayName}: $allowedCopies).",
                                lang,
                            ),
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
                            message = tr(
                                "${card.cardName} è BANDITA in ${format.displayName}.",
                                "${card.cardName} is BANNED in ${format.displayName}.",
                                lang,
                            ),
                            cardScryfallId = card.entry.scryfallId,
                        )

                        LegalityStatus.NOT_LEGAL -> issues += DeckValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            code = "NOT_LEGAL",
                            message = tr(
                                "${card.cardName} non è legale in ${format.displayName}.",
                                "${card.cardName} is not legal in ${format.displayName}.",
                                lang,
                            ),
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

            val frontType = card.typeLine.substringBefore(" // ")
            val primaryType = when {
                frontType.contains("Land", ignoreCase = true) -> "Land"
                frontType.contains("Creature", ignoreCase = true) -> "Creature"
                frontType.contains("Instant", ignoreCase = true) -> "Instant"
                frontType.contains("Sorcery", ignoreCase = true) -> "Sorcery"
                frontType.contains("Planeswalker", ignoreCase = true) -> "Planeswalker"
                frontType.contains("Artifact", ignoreCase = true) -> "Artifact"
                frontType.contains("Enchantment", ignoreCase = true) -> "Enchantment"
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
