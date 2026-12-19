package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

/**
 * Card sorting options shared across Collection binders and Decks.
 * All comparators use deterministic tie-breakers (`cardName`, `entry.id`) and use `createdAt`
 * (never `updatedAt`) for Date Added so incrementing/decrementing quantity never jumps cards around.
 */
@Serializable
enum class CardSortOption(
    val labelIt: String,
    val shortLabelIt: String,
    val labelEn: String,
    val shortLabelEn: String,
    val defaultAscending: Boolean,
) {
    DATE_ADDED("Data aggiunta", "Aggiunta", "Date added", "Added", defaultAscending = false),
    NAME("Nome (A–Z)", "Nome", "Name (A–Z)", "Name", defaultAscending = true),
    PRICE("Prezzo", "Prezzo", "Price", "Price", defaultAscending = false),
    MANA_VALUE("Costo di Mana (CMC)", "CMC", "Mana Value (CMC)", "CMC", defaultAscending = true),
    COLOR("Colore (WUBRG)", "Colore", "Color (WUBRG)", "Color", defaultAscending = true),
    TYPE("Tipo Carta", "Tipo", "Card Type", "Type", defaultAscending = true),
    RARITY("Rarità", "Rarità", "Rarity", "Rarity", defaultAscending = false),
    SET_AND_NUMBER("Espansione & Numero", "Set #", "Set & Number", "Set #", defaultAscending = true),
    QUANTITY("Quantità", "Qtà", "Quantity", "Qty", defaultAscending = false);

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedShortLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) shortLabelEn else shortLabelIt
}

@Serializable
enum class CollectionGroupBy(val labelIt: String, val labelEn: String) {
    NONE("Nessuno", "None"),
    TYPE("Tipo Carta", "Card Type"),
    COLOR("Colore", "Color"),
    MANA_VALUE("Costo di Mana", "Mana Value"),
    SET("Espansione", "Set"),
    RARITY("Rarità", "Rarity");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

@Serializable
enum class DeckGroupByOption(val labelIt: String, val labelEn: String) {
    TYPE("Tipo Carta", "Card Type"),
    MANA_VALUE("Costo di Mana", "Mana Value"),
    COLOR("Colore", "Color"),
    RARITY("Rarità", "Rarity"),
    BOARD("Sezione", "Board"),
    NONE("Nessuno", "None");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

object CardSortAndGroupEngine {

    // =========================================================================
    // Collection Sorting & Grouping
    // =========================================================================

    fun sortCollectionEntries(
        entries: List<CollectionEntryView>,
        sortBy: CardSortOption,
        ascending: Boolean,
    ): List<CollectionEntryView> {
        val comparator = when (sortBy) {
            CardSortOption.DATE_ADDED -> compareBy<CollectionEntryView> { it.entry.createdAt }
            CardSortOption.NAME -> compareBy { it.cardName.lowercase() }
            CardSortOption.PRICE -> compareBy { it.unitPrice?.takeIf { !it.isNaN() } ?: if (ascending) Double.MAX_VALUE else -1.0 }
            CardSortOption.MANA_VALUE -> compareBy { if (isLand(it.typeLine)) if (ascending) Double.MAX_VALUE else -1.0 else it.cmc }
            CardSortOption.COLOR -> compareBy { colorSortRank(it.colorsMask, it.colorIdentityMask, isLand(it.typeLine)) }
            CardSortOption.TYPE -> compareBy { primaryTypeRank(it.typeLine) }
            CardSortOption.RARITY -> compareBy { rarityRank(it.rarity) }
            CardSortOption.SET_AND_NUMBER -> compareBy<CollectionEntryView> { it.setCode.lowercase() }
                .thenBy { parseCollectorNumberInt(it.collectorNumber) }
                .thenBy { it.collectorNumber.lowercase() }
            CardSortOption.QUANTITY -> compareBy { it.entry.quantity }
        }
        val directed = if (ascending) comparator else comparator.reversed()
        val stable = directed
            .thenBy { it.cardName.lowercase() }
            .thenBy { it.entry.id }
        return entries.sortedWith(stable)
    }

