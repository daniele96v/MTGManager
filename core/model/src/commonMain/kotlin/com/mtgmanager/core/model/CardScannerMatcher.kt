package com.mtgmanager.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.min

data class CardScanCandidate(
    val titleCandidates: List<String>,
    val setCodeHint: String? = null,
    val collectorNumberHint: String? = null,
    val allSetCodeCandidates: List<String> = emptyList(),
    val allCollectorNumberCandidates: List<String> = emptyList(),
)

/**
 * Pure Kotlin OCR post-processor for Magic: The Gathering physical card scanning.
 * Cleans ML Kit text recognition lines from the card's title bar (top) and collector footer (bottom)
 * into ranked offline catalog search candidates (language-independent via set+collector AND title).
 */
object CardScannerParser {

    private val excludedTypePrefixes = setOf(
        "creature", "legendary", "instant", "sorcery", "artifact", "enchantment",
        "land", "basic", "planeswalker", "battle", "tribal", "kindred", "token",
        "snow", "world", "emblem", "scheme", "plane", "phenomenon", "vanguard",
        "creatura", "leggendaria", "istantaneo", "stregoneria", "artefatto",
        "incantesimo", "terra", "base",
    )

    private val ignoredSetTokens = setOf(
        "EN", "IT", "DE", "FR", "ES", "PT", "JP", "JA", "RU", "KO", "ZH", "CS", "CT", "PH",
        "TM", "WOTC", "LLC", "USA", "THE", "AND", "FOR", "NOT", "YOU", "ALL", "NEW",
        "OLD", "ART", "PRO", "MTG", "WIZ", "MEE", "INC", "ONE", "TWO", "CAN", "MAY",
        "HAS", "ARE", "ITS", "ANY", "END", "TAP", "PUT", "ADD", "CON", "PER", "UNA",
        "UNO", "DEL", "NEL", "SUL", "CHE", "NON", "DAL", "CON", "TRA", "FRA", "PIU",
    )

    private val trailingManaRegex = Regex(
        """\s+(?:\{?[0-9XYZxyzWUBRGCwubrgc/()•*©®]+\}?)$"""
    )

    // Collector number patterns at bottom-left of modern/classic MTG cards:
    // Handles: "123/272", "U 0027", "U0027", "R 0169", "0027", "0169", "0O27" (OCR O->0)
    private val collectorFractionRegex = Regex("""\b0*([1-9]\d{0,3}[a-zA-Z]?)\s*/\s*\d{2,4}\b""")
    private val collectorRarityNumRegex = Regex("""\b[CMURLTSPBcmurltspb]\s*0+([1-9]\d{0,3}[a-zA-Z]?)\b""")
    private val collectorRaritySpacedNumRegex = Regex("""\b[CMURLTSPBcmurltspb]\s+0*([1-9]\d{0,3}[a-zA-Z]?)\b""")
    private val collectorZeroPaddedRegex = Regex("""\b0+([1-9]\d{0,3}[a-zA-Z]?)\b""")

    // Set code + language marker (very tolerant of OCR misreading the dot • as *, -, o, ., ,, space, etc.):
    // e.g. "LTR • IT", "LTR-IT", "LTR o IT", "EOE • EN", "FDN EN"
    private val setWithLangRegex = Regex(
        """\b([A-Z0-9]{3,4})\s*[^A-Z0-9]{0,3}\s*(?:[oO°•·*.,\-]\s*)?(?:EN|IT|DE|FR|ES|PT|JP|JA|RU|KO|ZH)\b"""
    )
    private val standaloneSetRegex = Regex("""\b([A-Z0-9]{3,4})\b""")

    fun extractCandidates(
        topLines: List<String>,
        bottomLines: List<String> = emptyList(),
    ): CardScanCandidate {
        val titles = LinkedHashSet<String>()

        for (raw in topLines) {
            val cleaned = cleanLine(raw)
            if (!isPlausibleTitle(cleaned)) continue

            val stripped = stripTrailingManaNoise(cleaned)
            if (isPlausibleTitle(stripped) && stripped != cleaned) {
                titles += stripped
            }
            titles += cleaned
        }

        // Extract set codes + collector numbers from bottom lines (works for Italian, Japanese, English, ALL languages!)
        val setCandidates = LinkedHashSet<String>()
        val collectorCandidates = LinkedHashSet<String>()

        if (bottomLines.isNotEmpty()) {
            // Inspect lines bottom-to-top so the footer (set + collector number) gets top priority
            for (rawLine in bottomLines.asReversed()) {
                val upper = rawLine.uppercase()

                // 1. High-confidence "SET • LANG" pattern (e.g. "LTR • IT", "EOE • EN")
                setWithLangRegex.findAll(upper).forEach { match ->
                    val code = match.groupValues[1]
                    if (isPlausibleSetCode(code)) {
                        setCandidates += code
                    }
                }

                // 2. Collector number extraction (normalize OCR 'O' inside zero-padded numbers like "0O27" -> "0027")
                val digitNormalized = rawLine.replace(Regex("""(?<=\d)[Oo]|[Oo](?=\d)"""), "0")
                collectorFractionRegex.findAll(digitNormalized).forEach { m ->
                    collectorCandidates += normalizeCollector(m.groupValues[1])
                }
                collectorRarityNumRegex.findAll(digitNormalized).forEach { m ->
                    collectorCandidates += normalizeCollector(m.groupValues[1])
                }
                collectorRaritySpacedNumRegex.findAll(digitNormalized).forEach { m ->
                    collectorCandidates += normalizeCollector(m.groupValues[1])
                }
                collectorZeroPaddedRegex.findAll(digitNormalized).forEach { m ->
                    val rawToken = m.value
                    // Avoid matching years like 2023/2025 or single "0"
                    if (rawToken.startsWith("0") && rawToken.length in 3..5) {
                        collectorCandidates += normalizeCollector(m.groupValues[1])
                    }
                }
            }

            // 3. Fallback standalone 3–4 char tokens near the bottom lines (e.g. when language marker was missed by OCR)
            for (rawLine in bottomLines.takeLast(6).asReversed()) {
                val upper = rawLine.uppercase()
                standaloneSetRegex.findAll(upper).forEach { match ->
                    val code = match.groupValues[1]
                    if (isPlausibleSetCode(code)) {
                        setCandidates += code
                    }
                }
            }
        }

        val setList = setCandidates.take(8)
        val collectorList = collectorCandidates.filter { it.isNotEmpty() }.take(6)

        return CardScanCandidate(
            titleCandidates = titles.take(6),
            setCodeHint = setList.firstOrNull(),
            collectorNumberHint = collectorList.firstOrNull(),
            allSetCodeCandidates = setList,
            allCollectorNumberCandidates = collectorList,
        )
    }

