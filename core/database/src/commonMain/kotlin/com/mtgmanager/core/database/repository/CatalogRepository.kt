package com.mtgmanager.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.mtgmanager.core.database.catalog.CatalogDatabase
import com.mtgmanager.core.model.CardFaceRecord
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardLayout
import com.mtgmanager.core.model.CardPartRecord
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.CardPrintingSummary
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CardScanCandidate
import com.mtgmanager.core.model.CardScannerParser
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogSearchFilter
import com.mtgmanager.core.model.CatalogSearchScope
import com.mtgmanager.core.model.CatalogStats
import com.mtgmanager.core.model.ColorMatchMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.ImportResolutionReport
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.ParsedCardLine
import com.mtgmanager.core.model.ParsedWebCardDrop
import com.mtgmanager.core.model.PriceConverter
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.ResolvedImportItem
import com.mtgmanager.core.model.ResolvedWebCard
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.model.WebCardDropParser
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

data class CatalogSyncMetaRecord(
    val sourceKey: String,
    val etag: String?,
    val lastModified: String?,
    val remoteUpdatedAt: String?,
    val localSyncedAt: Long?,
    val recordCount: Long,
    val lastStatus: String,
)

data class CatalogCardLookup(
    val scryfallId: String,
    val oracleId: String,
    val name: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val manaCost: String?,
    val cmc: Double,
    val typeLine: String,
    val oracleText: String? = null,
    val rarity: CardRarity,
    val colorsMask: Int,
    val colorIdentityMask: Int,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val imageUriArtCrop: String? = null,
    val pricesByFinish: Map<CardFinish, Double?>,
    val priceCurrency: Currency,
) {
    fun priceForFinish(finish: CardFinish): Double? =
        pricesByFinish[finish] ?: pricesByFinish[CardFinish.NONFOIL]
}