    fun groupAndSortCollectionEntries(
        entries: List<CollectionEntryView>,
        groupBy: CollectionGroupBy,
        sortBy: CardSortOption,
        ascending: Boolean,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): List<Pair<String, List<CollectionEntryView>>> {
        if (groupBy == CollectionGroupBy.NONE) {
            return listOf("" to sortCollectionEntries(entries, sortBy, ascending))
        }

        val grouped: Map<String, List<CollectionEntryView>> = entries.groupBy { item ->
            when (groupBy) {
                CollectionGroupBy.NONE -> ""
                CollectionGroupBy.TYPE -> primaryTypeLabel(item.typeLine, lang)
                CollectionGroupBy.COLOR -> colorGroupLabel(item.colorsMask, item.colorIdentityMask, isLand(item.typeLine), lang)
                CollectionGroupBy.MANA_VALUE -> manaValueGroupLabel(item.cmc, isLand(item.typeLine), lang)
                CollectionGroupBy.SET -> if (item.setName.isNotBlank()) "${item.setName} (${item.setCode})" else item.setCode
                CollectionGroupBy.RARITY -> rarityLabel(item.rarity, lang)
            }
        }

        val orderedKeys = orderGroupKeys(grouped.keys, groupBy, lang)
        return orderedKeys.mapNotNull { key ->
            val list = grouped[key] ?: return@mapNotNull null
            if (list.isEmpty()) null else key to sortCollectionEntries(list, sortBy, ascending)
        }
    }

    // =========================================================================
    // Deck Sorting & Grouping
    // =========================================================================

    fun sortDeckCards(
        cards: List<DeckCardView>,
        sortBy: CardSortOption,
        ascending: Boolean,
    ): List<DeckCardView> {
        val comparator = when (sortBy) {
            CardSortOption.DATE_ADDED -> compareBy<DeckCardView> { it.entry.createdAt }
            CardSortOption.NAME -> compareBy { it.cardName.lowercase() }
            CardSortOption.PRICE -> compareBy { it.unitPrice?.takeIf { !it.isNaN() } ?: if (ascending) Double.MAX_VALUE else -1.0 }
            CardSortOption.MANA_VALUE -> compareBy { if (it.isLand) if (ascending) Double.MAX_VALUE else -1.0 else it.cmc }
            CardSortOption.COLOR -> compareBy { colorSortRank(it.colorsMask, it.colorIdentityMask, it.isLand) }
            CardSortOption.TYPE -> compareBy { primaryTypeRank(it.typeLine) }
            CardSortOption.RARITY -> compareBy { rarityRank(it.rarity) }
            CardSortOption.SET_AND_NUMBER -> compareBy<DeckCardView> { it.setCode.lowercase() }
                .thenBy { parseCollectorNumberInt(it.collectorNumber) }
                .thenBy { it.collectorNumber.lowercase() }
            CardSortOption.QUANTITY -> compareBy { it.entry.totalQuantity }
        }
        val directed = if (ascending) comparator else comparator.reversed()
        val stable = directed
            .thenBy { it.cardName.lowercase() }
            .thenBy { it.entry.id }
        return cards.sortedWith(stable)
    }

