package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

/**
 * ManaBox-inspired card sorting options shared across Collection binders and Decks.
 * All comparators use deterministic tie-breakers (`cardName`, `entry.id`) and use `createdAt`
 * (never `updatedAt`) for Date Added so incrementing/decrementing quantity never jumps cards around.
 */
@Serializable
enum class CardSortOption(
    val labelIt: String,
    val shortLabelIt: String,
    val defaultAscending: Boolean,
) {
    DATE_ADDED("Data aggiunta", "Aggiunta", defaultAscending = false),
    NAME("Nome (A–Z)", "Nome", defaultAscending = true),
    PRICE("Prezzo", "Prezzo", defaultAscending = false),
    MANA_VALUE("Costo di Mana (CMC)", "CMC", defaultAscending = true),
    COLOR("Colore (WUBRG)", "Colore", defaultAscending = true),
    TYPE("Tipo Carta", "Tipo", defaultAscending = true),
    RARITY("Rarità", "Rarità", defaultAscending = false),
    SET_AND_NUMBER("Espansione & Numero", "Set #", defaultAscending = true),
    QUANTITY("Quantità", "Qtà", defaultAscending = false),
}

@Serializable
enum class CollectionGroupBy(val labelIt: String) {
    NONE("Nessuno"),
    TYPE("Tipo Carta"),
    COLOR("Colore"),
    MANA_VALUE("Costo di Mana"),
    SET("Espansione"),
    RARITY("Rarità"),
}