class CatalogRepository(
    private val db: CatalogDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries = db.catalogQueries

    fun observeStats(): Flow<CatalogStats> = combine(
        queries.countCards().asFlow().mapToOne(ioDispatcher),
        queries.countSets().asFlow().mapToOne(ioDispatcher),
        queries.countPrices().asFlow().mapToOne(ioDispatcher),
        queries.countLegalities().asFlow().mapToOne(ioDispatcher),
        queries.selectAllSyncMeta().asFlow().mapToList(ioDispatcher),
    ) { cardCount, setCount, priceCount, legalityCount, metas ->
        val catalogSync = metas.firstOrNull { it.source_key == SOURCE_SCRYFALL_DEFAULT_CARDS }?.local_synced_at
        val mtgJsonSync = metas.firstOrNull { it.source_key == SOURCE_MTGJSON_PRICES_TODAY }?.local_synced_at
        val legalitySync = metas.firstOrNull { it.source_key == SOURCE_SCRYFALL_LEGALITIES }?.local_synced_at
        val lastPriceSync = listOfNotNull(catalogSync, mtgJsonSync).maxOrNull()
        val lastLegalitySync = listOfNotNull(catalogSync, legalitySync).maxOrNull()
        val eurToUsd = queries.selectFxRate(FX_PAIR_EUR_USD).executeAsOneOrNull() ?: DEFAULT_EUR_TO_USD
        CatalogStats(
            cardCount = cardCount,
            setCount = setCount,
            priceCount = priceCount,
            legalityCount = legalityCount,
            lastCatalogSyncAt = catalogSync,
            lastPriceSyncAt = lastPriceSync,
            lastLegalitySyncAt = lastLegalitySync,
            eurToUsdRate = eurToUsd,
        )
    }

    suspend fun getSyncMeta(sourceKey: String): CatalogSyncMetaRecord? = withContext(ioDispatcher) {
        queries.selectSyncMeta(sourceKey).executeAsOneOrNull()?.let { row ->
            CatalogSyncMetaRecord(
                sourceKey = row.source_key,
                etag = row.etag,
                lastModified = row.last_modified,
                remoteUpdatedAt = row.remote_updated_at,
                localSyncedAt = row.local_synced_at,
                recordCount = row.record_count,
                lastStatus = row.last_status,
            )
        }
    }

    suspend fun saveSyncMeta(meta: CatalogSyncMetaRecord) = withContext(ioDispatcher) {
        queries.upsertSyncMeta(
            source_key = meta.sourceKey,
            etag = meta.etag,
            last_modified = meta.lastModified,
            remote_updated_at = meta.remoteUpdatedAt,
            local_synced_at = meta.localSyncedAt,
            record_count = meta.recordCount,
            last_status = meta.lastStatus,
        )
    }

    suspend fun upsertSets(sets: List<SetRecord>) = withContext(ioDispatcher) {
        if (sets.isEmpty()) return@withContext
        db.transaction {
            sets.forEach { set ->
                queries.upsertSet(
                    code = set.code,
                    name = set.name,
                    set_type = set.setType,
                    released_at = set.releasedAt,
                    card_count = set.cardCount.toLong(),
                    icon_svg_uri = set.iconSvgUri,
                    parent_set_code = set.parentSetCode,
                    is_digital = if (set.isDigital) 1L else 0L,
                )
            }
        }
    }

    suspend fun upsertCardsBatch(
        cards: List<CatalogCardImportItem>,
        updatedAtMillis: Long,
        seenOracleIds: MutableSet<String>? = null,
        updateFtsPerCard: Boolean = true,
    ) = withContext(ioDispatcher) {
        if (cards.isEmpty()) return@withContext
        db.transaction {
            cards.forEach { card ->
                queries.upsertCard(
                    scryfall_id = card.scryfallId,
                    oracle_id = card.oracleId,
                    mtgjson_uuid = null,
                    name = card.name,
                    printed_name = card.printedName,
                    lang = card.lang,
                    set_code = card.setCode,
                    collector_number = card.collectorNumber,
                    layout = card.layout,
                    mana_cost = card.manaCost,
                    cmc = card.cmc,
                    type_line = card.typeLine,
                    oracle_text = card.oracleText,
                    colors_mask = card.colorsMask.toLong(),
                    color_identity_mask = card.colorIdentityMask.toLong(),
                    keywords_csv = card.keywordsCsv,
                    rarity = card.rarity,
                    finishes_mask = card.finishesMask.toLong(),
                    frame_effects_csv = card.frameEffectsCsv,
                    border_color = card.borderColor,
                    artist = card.artist,
                    released_at = card.releasedAt,
                    power = card.power,
                    toughness = card.toughness,
                    loyalty = card.loyalty,
                    defense = card.defense,
                    edhrec_rank = card.edhrecRank?.toLong(),
                    is_token = if (card.isToken) 1L else 0L,
                    is_reserved = if (card.isReserved) 1L else 0L,
                    is_promo = if (card.isPromo) 1L else 0L,
                    image_uri_small = card.imageUriSmall,
                    image_uri_normal = card.imageUriNormal,
                    image_uri_large = card.imageUriLarge,
                    image_uri_art_crop = card.imageUriArtCrop,
                    cardmarket_id = card.cardmarketId,
                    tcgplayer_id = card.tcgplayerId,
                )

                if (card.faces.isNotEmpty()) {
                    queries.deleteCardFaces(card.scryfallId)
                    card.faces.forEach { face ->
                        queries.insertCardFace(
                            scryfall_id = face.scryfallId,
                            face_index = face.faceIndex.toLong(),
                            name = face.name,
                            mana_cost = face.manaCost,
                            type_line = face.typeLine,
                            oracle_text = face.oracleText,
                            colors_mask = face.colorsMask.toLong(),
                            power = face.power,
                            toughness = face.toughness,
                            loyalty = face.loyalty,
                            defense = face.defense,
                            image_uri_small = face.imageUriSmall,
                            image_uri_normal = face.imageUriNormal,
                            image_uri_large = face.imageUriLarge,
                        )
                    }
                }

                if (card.parts.isNotEmpty()) {
                    queries.deleteCardParts(card.scryfallId)
                    card.parts.forEach { part ->
                        queries.insertCardPart(
                            scryfall_id = part.scryfallId,
                            related_scryfall_id = part.relatedScryfallId,
                            component = part.component,
                            related_name = part.relatedName,
                        )
                    }
                }

                if (updateFtsPerCard) {
                    val aggregatedFacesText = card.faces.joinToString(" ") { face ->
                        listOfNotNull(face.name, face.typeLine, face.oracleText).joinToString(" ")
                    }
                    queries.deleteFtsEntry(card.scryfallId)
                    queries.insertFtsEntry(
                        scryfall_id = card.scryfallId,
                        name = card.name,
                        printed_name = card.printedName.orEmpty(),
                        type_line = card.typeLine,
                        oracle_text = card.oracleText.orEmpty(),
                        faces_text = aggregatedFacesText,
                        set_code = card.setCode,
                    )
                }

                val shouldWriteLegalities = seenOracleIds == null || seenOracleIds.add(card.oracleId)
                if (shouldWriteLegalities) {
                    card.legalities.forEach { (format, status) ->
                        queries.upsertLegality(
                            oracle_id = card.oracleId,
                            format = format,
                            status = status,
                            updated_at = updatedAtMillis,
                        )
                    }
                }

                card.basePrices.forEach { price ->
                    queries.upsertPrice(
                        scryfall_id = price.scryfallId,
                        provider = price.provider.dbKey,
                        finish = price.finish.dbKey,
                        currency = price.currency.code,
                        price_primary = price.pricePrimary,
                        price_low = price.priceLow,
                        price_avg = price.priceAvg,
                        price_buylist = price.priceBuylist,
                        updated_at = price.updatedAt,
                    )
                }
            }
        }
    }

    suspend fun upsertLegalitiesBatch(
        entries: List<Pair<String, Map<String, String>>>,
        updatedAtMillis: Long,
    ) = withContext(ioDispatcher) {
        if (entries.isEmpty()) return@withContext
        db.transaction {
            entries.forEach { (oracleId, legalities) ->
                legalities.forEach { (format, status) ->
                    queries.upsertLegality(
                        oracle_id = oracleId,
                        format = format,
                        status = status,
                        updated_at = updatedAtMillis,
                    )
                }
            }
        }
    }

    /**
     * Rebuilds the entire FTS5 search index in one bulk SQL operation (O(N) ~1-2s for 100k+ cards),
     * avoiding O(N^2) per-row unindexed DELETE scans during bulk catalog import.
     */
    suspend fun rebuildFtsIndex() = withContext(ioDispatcher) {
        db.transaction {
            queries.clearFts()
            queries.rebuildFtsFromCards()
        }
    }

    suspend fun updateMtgJsonMappingsBatch(pairs: List<Pair<String, String>>) = withContext(ioDispatcher) {
        if (pairs.isEmpty()) return@withContext
        db.transaction {
            pairs.forEach { (mtgJsonUuid, scryfallId) ->
                queries.updateCardMtgJsonUuid(mtgjson_uuid = mtgJsonUuid, scryfall_id = scryfallId)
            }
        }
    }

    suspend fun getMtgJsonToScryfallMap(): Map<String, String> = withContext(ioDispatcher) {
        val rows = queries.selectAllMtgJsonMappings().executeAsList()
        val map = HashMap<String, String>(rows.size)
        rows.forEach { row ->
            val uuid = row.mtgjson_uuid
            if (!uuid.isNullOrBlank()) {
                map[uuid] = row.scryfall_id
            }
        }
        map
    }

    suspend fun upsertPricesBatch(prices: List<CardPriceRecord>) = withContext(ioDispatcher) {
        if (prices.isEmpty()) return@withContext
        db.transaction {
            prices.forEach { price ->
                queries.upsertPrice(
                    scryfall_id = price.scryfallId,
                    provider = price.provider.dbKey,
                    finish = price.finish.dbKey,
                    currency = price.currency.code,
                    price_primary = price.pricePrimary,
                    price_low = price.priceLow,
                    price_avg = price.priceAvg,
                    price_buylist = price.priceBuylist,
                    updated_at = price.updatedAt,
                )
            }
        }
    }

    suspend fun upsertFxRates(eurToUsd: Double, updatedAtMillis: Long) = withContext(ioDispatcher) {
        if (eurToUsd <= 0.0) return@withContext
        db.transaction {
            queries.upsertFxRate(FX_PAIR_EUR_USD, eurToUsd, updatedAtMillis)
            queries.upsertFxRate(FX_PAIR_USD_EUR, 1.0 / eurToUsd, updatedAtMillis)
        }
    }

    suspend fun getEurToUsdRate(): Double = withContext(ioDispatcher) {
        queries.selectFxRate(FX_PAIR_EUR_USD).executeAsOneOrNull() ?: DEFAULT_EUR_TO_USD
    }

    suspend fun getAllSets(): List<SetRecord> = withContext(ioDispatcher) {
        queries.selectAllSets().executeAsList().map { s ->
            SetRecord(
                code = s.code,
                name = s.name,
                setType = s.set_type,
                releasedAt = s.released_at,
                cardCount = s.card_count.toInt(),
                iconSvgUri = s.icon_svg_uri,
                parentSetCode = s.parent_set_code,
                isDigital = s.is_digital != 0L,
            )
        }
    }

    suspend fun getRecentMajorSets(limit: Long = 12L): List<SetRecord> = withContext(ioDispatcher) {
        queries.selectRecentMajorSets(limit = limit).executeAsList().map { s ->
            SetRecord(
                code = s.code,
                name = s.name,
                setType = s.set_type,
                releasedAt = s.released_at,
                cardCount = s.card_count.toInt(),
                iconSvgUri = s.icon_svg_uri,
                parentSetCode = s.parent_set_code,
                isDigital = s.is_digital != 0L,
            )
        }
    }

    suspend fun getFeaturedCardsForSet(
        setCode: String,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
        limit: Long = 12L,
    ): List<CatalogCardSummary> = withContext(ioDispatcher) {
        val fx = getEurToUsdRate()
        queries.selectLatestFeaturedCardsForSet(
            provider = store.dbKey,
            setCode = setCode.trim().lowercase(),
            limit = limit,
        ).executeAsList().map { row ->
            val rawPrice = pickMetric(row.price_primary, row.price_low, row.price_avg, metric)
            val sourceCurrency = row.price_currency?.let(Currency::fromCode) ?: store.nativeCurrency
            val converted = PriceConverter.convert(rawPrice, sourceCurrency, displayCurrency, fx)
            CatalogCardSummary(
                scryfallId = row.scryfall_id,
                oracleId = row.oracle_id,
                name = row.name,
                setCode = row.set_code.uppercase(),
                setName = row.set_name,
                collectorNumber = row.collector_number,
                manaCost = row.mana_cost,
                cmc = row.cmc,
                typeLine = row.type_line,
                rarity = CardRarity.fromDbKey(row.rarity),
                layout = CardLayout.fromDbKey(row.layout),
                colorIdentityMask = row.color_identity_mask.toInt(),
                imageUriSmall = row.image_uri_small,
                imageUriNormal = row.image_uri_normal,
                imageUriArtCrop = row.image_uri_art_crop,
                primaryPrice = converted.amount,
                priceCurrency = converted.currency,
            )
        }
    }

    suspend fun searchCards(
        query: String,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
        limit: Long = 120L,
    ): List<CatalogCardSummary> = searchCards(
        filter = CatalogSearchFilter(query = query),
        store = store,
        metric = metric,
        displayCurrency = displayCurrency,
        limit = limit,
    )

    suspend fun searchCards(
        filter: CatalogSearchFilter,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
        limit: Long = 150L,
    ): List<CatalogCardSummary> = withContext(ioDispatcher) {
        val fx = getEurToUsdRate()
        val effectiveQuery = if (filter.searchScope != CatalogSearchScope.TEXT_KEYWORDS) {
            normalizeCardNameAlias(filter.query)
        } else {
            filter.query
        }
        val ftsQuery = buildFtsMatchQuery(effectiveQuery, filter.searchScope)
        val exactName = if (filter.searchScope != CatalogSearchScope.TEXT_KEYWORDS) {
            effectiveQuery.trim().lowercase().takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val prefixName = exactName?.let { "$it%" }
        val containsName = exactName?.let { "%$it%" }
        val sqlLimit = if (filter.searchScope == CatalogSearchScope.TEXT_KEYWORDS && ftsQuery != null) {
            (limit * 4L).coerceAtMost(600L)
        } else {
            limit
        }
        val requiredTextTokens = if (filter.searchScope == CatalogSearchScope.TEXT_KEYWORDS) {
            extractFtsTokens(effectiveQuery).map { it.lowercase() }
        } else {
            emptyList()
        }

        val effectiveColorMode = when {
            filter.colorMatchMode == ColorMatchMode.COLORLESS -> "colorless"
            filter.selectedColorsMask == 0 -> "all"
            else -> filter.colorMatchMode.dbKey
        }
        val typeLike = filter.typeContains.trim().takeIf { it.isNotEmpty() }?.let { "%${it.lowercase()}%" }
        val setCode = filter.setCode?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
        val artistLike = filter.artist?.trim()?.takeIf { it.isNotEmpty() }?.let { "%${it.lowercase()}%" }
        val includeTokensFlag = if (filter.includeTokens) 1L else 0L

        // Convert user price bounds from displayCurrency into store's native currency for SQL filtering
        val nativeMinPrice = filter.minPrice?.let {
            PriceConverter.convert(it, displayCurrency, store.nativeCurrency, fx).amount
        }
        val nativeMaxPrice = filter.maxPrice?.let {
            PriceConverter.convert(it, displayCurrency, store.nativeCurrency, fx).amount
        }

        if (ftsQuery == null) {
            queries.browseCardsFiltered(
                provider = store.dbKey,
                includeTokens = includeTokensFlag,
                colorMode = effectiveColorMode,
                colorsMask = filter.selectedColorsMask.toLong(),
                minCmc = filter.minCmc,
                maxCmc = filter.maxCmc,
                rarity = filter.rarity?.dbKey,
                typeLike = typeLike,
                setCode = setCode,
                artistLike = artistLike,
                legalFormat = filter.legalFormat?.dbKey,
                minPrice = nativeMinPrice,
                maxPrice = nativeMaxPrice,
                sortBy = filter.sortBy.dbKey,
                limit = limit,
            ).executeAsList().map { row ->
                val rawPrice = pickMetric(row.price_primary, row.price_low, row.price_avg, metric)
                val sourceCurrency = row.price_currency?.let(Currency::fromCode) ?: store.nativeCurrency
                val converted = PriceConverter.convert(rawPrice, sourceCurrency, displayCurrency, fx)
                CatalogCardSummary(
                    scryfallId = row.scryfall_id,
                    oracleId = row.oracle_id,
                    name = row.name,
                    setCode = row.set_code.uppercase(),
                    setName = row.set_name,
                    collectorNumber = row.collector_number,
                    manaCost = row.mana_cost,
                    cmc = row.cmc,
                    typeLine = row.type_line,
                    rarity = CardRarity.fromDbKey(row.rarity),
                    layout = CardLayout.fromDbKey(row.layout),
                    colorIdentityMask = row.color_identity_mask.toInt(),
                    imageUriSmall = row.image_uri_small,
                    imageUriNormal = row.image_uri_normal,
                    imageUriArtCrop = row.image_uri_art_crop,
                    primaryPrice = converted.amount,
                    priceCurrency = converted.currency,
                )
            }
        } else {
            val rows = queries.searchCardsFilteredFts(
                provider = store.dbKey,
                ftsQuery = ftsQuery,
                includeTokens = includeTokensFlag,
                colorMode = effectiveColorMode,
                colorsMask = filter.selectedColorsMask.toLong(),
                minCmc = filter.minCmc,
                maxCmc = filter.maxCmc,
                rarity = filter.rarity?.dbKey,
                typeLike = typeLike,
                setCode = setCode,
                artistLike = artistLike,
                legalFormat = filter.legalFormat?.dbKey,
                minPrice = nativeMinPrice,
                maxPrice = nativeMaxPrice,
                sortBy = filter.sortBy.dbKey,
                exactName = exactName,
                prefixName = prefixName.orEmpty(),
                containsName = containsName.orEmpty(),
                limit = sqlLimit,
            ).executeAsList()
            val filteredRows = if (requiredTextTokens.isNotEmpty()) {
                rows.filter { row ->
                    val haystack = "${row.oracle_text.orEmpty()} ${row.type_line} ${row.keywords_csv}".lowercase()
                    requiredTextTokens.all { token -> haystack.contains(token) }
                }
            } else {
                rows
            }
            filteredRows.map { row ->
                val rawPrice = pickMetric(row.price_primary, row.price_low, row.price_avg, metric)
                val sourceCurrency = row.price_currency?.let(Currency::fromCode) ?: store.nativeCurrency
                val converted = PriceConverter.convert(rawPrice, sourceCurrency, displayCurrency, fx)
                CatalogCardSummary(
                    scryfallId = row.scryfall_id,
                    oracleId = row.oracle_id,
                    name = row.name,
                    setCode = row.set_code.uppercase(),
                    setName = row.set_name,
                    collectorNumber = row.collector_number,
                    manaCost = row.mana_cost,
                    cmc = row.cmc,
                    typeLine = row.type_line,
                    rarity = CardRarity.fromDbKey(row.rarity),
                    layout = CardLayout.fromDbKey(row.layout),
                    colorIdentityMask = row.color_identity_mask.toInt(),
                    imageUriSmall = row.image_uri_small,
                    imageUriNormal = row.image_uri_normal,
                    imageUriArtCrop = row.image_uri_art_crop,
                    primaryPrice = converted.amount,
                    priceCurrency = converted.currency,
                )
            }.distinctBy { it.scryfallId }.take(limit.toInt())
        }
    }

    suspend fun getCardDetail(
        scryfallId: String,
        store: PriceStore = PriceStore.DEFAULT,
        metric: PriceMetric = PriceMetric.TREND,
        displayCurrency: Currency = Currency.EUR,
    ): CatalogCardDetail? = withContext(ioDispatcher) {
        val row = queries.selectCardDetailRow(scryfallId).executeAsOneOrNull() ?: return@withContext null
        val fx = getEurToUsdRate()
        val faces = queries.selectCardFaces(scryfallId).executeAsList().map { f ->
            CardFaceRecord(
                scryfallId = f.scryfall_id,
                faceIndex = f.face_index.toInt(),
                name = f.name,
                manaCost = f.mana_cost,
                typeLine = f.type_line,
                oracleText = f.oracle_text,
                colorsMask = f.colors_mask.toInt(),
                power = f.power,
                toughness = f.toughness,
                loyalty = f.loyalty,
                defense = f.defense,
                imageUriSmall = f.image_uri_small,
                imageUriNormal = f.image_uri_normal,
                imageUriLarge = f.image_uri_large,
            )
        }
        val parts = queries.selectCardParts(scryfallId).executeAsList().map { p ->
            CardPartRecord(
                scryfallId = p.scryfall_id,
                relatedScryfallId = p.related_scryfall_id,
                component = p.component,
                relatedName = p.related_name,
            )
        }
        val legalities = buildMap {
            queries.selectCardLegalities(row.oracle_id).executeAsList().forEach { l ->
                val format = MtgFormat.entries.firstOrNull { it.dbKey == l.format }
                if (format != null) {
                    put(format, LegalityStatus.fromDbKey(l.status))
                }
            }
        }
        val prices = queries.selectCardPrices(scryfallId).executeAsList().map { p ->
            CardPriceRecord(
                scryfallId = p.scryfall_id,
                provider = PriceStore.fromDbKey(p.provider),
                finish = CardFinish.fromDbKey(p.finish),
                currency = Currency.fromCode(p.currency),
                pricePrimary = p.price_primary,
                priceLow = p.price_low,
                priceAvg = p.price_avg,
                priceBuylist = p.price_buylist,
                updatedAt = p.updated_at,
            )
        }
        val reprintsByOracle = queries.selectCardReprints(
            provider = store.dbKey,
            oracleId = row.oracle_id,
        ).executeAsList().map { r ->
            val rawPrice = pickMetric(r.price_primary, r.price_low, r.price_avg, metric)
            val sourceCurrency = r.price_currency?.let(Currency::fromCode) ?: store.nativeCurrency
            val converted = PriceConverter.convert(rawPrice, sourceCurrency, displayCurrency, fx)
            CardPrintingSummary(
                scryfallId = r.scryfall_id,
                setCode = r.set_code.uppercase(),
                setName = r.set_name,
                collectorNumber = r.collector_number,
                releasedAt = r.released_at,
                rarity = CardRarity.fromDbKey(r.rarity),
                frameEffects = r.frame_effects_csv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                imageUriSmall = r.image_uri_small,
                primaryPrice = converted.amount,
                priceCurrency = converted.currency,
            )
        }

        // If an older imported entry matched an art_series card (different oracle_id), also include playable printings by name
        val reprints = if (reprintsByOracle.size <= 1 || row.layout == "art_series") {
            val baseName = row.name.substringBefore(" // ").trim().lowercase()
            val byName = queries.selectPlayableReprintsByName(
                provider = store.dbKey,
                nameLower = baseName,
                frontFaceLike = "$baseName // %",
            ).executeAsList().map { r ->
                val rawPrice = pickMetric(r.price_primary, r.price_low, r.price_avg, metric)
                val sourceCurrency = r.price_currency?.let(Currency::fromCode) ?: store.nativeCurrency
                val converted = PriceConverter.convert(rawPrice, sourceCurrency, displayCurrency, fx)
                CardPrintingSummary(
                    scryfallId = r.scryfall_id,
                    setCode = r.set_code.uppercase(),
                    setName = r.set_name,
                    collectorNumber = r.collector_number,
                    releasedAt = r.released_at,
                    rarity = CardRarity.fromDbKey(r.rarity),
                    frameEffects = r.frame_effects_csv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                    imageUriSmall = r.image_uri_small,
                    primaryPrice = converted.amount,
                    priceCurrency = converted.currency,
                )
            }
            (reprintsByOracle + byName).distinctBy { it.scryfallId }
        } else {
            reprintsByOracle
        }

        CatalogCardDetail(
            scryfallId = row.scryfall_id,
            oracleId = row.oracle_id,
            name = row.name,
            setCode = row.set_code.uppercase(),
            setName = row.set_name,
            collectorNumber = row.collector_number,
            manaCost = row.mana_cost,
            cmc = row.cmc,
            typeLine = row.type_line,
            oracleText = row.oracle_text,
            rarity = CardRarity.fromDbKey(row.rarity),
            layout = CardLayout.fromDbKey(row.layout),
            colorIdentityMask = row.color_identity_mask.toInt(),
            finishesMask = row.finishes_mask.toInt(),
            frameEffects = row.frame_effects_csv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            artist = row.artist,
            releasedAt = row.released_at,
            power = row.power,
            toughness = row.toughness,
            loyalty = row.loyalty,
            defense = row.defense,
            imageUriNormal = row.image_uri_normal,
            imageUriLarge = row.image_uri_large,
            faces = faces,
            parts = parts,
            legalities = legalities,
            prices = prices,
            reprints = reprints,
        )
    }

    suspend fun getCardsMetadataByIds(
        scryfallIds: Collection<String>,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Map<String, CatalogCardLookup> = withContext(ioDispatcher) {
        val uniqueIds = scryfallIds.distinct()
        if (uniqueIds.isEmpty()) return@withContext emptyMap()
        val fx = getEurToUsdRate()

        val result = HashMap<String, CatalogCardLookup>(uniqueIds.size)
        // Chunk in batches of 400 to stay well under SQLite's bind variable limit (999)
        uniqueIds.chunked(400).forEach { chunk ->
            val cardRows = queries.selectCardsByIds(chunk).executeAsList()
            val priceRows = queries.selectPricesForCardsAndProvider(
                provider = store.dbKey,
                scryfallIds = chunk,
            ).executeAsList()

            val pricesByCardFinish = HashMap<Pair<String, CardFinish>, Pair<Double?, Currency>>()
            priceRows.forEach { p ->
                val finish = CardFinish.fromDbKey(p.finish)
                val raw = pickMetric(p.price_primary, p.price_low, p.price_avg, metric)
                val conv = PriceConverter.convert(
                    amount = raw,
                    fromCurrency = Currency.fromCode(p.currency),
                    toCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency,
                    eurToUsdRate = fx,
                )
                pricesByCardFinish[p.scryfall_id to finish] = conv.amount to conv.currency
            }

            cardRows.forEach { row ->
                result[row.scryfall_id] = CatalogCardLookup(
                    scryfallId = row.scryfall_id,
                    oracleId = row.oracle_id,
                    name = row.name,
                    setCode = row.set_code.uppercase(),
                    setName = row.set_name,
                    collectorNumber = row.collector_number,
                    manaCost = row.mana_cost,
                    cmc = row.cmc,
                    typeLine = row.type_line,
                    oracleText = row.oracle_text,
                    rarity = CardRarity.fromDbKey(row.rarity),
                    colorsMask = row.colors_mask.toInt(),
                    colorIdentityMask = row.color_identity_mask.toInt(),
                    imageUriSmall = row.image_uri_small,
                    imageUriNormal = row.image_uri_normal,
                    imageUriArtCrop = row.image_uri_art_crop,
                    pricesByFinish = mapOf(
                        CardFinish.NONFOIL to (pricesByCardFinish[row.scryfall_id to CardFinish.NONFOIL]?.first),
                        CardFinish.FOIL to (pricesByCardFinish[row.scryfall_id to CardFinish.FOIL]?.first),
                        CardFinish.ETCHED to (pricesByCardFinish[row.scryfall_id to CardFinish.ETCHED]?.first),
                    ),
                    priceCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency,
                )
            }
        }
        val effectiveCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
        uniqueIds.forEach { scryfallId ->
            if (scryfallId !in result) {
                StarterSeedData.fallbackMetadataByScryfallId[scryfallId]?.let { fallback ->
                    result[scryfallId] = fallback.toLookup(effectiveCurrency)
                }
            }
        }
        result
    }

    suspend fun getLegalitiesForFormat(
        oracleIds: Collection<String>,
        format: MtgFormat,
    ): Map<String, LegalityStatus> = withContext(ioDispatcher) {
        val unique = oracleIds.distinct()
        if (unique.isEmpty()) return@withContext emptyMap()
        val result = HashMap<String, LegalityStatus>(unique.size)
        unique.chunked(400).forEach { chunk ->
            queries.selectLegalitiesForOraclesAndFormat(
                format = format.dbKey,
                oracleIds = chunk,
            ).executeAsList().forEach { row ->
                result[row.oracle_id] = LegalityStatus.fromDbKey(row.status)
            }
        }
        result
    }

    suspend fun getCardNamesByOracleIds(
        oracleIds: Collection<String>,
    ): Map<String, String> = withContext(ioDispatcher) {
        val unique = oracleIds.filter { it.isNotBlank() }.distinct()
        if (unique.isEmpty()) return@withContext emptyMap()
        val result = HashMap<String, String>(unique.size)
        unique.chunked(400).forEach { chunk ->
            queries.selectCardNamesByOracleIds(oracle_id = chunk)
                .executeAsList()
                .forEach { row ->
                    result[row.oracle_id] = row.name
                }
        }
        result
    }

    /**
     * Resolves parsed TXT/CSV lines offline against `catalog.db` with 4-tier matching:
     * 1. Exact Scryfall ID
     * 2. Exact (set_code, collector_number)
     * 3. Exact (name or DFC front face, set_code)
     * 4. Exact name/DFC front face -> FTS5 diacritic-insensitive fallback
     */
    suspend fun resolveImportedLines(
        fileName: String,
        detectedFormat: String,
        lines: List<ParsedCardLine>,
    ): ImportResolutionReport = withContext(ioDispatcher) {
        val resolved = mutableListOf<ResolvedImportItem>()
        val unresolved = mutableListOf<ParsedCardLine>()

        lines.forEach { line ->
            val match = resolveSingleLine(line)
            if (match != null) {
                resolved += match
            } else {
                unresolved += line
            }
        }

        ImportResolutionReport(
            fileName = fileName,
            detectedFormat = detectedFormat,
            resolved = resolved,
            unresolved = unresolved,
        )
    }

    private fun resolveSingleLine(line: ParsedCardLine): ResolvedImportItem? {
        // 1. Exact Scryfall ID
        line.scryfallId?.takeIf { it.isNotBlank() }?.let { id ->
            queries.selectCardForImportById(id).executeAsOneOrNull()?.let { r ->
                return ResolvedImportItem(line, r.scryfall_id, r.oracle_id, r.name, r.set_code.uppercase(), r.collector_number, r.image_uri_small)
            }
        }

        val set = line.setCode?.lowercase()?.takeIf { it.isNotBlank() }
        val num = line.collectorNumber?.trim()?.takeIf { it.isNotBlank() }

        // 2. Exact (set, collector_number)
        if (set != null && num != null) {
            queries.selectCardForImportBySetCollector(set, num).executeAsOneOrNull()?.let { r ->
                return ResolvedImportItem(line, r.scryfall_id, r.oracle_id, r.name, r.set_code.uppercase(), r.collector_number, r.image_uri_small)
            }
        }

        val normalizedRawName = line.cardName.trim()
            .replace(Regex("""(?<!/)\s*/\s*(?!/)"""), " // ")
        val nameLower = normalizedRawName.lowercase()
        if (nameLower.isEmpty()) return null
        val frontFaceLike = "$nameLower // %"

        // 3. Exact name + set
        if (set != null) {
            queries.selectCardForImportByNameAndSet(set, nameLower, frontFaceLike).executeAsOneOrNull()?.let { r ->
                return ResolvedImportItem(line, r.scryfall_id, r.oracle_id, r.name, r.set_code.uppercase(), r.collector_number, r.image_uri_small)
            }
        }

        // 4a. Exact name (any set)
        queries.selectCardForImportByName(nameLower, frontFaceLike).executeAsOneOrNull()?.let { r ->
            return ResolvedImportItem(line, r.scryfall_id, r.oracle_id, r.name, r.set_code.uppercase(), r.collector_number, r.image_uri_small)
        }

        // 4b. Diacritic-insensitive FTS5 fallback (e.g. "Lim-Dul's Vault" -> "Lim-Dûl's Vault")
        val fts = buildFtsMatchQuery(line.cardName) ?: return null
        queries.selectCardForImportByFts(fts).executeAsOneOrNull()?.let { r ->
            return ResolvedImportItem(line, r.scryfall_id, r.oracle_id, r.name, r.set_code.uppercase(), r.collector_number, r.image_uri_small)
        }

        return null
    }

    /**
     * Offline camera OCR matcher against `catalog.db`:
     * 1. Exact (set_code, collector_number) when bottom collector info is legible
     * 2. Exact title (+ optional set code)
     * 3. FTS4 prefix search ranked by normalized Levenshtein + token similarity (>= 0.72)
     */
    suspend fun matchScannedCard(
        candidate: CardScanCandidate,
        store: PriceStore = PriceStore.DEFAULT,
        metric: PriceMetric = PriceMetric.TREND,
        displayCurrency: Currency = Currency.EUR,
        lockedSetCodes: Set<String> = emptySet(),
    ): CatalogCardDetail? {
        val lockedLower = lockedSetCodes.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val matchedScryfallId = withContext(ioDispatcher) {
            val setLower = candidate.setCodeHint?.lowercase()?.takeIf { it.isNotBlank() }
            val setCandidates = (listOfNotNull(candidate.setCodeHint) + candidate.allSetCodeCandidates)
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
            val collectorCandidates = (listOfNotNull(candidate.collectorNumberHint) + candidate.allCollectorNumberCandidates)
                .flatMap { raw ->
                    val clean = raw.trim()
                    val stripped = clean.trimStart('0')
                    listOfNotNull(clean.takeIf { it.isNotEmpty() }, stripped.takeIf { it.isNotEmpty() && it != clean })
                }
                .distinct()

            // 1a. If user locked one or more sets (Set Locking), try (lockedSet, collectorNumber) first!
            if (lockedLower.isNotEmpty() && collectorCandidates.isNotEmpty()) {
                val orderedLocked = (setCandidates.filter { it in lockedLower } + lockedLower).distinct()
                for (s in orderedLocked) {
                    for (num in collectorCandidates) {
                        queries.selectCardForImportBySetCollector(s, num).executeAsOneOrNull()?.let {
                            return@withContext it.scryfall_id
                        }
                    }
                }
            }

            // 1b. Exact (set_code, collector_number) across all extracted footer candidates —
            // 100% language-independent offline match (handles Italian, Japanese, German, etc.!)
            for (s in setCandidates) {
                for (num in collectorCandidates) {
                    queries.selectCardForImportBySetCollector(s, num).executeAsOneOrNull()?.let {
                        return@withContext it.scryfall_id
                    }
                }
            }

            // 2. Exact title matches (preferring locked sets first, then detected set, then any set)
            for (title in candidate.titleCandidates) {
                val nameLower = title.trim().lowercase()
                if (nameLower.length < 3) continue
                val frontFaceLike = "$nameLower // %"

                if (lockedLower.isNotEmpty()) {
                    for (lockedSet in lockedLower) {
                        queries.selectCardForImportByNameAndSet(lockedSet, nameLower, frontFaceLike)
                            .executeAsOneOrNull()?.let { return@withContext it.scryfall_id }
                    }
                }
                if (setLower != null) {
                    queries.selectCardForImportByNameAndSet(setLower, nameLower, frontFaceLike)
                        .executeAsOneOrNull()?.let { return@withContext it.scryfall_id }
                }
                queries.selectCardForImportByName(nameLower, frontFaceLike)
                    .executeAsOneOrNull()?.let { return@withContext it.scryfall_id }
            }

            // 3. FTS4 fuzzy search with typo-tolerant token fallback + similarity threshold
            var bestId: String? = null
            var bestScore = 0.72

            fun evaluateFtsQuery(ftsQuery: String, title: String) {
                val hits = runCatching {
                    queries.selectCardsForScannerByFts(ftsQuery).executeAsList()
                }.getOrDefault(emptyList())

                for (row in hits) {
                    val nameScore = CardScannerParser.similarityScore(title, row.name)
                    val printedScore = row.printed_name?.let { CardScannerParser.similarityScore(title, it) } ?: 0.0
                    val rowSetLower = row.set_code.lowercase()
                    val lockBonus = if (lockedLower.isNotEmpty() && rowSetLower in lockedLower) 0.10 else 0.0
                    val setBonus = if (setLower != null && rowSetLower == setLower) 0.06 else 0.0
                    val score = maxOf(nameScore, printedScore) + lockBonus + setBonus
                    if (score > bestScore) {
                        bestScore = score
                        bestId = row.scryfall_id
                    }
                }
            }

            for (title in candidate.titleCandidates) {
                if (title.length < 3) continue

                // 3a. Full phrase AND prefix match
                buildFtsMatchQuery(title)?.let { fullFts ->
                    evaluateFtsQuery(fullFts, title)
                }
                if (bestScore >= 0.94) break

                // 3b. Typo-tolerant fallback: when 1 word has an OCR typo (e.g. "Wefrstalker Ardent"),
                // query individual significant words and short prefixes, then rank by full-title similarity!
                val words = extractFtsTokens(title)
                val fallbackQueries = buildList {
                    // Individual words >= 4 chars (longest first, most distinctive)
                    words.filter { it.length >= 4 }
                        .sortedByDescending { it.length }
                        .take(3)
                        .forEach { word -> add("$word*") }
                    // Prefix of first word (3-4 chars) + second word if multi-word
                    if (words.size >= 2 && words[0].length >= 4) {
                        add("${words[0].take(3)}* ${words[1]}*")
                        if (words[1].length >= 4) {
                            add("${words[0]}* ${words[1].take(3)}*")
                        }
                        add("${words[0].take(4)}*")
                    } else if (words.size == 1 && words[0].length >= 4) {
                        add("${words[0].take(4)}*")
                    }
                }.distinct()

                for (q in fallbackQueries) {
                    evaluateFtsQuery(q, title)
                    if (bestScore >= 0.90) break
                }
                if (bestScore >= 0.90) break
            }
            bestId
        } ?: return null

        val detail = getCardDetail(
            scryfallId = matchedScryfallId,
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        ) ?: return null

        // If user locked set(s) and we matched another printing of the same card, snap to the locked set's printing!
        if (lockedLower.isNotEmpty() && detail.setCode.lowercase() !in lockedLower) {
            val lockedReprint = detail.reprints.firstOrNull { it.setCode.lowercase() in lockedLower }
            if (lockedReprint != null) {
                return getCardDetail(
                    scryfallId = lockedReprint.scryfallId,
                    store = store,
                    metric = metric,
                    displayCurrency = displayCurrency,
                ) ?: detail
            }
        }
        return detail
    }

    /**
     * Resolves a card already identified by Scryfall multilingual API (e.g., Italian card name)
     * back into our local `catalog.db` with full Cardmarket prices & reprints.
     */
    suspend fun resolveLocalizedHitToLocalDetail(
        englishName: String,
        setCode: String?,
        collectorNumber: String?,
        store: PriceStore = PriceStore.DEFAULT,
        metric: PriceMetric = PriceMetric.TREND,
        displayCurrency: Currency = Currency.EUR,
        lockedSetCodes: Set<String> = emptySet(),
    ): CatalogCardDetail? {
        val lockedLower = lockedSetCodes.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val scryfallId = withContext(ioDispatcher) {
            val setLower = setCode?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            val num = collectorNumber?.trim()?.takeIf { it.isNotBlank() }
            if (setLower != null && num != null) {
                queries.selectCardForImportBySetCollector(setLower, num).executeAsOneOrNull()?.let {
                    return@withContext it.scryfall_id
                }
            }
            val nameLower = englishName.trim().lowercase()
            val frontFaceLike = "$nameLower // %"
            for (lockedSet in lockedLower) {
                queries.selectCardForImportByNameAndSet(lockedSet, nameLower, frontFaceLike)
                    .executeAsOneOrNull()?.let { return@withContext it.scryfall_id }
            }
            if (setLower != null) {
                queries.selectCardForImportByNameAndSet(setLower, nameLower, frontFaceLike)
                    .executeAsOneOrNull()?.let { return@withContext it.scryfall_id }
            }
            queries.selectCardForImportByName(nameLower, frontFaceLike)
                .executeAsOneOrNull()?.scryfall_id
        } ?: return null

        return getCardDetail(
            scryfallId = scryfallId,
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
    }

    /**
     * Batch-resolves EDHREC recommended cards against `catalog.db` in a single indexed
     * `name COLLATE NOCASE IN (...)` batch query (plus fast FTS4 fallback only for DFC front-face names),
     * avoiding per-card table scans across 120k+ rows.
     */
    suspend fun resolveCardsByOracleOrName(
        cards: List<Pair<String?, String>>,
        store: PriceStore,
        metric: PriceMetric,
        displayCurrency: Currency,
    ): Map<String, CatalogCardLookup> = withContext(ioDispatcher) {
        if (cards.isEmpty()) return@withContext emptyMap()

        val distinctNames = cards.map { it.second.trim() }.filter { it.isNotEmpty() }.distinct()
        val scryfallByNormName = HashMap<String, String>(distinctNames.size)

        // 1. Single indexed batch query by exact card name (case-insensitive via idx_cards_name_nocase)
        distinctNames.chunked(350).forEach { chunk ->
            queries.selectRepresentativeCardsByNames(chunk).executeAsList().forEach { row ->
                val norm = row.name.trim().lowercase()
                scryfallByNormName.putIfAbsent(norm, row.scryfall_id)
                val front = row.name.substringBefore(" // ").trim().lowercase()
                if (front != norm) {
                    scryfallByNormName.putIfAbsent(front, row.scryfall_id)
                }
            }
        }

        // 2. Fast FTS4 fallback only for the few unresolved DFC/split cards (usually < 5 cards)
        val unresolved = distinctNames.filter { it.lowercase() !in scryfallByNormName }
        unresolved.forEach { rawName ->
            val norm = rawName.lowercase()
            val front = rawName.substringBefore(" // ").trim().lowercase()
            val ftsQuery = buildFtsMatchQuery(front)
            if (ftsQuery != null) {
                val hits = queries.selectCardsForScannerByFts(ftsQuery).executeAsList()
                val match = hits.firstOrNull {
                    val hName = it.name.trim().lowercase()
                    hName == norm || hName == front || hName.startsWith("$front // ")
                }
                if (match != null) {
                    scryfallByNormName[norm] = match.scryfall_id
                }
            }
        }

        val metadataById = getCardsMetadataByIds(
            scryfallIds = scryfallByNormName.values.distinct(),
            store = store,
            metric = metric,
            displayCurrency = displayCurrency,
        )
        scryfallByNormName.mapNotNull { (norm, scryId) ->
            metadataById[scryId]?.let { norm to it }
        }.toMap()
    }

    /**
     * Resolves a card dragged from EDHREC or another MTG web page against `catalog.db`:
     * 1. Exact Scryfall UUID (preserves exact dragged printing)
     * 2. Exact `(set_code, collector_number)`
     * 3. Exact card name (including alias normalization and DFC front face)
     * 4. EDHREC slug (exact name match, then possessive-safe FTS4 queries)
     * 5. FTS4 fuzzy fallback on `cardName`
     */
    suspend fun resolveWebCardDrop(drop: ParsedWebCardDrop): ResolvedWebCard? = withContext(ioDispatcher) {
        // 1. Exact Scryfall UUID
        drop.scryfallId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.let { id ->
            loadResolvedWebCard(id)?.let { return@withContext it }
        }

        val setLower = drop.setCode?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val num = drop.collectorNumber?.trim()?.takeIf { it.isNotEmpty() }

        // 2. Exact (set_code, collector_number)
        if (setLower != null && num != null) {
            queries.selectCardForImportBySetCollector(setLower, num).executeAsOneOrNull()?.let { r ->
                loadResolvedWebCard(r.scryfall_id)?.let { return@withContext it }
            }
        }

        // 3. Exact card name
        val rawName = drop.cardName?.trim()?.takeIf { it.isNotEmpty() }
        if (rawName != null) {
            val normalizedName = normalizeCardNameAlias(rawName)
            val candidates = buildList {
                add(normalizedName)
                if (normalizedName.contains(" // ")) {
                    add(normalizedName.substringBefore(" // ").trim())
                } else if (normalizedName.contains(" / ")) {
                    add(normalizedName.substringBefore(" / ").trim())
                }
            }.map { it.lowercase() }.filter { it.isNotEmpty() }.distinct()

            for (nameLower in candidates) {
                val frontFaceLike = "$nameLower // %"
                if (setLower != null) {
                    queries.selectCardForImportByNameAndSet(setLower, nameLower, frontFaceLike)
                        .executeAsOneOrNull()?.let { r ->
                            loadResolvedWebCard(r.scryfall_id)?.let { return@withContext it }
                        }
                }
                queries.selectCardForImportByName(nameLower, frontFaceLike)
                    .executeAsOneOrNull()?.let { r ->
                        loadResolvedWebCard(r.scryfall_id)?.let { return@withContext it }
                    }
            }
        }

        // 4. EDHREC slug resolution (apostrophe / diacritic / split / DFC safe)
        val slug = drop.edhrecSlug?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (slug != null) {
            val slugAsSpaces = slug.replace('-', ' ')
            queries.selectCardForImportByName(slugAsSpaces, "$slugAsSpaces // %")
                .executeAsOneOrNull()?.let { r ->
                    loadResolvedWebCard(r.scryfall_id)?.let { return@withContext it }
                }

            val ftsReserved = setOf("AND", "OR", "NOT", "NEAR")
            val rawTokens = slug.split('-')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.uppercase() !in ftsReserved }

            if (rawTokens.isNotEmpty()) {
                val possessiveTrimmed = rawTokens.map { tok ->
                    if (tok.length >= 4 && tok.endsWith('s')) tok.dropLast(1) else tok
                }
                val ftsQueries = buildList {
                    add(rawTokens.joinToString(" ") { "name:$it*" })
                    if (possessiveTrimmed != rawTokens) {
                        add(possessiveTrimmed.joinToString(" ") { "name:$it*" })
                    }
                    if (rawTokens.size > 3) {
                        val distinctive = possessiveTrimmed
                            .filter { it.length >= 4 }
                            .sortedByDescending { it.length }
                            .take(3)
                        if (distinctive.isNotEmpty()) {
                            add(distinctive.joinToString(" ") { "name:$it*" })
                        }
                    }
                }.distinct()

                var bestId: String? = null
                var bestScore = 0.85
                for (q in ftsQueries) {
                    val hits = runCatching {
                        queries.selectCardsForScannerByFts(q).executeAsList()
                    }.getOrDefault(emptyList())
                    for (row in hits) {
                        if (WebCardDropParser.matchesEdhrecSlug(row.name, slug)) {
                            loadResolvedWebCard(row.scryfall_id)?.let { return@withContext it }
                        }
                        val score = maxOf(
                            CardScannerParser.similarityScore(slugAsSpaces, row.name),
                            CardScannerParser.similarityScore(slugAsSpaces, row.name.substringBefore(" // ")),
                        )
                        if (score >= bestScore) {
                            bestScore = score
                            bestId = row.scryfall_id
                        }
                    }
                }
                if (bestId != null) {
                    loadResolvedWebCard(bestId)?.let { return@withContext it }
                }
            }
        }

        // 5. FTS4 fuzzy fallback on cardName
        if (rawName != null) {
            val ftsQuery = buildFtsMatchQuery(rawName, CatalogSearchScope.NAME)
            if (ftsQuery != null) {
                val hits = runCatching {
                    queries.selectCardsForScannerByFts(ftsQuery).executeAsList()
                }.getOrDefault(emptyList())
                var bestId: String? = null
                var bestScore = 0.84
                for (row in hits) {
                    val nameScore = CardScannerParser.similarityScore(rawName, row.name)
                    val frontScore = CardScannerParser.similarityScore(rawName, row.name.substringBefore(" // "))
                    val printedScore = row.printed_name?.let { CardScannerParser.similarityScore(rawName, it) } ?: 0.0
                    val score = maxOf(nameScore, frontScore, printedScore)
                    if (score >= bestScore) {
                        bestScore = score
                        bestId = row.scryfall_id
                    }
                }
                if (bestId != null) {
                    loadResolvedWebCard(bestId)?.let { return@withContext it }
                }
            }
        }

        null
    }

    private fun loadResolvedWebCard(scryfallId: String): ResolvedWebCard? {
        val row = queries.selectCardDetailRow(scryfallId).executeAsOneOrNull() ?: return null
        return ResolvedWebCard(
            scryfallId = row.scryfall_id,
            oracleId = row.oracle_id,
            name = row.name,
            setCode = row.set_code.uppercase(),
            collectorNumber = row.collector_number,
            imageUriSmall = row.image_uri_small,
            imageUriNormal = row.image_uri_normal,
            availableFinishesMask = row.finishes_mask.toInt(),
        )
    }

    private fun pickMetric(primary: Double?, low: Double?, avg: Double?, metric: PriceMetric): Double? = when (metric) {
        PriceMetric.TREND -> primary ?: avg ?: low
        PriceMetric.LOW -> low ?: primary
        PriceMetric.AVG -> avg ?: primary
    }

    companion object {
        const val SOURCE_SCRYFALL_SETS = "scryfall_sets"
        const val SOURCE_SCRYFALL_DEFAULT_CARDS = "scryfall_default_cards"
        const val SOURCE_SCRYFALL_LEGALITIES = "scryfall_legalities"
        const val SOURCE_MTGJSON_IDENTIFIERS = "mtgjson_identifiers"
        const val SOURCE_MTGJSON_PRICES_TODAY = "mtgjson_prices_today"
        const val SOURCE_SUPABASE_PRICE_DELTA = "supabase_price_delta"
        const val SOURCE_FX_RATES = "fx_rates"

        const val FX_PAIR_EUR_USD = "EUR_USD"
        const val FX_PAIR_USD_EUR = "USD_EUR"
        const val DEFAULT_EUR_TO_USD = 1.08

        private val ITALIAN_BASIC_LAND_ALIASES: Map<String, String> = mapOf(
            "pianura" to "Plains",
            "pianura base" to "Plains",
            "pianure" to "Plains",
            "basic plains" to "Plains",
            "isola" to "Island",
            "isola base" to "Island",
            "isole" to "Island",
            "basic island" to "Island",
            "palude" to "Swamp",
            "palude base" to "Swamp",
            "paludi" to "Swamp",
            "basic swamp" to "Swamp",
            "montagna" to "Mountain",
            "montagna base" to "Mountain",
            "montagne" to "Mountain",
            "basic mountain" to "Mountain",
            "foresta" to "Forest",
            "foresta base" to "Forest",
            "foreste" to "Forest",
            "basic forest" to "Forest",
            "distese" to "Wastes",
            "distese base" to "Wastes",
            "basic wastes" to "Wastes",
            "pianura innevata" to "Snow-Covered Plains",
            "isola innevata" to "Snow-Covered Island",
            "palude innevata" to "Snow-Covered Swamp",
            "montagna innevata" to "Snow-Covered Mountain",
            "foresta innevata" to "Snow-Covered Forest",
            "distese innevate" to "Snow-Covered Wastes",
        )

        /**
         * Maps common Italian/English basic-land shorthand (e.g. "pianura base") to its canonical English card name.
         */
        fun normalizeCardNameAlias(raw: String): String {
            val normalized = raw.trim().replace(Regex("\\s+"), " ").lowercase()
            return ITALIAN_BASIC_LAND_ALIASES[normalized] ?: raw
        }

        /**
         * Safely converts free-form user input into an FTS4-compatible prefix MATCH expression.
         * Strips non-alphanumeric punctuation and skips FTS boolean keywords so MATCH never throws.
         */
        fun extractFtsTokens(raw: String): List<String> {
            val reserved = setOf("AND", "OR", "NOT", "NEAR")
            return raw.trim()
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.uppercase() !in reserved }
        }

        fun buildFtsMatchQuery(raw: String, scope: CatalogSearchScope = CatalogSearchScope.ALL): String? {
            val normalized = if (scope == CatalogSearchScope.NAME) normalizeCardNameAlias(raw) else raw
            val tokens = extractFtsTokens(normalized)
            if (tokens.isEmpty()) return null
            return if (scope == CatalogSearchScope.NAME) {
                tokens.joinToString(" ") { token -> "name:$token*" }
            } else {
                tokens.joinToString(" ") { token -> "$token*" }
            }
        }
    }
}