    fun groupAndSortDeckCards(
        cards: List<DeckCardView>,
        groupBy: DeckGroupByOption,
        sortBy: CardSortOption,
        ascending: Boolean,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): List<Pair<String, List<DeckCardView>>> {
        if (groupBy == DeckGroupByOption.NONE) {
            // Keep Commander(s) at the top even in flat view, then apply chosen sort
            val commanders = sortDeckCards(cards.filter { it.entry.board == DeckBoard.COMMANDER }, sortBy, ascending)
            val rest = sortDeckCards(cards.filter { it.entry.board != DeckBoard.COMMANDER }, sortBy, ascending)
            val combined = commanders + rest
            return if (combined.isEmpty()) emptyList() else listOf(tr("Tutte le carte", "All cards", lang) to combined)
        }

        if (groupBy == DeckGroupByOption.BOARD) {
            return DeckBoard.entries
                .map { board -> board.localizedLabel(lang) to sortDeckCards(cards.filter { it.entry.board == board }, sortBy, ascending) }
                .filter { (_, list) -> list.isNotEmpty() }
        }

        val commanderHeader = tr("Comandante", "Commander", lang)
        val grouped = cards.groupBy { card ->
            when (card.entry.board) {
                DeckBoard.COMMANDER -> commanderHeader
                DeckBoard.SIDEBOARD -> "Sideboard"
                DeckBoard.MAYBEBOARD -> "Maybeboard"
                else -> when (groupBy) {
                    DeckGroupByOption.TYPE -> primaryTypeLabel(card.typeLine, lang)
                    DeckGroupByOption.MANA_VALUE -> manaValueGroupLabel(card.cmc, card.isLand, lang)
                    DeckGroupByOption.COLOR -> colorGroupLabel(card.colorsMask, card.colorIdentityMask, card.isLand, lang)
                    DeckGroupByOption.RARITY -> rarityLabel(card.rarity, lang)
                    DeckGroupByOption.BOARD, DeckGroupByOption.NONE -> card.entry.board.localizedLabel(lang)
                }
            }
        }

        val innerOrder = when (groupBy) {
            DeckGroupByOption.TYPE -> if (lang == ResolvedAppLanguage.EN) TYPE_GROUP_ORDER_EN else TYPE_GROUP_ORDER_IT
            DeckGroupByOption.MANA_VALUE -> if (lang == ResolvedAppLanguage.EN) CMC_GROUP_ORDER_EN else CMC_GROUP_ORDER_IT
            DeckGroupByOption.COLOR -> if (lang == ResolvedAppLanguage.EN) COLOR_GROUP_ORDER_EN else COLOR_GROUP_ORDER_IT
            DeckGroupByOption.RARITY -> if (lang == ResolvedAppLanguage.EN) RARITY_GROUP_ORDER_EN else RARITY_GROUP_ORDER_IT
            else -> emptyList()
        }
        val fullOrder = listOf(commanderHeader) + innerOrder + listOf("Sideboard", "Maybeboard")
        val remaining = grouped.keys.filter { it !in fullOrder }.sorted()

        return (fullOrder + remaining).mapNotNull { key ->
            val list = grouped[key] ?: return@mapNotNull null
            if (list.isEmpty()) null else key to sortDeckCards(list, sortBy, ascending)
        }
    }

    // =========================================================================
    // Shared MTG Ranking Helpers (WUBRG / Type / Rarity / Collector #)
    // =========================================================================

    private val TYPE_GROUP_ORDER_IT = listOf(
        "Creature",
        "Planeswalker",
        "Istantanei",
        "Stregonerie",
        "Artefatti",
        "Incantesimi",
        "Battaglie",
        "Terre",
        "Altro",
    )

    private val TYPE_GROUP_ORDER_EN = listOf(
        "Creatures",
        "Planeswalkers",
        "Instants",
        "Sorceries",
        "Artifacts",
        "Enchantments",
        "Battles",
        "Lands",
        "Other",
    )

    private val COLOR_GROUP_ORDER_IT = listOf(
        "Bianco",
        "Blu",
        "Nero",
        "Rosso",
        "Verde",
        "Multicolore",
        "Incolore",
        "Terre",
    )

    private val COLOR_GROUP_ORDER_EN = listOf(
        "White",
        "Blue",
        "Black",
        "Red",
        "Green",
        "Multicolor",
        "Colorless",
        "Lands",
    )

    private val CMC_GROUP_ORDER_IT = listOf(
        "Costo 0",
        "Costo 1",
        "Costo 2",
        "Costo 3",
        "Costo 4",
        "Costo 5",
        "Costo 6",
        "Costo 7+",
        "Terre",
    )

    private val CMC_GROUP_ORDER_EN = listOf(
        "Cost 0",
        "Cost 1",
        "Cost 2",
        "Cost 3",
        "Cost 4",
        "Cost 5",
        "Cost 6",
        "Cost 7+",
        "Lands",
    )

