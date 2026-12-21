package com.mtgmanager.core.model

enum class DesktopDragMode {
    NONE,
    FILE_IMPORT,
    WEB_CARD,
}

data class WebCardDropPayload(
    val rawHtml: String? = null,
    val rawText: String? = null,
    val rawUriList: String? = null,
)

data class ParsedWebCardDrop(
    val scryfallId: String? = null,
    val setCode: String? = null,
    val collectorNumber: String? = null,
    val cardName: String? = null,
    val edhrecSlug: String? = null,
    val sourceUrl: String? = null,
    val sourceLabel: String? = null,
) {
    val hasAnyIdentifier: Boolean
        get() = !scryfallId.isNullOrBlank() ||
            (!setCode.isNullOrBlank() && !collectorNumber.isNullOrBlank()) ||
            !cardName.isNullOrBlank() ||
            !edhrecSlug.isNullOrBlank()
}

data class ResolvedWebCard(
    val scryfallId: String,
    val oracleId: String,
    val name: String,
    val setCode: String,
    val collectorNumber: String,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val availableFinishesMask: Int,
)

data class PendingWebCardDropDestination(
    val card: ResolvedWebCard,
    val sourceLabel: String?,
    val defaultToCollection: Boolean,
)

object WebCardDropZoneResolver {
    const val MAIN_ZONE_HEIGHT_FRACTION: Float = 0.72f

    fun resolveDeckDropBoard(
        normX: Float,
        normY: Float,
        supportsCommander: Boolean,
    ): DeckBoard {
        val x = normX.coerceIn(0f, 1f)
        val y = normY.coerceIn(0f, 1f)
        if (y < MAIN_ZONE_HEIGHT_FRACTION) {
            return DeckBoard.MAIN
        }
        return if (supportsCommander) {
            when {
                x < 1f / 3f -> DeckBoard.MAYBEBOARD
                x < 2f / 3f -> DeckBoard.SIDEBOARD
                else -> DeckBoard.COMMANDER
            }
        } else {
            if (x < 0.5f) DeckBoard.MAYBEBOARD else DeckBoard.SIDEBOARD
        }
    }
}

