package com.mtgmanager.core.network

import com.mtgmanager.core.model.DeckRoleAnalyzer
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.EdhrecRecommendationCard
import com.mtgmanager.core.model.EdhrecRecommendationSection
import com.mtgmanager.core.model.EdhrecThemeStat
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
internal data class EdhrecTagCountDto(
    val value: String = "",
    val count: Int = 0,
)

@Serializable
internal data class EdhrecCardInfoDto(
    val name: String = "",
    @SerialName("num_decks") val numDecks: Int = 0,
    val rank: Int? = null,
    val salt: Double? = null,
    val slug: String = "",
)

@Serializable
internal data class EdhrecCardViewDto(
    val id: String? = null,
    val name: String = "",
    @SerialName("num_decks") val numDecks: Int = 0,
    @SerialName("potential_decks") val potentialDecks: Int = 0,
    val synergy: Double? = null,
)

@Serializable
internal data class EdhrecCardListDto(
    val header: String = "",
    val tag: String? = null,
    val cardviews: List<EdhrecCardViewDto> = emptyList(),
)

@Serializable
internal data class EdhrecJsonDictDto(
    val card: EdhrecCardInfoDto? = null,
    val cardlists: List<EdhrecCardListDto> = emptyList(),
)

@Serializable
internal data class EdhrecContainerDto(
    @SerialName("json_dict") val jsonDict: EdhrecJsonDictDto? = null,
)

@Serializable
internal data class EdhrecCommanderPageDto(
    val creature: Int = 0,
    val instant: Int = 0,
    val sorcery: Int = 0,
    val artifact: Int = 0,
    val enchantment: Int = 0,
    val planeswalker: Int = 0,
    val land: Int = 0,
    val basic: Int = 0,
    val nonbasic: Int = 0,
    val battle: Int = 0,
    @SerialName("tag_counts") val tagCounts: List<EdhrecTagCountDto> = emptyList(),
    @SerialName("bracket_counts") val bracketCounts: Map<String, Int> = emptyMap(),
    val container: EdhrecContainerDto? = null,
)

/**
 * Fetches live Commander deck statistics and community type averages from EDHREC
 * (`https://json.edhrec.com/pages/commanders/<slug>.json`) with zero auth required.
 */
class EdhrecCommanderClient(
    private val httpClient: HttpClient,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchCommanderProfile(commanderName: String): Result<EdhrecCommanderProfile> = runCatching {
        val slug = DeckRoleAnalyzer.toEdhrecSlug(commanderName)
        require(slug.isNotBlank()) { "Nome comandante non valido." }

        val url = "https://json.edhrec.com/pages/commanders/$slug.json"
        val response = httpClient.get(url)
        if (!response.status.isSuccess()) {
            error("HTTP ${response.status.value} da EDHREC per $commanderName")
        }
        parseCommanderPage(commanderName, slug, response.bodyAsText())
    }

    internal fun parseCommanderPage(
        fallbackName: String,
        fallbackSlug: String,
        rawJson: String,
    ): EdhrecCommanderProfile {
        val page = json.decodeFromString<EdhrecCommanderPageDto>(rawJson)
        val card = page.container?.jsonDict?.card
        val brackets = page.bracketCounts.entries
            .mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }
            .sortedBy { it.first }
            .toMap()

        val usedSectionKeys = mutableSetOf<String>()
        val sections = page.container?.jsonDict?.cardlists.orEmpty()
            .filter { it.header.isNotBlank() && it.cardviews.isNotEmpty() }
            .mapIndexed { idx, cl ->
                val rawHeader = cl.header.trim()
                val baseKey = cl.tag?.takeIf { it.isNotBlank() } ?: rawHeader.lowercase().replace(" ", "_")
                val key = if (usedSectionKeys.add(baseKey)) baseKey else "${baseKey}_$idx"
                val cards = cl.cardviews
                    .filter { it.name.isNotBlank() }
                    .distinctBy { it.name.trim().lowercase() }
                    .take(25)
                    .map { cv ->
                        val inc = if (cv.potentialDecks > 0) {
                            ((cv.numDecks.toDouble() / cv.potentialDecks.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        val syn = cv.synergy?.let { (it * 100.0).roundToInt() } ?: 0
                        EdhrecRecommendationCard(
                            name = cv.name.trim(),
                            oracleId = cv.id?.takeIf { it.isNotBlank() },
                            inclusionPercent = inc,
                            synergyPercent = syn,
                            numDecks = cv.numDecks,
                            potentialDecks = cv.potentialDecks,
                        )
                    }
                EdhrecRecommendationSection(
                    key = key,
                    headerEn = rawHeader,
                    labelIt = translateEdhrecSectionHeader(rawHeader),
                    cards = cards,
                )
            }
            .sortedBy { edhrecSectionPriority(it.headerEn) }

        return EdhrecCommanderProfile(
            commanderName = card?.name?.takeIf { it.isNotBlank() } ?: fallbackName,
            slug = card?.slug?.takeIf { it.isNotBlank() } ?: fallbackSlug,
            numDecks = card?.numDecks ?: 0,
            rank = card?.rank,
            salt = card?.salt,
            avgCreature = page.creature,
            avgInstant = page.instant,
            avgSorcery = page.sorcery,
            avgArtifact = page.artifact,
            avgEnchantment = page.enchantment,
            avgPlaneswalker = page.planeswalker,
            avgLand = page.land,
            avgBasicLand = page.basic,
            avgNonbasicLand = page.nonbasic,
            avgBattle = page.battle,
            topThemes = page.tagCounts
                .filter { it.value.isNotBlank() && it.count > 0 }
                .take(6)
                .map { EdhrecThemeStat(name = it.value, count = it.count) },
            bracketDistribution = brackets,
            recommendationSections = sections,
        )
    }

    private fun translateEdhrecSectionHeader(header: String): String = when (header.lowercase()) {
        "top cards" -> "Top Cards"
        "high synergy cards", "high lift cards" -> "Alta Sinergia"
        "new cards" -> "Nuove Carte"
        "creatures" -> "Creature"
        "instants" -> "Istantanei"
        "sorceries" -> "Stregonerie"
        "mana artifacts" -> "Artefatti Mana / Ramp"
        "utility artifacts" -> "Artefatti Utility"
        "enchantments" -> "Incantesimi"
        "planeswalkers" -> "Planeswalker"
        "utility lands" -> "Terre Utility"
        "lands" -> "Terre"
        "battles" -> "Battaglie"
        else -> header
    }

    private fun edhrecSectionPriority(header: String): Int = when (header.lowercase()) {
        "top cards" -> 0
        "high synergy cards", "high lift cards" -> 1
        "new cards" -> 2
        "creatures" -> 3
        "instants" -> 4
        "sorceries" -> 5
        "mana artifacts" -> 6
        "utility artifacts" -> 7
        "enchantments" -> 8
        "planeswalkers" -> 9
        "utility lands" -> 10
        "lands" -> 11
        else -> 20
    }
}