    private val RARITY_GROUP_ORDER_IT = listOf(
        "Mitica",
        "Rara",
        "Non Comune",
        "Comune",
        "Speciale / Bonus",
    )

    private val RARITY_GROUP_ORDER_EN = listOf(
        "Mythic",
        "Rare",
        "Uncommon",
        "Common",
        "Special / Bonus",
    )

    private fun orderGroupKeys(
        keys: Set<String>,
        groupBy: CollectionGroupBy,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): List<String> {
        val preferred = when (groupBy) {
            CollectionGroupBy.TYPE -> if (lang == ResolvedAppLanguage.EN) TYPE_GROUP_ORDER_EN else TYPE_GROUP_ORDER_IT
            CollectionGroupBy.COLOR -> if (lang == ResolvedAppLanguage.EN) COLOR_GROUP_ORDER_EN else COLOR_GROUP_ORDER_IT
            CollectionGroupBy.MANA_VALUE -> if (lang == ResolvedAppLanguage.EN) CMC_GROUP_ORDER_EN else CMC_GROUP_ORDER_IT
            CollectionGroupBy.RARITY -> if (lang == ResolvedAppLanguage.EN) RARITY_GROUP_ORDER_EN else RARITY_GROUP_ORDER_IT
            CollectionGroupBy.SET, CollectionGroupBy.NONE -> emptyList()
        }
        return preferred.filter { it in keys } + keys.filter { it !in preferred }.sorted()
    }

    private fun frontFaceTypeLine(typeLine: String): String =
        typeLine.substringBefore(" // ")

    private fun isLand(typeLine: String): Boolean =
        frontFaceTypeLine(typeLine).contains("Land", ignoreCase = true)

    fun primaryTypeRank(typeLine: String): Int {
        val front = frontFaceTypeLine(typeLine)
        return when {
            front.contains("Land", ignoreCase = true) -> 7
            front.contains("Creature", ignoreCase = true) -> 0
            front.contains("Planeswalker", ignoreCase = true) -> 1
            front.contains("Instant", ignoreCase = true) -> 2
            front.contains("Sorcery", ignoreCase = true) -> 3
            front.contains("Artifact", ignoreCase = true) -> 4
            front.contains("Enchantment", ignoreCase = true) -> 5
            front.contains("Battle", ignoreCase = true) -> 6
            else -> 8
        }
    }

    fun primaryTypeLabelIt(typeLine: String): String =
        primaryTypeLabel(typeLine, ResolvedAppLanguage.IT)

    fun primaryTypeLabel(typeLine: String, lang: ResolvedAppLanguage = AppLocalization.current): String {
        val front = frontFaceTypeLine(typeLine)
        return when {
            front.contains("Land", ignoreCase = true) -> tr("Terre", "Lands", lang)
            front.contains("Creature", ignoreCase = true) -> tr("Creature", "Creatures", lang)
            front.contains("Planeswalker", ignoreCase = true) -> tr("Planeswalker", "Planeswalkers", lang)
            front.contains("Instant", ignoreCase = true) -> tr("Istantanei", "Instants", lang)
            front.contains("Sorcery", ignoreCase = true) -> tr("Stregonerie", "Sorceries", lang)
            front.contains("Artifact", ignoreCase = true) -> tr("Artefatti", "Artifacts", lang)
            front.contains("Enchantment", ignoreCase = true) -> tr("Incantesimi", "Enchantments", lang)
            front.contains("Battle", ignoreCase = true) -> tr("Battaglie", "Battles", lang)
            else -> tr("Altro", "Other", lang)
        }
    }

