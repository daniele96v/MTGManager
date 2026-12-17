package com.mtgmanager.core.network

import com.mtgmanager.core.model.tr
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class ImportedDeckUrlPayload(
    val deckName: String,
    val deckListText: String,
)

/**
 * Fetches public decklists from Archidekt or Moxfield URLs via their documented public JSON endpoints
 * and converts them into standard MTGManager TXT format for [com.mtgmanager.core.model.CardListImportParser].
 */
class DeckUrlImportClient(
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val archidektRegex = Regex("""archidekt\.com/decks/(\d+)""", RegexOption.IGNORE_CASE)
    private val moxfieldRegex = Regex("""moxfield\.com/decks/([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)

    fun isSupportedDeckUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        return archidektRegex.containsMatchIn(trimmed) || moxfieldRegex.containsMatchIn(trimmed)
    }

    suspend fun fetchDeckFromUrl(rawUrl: String): Result<ImportedDeckUrlPayload> {
        val url = rawUrl.trim()
        archidektRegex.find(url)?.groupValues?.getOrNull(1)?.let { deckId ->
            return fetchArchidektDeck(deckId)
        }
        moxfieldRegex.find(url)?.groupValues?.getOrNull(1)?.let { publicId ->
            return fetchMoxfieldDeck(publicId)
        }
        return Result.failure(
            IllegalArgumentException(
                tr(
                    "URL non riconosciuto. Incolla un link pubblico di Archidekt o Moxfield.",
                    "Unrecognized URL. Paste a public Archidekt or Moxfield deck link.",
                ),
            ),
        )
    }

    private suspend fun fetchArchidektDeck(deckId: String): Result<ImportedDeckUrlPayload> = runCatching {
        val response = httpClient.get("https://archidekt.com/api/decks/$deckId/") {
            header(HttpHeaders.Accept, "application/json")
            header(HttpHeaders.UserAgent, NetworkConfig.USER_AGENT)
        }
        if (!response.status.isSuccess()) {
            error(
                tr(
                    "Archidekt ha risposto HTTP ${response.status.value}. Verifica che il mazzo sia pubblico.",
                    "Archidekt returned HTTP ${response.status.value}. Make sure the deck is public.",
                ),
            )
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val deckName = root["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Archidekt_$deckId" }
        val cardsArray = root["cards"]?.jsonArray ?: JsonArray(emptyList())

        val commanders = mutableListOf<String>()
        val mainboard = mutableListOf<String>()
        val sideboard = mutableListOf<String>()
        val maybeboard = mutableListOf<String>()

        cardsArray.forEach { elem ->
            val obj = elem as? JsonObject ?: return@forEach
            val qty = obj["quantity"]?.jsonPrimitive?.intOrNull ?: 1
            if (qty <= 0) return@forEach
            val cardObj = obj["card"] as? JsonObject ?: return@forEach
            val oracleObj = cardObj["oracleCard"] as? JsonObject
            val cardName = oracleObj?.get("name")?.jsonPrimitive?.contentOrNull?.trim()
                ?: return@forEach
            val setCode = (cardObj["edition"] as? JsonObject)?.get("editioncode")?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
            val collectorNumber = cardObj["collectorNumber"]?.jsonPrimitive?.contentOrNull?.trim()

            val line = formatCardLine(qty, cardName, setCode, collectorNumber)
            val categories = (obj["categories"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.lowercase() }
                .orEmpty()

            when {
                categories.any { it == "commander" || it == "oathbreaker" } -> commanders += line
                categories.any { it == "maybeboard" } -> maybeboard += line
                categories.any { it == "sideboard" } -> sideboard += line
                else -> mainboard += line
            }
        }

        val text = buildDeckText(commanders, mainboard, sideboard, maybeboard)
        if (text.isBlank()) {
            error(
                tr(
                    "Il mazzo Archidekt non contiene carte leggibili.",
                    "The Archidekt deck contains no readable cards.",
                ),
            )
        }
        ImportedDeckUrlPayload(deckName = deckName, deckListText = text)
    }

    private suspend fun fetchMoxfieldDeck(publicId: String): Result<ImportedDeckUrlPayload> = runCatching {
        val response = httpClient.get("https://api2.moxfield.com/v3/decks/all/$publicId") {
            header(HttpHeaders.Accept, "application/json")
            header(HttpHeaders.UserAgent, NetworkConfig.USER_AGENT)
        }
        if (response.status.value == 403 || response.status.value == 429) {
            error(
                tr(
                    "Moxfield ha protetto l'endpoint pubblico (HTTP ${response.status.value}): esporta la lista come testo da Moxfield e incollala qui sotto.",
                    "Moxfield blocked the public endpoint (HTTP ${response.status.value}): export the list as text from Moxfield and paste it below.",
                ),
            )
        }
        if (!response.status.isSuccess()) {
            error(
                tr(
                    "Moxfield ha risposto HTTP ${response.status.value}. Verifica che il mazzo sia pubblico.",
                    "Moxfield returned HTTP ${response.status.value}. Make sure the deck is public.",
                ),
            )
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val deckName = root["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Moxfield_$publicId" }
        val boards = root["boards"] as? JsonObject ?: root

        fun parseBoard(boardKey: String): List<String> {
            val boardObj = boards[boardKey] as? JsonObject ?: return emptyList()
            val cardsMap = (boardObj["cards"] as? JsonObject) ?: boardObj
            return cardsMap.values.mapNotNull { entryElem ->
                val entry = entryElem as? JsonObject ?: return@mapNotNull null
                val qty = entry["quantity"]?.jsonPrimitive?.intOrNull ?: 1
                val cardObj = entry["card"] as? JsonObject ?: return@mapNotNull null
                val cardName = cardObj["name"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
                val setCode = cardObj["set"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
                val collector = cardObj["cn"]?.jsonPrimitive?.contentOrNull?.trim()
                formatCardLine(qty, cardName, setCode, collector)
            }
        }

        val text = buildDeckText(
            commanders = parseBoard("commanders"),
            mainboard = parseBoard("mainboard"),
            sideboard = parseBoard("sideboard"),
            maybeboard = parseBoard("maybeboard"),
        )
        if (text.isBlank()) {
            error(
                tr(
                    "Il mazzo Moxfield non contiene carte leggibili.",
                    "The Moxfield deck contains no readable cards.",
                ),
            )
        }
        ImportedDeckUrlPayload(deckName = deckName, deckListText = text)
    }

    private fun formatCardLine(qty: Int, name: String, setCode: String?, collectorNumber: String?): String = buildString {
        append(qty)
        append(' ')
        append(name)
        if (!setCode.isNullOrBlank()) {
            append(" (")
            append(setCode)
            append(')')
            if (!collectorNumber.isNullOrBlank()) {
                append(' ')
                append(collectorNumber)
            }
        }
    }

    private fun buildDeckText(
        commanders: List<String>,
        mainboard: List<String>,
        sideboard: List<String>,
        maybeboard: List<String>,
    ): String = buildString {
        if (commanders.isNotEmpty()) {
            appendLine("Commander")
            commanders.forEach { appendLine(it) }
            appendLine()
        }
        if (mainboard.isNotEmpty()) {
            appendLine("Deck")
            mainboard.forEach { appendLine(it) }
            appendLine()
        }
        if (sideboard.isNotEmpty()) {
            appendLine("Sideboard")
            sideboard.forEach { appendLine(it) }
            appendLine()
        }
        if (maybeboard.isNotEmpty()) {
            appendLine("Maybeboard")
            maybeboard.forEach { appendLine(it) }
        }
    }.trim()
}
