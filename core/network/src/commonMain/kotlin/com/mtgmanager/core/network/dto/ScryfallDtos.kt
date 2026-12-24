package com.mtgmanager.core.network.dto

import com.mtgmanager.core.model.CardFaceRecord
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardPartRecord
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SetRecord
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ScryfallBulkDataListDto(
    val data: List<ScryfallBulkDataItemDto> = emptyList(),
)

@Serializable
data class ScryfallBulkDataItemDto(
    val id: String,
    val type: String,
    @SerialName("updated_at") val updatedAt: String,
    val name: String,
    @SerialName("download_uri") val downloadUri: String? = null,
    @SerialName("jsonl_download_uri") val jsonlDownloadUri: String? = null,
    val size: Long? = null,
    @SerialName("compressed_size") val compressedSize: Long? = null,
) {
    val preferredDownloadUri: String
        get() = jsonlDownloadUri ?: downloadUri.orEmpty()
}

@Serializable
data class ScryfallSetListDto(
    val data: List<ScryfallSetDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_page") val nextPage: String? = null,
)

@Serializable
data class ScryfallSetDto(
    val code: String,
    val name: String,
    @SerialName("set_type") val setType: String = "expansion",
    @SerialName("released_at") val releasedAt: String? = null,
    @SerialName("card_count") val cardCount: Int = 0,
    @SerialName("icon_svg_uri") val iconSvgUri: String? = null,
    @SerialName("parent_set_code") val parentSetCode: String? = null,
    val digital: Boolean = false,
) {
    fun toSetRecord(): SetRecord = SetRecord(
        code = code.lowercase(),
        name = name,
        setType = setType,
        releasedAt = releasedAt,
        cardCount = cardCount,
        iconSvgUri = iconSvgUri,
        parentSetCode = parentSetCode?.lowercase(),
        isDigital = digital,
    )
}

@Serializable
data class ScryfallImageUrisDto(
    val small: String? = null,
    val normal: String? = null,
    val large: String? = null,
    @SerialName("art_crop") val artCrop: String? = null,
)

@Serializable
data class ScryfallCardFaceDto(
    val name: String,
    @SerialName("mana_cost") val manaCost: String? = null,
    @SerialName("type_line") val typeLine: String? = null,
    @SerialName("oracle_text") val oracleText: String? = null,
    val colors: List<String> = emptyList(),
    val power: String? = null,
    val toughness: String? = null,
    val loyalty: String? = null,
    val defense: String? = null,
    @SerialName("image_uris") val imageUris: ScryfallImageUrisDto? = null,
)

@Serializable
data class ScryfallRelatedCardDto(
    val id: String,
    val component: String = "combo_piece",
    val name: String,
)

@Serializable
data class ScryfallPricesDto(
    val usd: String? = null,
    @SerialName("usd_foil") val usdFoil: String? = null,
    @SerialName("usd_etched") val usdEtched: String? = null,
    val eur: String? = null,
    @SerialName("eur_foil") val eurFoil: String? = null,
    val tix: String? = null,
)