    /**
     * MTG canonical WUBRG sort rank:
     * 0..4: Monocolor W, U, B, R, G
     * 100..299: Multicolor ordered by number of colors (2-color, 3-color, 4-color, 5-color), then WUBRG mask
     * 400: Colorless non-land
     * 500+: Lands (ordered by color identity count then mask)
     */
    fun colorSortRank(colorsMask: Int, colorIdentityMask: Int, isLand: Boolean): Int {
        if (isLand) {
            val idCount = colorIdentityMask.countOneBits()
            return 500 + idCount * 32 + colorIdentityMask
        }
        val mask = colorsMask
        if (mask == 0) return 400
        val count = mask.countOneBits()
        if (count == 1) {
            return when {
                (mask and ManaColor.WHITE.bit) != 0 -> 0
                (mask and ManaColor.BLUE.bit) != 0 -> 1
                (mask and ManaColor.BLACK.bit) != 0 -> 2
                (mask and ManaColor.RED.bit) != 0 -> 3
                (mask and ManaColor.GREEN.bit) != 0 -> 4
                else -> 5
            }
        }
        return 100 + count * 32 + mask
    }

    fun colorGroupLabelIt(colorsMask: Int, colorIdentityMask: Int, isLand: Boolean): String =
        colorGroupLabel(colorsMask, colorIdentityMask, isLand, ResolvedAppLanguage.IT)

    fun colorGroupLabel(
        colorsMask: Int,
        colorIdentityMask: Int,
        isLand: Boolean,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): String {
        if (isLand) return tr("Terre", "Lands", lang)
        if (colorsMask == 0) return tr("Incolore", "Colorless", lang)
        if (colorsMask.countOneBits() > 1) return tr("Multicolore", "Multicolor", lang)
        return when {
            (colorsMask and ManaColor.WHITE.bit) != 0 -> ManaColor.WHITE.localizedLabel(lang)
            (colorsMask and ManaColor.BLUE.bit) != 0 -> ManaColor.BLUE.localizedLabel(lang)
            (colorsMask and ManaColor.BLACK.bit) != 0 -> ManaColor.BLACK.localizedLabel(lang)
            (colorsMask and ManaColor.RED.bit) != 0 -> ManaColor.RED.localizedLabel(lang)
            (colorsMask and ManaColor.GREEN.bit) != 0 -> ManaColor.GREEN.localizedLabel(lang)
            else -> tr("Incolore", "Colorless", lang)
        }
    }

    fun manaValueGroupLabelIt(cmc: Double, isLand: Boolean): String =
        manaValueGroupLabel(cmc, isLand, ResolvedAppLanguage.IT)

    fun manaValueGroupLabel(
        cmc: Double,
        isLand: Boolean,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): String {
        if (isLand) return tr("Terre", "Lands", lang)
        val rounded = cmc.toInt().coerceAtLeast(0)
        val prefix = tr("Costo", "Cost", lang)
        return if (rounded >= 7) "$prefix 7+" else "$prefix $rounded"
    }

    fun rarityRank(rarity: CardRarity): Int = when (rarity) {
        CardRarity.COMMON -> 0
        CardRarity.UNCOMMON -> 1
        CardRarity.RARE -> 2
        CardRarity.MYTHIC -> 3
        CardRarity.SPECIAL -> 4
        CardRarity.BONUS -> 5
    }

    fun rarityLabelIt(rarity: CardRarity): String =
        rarityLabel(rarity, ResolvedAppLanguage.IT)

    fun rarityLabel(rarity: CardRarity, lang: ResolvedAppLanguage = AppLocalization.current): String = when (rarity) {
        CardRarity.MYTHIC -> CardRarity.MYTHIC.localizedLabel(lang)
        CardRarity.RARE -> CardRarity.RARE.localizedLabel(lang)
        CardRarity.UNCOMMON -> CardRarity.UNCOMMON.localizedLabel(lang)
        CardRarity.COMMON -> CardRarity.COMMON.localizedLabel(lang)
        CardRarity.SPECIAL, CardRarity.BONUS -> tr("Speciale / Bonus", "Special / Bonus", lang)
    }

    fun parseCollectorNumberInt(collectorNumber: String): Int {
        val digits = collectorNumber.takeWhile { it.isDigit() }
        return digits.toIntOrNull()
            ?: collectorNumber.filter { it.isDigit() }.toIntOrNull()
            ?: Int.MAX_VALUE
    }
}
