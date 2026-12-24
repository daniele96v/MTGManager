package com.mtgmanager.core.network

import com.mtgmanager.core.model.BracketReferenceCard
import com.mtgmanager.core.model.BracketReferenceSnapshot
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.GameChangerPillar
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class ScryfallSearchImageUrisDto(
    val small: String? = null,
    val normal: String? = null,
    @SerialName("art_crop") val artCrop: String? = null,
)

@Serializable
internal data class ScryfallSearchCardFaceDto(
    @SerialName("mana_cost") val manaCost: String? = null,
    @SerialName("type_line") val typeLine: String? = null,
    @SerialName("image_uris") val imageUris: ScryfallSearchImageUrisDto? = null,
)

@Serializable
internal data class ScryfallSearchCardDto(
    val id: String,
    val name: String,
    @SerialName("mana_cost") val manaCost: String? = null,
    @SerialName("type_line") val typeLine: String? = null,
    @SerialName("image_uris") val imageUris: ScryfallSearchImageUrisDto? = null,
    @SerialName("card_faces") val cardFaces: List<ScryfallSearchCardFaceDto> = emptyList(),
)

@Serializable
internal data class BracketScryfallSearchListDto(
    val data: List<ScryfallSearchCardDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_page") val nextPage: String? = null,
)

/**
 * Fetches live Commander Bracket reference lists from Scryfall (`/cards/search`)
 * and compares Game Changers against the built-in Dec 14, 2026 baseline so runtime
 * additions/removals are immediately visible to the user.
 */
