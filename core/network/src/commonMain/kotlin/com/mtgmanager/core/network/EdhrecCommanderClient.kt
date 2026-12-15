package com.mtgmanager.core.network

import com.mtgmanager.core.model.DeckRoleAnalyzer
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.EdhrecThemeStat
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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
internal data class EdhrecJsonDictDto(
    val card: EdhrecCardInfoDto? = null,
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
        )
    }
}