    private fun normalizeCollector(raw: String): String =
        raw.trim().trimStart('0').ifEmpty { raw.trim() }

    private fun isPlausibleSetCode(code: String): Boolean {
        if (code.length !in 3..4) return false
        if (code in ignoredSetTokens) return false
        if (code.all { it.isDigit() }) return false // skip years like 2023, 2025
        if (!code.any { it.isLetter() }) return false
        return true
    }

    private fun cleanLine(raw: String): String = raw
        .replace('\n', ' ')
        .replace('’', '\'')
        .replace('‘', '\'')
        .replace('`', '\'')
        .replace(Regex("""[|\[\]{}<>~_^*©®™]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .trim('-', '—', '–', '.', ':', ';', '•', '·')
        .trim()

    private fun stripTrailingManaNoise(line: String): String {
        var current = line
        repeat(3) {
            val match = trailingManaRegex.find(current) ?: return current
            val token = match.value.trim().trim('(', ')', '{', '}')
            val isLikelyMana = token.isNotEmpty() && (
                token.all { it.isDigit() || it in "WUBRGCX/•*()" } ||
                    (token.length <= 2 && token.all { it in "0123456789WUBRGCXOwubrgcxo" })
                )
            if (!isLikelyMana) return current
            val candidate = current.removeRange(match.range).trim()
            if (candidate.length >= 3) {
                current = candidate
            } else {
                return current
            }
        }
        return current
    }

    private fun isPlausibleTitle(line: String): Boolean {
        if (line.length < 3 || line.length > 64) return false
        val letterCount = line.count { it.isLetter() }
        if (letterCount < 3) return false
        val lower = line.lowercase()
        if (lower.contains("wizards of the coast") || lower.contains("illus.") || lower.contains("not for sale")) {
            return false
        }
        if (Regex("""^[\d*+-]+\s*/\s*[\d*+-]+$""").matches(line)) return false
        val firstWord = lower.substringBefore(' ').substringBefore('—').trim()
        if ((line.contains('—') || line.contains(" - ")) && firstWord in excludedTypePrefixes) {
            return false
        }
        if (!line.contains(' ') && firstWord in excludedTypePrefixes) {
            return false
        }
        return true
    }

    fun similarityScore(candidate: String, actualCardName: String): Double {
        val normCandidate = normalizeForComparison(candidate)
        if (normCandidate.isEmpty()) return 0.0
        val fullNorm = normalizeForComparison(actualCardName)
        val frontNorm = normalizeForComparison(actualCardName.substringBefore(" // "))

        return max(
            pairSimilarity(normCandidate, fullNorm),
            pairSimilarity(normCandidate, frontNorm),
        )
    }

    private fun pairSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val maxLen = max(a.length, b.length)
        val dist = levenshtein(a, b)
        val editSim = 1.0 - (dist.toDouble() / maxLen.toDouble())

        val tokensA = a.split(' ').filter { it.isNotEmpty() }.toSet()
        val tokensB = b.split(' ').filter { it.isNotEmpty() }.toSet()
        val overlap = if (tokensA.isEmpty() || tokensB.isEmpty()) {
            0.0
        } else {
            val shared = tokensA.intersect(tokensB).size.toDouble()
            (2.0 * shared) / (tokensA.size + tokensB.size).toDouble()
        }
        return max(editSim, (editSim * 0.65) + (overlap * 0.35))
    }

    private fun normalizeForComparison(text: String): String {
        val sb = StringBuilder(text.length)
        var lastWasSpace = true
        for (ch in text.lowercase()) {
            val mapped = when (ch) {
                'á', 'à', 'â', 'ä', 'ã', 'å' -> 'a'
                'é', 'è', 'ê', 'ë' -> 'e'
                'í', 'ì', 'î', 'ï' -> 'i'
                'ó', 'ò', 'ô', 'ö', 'õ' -> 'o'
                'ú', 'ù', 'û', 'ü' -> 'u'
                'ç' -> 'c'
                'ñ' -> 'n'
                'æ' -> 'a'
                else -> ch
            }
            if (mapped.isLetterOrDigit()) {
                sb.append(mapped)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        return sb.toString().trim()
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost,
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }
}

@Serializable
data class PersistedScanSessionItemDto(
    val id: String,
    val scryfallId: String,
    val quantity: Int = 1,
    val finish: String = "nonfoil",
    val board: String = "main",
    val isSelected: Boolean = true,
)

object PersistedScanSessionCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(items: List<PersistedScanSessionItemDto>): String = json.encodeToString(items)

    fun decode(raw: String): List<PersistedScanSessionItemDto> =
        runCatching { json.decodeFromString<List<PersistedScanSessionItemDto>>(raw) }.getOrDefault(emptyList())
}