object WebCardDropParser {
    private val fullDeckUrlRegex = Regex(
        """(?:archidekt\.com/decks/\d+|moxfield\.com/decks/[A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val scryfallUuidFromUrlRegex = Regex(
        """(?:cards\.scryfall\.io|c\d+\.scryfall\.com|img\.scryfall\.com|api\.scryfall\.com/cards|archidekt\.com/cards)[^"'\s<>]*?([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})""",
        RegexOption.IGNORE_CASE,
    )

    private val scryfallCardPageRegex = Regex(
        """scryfall\.com/card/([a-z0-9]{2,6})/([a-z0-9★†-]+)(?:/(?:[a-z]{2}/)?([a-z0-9-]+))?""",
        RegexOption.IGNORE_CASE,
    )

    private val edhrecCardUrlRegex = Regex(
        """edhrec\.com/(cards|commanders)/([a-z0-9-]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val cardmarketCardUrlRegex = Regex(
        """cardmarket\.com/[^"'\s<>]*/Cards/([^/?#"'<>]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val mtggoldfishCardUrlRegex = Regex(
        """mtggoldfish\.com/(?:price/[^/"'<>]+|cards)/([^/?#"'<>]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val gathererCardUrlRegex = Regex(
        """gatherer\.wizards\.com/[^"'\s<>]*[?&]name=([^&#"'<>]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val moxfieldCardUrlRegex = Regex(
        """moxfield\.com/cards/[A-Za-z0-9_]+-([a-z0-9-]+)""",
        RegexOption.IGNORE_CASE,
    )

    private val imgAltRegex = Regex(
        """<img\b[^>]*?\balt\s*=\s*(?:"([^"]+)"|'([^']+)')""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val imgTitleRegex = Regex(
        """<img\b[^>]*?\btitle\s*=\s*(?:"([^"]+)"|'([^']+)')""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val anchorTitleRegex = Regex(
        """<a\b[^>]*?\btitle\s*=\s*(?:"([^"]+)"|'([^']+)')""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val anchorTextRegex = Regex(
        """<a\b[^>]*>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val httpUrlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val priceLikeRegex = Regex("""^[$€£¥]?\s*\d+(?:[.,]\d+)?(?:\s*(?:EUR|USD|TIX|€|\$|£))?$""", RegexOption.IGNORE_CASE)
    private val leadingQtyRegex = Regex("""^\d+\s*[xX×]?\s+""")
    private val trailingSetCollectorRegex = Regex("""\s*\(([A-Za-z0-9]{2,6})\)\s*([A-Za-z0-9★†-]+)\s*$""")
    private val trailingCardmarketVariantRegex = Regex("""-V-\d+$""", RegexOption.IGNORE_CASE)
    private val trailingSetParenRegex = Regex("""\s*\([A-Z0-9]{2,6}\)\s*$""")
    private val numericDecEntityRegex = Regex("""&#(\d+);""")
    private val numericHexEntityRegex = Regex("""&#[xX]([0-9a-fA-F]+);""")

    private val genericNames = setOf(
        "card",
        "cards",
        "image",
        "img",
        "card image",
        "logo",
        "icon",
        "edhrec",
        "scryfall",
        "archidekt",
        "moxfield",
        "cardmarket",
        "mtggoldfish",
        "gatherer",
        "front",
        "back",
        "artwork",
        "art",
        "price",
        "buy",
        "view",
        "details",
    )

    private val namedHtmlEntities = mapOf(
        "amp" to "&",
        "apos" to "'",
        "quot" to "\"",
        "lt" to "<",
        "gt" to ">",
        "nbsp" to " ",
        "ucirc" to "û",
        "uacute" to "ú",
        "ugrave" to "ù",
        "uuml" to "ü",
        "aacute" to "á",
        "agrave" to "à",
        "acirc" to "â",
        "auml" to "ä",
        "aelig" to "æ",
        "eacute" to "é",
        "egrave" to "è",
        "ecirc" to "ê",
        "euml" to "ë",
        "iacute" to "í",
        "igrave" to "ì",
        "icirc" to "î",
        "iuml" to "ï",
        "oacute" to "ó",
        "ograve" to "ò",
        "ocirc" to "ô",
        "ouml" to "ö",
        "ntilde" to "ñ",
        "ccedil" to "ç",
        "Ucirc" to "Û",
        "Uacute" to "Ú",
        "Ugrave" to "Ù",
        "Uuml" to "Ü",
        "Aacute" to "Á",
        "Agrave" to "À",
        "Acirc" to "Â",
        "Auml" to "Ä",
        "AElig" to "Æ",
        "Eacute" to "É",
        "Egrave" to "È",
        "Ecirc" to "Ê",
        "Euml" to "Ë",
        "Iacute" to "Í",
        "Igrave" to "Ì",
        "Icirc" to "Î",
        "Iuml" to "Ï",
        "Oacute" to "Ó",
        "Ograve" to "Ò",
        "Ocirc" to "Ô",
        "Ouml" to "Ö",
        "Ntilde" to "Ñ",
        "Ccedil" to "Ç",
        "mdash" to "—",
        "ndash" to "–",
        "rsquo" to "’",
        "lsquo" to "‘",
        "rdquo" to "”",
        "ldquo" to "“",
    )

    fun parse(payload: WebCardDropPayload): ParsedWebCardDrop? {
        val html = payload.rawHtml?.takeIf { it.isNotBlank() }
        val uriList = payload.rawUriList?.takeIf { it.isNotBlank() }
        val text = payload.rawText?.takeIf { it.isNotBlank() }

        val combined = listOfNotNull(html, uriList, text).joinToString("\n")
        if (combined.isBlank()) return null

        var scryfallId: String? = null
        var setCode: String? = null
        var collectorNumber: String? = null
        var cardName: String? = null
        var edhrecSlug: String? = null
        var sourceUrl: String? = null
        var sourceLabel: String? = null

        // 1. Scryfall UUID (highest priority for exact printing)
        scryfallUuidFromUrlRegex.find(combined)?.let { match ->
            scryfallId = match.groupValues[1].lowercase()
            if (sourceUrl == null) {
                sourceUrl = extractContainingUrl(combined, match.range.first)
            }
            if (sourceLabel == null) {
                val urlCtx = match.value.lowercase()
                sourceLabel = if (urlCtx.contains("archidekt")) "Archidekt" else "Scryfall"
            }
        }

        // 2. Scryfall card page URL -> (setCode, collectorNumber) + optional slug
        scryfallCardPageRegex.find(combined)?.let { match ->
            setCode = match.groupValues[1].lowercase()
            collectorNumber = match.groupValues[2].trim()
            val maybeSlug = match.groupValues.getOrNull(3)?.trim()?.lowercase()
            if (!maybeSlug.isNullOrBlank() && edhrecSlug == null) {
                edhrecSlug = maybeSlug
            }
            if (sourceUrl == null) {
                sourceUrl = extractContainingUrl(combined, match.range.first)
            }
            if (sourceLabel == null) {
                sourceLabel = "Scryfall"
            }
        }

        // 3. Full deck URLs (Archidekt / Moxfield decks) without a Scryfall card UUID -> defer to deck URL import
        if (scryfallId == null && setCode == null && fullDeckUrlRegex.containsMatchIn(combined)) {
            return null
        }

        // 4. EDHREC card / commander URL (highest priority source label when present)
        edhrecCardUrlRegex.find(combined)?.let { match ->
            val slug = match.groupValues[2].trim().lowercase()
            if (slug.isNotBlank()) {
                edhrecSlug = slug
                sourceLabel = "EDHREC"
                if (sourceUrl == null) {
                    sourceUrl = extractContainingUrl(combined, match.range.first)
                }
            }
        }

        // 5. Other MTG sites
        if (cardName == null && edhrecSlug == null) {
            cardmarketCardUrlRegex.find(combined)?.let { match ->
                val raw = urlDecode(match.groupValues[1])
                    .replace(trailingCardmarketVariantRegex, "")
                    .replace('-', ' ')
                    .trim()
                cleanCardNameCandidate(raw)?.let {
                    cardName = it
                    sourceLabel = sourceLabel ?: "Cardmarket"
                    sourceUrl = sourceUrl ?: extractContainingUrl(combined, match.range.first)
                }
            }
        }

        if (cardName == null && edhrecSlug == null) {
            mtggoldfishCardUrlRegex.find(combined)?.let { match ->
                val raw = urlDecode(match.groupValues[1])
                    .replace('+', ' ')
                    .replace('-', ' ')
                    .trim()
                cleanCardNameCandidate(raw)?.let {
                    cardName = it
                    sourceLabel = sourceLabel ?: "MTGGoldfish"
                    sourceUrl = sourceUrl ?: extractContainingUrl(combined, match.range.first)
                }
            }
        }

        if (cardName == null && edhrecSlug == null) {
            gathererCardUrlRegex.find(combined)?.let { match ->
                val raw = urlDecode(match.groupValues[1]).replace('+', ' ').trim()
                cleanCardNameCandidate(raw)?.let {
                    cardName = it
                    sourceLabel = sourceLabel ?: "Gatherer"
                    sourceUrl = sourceUrl ?: extractContainingUrl(combined, match.range.first)
                }
            }
        }

        if (edhrecSlug == null) {
            moxfieldCardUrlRegex.find(combined)?.let { match ->
                val slug = match.groupValues[1].trim().lowercase()
                if (slug.isNotBlank()) {
                    edhrecSlug = slug
                    sourceLabel = sourceLabel ?: "Moxfield"
                    sourceUrl = sourceUrl ?: extractContainingUrl(combined, match.range.first)
                }
            }
        }

        // 6. HTML metadata (<img alt>, <img title>, <a title>, <a>text</a>)
        if (html != null && cardName == null) {
            val htmlCandidates = sequence {
                imgAltRegex.findAll(html).forEach { m ->
                    yield(m.groupValues[1].ifEmpty { m.groupValues[2] })
                }
                imgTitleRegex.findAll(html).forEach { m ->
                    yield(m.groupValues[1].ifEmpty { m.groupValues[2] })
                }
                anchorTitleRegex.findAll(html).forEach { m ->
                    yield(m.groupValues[1].ifEmpty { m.groupValues[2] })
                }
                anchorTextRegex.findAll(html).forEach { m ->
                    val stripped = m.groupValues[1].replace(htmlTagRegex, " ")
                    yield(stripped)
                }
            }
            for (rawCandidate in htmlCandidates) {
                val cleaned = cleanCardNameCandidate(decodeHtmlEntities(rawCandidate))
                if (cleaned != null) {
                    cardName = cleaned
                    break
                }
            }
        }

        // 7. Plain single-line text fallback (e.g., dragged card title text)
        if (text != null && !text.contains('\n')) {
            val trimmed = text.trim()
            val isUrl = trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            if (!isUrl && trimmed.length <= 100) {
                var candidate = trimmed.replace(leadingQtyRegex, "").trim()
                val setMatch = trailingSetCollectorRegex.find(candidate)
                if (setMatch != null) {
                    if (setCode == null) setCode = setMatch.groupValues[1].lowercase()
                    if (collectorNumber == null) collectorNumber = setMatch.groupValues[2].trim()
                    candidate = candidate.removeRange(setMatch.range).trim()
                }
                if (cardName == null) {
                    cleanCardNameCandidate(candidate)?.let {
                        cardName = it
                        if (sourceLabel == null) sourceLabel = "Web"
                    }
                }
            }
        }

        val parsed = ParsedWebCardDrop(
            scryfallId = scryfallId,
            setCode = setCode,
            collectorNumber = collectorNumber,
            cardName = cardName,
            edhrecSlug = edhrecSlug,
            sourceUrl = sourceUrl,
            sourceLabel = sourceLabel,
        )
        return parsed.takeIf { it.hasAnyIdentifier }
    }

    fun matchesEdhrecSlug(cardName: String, slug: String): Boolean {
        val normSlug = slug.trim().lowercase()
        if (normSlug.isEmpty()) return false
        if (DeckRoleAnalyzer.toEdhrecSlug(cardName) == normSlug) return true
        val mergedFaces = cardName.replace(" // ", " ")
        return DeckRoleAnalyzer.toEdhrecSlug(mergedFaces) == normSlug
    }

    private fun cleanCardNameCandidate(raw: String): String? {
        var s = raw
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        if (s.isEmpty() || s.length > 120) return null
        if (s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)) return null

        // Strip common site prefixes/suffixes
        if (s.startsWith("Image of ", ignoreCase = true)) {
            s = s.substring(9).trim()
        }
        val siteSuffixes = listOf(
            " - EDHREC",
            " | EDHREC",
            " - Scryfall",
            " | Scryfall",
            " - Archidekt",
            " | Archidekt",
            " - Moxfield",
            " | Moxfield",
            " card image",
            " (Card Image)",
        )
        for (suffix in siteSuffixes) {
            if (s.endsWith(suffix, ignoreCase = true)) {
                s = s.dropLast(suffix.length).trim()
            }
        }
        s = s.replace(trailingSetParenRegex, "").trim()

        if (s.length < 2) return null
        if (s.lowercase() in genericNames) return null
        if (priceLikeRegex.matches(s)) return null
        if (s.all { !it.isLetter() }) return null
        return s
    }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var s = input
        s = numericHexEntityRegex.replace(s) { match ->
            val code = match.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) {
                if (code <= 0xFFFF) code.toChar().toString() else match.value
            } else {
                match.value
            }
        }
        s = numericDecEntityRegex.replace(s) { match ->
            val code = match.groupValues[1].toIntOrNull(10)
            if (code != null && code in 1..0x10FFFF) {
                if (code <= 0xFFFF) code.toChar().toString() else match.value
            } else {
                match.value
            }
        }
        namedHtmlEntities.forEach { (entity, replacement) ->
            val token = "&$entity;"
            if (s.contains(token)) {
                s = s.replace(token, replacement)
            }
        }
        return s
    }

    private fun urlDecode(encoded: String): String {
        val out = StringBuilder(encoded.length)
        var i = 0
        val bytes = mutableListOf<Byte>()
        while (i < encoded.length) {
            val ch = encoded[i]
            if (ch == '%' && i + 2 < encoded.length) {
                val hex = encoded.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    bytes.add(hex.toByte())
                    i += 3
                    continue
                }
            }
            if (bytes.isNotEmpty()) {
                out.append(bytes.toByteArray().decodeToString())
                bytes.clear()
            }
            out.append(ch)
            i++
        }
        if (bytes.isNotEmpty()) {
            out.append(bytes.toByteArray().decodeToString())
        }
        return out.toString()
    }

    private fun extractContainingUrl(text: String, position: Int): String? {
        return httpUrlRegex.findAll(text)
            .firstOrNull { position in it.range }
            ?.value
    }
}
