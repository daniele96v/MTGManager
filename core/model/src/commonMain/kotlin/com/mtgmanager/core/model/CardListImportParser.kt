package com.mtgmanager.core.model

data class ParsedCardLine(
    val lineNumber: Int,
    val rawLine: String,
    val quantity: Int,
    val cardName: String,
    val setCode: String? = null,
    val collectorNumber: String? = null,
    val scryfallId: String? = null,
    val finish: CardFinish = CardFinish.NONFOIL,
    val condition: CardCondition = CardCondition.NEAR_MINT,
    val language: String = "en",
    val board: DeckBoard = DeckBoard.MAIN,
    val categoryTag: String? = null,
    val purchasePrice: Double? = null,
    val purchaseCurrency: Currency? = null,
)

data class CardListParseResult(
    val items: List<ParsedCardLine>,
    val skippedLines: List<String> = emptyList(),
    val detectedFormat: String = "TXT",
)

data class ResolvedImportItem(
    val parsed: ParsedCardLine,
    val scryfallId: String,
    val oracleId: String,
    val resolvedName: String,
    val resolvedSetCode: String,
    val resolvedCollectorNumber: String,
    val imageUriSmall: String?,
)

data class ImportResolutionReport(
    val fileName: String,
    val detectedFormat: String,
    val resolved: List<ResolvedImportItem>,
    val unresolved: List<ParsedCardLine>,
) {
    val totalResolvedCopies: Int
        get() = resolved.sumOf { it.parsed.quantity }
}

/**
 * Multiplatform parser for MTG TXT deck/collection lists (Arena, Moxfield, Archidekt, MTGO)
 * and standard CSV exports (standard collection CSV, Moxfield, Archidekt, Deckbox).
 */
object CardListImportParser {

    // Matches: "4 Lightning Bolt (LEA) 161 *F*" or "4x Lightning Bolt" or "SB: 2 Rest in Peace (RTR)"
    private val TXT_LINE_REGEX = Regex(
        """^(?:(SB|CMDR|COMMANDER)\s*:\s*)?(\d+)\s*[xX]?\s+(.+?)\s*$""",
        RegexOption.IGNORE_CASE,
    )
    private val SET_AND_COLLECTOR_REGEX = Regex("""\(([A-Za-z0-9]{2,6})\)(?:\s+([^\s]+))?\s*$""")
    private val TAG_REGEX = Regex("""\[([^\]]+)]|#([A-Za-z0-9_-]+)""")

    fun parse(content: String, fileName: String? = null): CardListParseResult {
        val cleanContent = content.removePrefix("\uFEFF")
        val nonEmptyLines = cleanContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmptyLines.isEmpty()) return CardListParseResult(emptyList())

        val looksLikeCsv = fileName?.endsWith(".csv", ignoreCase = true) == true ||
            isCsvHeader(nonEmptyLines.first())