@Serializable
data class ScryfallCardDto(
    val id: String,
    @SerialName("oracle_id") val oracleId: String? = null,
    val name: String,
    @SerialName("printed_name") val printedName: String? = null,
    val lang: String = "en",
    val set: String,
    @SerialName("collector_number") val collectorNumber: String = "",
    val layout: String = "normal",
    @SerialName("mana_cost") val manaCost: String? = null,
    val cmc: Double? = null,
    @SerialName("type_line") val typeLine: String? = null,
    @SerialName("oracle_text") val oracleText: String? = null,
    val colors: List<String>? = null,
    @SerialName("color_identity") val colorIdentity: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val rarity: String = "common",
    val finishes: List<String> = listOf("nonfoil"),
    @SerialName("frame_effects") val frameEffects: List<String> = emptyList(),
    @SerialName("border_color") val borderColor: String? = null,
    val artist: String? = null,
    @SerialName("released_at") val releasedAt: String? = null,
    val power: String? = null,
    val toughness: String? = null,
    val loyalty: String? = null,
    val defense: String? = null,
    @SerialName("edhrec_rank") val edhrecRank: Int? = null,
    val reserved: Boolean = false,
    val promo: Boolean = false,
    @SerialName("image_uris") val imageUris: ScryfallImageUrisDto? = null,
    @SerialName("card_faces") val cardFaces: List<ScryfallCardFaceDto> = emptyList(),
    @SerialName("all_parts") val allParts: List<ScryfallRelatedCardDto> = emptyList(),
    val legalities: Map<String, String> = emptyMap(),
    val prices: ScryfallPricesDto? = null,
    @SerialName("cardmarket_id") val cardmarketId: Long? = null,
    @SerialName("tcgplayer_id") val tcgplayerId: Long? = null,
) {
    fun toImportItem(updatedAtMillis: Long): CatalogCardImportItem {
        val resolvedOracleId = oracleId ?: id
        val frontFace = cardFaces.firstOrNull()
        val effectiveImageUris = imageUris ?: frontFace?.imageUris
        val resolvedColorsMask = when {
            colors != null -> ManaColor.fromCodes(colors)
            cardFaces.isNotEmpty() -> cardFaces.fold(0) { acc, f -> acc or ManaColor.fromCodes(f.colors) }
            else -> 0
        }
        val finishesMask = finishes.fold(0) { acc, f ->
            acc or CardFinish.fromDbKey(f).bit
        }.let { if (it == 0) CardFinish.NONFOIL.bit else it }

        val mappedFaces = cardFaces.mapIndexed { idx, face ->
            CardFaceRecord(
                scryfallId = id,
                faceIndex = idx,
                name = face.name,
                manaCost = face.manaCost,
                typeLine = face.typeLine ?: typeLine.orEmpty(),
                oracleText = face.oracleText,
                colorsMask = ManaColor.fromCodes(face.colors),
                power = face.power,
                toughness = face.toughness,
                loyalty = face.loyalty,
                defense = face.defense,
                imageUriSmall = face.imageUris?.small,
                imageUriNormal = face.imageUris?.normal,
                imageUriLarge = face.imageUris?.large,
            )
        }

        val mappedParts = allParts
            .filter { it.id != id }
            .map { part ->
                CardPartRecord(
                    scryfallId = id,
                    relatedScryfallId = part.id,
                    component = part.component,
                    relatedName = part.name,
                )
            }

        val basePrices = buildList {
            prices?.eur?.toDoubleOrNull()?.let { v ->
                add(CardPriceRecord(id, PriceStore.CARDMARKET, CardFinish.NONFOIL, Currency.EUR, v, null, null, null, updatedAtMillis))
            }
            prices?.eurFoil?.toDoubleOrNull()?.let { v ->
                add(CardPriceRecord(id, PriceStore.CARDMARKET, CardFinish.FOIL, Currency.EUR, v, null, null, null, updatedAtMillis))
            }
            prices?.usd?.toDoubleOrNull()?.let { v ->
                add(CardPriceRecord(id, PriceStore.TCGPLAYER, CardFinish.NONFOIL, Currency.USD, v, null, null, null, updatedAtMillis))
            }
            prices?.usdFoil?.toDoubleOrNull()?.let { v ->
                add(CardPriceRecord(id, PriceStore.TCGPLAYER, CardFinish.FOIL, Currency.USD, v, null, null, null, updatedAtMillis))
            }
            prices?.usdEtched?.toDoubleOrNull()?.let { v ->
                add(CardPriceRecord(id, PriceStore.TCGPLAYER, CardFinish.ETCHED, Currency.USD, v, null, null, null, updatedAtMillis))
            }
            prices?.tix?.toDoubleOrNull()?.let { v ->
                add(CardPriceRecord(id, PriceStore.CARDHOARDER, CardFinish.NONFOIL, Currency.TIX, v, null, null, null, updatedAtMillis))
            }
        }

        val isToken = layout == "token" || layout == "double_faced_token" || layout == "emblem"

        return CatalogCardImportItem(
            scryfallId = id,
            oracleId = resolvedOracleId,
            name = name,
            printedName = printedName,
            lang = lang,
            setCode = set.lowercase(),
            collectorNumber = collectorNumber,
            layout = layout,
            manaCost = manaCost ?: frontFace?.manaCost,
            cmc = cmc ?: 0.0,
            typeLine = typeLine ?: frontFace?.typeLine.orEmpty(),
            oracleText = oracleText ?: frontFace?.oracleText,
            colorsMask = resolvedColorsMask,
            colorIdentityMask = ManaColor.fromCodes(colorIdentity),
            keywordsCsv = keywords.joinToString(","),
            rarity = rarity.lowercase(),
            finishesMask = finishesMask,
            frameEffectsCsv = frameEffects.joinToString(","),
            borderColor = borderColor,
            artist = artist,
            releasedAt = releasedAt,
            power = power ?: frontFace?.power,
            toughness = toughness ?: frontFace?.toughness,
            loyalty = loyalty ?: frontFace?.loyalty,
            defense = defense ?: frontFace?.defense,
            edhrecRank = edhrecRank,
            isToken = isToken,
            isReserved = reserved,
            isPromo = promo,
            imageUriSmall = effectiveImageUris?.small,
            imageUriNormal = effectiveImageUris?.normal,
            imageUriLarge = effectiveImageUris?.large,
            imageUriArtCrop = effectiveImageUris?.artCrop,
            cardmarketId = cardmarketId,
            tcgplayerId = tcgplayerId,
            faces = mappedFaces,
            parts = mappedParts,
            legalities = legalities,
            basePrices = basePrices,
        )
    }
}

@Serializable
data class ScryfallCardLegalityDto(
    val id: String,
    @SerialName("oracle_id") val oracleId: String? = null,
    val legalities: Map<String, String> = emptyMap(),
)

@Serializable
data class MtgJsonMetaEnvelopeDto(
    val data: MtgJsonMetaDataDto,
)

@Serializable
data class MtgJsonMetaDataDto(
    val date: String,
    val version: String,
)

@Serializable
data class FrankfurterRatesDto(
    val base: String = "EUR",
    val date: String = "",
    val rates: Map<String, Double> = emptyMap(),
)