@Serializable
enum class DeckGroupByOption(val labelIt: String) {
    TYPE("Tipo Carta"),
    MANA_VALUE("Costo di Mana"),
    COLOR("Colore"),
    RARITY("Rarità"),
    BOARD("Sezione"),
    NONE("Nessuno"),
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
    ): List<Pair<String, List<CollectionEntryView>>> {
        if (groupBy == CollectionGroupBy.NONE) {
            return listOf("" to sortCollectionEntries(entries, sortBy, ascending))
        }

        val grouped: Map<String, List<CollectionEntryView>> = entries.groupBy { item ->
            when (groupBy) {
                CollectionGroupBy.NONE -> ""
                CollectionGroupBy.TYPE -> primaryTypeLabelIt(item.typeLine)
                CollectionGroupBy.COLOR -> colorGroupLabelIt(item.colorsMask, item.colorIdentityMask, isLand(item.typeLine))
                CollectionGroupBy.MANA_VALUE -> manaValueGroupLabelIt(item.cmc, isLand(item.typeLine))
                CollectionGroupBy.SET -> if (item.setName.isNotBlank()) "${item.setName} (${item.setCode})" else item.setCode
                CollectionGroupBy.RARITY -> rarityLabelIt(item.rarity)
            }
        }

        val orderedKeys = orderGroupKeys(grouped.keys, groupBy)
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
    ): List<Pair<String, List<DeckCardView>>> {
        if (groupBy == DeckGroupByOption.NONE) {
            // Keep Commander(s) at the top even in flat view, then apply chosen sort
            val commanders = sortDeckCards(cards.filter { it.entry.board == DeckBoard.COMMANDER }, sortBy, ascending)
            val rest = sortDeckCards(cards.filter { it.entry.board != DeckBoard.COMMANDER }, sortBy, ascending)
            val combined = commanders + rest
            return if (combined.isEmpty()) emptyList() else listOf("Tutte le carte" to combined)
        }

        if (groupBy == DeckGroupByOption.BOARD) {
            return DeckBoard.entries
                .map { board -> board.labelIt to sortDeckCards(cards.filter { it.entry.board == board }, sortBy, ascending) }
                .filter { (_, list) -> list.isNotEmpty() }
        }

        val grouped = cards.groupBy { card ->
            when (card.entry.board) {
                DeckBoard.COMMANDER -> "Comandante"
                DeckBoard.SIDEBOARD -> "Sideboard"
                DeckBoard.MAYBEBOARD -> "Maybeboard"
                else -> when (groupBy) {
                    DeckGroupByOption.TYPE -> primaryTypeLabelIt(card.typeLine)
                    DeckGroupByOption.MANA_VALUE -> manaValueGroupLabelIt(card.cmc, card.isLand)
                    DeckGroupByOption.COLOR -> colorGroupLabelIt(card.colorsMask, card.colorIdentityMask, card.isLand)
                    DeckGroupByOption.RARITY -> rarityLabelIt(card.rarity)
                    DeckGroupByOption.BOARD, DeckGroupByOption.NONE -> card.entry.board.labelIt
                }
            }
        }

        val innerOrder = when (groupBy) {
            DeckGroupByOption.TYPE -> TYPE_GROUP_ORDER
            DeckGroupByOption.MANA_VALUE -> CMC_GROUP_ORDER
            DeckGroupByOption.COLOR -> COLOR_GROUP_ORDER
            DeckGroupByOption.RARITY -> RARITY_GROUP_ORDER
            else -> emptyList()
        }
        val fullOrder = listOf("Comandante") + innerOrder + listOf("Sideboard", "Maybeboard")
        val remaining = grouped.keys.filter { it !in fullOrder }.sorted()

        return (fullOrder + remaining).mapNotNull { key ->
            val list = grouped[key] ?: return@mapNotNull null
            if (list.isEmpty()) null else key to sortDeckCards(list, sortBy, ascending)
        }
    }

    // =========================================================================
    // Shared MTG Ranking Helpers (ManaBox WUBRG / Type / Rarity / Collector #)
    // =========================================================================

    private val TYPE_GROUP_ORDER = listOf(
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

    private val COLOR_GROUP_ORDER = listOf(
        "Bianco",
        "Blu",
        "Nero",
        "Rosso",
        "Verde",
        "Multicolore",
        "Incolore",
        "Terre",
    )

    private val CMC_GROUP_ORDER = listOf(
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

    private val RARITY_GROUP_ORDER = listOf(
        "Mitica",
        "Rara",
        "Non Comune",
        "Comune",
        "Speciale / Bonus",
    )

    private fun orderGroupKeys(keys: Set<String>, groupBy: CollectionGroupBy): List<String> {
        val preferred = when (groupBy) {
            CollectionGroupBy.TYPE -> TYPE_GROUP_ORDER
            CollectionGroupBy.COLOR -> COLOR_GROUP_ORDER
            CollectionGroupBy.MANA_VALUE -> CMC_GROUP_ORDER
            CollectionGroupBy.RARITY -> RARITY_GROUP_ORDER
            CollectionGroupBy.SET, CollectionGroupBy.NONE -> emptyList()
        }
        return preferred.filter { it in keys } + keys.filter { it !in preferred }.sorted()
    }

    private fun isLand(typeLine: String): Boolean =
        typeLine.contains("Land", ignoreCase = true)

    fun primaryTypeRank(typeLine: String): Int = when {
        typeLine.contains("Creature", ignoreCase = true) -> 0
        typeLine.contains("Planeswalker", ignoreCase = true) -> 1
        typeLine.contains("Instant", ignoreCase = true) -> 2
        typeLine.contains("Sorcery", ignoreCase = true) -> 3
        typeLine.contains("Artifact", ignoreCase = true) -> 4
        typeLine.contains("Enchantment", ignoreCase = true) -> 5
        typeLine.contains("Battle", ignoreCase = true) -> 6
        typeLine.contains("Land", ignoreCase = true) -> 7
        else -> 8
    }

    fun primaryTypeLabelIt(typeLine: String): String = when {
        typeLine.contains("Creature", ignoreCase = true) -> "Creature"
        typeLine.contains("Planeswalker", ignoreCase = true) -> "Planeswalker"
        typeLine.contains("Instant", ignoreCase = true) -> "Istantanei"
        typeLine.contains("Sorcery", ignoreCase = true) -> "Stregonerie"
        typeLine.contains("Artifact", ignoreCase = true) -> "Artefatti"
        typeLine.contains("Enchantment", ignoreCase = true) -> "Incantesimi"
        typeLine.contains("Battle", ignoreCase = true) -> "Battaglie"
        typeLine.contains("Land", ignoreCase = true) -> "Terre"
        else -> "Altro"
    }

    /**
     * ManaBox / MTG canonical WUBRG sort rank:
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

    fun colorGroupLabelIt(colorsMask: Int, colorIdentityMask: Int, isLand: Boolean): String {
        if (isLand) return "Terre"
        if (colorsMask == 0) return "Incolore"
        if (colorsMask.countOneBits() > 1) return "Multicolore"
        return when {
            (colorsMask and ManaColor.WHITE.bit) != 0 -> "Bianco"
            (colorsMask and ManaColor.BLUE.bit) != 0 -> "Blu"
            (colorsMask and ManaColor.BLACK.bit) != 0 -> "Nero"
            (colorsMask and ManaColor.RED.bit) != 0 -> "Rosso"
            (colorsMask and ManaColor.GREEN.bit) != 0 -> "Verde"
            else -> "Incolore"
        }
    }

    fun manaValueGroupLabelIt(cmc: Double, isLand: Boolean): String {
        if (isLand) return "Terre"
        val rounded = cmc.toInt().coerceAtLeast(0)
        return if (rounded >= 7) "Costo 7+" else "Costo $rounded"
    }

    fun rarityRank(rarity: CardRarity): Int = when (rarity) {
        CardRarity.COMMON -> 0
        CardRarity.UNCOMMON -> 1
        CardRarity.RARE -> 2
        CardRarity.MYTHIC -> 3
        CardRarity.SPECIAL -> 4
        CardRarity.BONUS -> 5
    }

    fun rarityLabelIt(rarity: CardRarity): String = when (rarity) {
        CardRarity.MYTHIC -> "Mitica"
        CardRarity.RARE -> "Rara"
        CardRarity.UNCOMMON -> "Non Comune"
        CardRarity.COMMON -> "Comune"
        CardRarity.SPECIAL, CardRarity.BONUS -> "Speciale / Bonus"
    }

    fun parseCollectorNumberInt(collectorNumber: String): Int {
        val digits = collectorNumber.takeWhile { it.isDigit() }
        return digits.toIntOrNull()
            ?: collectorNumber.filter { it.isDigit() }.toIntOrNull()
            ?: Int.MAX_VALUE
    }
}
