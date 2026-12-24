package com.mtgmanager.core.network

import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.CommanderDeckAnalysis
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.DeckComboModel
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.OfflineCommanderBracketEstimator
import com.mtgmanager.core.model.tr
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class SpellbookDeckCardRequestDto(
    val card: String,
    val quantity: Int = 1,
)

@Serializable
internal data class SpellbookDeckPayloadDto(
    val commanders: List<SpellbookDeckCardRequestDto>,
    val main: List<SpellbookDeckCardRequestDto>,
)

@Serializable
internal data class SpellbookCardDto(
    val name: String,
    val oracleId: String? = null,
    val imageUriFrontSmall: String? = null,
    val imageUriFrontNormal: String? = null,
    val imageUriFrontArtCrop: String? = null,
)

@Serializable
internal data class SpellbookCardInVariantDto(
    val card: SpellbookCardDto,
    val quantity: Int = 1,
)

@Serializable
internal data class SpellbookFeatureDto(
    val name: String,
)

@Serializable
internal data class SpellbookProducedFeatureDto(
    val feature: SpellbookFeatureDto,
    val quantity: Int = 1,
)

@Serializable
internal data class SpellbookVariantDto(
    val id: String,
    val uses: List<SpellbookCardInVariantDto> = emptyList(),
    val produces: List<SpellbookProducedFeatureDto> = emptyList(),
    val manaNeeded: String = "",
    val manaValueNeeded: Int = 0,
    val easyPrerequisites: String = "",
    val notablePrerequisites: String = "",
    val description: String = "",
    val bracketTag: String? = null,
    val popularity: Int? = null,
    val salt: Double? = null,
)

@Serializable
internal data class SpellbookClassifiedCardDto(
    val card: SpellbookCardDto,
    val quantity: Int = 1,
    val banned: Boolean = false,
    val gameChanger: Boolean = false,
    val massLandDenial: Boolean = false,
    val extraTurn: Boolean = false,
)

@Serializable
internal data class SpellbookClassifiedVariantDto(
    val combo: SpellbookVariantDto,
    val relevant: Boolean = false,
    val borderlineRelevant: Boolean = false,
    val arguablyTwoCard: Boolean = false,
    val definitelyTwoCard: Boolean = false,
    val speed: Int? = null,
    val massLandDenial: Boolean = false,
    val extraTurn: Boolean = false,
    val lock: Boolean = false,
)

@Serializable
internal data class SpellbookEstimateBracketResponseDto(
    val bracketTag: String? = null,
    val cards: List<SpellbookClassifiedCardDto> = emptyList(),
    val combos: List<SpellbookClassifiedVariantDto> = emptyList(),
)

@Serializable
internal data class SpellbookFindMyCombosResultsDto(
    val identity: String = "",
    val included: List<SpellbookVariantDto> = emptyList(),
    val almostIncluded: List<SpellbookVariantDto> = emptyList(),
)

@Serializable
internal data class SpellbookFindMyCombosResponseDto(
    val count: Int = 0,
    val results: SpellbookFindMyCombosResultsDto? = null,
)

/**
 * Online Commander Bracket & Combo analyzer backed by the public Commander Spellbook API
 * (`https://backend.commanderspellbook.com/estimate-bracket` & `/find-my-combos`),
 * combining official WotC Commander Bracket rules, live Game Changers/MLD/Extra Turns classification,
 * full included/almost-included combos, EDHREC popularity, and Commander Salt scores.
 */