        return if (looksLikeCsv) {
            parseCsv(cleanContent)
        } else {
            parseTxt(cleanContent)
        }
    }

    private fun isCsvHeader(firstLine: String): Boolean {
        val lower = firstLine.lowercase()
        return firstLine.contains(",") && (
            lower.contains("name") ||
                lower.contains("scryfall") ||
                lower.contains("quantity") ||
                lower.contains("count")
            )
    }

    fun parseTxt(content: String): CardListParseResult {
        val items = mutableListOf<ParsedCardLine>()
        val skipped = mutableListOf<String>()
        var currentBoard = DeckBoard.MAIN
        var seenCardsInCurrentBoard = false

        content.lines().forEachIndexed { index, raw ->
            val trimmed = raw.replace('\u00A0', ' ').trim()
            if (trimmed.isEmpty()) {
                // ManaBox (and similar exporters) put a blank line after // COMMANDER (or // COMPANION)
                // with no explicit Mainboard header before the rest of the deck.
                if (seenCardsInCurrentBoard && (currentBoard == DeckBoard.COMMANDER || currentBoard == DeckBoard.COMPANION)) {
                    currentBoard = DeckBoard.MAIN
                    seenCardsInCurrentBoard = false
                }
                return@forEachIndexed
            }

            // Section headers (e.g. "Commander", "Sideboard:", "// COMMANDER", "Maybeboard")
            val headerBoard = detectSectionHeader(trimmed)
            if (headerBoard != null) {
                currentBoard = headerBoard
                seenCardsInCurrentBoard = false
                return@forEachIndexed
            }

            // Skip pure comments
            if (trimmed.startsWith("//") || trimmed.startsWith("#")) {
                return@forEachIndexed
            }

            val match = TXT_LINE_REGEX.matchEntire(trimmed)
            if (match == null) {
                // Allow bare card name without quantity (defaults to 1) if it doesn't look like noise
                if (trimmed.length >= 2 && trimmed.any { it.isLetter() } && !trimmed.endsWith(":")) {
                    val parsed = parseCardRemainder(
                        lineNumber = index + 1,
                        rawLine = raw,
                        quantity = 1,
                        remainder = trimmed,
                        board = currentBoard,
                    )
                    items += parsed
                    if (parsed.board == currentBoard) seenCardsInCurrentBoard = true
                } else {
                    skipped += trimmed
                }
                return@forEachIndexed
            }

            val inlinePrefix = match.groupValues[1].uppercase()
            val qty = match.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
            val remainder = match.groupValues[3]

            val board = when (inlinePrefix) {
                "SB" -> DeckBoard.SIDEBOARD
                "CMDR", "COMMANDER" -> DeckBoard.COMMANDER
                else -> currentBoard
            }

            val parsed = parseCardRemainder(
                lineNumber = index + 1,
                rawLine = raw,
                quantity = qty,
                remainder = remainder,
                board = board,
            )
            items += parsed
            if (parsed.board == currentBoard) seenCardsInCurrentBoard = true
        }

        return CardListParseResult(
            items = items,
            skippedLines = skipped,
            detectedFormat = "TXT",
        )
    }

    private fun parseCardRemainder(
        lineNumber: Int,
        rawLine: String,
        quantity: Int,
        remainder: String,
        board: DeckBoard,
    ): ParsedCardLine {
        var working = remainder.trim()

        // Detect finish markers (*F*, *E*, [Foil], (Foil), *CMDR*)
        var finish = CardFinish.NONFOIL
        var effectiveBoard = board
        if (working.contains("*CMDR*", ignoreCase = true)) {
            effectiveBoard = DeckBoard.COMMANDER
            working = working.replace("*CMDR*", "", ignoreCase = true)
        }
        when {
            working.contains("*E*", ignoreCase = true) || working.contains("[Etched]", ignoreCase = true) -> {
                finish = CardFinish.ETCHED
                working = working.replace("*E*", "", ignoreCase = true).replace("[Etched]", "", ignoreCase = true)
            }

            working.contains("*F*", ignoreCase = true) || working.contains("[Foil]", ignoreCase = true) -> {
                finish = CardFinish.FOIL
                working = working.replace("*F*", "", ignoreCase = true).replace("[Foil]", "", ignoreCase = true)
            }
        }

        // Extract optional category tag ([Ramp] or #Ramp)
        var categoryTag: String? = null
        val tagMatch = TAG_REGEX.find(working)
        if (tagMatch != null) {
            categoryTag = (tagMatch.groupValues[1].ifBlank { tagMatch.groupValues[2] }).trim().takeIf { it.isNotEmpty() }
            working = working.replace(tagMatch.value, " ")
        }

        // Extract optional (SET) and collector number
        var setCode: String? = null
        var collectorNumber: String? = null
        val setMatch = SET_AND_COLLECTOR_REGEX.find(working)
        if (setMatch != null) {
            setCode = setMatch.groupValues[1].lowercase()
            collectorNumber = setMatch.groupValues[2].trim().takeIf { it.isNotEmpty() }
            working = working.substring(0, setMatch.range.first).trim()
        }

        val cleanName = working
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(',')

        return ParsedCardLine(
            lineNumber = lineNumber,
            rawLine = rawLine,
            quantity = quantity,
            cardName = cleanName,
            setCode = setCode,
            collectorNumber = collectorNumber,
            finish = finish,
            board = effectiveBoard,
            categoryTag = categoryTag,
        )
    }

    private fun detectSectionHeader(line: String): DeckBoard? {
        val cleaned = line
            .removePrefix("//")
            .removePrefix("#")
            .trim()
            .trimEnd(':')
            .lowercase()

        return when (cleaned) {
            "commander", "comandante", "commanders", "cmdr" -> DeckBoard.COMMANDER
            "companion", "compagno" -> DeckBoard.COMPANION
            "deck", "main", "mainboard", "maindeck", "main deck", "mazzo", "mazzo principale" -> DeckBoard.MAIN
            "sideboard", "side", "side board" -> DeckBoard.SIDEBOARD
            "maybeboard", "maybe", "maybe board", "considering" -> DeckBoard.MAYBEBOARD
            else -> null
        }
    }

    fun parseCsv(content: String): CardListParseResult {
        val lines = content.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return CardListParseResult(emptyList(), detectedFormat = "CSV")

        val headers = splitCsvLine(lines.first()).map { it.trim().lowercase() }
        fun colIdx(vararg candidates: String): Int =
            candidates.firstNotNullOfOrNull { c -> headers.indexOf(c).takeIf { it >= 0 } } ?: -1

        val nameIdx = colIdx("name", "card name", "card")
        val qtyIdx = colIdx("quantity", "count", "qty", "tradelist count")
        val setIdx = colIdx("set code", "set", "edition", "edition code")
        val collectorIdx = colIdx("collector number", "card number", "number")
        val scryfallIdx = colIdx("scryfall id", "scryfall_id", "scryfallid")
        val foilIdx = colIdx("foil", "finish", "printing")
        val condIdx = colIdx("condition")
        val langIdx = colIdx("language", "lang")
        val boardIdx = colIdx("board", "section")
        val priceIdx = colIdx("purchase price", "price")
        val currencyIdx = colIdx("purchase price currency", "currency")

        val items = mutableListOf<ParsedCardLine>()
        val skipped = mutableListOf<String>()

        lines.drop(1).forEachIndexed { idx, rawLine ->
            val cols = splitCsvLine(rawLine)
            fun get(i: Int): String? = if (i in cols.indices) cols[i].trim().takeIf { it.isNotEmpty() } else null

            val name = get(nameIdx)
            val scryfallId = get(scryfallIdx)
            if (name == null && scryfallId == null) {
                skipped += rawLine
                return@forEachIndexed
            }

            val qty = get(qtyIdx)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val finish = parseFinish(get(foilIdx))
            val condition = parseCondition(get(condIdx))
            val language = get(langIdx)?.lowercase()?.take(2) ?: "en"
            val board = get(boardIdx)?.let { detectSectionHeader(it) } ?: DeckBoard.MAIN
            val purchasePrice = get(priceIdx)?.replace(",", ".")?.toDoubleOrNull()
            val purchaseCurrency = get(currencyIdx)?.let(Currency::fromCode)

            items += ParsedCardLine(
                lineNumber = idx + 2,
                rawLine = rawLine,
                quantity = qty,
                cardName = name.orEmpty(),
                setCode = get(setIdx)?.lowercase(),
                collectorNumber = get(collectorIdx),
                scryfallId = scryfallId,
                finish = finish,
                condition = condition,
                language = language,
                board = board,
                purchasePrice = purchasePrice,
                purchaseCurrency = purchaseCurrency,
            )
        }

        return CardListParseResult(
            items = items,
            skippedLines = skipped,
            detectedFormat = "CSV",
        )
    }

    private fun parseFinish(raw: String?): CardFinish {
        val v = raw?.trim()?.lowercase() ?: return CardFinish.NONFOIL
        return when {
            v.contains("etched") -> CardFinish.ETCHED
            v == "foil" || v == "true" || v == "yes" || v == "1" -> CardFinish.FOIL
            else -> CardFinish.NONFOIL
        }
    }

    private fun parseCondition(raw: String?): CardCondition {
        val v = raw?.trim()?.lowercase() ?: return CardCondition.NEAR_MINT
        return when {
            v == "m" || v == "mint" -> CardCondition.MINT
            v == "nm" || v.contains("near") -> CardCondition.NEAR_MINT
            v == "ex" || v.contains("excellent") -> CardCondition.EXCELLENT
            v == "gd" || v == "good" -> CardCondition.GOOD
            v == "lp" || v.contains("light") -> CardCondition.LIGHT_PLAYED
            v == "pl" || v == "mp" || v == "hp" || v.contains("played") -> CardCondition.PLAYED
            v == "po" || v == "dmg" || v.contains("poor") || v.contains("damaged") -> CardCondition.POOR
            else -> CardCondition.NEAR_MINT
        }
    }

    /** RFC 4180 compliant CSV line splitter supporting quoted commas and escaped double quotes. */
    fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }

                ch == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }

                else -> current.append(ch)
            }
            i++
        }
        result += current.toString()
        return result
    }
}