class BracketReferenceClient(
    private val httpClient: HttpClient,
    private val rateLimiter: ScryfallRateLimiter = ScryfallRateLimiter(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchLiveSnapshot(fetchedAtMillis: Long): Result<BracketReferenceSnapshot> = runCatching {
        val rawGameChangers = fetchAllSearchCards("is:gamechanger")
        val rawMld = fetchAllSearchCards("otag:mass-land-denial f:commander")
        val rawExtraTurns = fetchAllSearchCards("otag:extra-turn f:commander")
        val rawBanned = fetchAllSearchCards("banned:commander")

        val gameChangers = rawGameChangers
            .map { it.toReferenceCard(includeBracketAnnotations = true) }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it.name) }
            .sortedBy { it.name.lowercase() }

        val gameChangerByNorm = gameChangers.associateBy { CommanderBracketKnowledge.normalizeCardName(it.name) }
        val permanentFastMana = CommanderBracketKnowledge.PERMANENT_FAST_MANA_CARDS
            .sortedBy { it.lowercase() }
            .map { name ->
                val norm = CommanderBracketKnowledge.normalizeCardName(name)
                val live = gameChangerByNorm[norm]
                live?.copy(
                    pillar = GameChangerPillar.PERMANENT_FAST_MANA,
                    isPermanentFastMana = true,
                ) ?: BracketReferenceCard(
                    name = name,
                    pillar = GameChangerPillar.PERMANENT_FAST_MANA,
                    isPermanentFastMana = true,
                )
            }

        val massLandDenial = rawMld
            .map { it.toReferenceCard(includeBracketAnnotations = true) }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it.name) }
            .sortedBy { it.name.lowercase() }

        val extraTurns = rawExtraTurns
            .map { it.toReferenceCard(includeBracketAnnotations = true) }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it.name) }
            .sortedBy { it.name.lowercase() }

        val commanderBanned = rawBanned
            .map { it.toReferenceCard(includeBracketAnnotations = false) }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it.name) }
            .sortedBy { it.name.lowercase() }

        val nonlandTutors = CommanderBracketKnowledge.NONLAND_TUTOR_CARDS
            .sortedBy { it.lowercase() }
            .map { name ->
                val norm = CommanderBracketKnowledge.normalizeCardName(name)
                val live = gameChangerByNorm[norm]
                live ?: BracketReferenceCard(
                    name = name,
                    pillar = CommanderBracketKnowledge.gameChangerPillar(name),
                    isPermanentFastMana = CommanderBracketKnowledge.isPermanentFastMana(name),
                )
            }

        val (added, removed) = computeGameChangerDiff(gameChangers.map { it.name })

        BracketReferenceSnapshot(
            isFromLiveScryfall = true,
            fetchedAtMillis = fetchedAtMillis,
            errorMessage = null,
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            commanderBanned = commanderBanned,
            nonlandTutors = nonlandTutors,
            addedGameChangersLive = added,
            removedGameChangersLive = removed,
        )
    }

    private suspend fun fetchAllSearchCards(query: String): List<ScryfallSearchCardDto> {
        val all = mutableListOf<ScryfallSearchCardDto>()
        var nextUrl: String? = null
        var firstPage = true

        while (firstPage || nextUrl != null) {
            val response = rateLimiter.throttle {
                if (firstPage) {
                    httpClient.get(SCRYFALL_SEARCH_URL) {
                        header("User-Agent", NetworkConfig.USER_AGENT)
                        header("Accept", NetworkConfig.ACCEPT_JSON)
                        parameter("q", query)
                        parameter("unique", "cards")
                        parameter("order", "name")
                    }
                } else {
                    httpClient.get(nextUrl!!) {
                        header("User-Agent", NetworkConfig.USER_AGENT)
                        header("Accept", NetworkConfig.ACCEPT_JSON)
                    }
                }
            }
            firstPage = false

            if (response.status == HttpStatusCode.NotFound) {
                return all
            }
            val body = response.bodyAsText()
            if (!response.status.isSuccess()) {
                error("Scryfall HTTP ${response.status.value} for '$query'")
            }
            val page = json.decodeFromString<BracketScryfallSearchListDto>(body)
            all += page.data
            nextUrl = if (page.hasMore) page.nextPage else null
        }

        return all
    }

    private fun ScryfallSearchCardDto.toReferenceCard(includeBracketAnnotations: Boolean): BracketReferenceCard {
        val frontFace = cardFaces.firstOrNull()
        return BracketReferenceCard(
            name = name,
            manaCost = manaCost ?: frontFace?.manaCost,
            typeLine = typeLine ?: frontFace?.typeLine,
            imageUriSmall = imageUris?.small ?: frontFace?.imageUris?.small,
            imageUriNormal = imageUris?.normal ?: frontFace?.imageUris?.normal,
            imageUriArtCrop = imageUris?.artCrop ?: frontFace?.imageUris?.artCrop,
            scryfallId = id,
            pillar = if (includeBracketAnnotations) CommanderBracketKnowledge.gameChangerPillar(name) else null,
            isPermanentFastMana = if (includeBracketAnnotations) CommanderBracketKnowledge.isPermanentFastMana(name) else false,
        )
    }

    internal fun parseScryfallSearchForTest(rawJson: String): List<BracketReferenceCard> {
        val parsed = json.decodeFromString<BracketScryfallSearchListDto>(rawJson)
        return parsed.data.map { it.toReferenceCard(includeBracketAnnotations = true) }
    }

    internal fun computeGameChangerDiff(liveNames: List<String>): Pair<List<String>, List<String>> {
        val liveByNorm = liveNames.associateBy { CommanderBracketKnowledge.normalizeCardName(it) }
        val baselineByNorm = CommanderBracketKnowledge.OFFICIAL_GAME_CHANGERS
            .associateBy { CommanderBracketKnowledge.normalizeCardName(it) }

        val added = liveByNorm.entries
            .filter { (norm, _) -> norm !in baselineByNorm }
            .map { it.value }
            .sortedBy { it.lowercase() }

        val removed = baselineByNorm.entries
            .filter { (norm, _) -> norm !in liveByNorm }
            .map { it.value }
            .sortedBy { it.lowercase() }

        return added to removed
    }

    companion object {
        private const val SCRYFALL_SEARCH_URL = "https://api.scryfall.com/cards/search"
    }
}
