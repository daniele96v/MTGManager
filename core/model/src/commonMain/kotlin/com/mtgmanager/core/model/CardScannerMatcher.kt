package com.mtgmanager.core.model

import kotlin.math.max
import kotlin.math.min

data class CardScanCandidate(
    val titleCandidates: List<String>,
    val setCodeHint: String? = null,
    val collectorNumberHint: String? = null,
)

/**
 * Pure Kotlin OCR post-processor for Magic: The Gathering physical card scanning.
 * Cleans ML Kit text recognition lines from the card's title bar (top) and collector footer (bottom)
 * into ranked offline catalog search candidates.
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
        "EN", "IT", "DE", "FR", "ES", "PT", "JP", "RU", "KO", "ZH", "CS", "CT", "PH",
        "TM", "WOTC", "LLC", "USA", "THE", "AND", "FOR", "NOT", "YOU", "ALL", "NEW",
        "OLD", "ART", "PRO", "MTG", " wizards", "WIZ",
    )

    // Matches trailing mana symbols often misread by OCR at the right edge of the title bar:
    // e.g. "Sol Ring 1", "Lightning Bolt R", "Arcane Signet (2)", "Y'shtola, Night's Blessed 1WUB", "Counterspell UU"
    private val trailingManaRegex = Regex(
        """\s+(?:\{?[0-9XYZxyzWUBRGCwubrgc/()•*©®]+\}?)$"""
    )

    // Collector number patterns at bottom-left of modern/classic MTG cards:
    // e.g. "0123", "123/272", "M 0045", "R 0231", "C 0012", "U 145"
    private val collectorFractionRegex = Regex("""\b(\d{1,4})\s*/\s*\d{2,4}\b""")
    private val collectorRarityNumRegex = Regex("""\b[CMURLTScmurlts]\s+0*([1-9]\d{0,3}[a-zA-Z]?)\b""")
    private val collectorPaddedNumRegex = Regex("""\b0(\d{2,3}[a-zA-Z]?)\b""")

    // Set code pattern: 3–4 uppercase letters/digits near bullet or language code, e.g. "FDN • EN", "MH3 EN", "2XM"
    private val setWithLangRegex = Regex("""\b([A-Z0-9]{3,4})\s*[•·.\-\s]+\s*(?:EN|IT|DE|FR|ES|PT|JP|RU|KO|ZH)\b""")
    private val standaloneSetRegex = Regex("""\b([A-Z][A-Z0-9]{2,3})\b""")

    fun extractCandidates(
        topLines: List<String>,
        bottomLines: List<String> = emptyList(),
    ): CardScanCandidate {
        val titles = LinkedHashSet<String>()

        for (raw in topLines) {
            val cleaned = cleanLine(raw)
            if (!isPlausibleTitle(cleaned)) continue

            // Also try stripping trailing mana-cost OCR artifacts repeatedly (up to 3 trailing tokens)
            val stripped = stripTrailingManaNoise(cleaned)
            if (isPlausibleTitle(stripped) && stripped != cleaned) {
                titles += stripped
            }
            titles += cleaned
        }

        // Extract optional set code + collector number from bottom collector info
        var setHint: String? = null
        var collectorHint: String? = null
        val combinedBottom = bottomLines.joinToString("  ")

        if (combinedBottom.isNotBlank()) {
            setWithLangRegex.find(combinedBottom.uppercase())?.let { match ->
                val code = match.groupValues[1]
                if (code !in ignoredSetTokens && code.any { it.isLetter() }) {
                    setHint = code
                }
            }
            if (setHint == null) {
                standaloneSetRegex.findAll(combinedBottom.uppercase()).forEach { match ->
                    if (setHint == null) {
                        val code = match.groupValues[1]
                        if (code.length == 3 && code !in ignoredSetTokens && !code.all { it.isDigit() }) {
                            setHint = code
                        }
                    }
                }
            }

            collectorHint = collectorFractionRegex.find(combinedBottom)?.groupValues?.get(1)
                ?: collectorRarityNumRegex.find(combinedBottom)?.groupValues?.get(1)
                ?: collectorPaddedNumRegex.find(combinedBottom)?.groupValues?.get(1)
        }

        return CardScanCandidate(
            titleCandidates = titles.take(6),
            setCodeHint = setHint,
            collectorNumberHint = collectorHint?.trimStart('0')?.ifEmpty { collectorHint },
        )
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
            // Only strip if the trailing token looks like a mana cost / symbol (digits, WUBRG mix, single symbol)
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
        // Skip pure P/T like "3/3" or "*/*"
        if (Regex("""^[\d*+-]+\s*/\s*[\d*+-]+$""").matches(line)) return false
        // Skip obvious type lines (contain em-dash or start with a card type followed by dash)
        val firstWord = lower.substringBefore(' ').substringBefore('—').trim()
        if ((line.contains('—') || line.contains(" - ")) && firstWord in excludedTypePrefixes) {
            return false
        }
        // Skip single-word card types like "Creature" or "Artifact" (but allow "Forest", "Island", "Plains", "Swamp", "Mountain")
        if (!line.contains(' ') && firstWord in excludedTypePrefixes) {
            return false
        }
        return true
    }

    /**
     * Computes similarity [0.0, 1.0] between an OCR candidate and an actual MTG card name
     * (handles double-faced cards by also comparing against the front face).
     */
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