object CardListExporter {
    private val MANABOX_BOARD_ORDER = listOf(
        DeckBoard.COMMANDER,
        DeckBoard.MAIN,
        DeckBoard.SIDEBOARD,
        DeckBoard.MAYBEBOARD,
        DeckBoard.COMPANION,
    )

    fun exportDeckToTxt(cards: List<DeckCardView>): String = buildString {
        MANABOX_BOARD_ORDER.forEach { board ->
            val group = cards
                .filter { it.entry.board == board && it.entry.totalQuantity > 0 }
                .sortedBy { it.cardName.lowercase() }
            if (group.isEmpty()) return@forEach
            if (isNotEmpty()) appendLine()
            val header = when (board) {
                DeckBoard.COMMANDER -> "// COMMANDER"
                DeckBoard.MAIN -> null
                DeckBoard.SIDEBOARD -> "// SIDEBOARD"
                DeckBoard.MAYBEBOARD -> "// MAYBEBOARD"
                DeckBoard.COMPANION -> "// COMPANION"
            }
            if (header != null) {
                appendLine(header)
            }
            group.forEach { c ->
                val qty = c.entry.totalQuantity.coerceAtLeast(1)
                val setUpper = c.setCode.trim().uppercase()
                val collector = c.collectorNumber.trim()
                val finishTag = when (c.entry.finish) {
                    CardFinish.FOIL -> " *F*"
                    CardFinish.ETCHED -> " *E*"
                    CardFinish.NONFOIL -> ""
                }
                val line = when {
                    setUpper.isNotEmpty() && collector.isNotEmpty() -> "$qty ${c.cardName} ($setUpper) $collector$finishTag"
                    setUpper.isNotEmpty() -> "$qty ${c.cardName} ($setUpper)$finishTag"
                    else -> "$qty ${c.cardName}$finishTag"
                }
                appendLine(line)
            }
        }
    }

    fun exportBinderToStandardCsv(entries: List<CollectionEntryView>): String = buildString {
        appendLine("Name,Set code,Set name,Collector number,Foil,Rarity,Quantity,Scryfall ID,Purchase price,Purchase price currency,Condition,Language")
        entries.forEach { item ->
            val e = item.entry
            val foil = when (e.finish) {
                CardFinish.NONFOIL -> "normal"
                CardFinish.FOIL -> "foil"
                CardFinish.ETCHED -> "etched"
            }
            appendLine(
                listOf(
                    csvEscape(item.cardName),
                    csvEscape(item.setCode),
                    csvEscape(item.setName),
                    csvEscape(item.collectorNumber),
                    foil,
                    item.rarity.dbKey,
                    e.quantity.toString(),
                    e.scryfallId,
                    e.purchasePrice?.toString().orEmpty(),
                    e.purchaseCurrency?.code.orEmpty(),
                    e.condition.code,
                    e.language,
                ).joinToString(","),
            )
        }
    }

    private fun csvEscape(value: String): String =
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
