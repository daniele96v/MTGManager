package com.mtgmanager.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ScryfallMultilingualCardHit(
    val id: String,
    @SerialName("oracle_id") val oracleId: String? = null,
    val name: String,
    @SerialName("printed_name") val printedName: String? = null,
    val set: String,
    @SerialName("collector_number") val collectorNumber: String,
    val lang: String = "en",
)

@Serializable
private data class ScryfallSearchListDto(
    val data: List<ScryfallMultilingualCardHit> = emptyList(),
)

/**
 * Lightweight online fallback for non-English (e.g. Italian, Japanese, German) physical cards
 * when local offline `(set_code, collector_number)` or English title matching didn't find a hit.
 * Respects Scryfall's 100ms rate limiter and resolves printed localized names to English `oracle_id` + `name`.
 */
class ScryfallLocalizedLookupClient(
    private val httpClient: HttpClient,
    private val rateLimiter: ScryfallRateLimiter,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun findByLocalizedTitle(
        printedTitle: String,
        setCodeHint: String? = null,
    ): ScryfallMultilingualCardHit? {
        val clean = printedTitle.trim().replace("\"", "")
        if (clean.length < 3) return null

        // 1. Exact localized name match across all languages (fast & accurate for "Rosie Cotton di Via Sud")
        val exactQuery = buildString {
            append("lang:any !\"")
            append(clean)
            append('"')
            if (!setCodeHint.isNullOrBlank()) {
                append(" set:")
                append(setCodeHint.lowercase())
            }
        }
        queryScryfall(exactQuery)?.let { return it }

        // 2. Exact localized name without set filter (in case set OCR had a typo)
        if (!setCodeHint.isNullOrBlank()) {
            queryScryfall("lang:any !\"$clean\"")?.let { return it }
        }

        // 3. Relaxed multilingual name search (handles minor OCR typos in Italian titles)
        val tokens = clean.split(Regex("\\s+")).filter { it.length >= 3 }.take(4)
        if (tokens.isNotEmpty()) {
            val relaxed = "lang:any " + tokens.joinToString(" ") { "\"$it\"" }
            queryScryfall(relaxed)?.let { return it }
        }

        return null
    }

    private suspend fun queryScryfall(query: String): ScryfallMultilingualCardHit? {
        return runCatching {
            rateLimiter.throttle {
                val response = httpClient.get("https://api.scryfall.com/cards/search") {
                    parameter("q", query)
                    parameter("include_multilingual", "true")
                    parameter("unique", "prints")
                }
                if (!response.status.isSuccess()) return@throttle null
                val parsed = json.decodeFromString<ScryfallSearchListDto>(response.bodyAsText())
                parsed.data.firstOrNull()
            }
        }.getOrNull()
    }
}