class CommanderSpellbookClient(
    private val httpClient: HttpClient,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun analyzeDeck(
        cards: List<DeckCardView>,
        analyzedAtMillis: Long,
    ): Result<CommanderDeckAnalysis> = runCatching {
        val playable = cards.filter { it.entry.board.countsTowardLegality && it.entry.totalQuantity > 0 }
        require(playable.isNotEmpty()) {
            tr("Il mazzo non contiene carte da analizzare.", "The deck contains no cards to analyze.")
        }

        val commanders = playable
            .filter { it.entry.board == DeckBoard.COMMANDER }
            .map { SpellbookDeckCardRequestDto(card = it.cardName, quantity = it.entry.totalQuantity.coerceAtLeast(1)) }
        val main = playable
            .filter { it.entry.board != DeckBoard.COMMANDER }
            .map { SpellbookDeckCardRequestDto(card = it.cardName, quantity = it.entry.totalQuantity.coerceAtLeast(1)) }

        val payloadJson = json.encodeToString(SpellbookDeckPayloadDto(commanders = commanders, main = main))

        val (estimateResult, combosResult) = coroutineScope {
            val estimateDeferred = async {
                postJson("$BASE_URL/estimate-bracket", payloadJson) { body ->
                    json.decodeFromString<SpellbookEstimateBracketResponseDto>(body)
                }
            }
            val combosDeferred = async {
                postJson("$BASE_URL/find-my-combos", payloadJson) { body ->
                    json.decodeFromString<SpellbookFindMyCombosResponseDto>(body)
                }
            }
            estimateDeferred.await() to combosDeferred.await()
        }

        val estimate = estimateResult.getOrNull()
        val combos = combosResult.getOrNull()
        if (estimate == null && combos == null) {
            throw (
                estimateResult.exceptionOrNull()
                    ?: combosResult.exceptionOrNull()
                    ?: IllegalStateException(
                        tr("Commander Spellbook non raggiungibile", "Commander Spellbook unreachable"),
                    )
                )
        }

        mergeIntoAnalysis(
            cards = playable,
            estimate = estimate,
            combosResponse = combos,
            analyzedAtMillis = analyzedAtMillis,
        )
    }

    private suspend fun <T> postJson(
        url: String,
        payloadJson: String,
        parse: (String) -> T,
    ): Result<T> = runCatching {
        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            setBody(payloadJson)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            error(tr("HTTP ${response.status.value} da Commander Spellbook", "HTTP ${response.status.value} from Commander Spellbook"))
        }
        parse(body)
    }

    internal fun parseAndMergeForTest(
        cards: List<DeckCardView>,
        estimateJson: String,
        combosJson: String,
        analyzedAtMillis: Long = 0L,
    ): CommanderDeckAnalysis {
        val estimate = json.decodeFromString<SpellbookEstimateBracketResponseDto>(estimateJson)
        val combos = json.decodeFromString<SpellbookFindMyCombosResponseDto>(combosJson)
        return mergeIntoAnalysis(cards, estimate, combos, analyzedAtMillis)
    }

    private fun mergeIntoAnalysis(
        cards: List<DeckCardView>,
        estimate: SpellbookEstimateBracketResponseDto?,
        combosResponse: SpellbookFindMyCombosResponseDto?,
        analyzedAtMillis: Long,
    ): CommanderDeckAnalysis {
        val localImageByNorm = cards.associate {
            CommanderBracketKnowledge.normalizeCardName(it.cardName) to (it.imageUriSmall ?: it.imageUriNormal)
        }
        val localArtCropByNorm = cards.associate {
            CommanderBracketKnowledge.normalizeCardName(it.cardName) to it.imageUriArtCrop
        }
        val deckNormNames = localImageByNorm.keys
        val commanderNormNames = cards
            .filter { it.entry.board == DeckBoard.COMMANDER }
            .map { CommanderBracketKnowledge.normalizeCardName(it.cardName) }
            .toSet()

        val classifiedById = estimate?.combos.orEmpty().associateBy { it.combo.id }
        val hasEstimate = estimate != null

        val rawIncluded = buildList {
            addAll(combosResponse?.results?.included.orEmpty())
            estimate?.combos.orEmpty().forEach { cv -> add(cv.combo) }
        }.distinctBy { it.id }

        val includedCombos = rawIncluded
            .map { variant ->
                val meta = classifiedById[variant.id]
                variant.toDeckComboModel(
                    meta = meta,
                    hasEstimate = hasEstimate,
                    commanderNormNames = commanderNormNames,
                    localImageByNorm = localImageByNorm,
                    localArtCropByNorm = localArtCropByNorm,
                    deckNormNames = deckNormNames,
                    isAlmostIncluded = false,
                )
            }
            .sortedWith(
                compareByDescending<DeckComboModel> { it.isTwoCard }
                    .thenByDescending { it.includesCommander }
                    .thenByDescending { it.popularity }
                    .thenBy { it.cardNames.size },
            )

        val almostIncludedCombos = combosResponse?.results?.almostIncluded.orEmpty()
            .distinctBy { it.id }
            .map { variant ->
                variant.toDeckComboModel(
                    meta = null,
                    hasEstimate = hasEstimate,
                    commanderNormNames = commanderNormNames,
                    localImageByNorm = localImageByNorm,
                    localArtCropByNorm = localArtCropByNorm,
                    deckNormNames = deckNormNames,
                    isAlmostIncluded = true,
                )
            }
            .filter { it.missingCardNames.size == 1 }
            .sortedByDescending { it.popularity }
            .take(15)

        val twoCardCombos = includedCombos.filter { it.isTwoCard }
        val commanderCombos = includedCombos.filter { it.includesCommander && !it.isTwoCard }

        val classifiedByNorm = estimate?.cards.orEmpty()
            .associateBy { CommanderBracketKnowledge.normalizeCardName(it.card.name) }
        val trustOnlineCards = estimate != null && estimate.cards.isNotEmpty()

        val gameChangers = cards.filter { card ->
            val norm = CommanderBracketKnowledge.normalizeCardName(card.cardName)
            val onlineCard = if (trustOnlineCards) classifiedByNorm[norm] else null
            onlineCard?.gameChanger ?: CommanderBracketKnowledge.isGameChanger(card.cardName)
        }.map { it.cardName }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it) }
            .sorted()

        val permanentFastMana = cards
            .filter { CommanderBracketKnowledge.isPermanentFastMana(it.cardName) }
            .map { it.cardName }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it) }
            .sorted()

        val massLandDenial = cards.filter { card ->
            val norm = CommanderBracketKnowledge.normalizeCardName(card.cardName)
            val onlineCard = if (trustOnlineCards) classifiedByNorm[norm] else null
            onlineCard?.massLandDenial ?: CommanderBracketKnowledge.isMassLandDenial(card.cardName)
        }.map { it.cardName }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it) }
            .sorted()

        val extraTurns = cards.filter { card ->
            val norm = CommanderBracketKnowledge.normalizeCardName(card.cardName)
            val onlineCard = if (trustOnlineCards) classifiedByNorm[norm] else null
            onlineCard?.extraTurn ?: CommanderBracketKnowledge.isExtraTurn(card.cardName)
        }.map { it.cardName }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it) }
            .sorted()

        val bannedCards = cards.filter { card ->
            val norm = CommanderBracketKnowledge.normalizeCardName(card.cardName)
            val onlineCard = if (trustOnlineCards) classifiedByNorm[norm] else null
            onlineCard?.banned ?: (card.legalityStatus == LegalityStatus.BANNED)
        }.map { it.cardName }
            .distinctBy { CommanderBracketKnowledge.normalizeCardName(it) }
            .sorted()

        val nonlandTutors = cards
            .filter { CommanderBracketKnowledge.isNonlandTutor(it.cardName, it.oracleText) }
            .map { it.cardName }
            .distinct()
            .sorted()

        val hasMldCombo = includedCombos.any { it.isMassLandDenial }
        val hasExtraTurnCombo = includedCombos.any { it.isExtraTurn }

        // Apply official Dec 14, 2026 WotC Bracket rules on top of live Spellbook cards & combos
        val calculatedBracket = OfflineCommanderBracketEstimator.evaluateBracketDec2026(
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            twoCardCombos = twoCardCombos,
            nonlandTutors = nonlandTutors,
            spellbookBracketTag = estimate?.bracketTag,
            hasMldCombo = hasMldCombo,
            hasExtraTurnCombo = hasExtraTurnCombo,
        )

        val saltValues = includedCombos.mapNotNull { it.salt }
        val avgSalt = if (saltValues.isNotEmpty()) saltValues.average() else null

        val reasons = OfflineCommanderBracketEstimator.buildReasons(
            bracket = calculatedBracket,
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            twoCardCombos = twoCardCombos,
            nonlandTutors = nonlandTutors,
            bannedCards = bannedCards,
            hasMldCombo = hasMldCombo,
            hasExtraTurnCombo = hasExtraTurnCombo,
            commanderCombos = commanderCombos,
        )

        return CommanderDeckAnalysis(
            calculatedBracket = calculatedBracket,
            spellbookBracketTag = estimate?.bracketTag,
            isFromOnlineSpellbook = true,
            gameChangers = gameChangers,
            permanentFastMana = permanentFastMana,
            massLandDenial = massLandDenial,
            extraTurns = extraTurns,
            nonlandTutors = nonlandTutors,
            bannedCards = bannedCards,
            twoCardCombos = twoCardCombos,
            commanderCombos = commanderCombos,
            includedCombos = includedCombos,
            almostIncludedCombos = almostIncludedCombos,
            averageComboSalt = avgSalt,
            reasonsIt = reasons,
            analyzedAtMillis = analyzedAtMillis,
            onlineError = null,
        )
    }

    private fun SpellbookVariantDto.toDeckComboModel(
        meta: SpellbookClassifiedVariantDto?,
        hasEstimate: Boolean,
        commanderNormNames: Set<String>,
        localImageByNorm: Map<String, String?>,
        localArtCropByNorm: Map<String, String?>,
        deckNormNames: Set<String>,
        isAlmostIncluded: Boolean,
    ): DeckComboModel {
        val names = uses.map { it.card.name }
        val images = uses.associate { item ->
            val norm = CommanderBracketKnowledge.normalizeCardName(item.card.name)
            item.card.name to (
                localImageByNorm[norm]
                    ?: item.card.imageUriFrontSmall
                    ?: item.card.imageUriFrontNormal
                )
        }
        val artCrops = uses.associate { item ->
            val norm = CommanderBracketKnowledge.normalizeCardName(item.card.name)
            item.card.name to (localArtCropByNorm[norm] ?: item.card.imageUriFrontArtCrop)
        }
        val missing = if (isAlmostIncluded) {
            names.filter { CommanderBracketKnowledge.normalizeCardName(it) !in deckNormNames }
        } else {
            emptyList()
        }
        val combinedPrereqs = listOf(notablePrerequisites, easyPrerequisites)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .takeIf { it.isNotEmpty() }

        val includesCommanderFlag = names.any {
            CommanderBracketKnowledge.normalizeCardName(it) in commanderNormNames
        }

        val isTwoCardFlag = when {
            meta != null -> meta.definitelyTwoCard && names.size <= 2 && (meta.relevant || meta.borderlineRelevant)
            hasEstimate -> false
            else -> names.size == 2 && bracketTag?.trim()?.uppercase() in setOf("P", "S", "R", "B")
        }

        return DeckComboModel(
            id = id,
            cardNames = names,
            cardImageUrls = images,
            cardArtCropUrls = artCrops,
            manaNeeded = manaNeeded.trim(),
            manaValueNeeded = manaValueNeeded,
            prerequisites = combinedPrereqs,
            steps = description.trim(),
            results = produces.map { it.feature.name }.distinct(),
            bracketTag = bracketTag,
            isTwoCard = isTwoCardFlag,
            includesCommander = includesCommanderFlag,
            speed = meta?.speed,
            isMassLandDenial = meta?.massLandDenial == true,
            isExtraTurn = meta?.extraTurn == true,
            isLock = meta?.lock == true,
            salt = salt,
            popularity = popularity ?: 0,
            isAlmostIncluded = isAlmostIncluded,
            missingCardNames = missing,
        )
    }

    companion object {
        private const val BASE_URL = "https://backend.commanderspellbook.com"
    }
}
