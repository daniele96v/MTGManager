package com.mtgmanager.core.network

import com.fasterxml.jackson.core.JsonFactory
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonToken
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.network.dto.MtgJsonMetaDataDto
import com.mtgmanager.core.network.dto.MtgJsonMetaEnvelopeDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

object MtgJsonStreamParser {
    private val jsonFactory = JsonFactory()

    /**
     * Streams MTGJSON `cardIdentifiers.csv` line-by-line and emits `(mtgjsonUuid, scryfallId)` batches.
     */
    suspend fun parseCardIdentifiersCsv(
        inputStream: InputStream,
        batchSize: Int = 2000,
        onBatch: suspend (batch: List<Pair<String, String>>, totalMapped: Long) -> Unit,
    ): Long {
        val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8), 64 * 1024)
        val headerLine = reader.readLine() ?: return 0L
        val headers = headerLine.split(",")
        val uuidIdx = headers.indexOf("uuid")
        val scryfallIdx = headers.indexOf("scryfallId")
        if (uuidIdx < 0 || scryfallIdx < 0) {
            error(tr("Colonne uuid/scryfallId mancanti in cardIdentifiers.csv", "Missing uuid/scryfallId columns in cardIdentifiers.csv"))
        }

        val batch = ArrayList<Pair<String, String>>(batchSize)
        var total = 0L

        while (true) {
            currentCoroutineContext().ensureActive()
            val line = reader.readLine() ?: break
            if (line.isBlank()) continue
            val cols = line.split(",")
            if (cols.size <= maxOf(uuidIdx, scryfallIdx)) continue
            val uuid = cols[uuidIdx].trim()
            val scryfallId = cols[scryfallIdx].trim()
            if (uuid.isEmpty() || scryfallId.isEmpty()) continue

            batch.add(uuid to scryfallId)
            total++
            if (batch.size >= batchSize) {
                onBatch(batch.toList(), total)
                batch.clear()
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(batch.toList(), total)
            batch.clear()
        }
        return total
    }

    /**
     * Streams MTGJSON `AllPricesToday.json` with a Jackson pull-parser (O(1) RAM) and extracts
     * Cardmarket (EUR), TCGplayer (USD), Card Kingdom (USD retail + buylist), and Cardhoarder (TIX).
     */
    suspend fun parseAllPricesToday(
        inputStream: InputStream,
        uuidToScryfallId: Map<String, String>,
        updatedAtMillis: Long,
        batchSize: Int = 1000,
        onBatch: suspend (batch: List<CardPriceRecord>, totalPrices: Long) -> Unit,
    ): Long {
        val batch = ArrayList<CardPriceRecord>(batchSize)
        var totalPrices = 0L

        jsonFactory.createParser(inputStream).use { parser ->
            if (parser.nextToken() != JsonToken.START_OBJECT) return 0L

            while (parser.nextToken() != JsonToken.END_OBJECT) {
                currentCoroutineContext().ensureActive()
                val rootField = parser.currentName()
                parser.nextToken()
                if (rootField == "data" && parser.currentToken == JsonToken.START_OBJECT) {
                    while (parser.nextToken() != JsonToken.END_OBJECT) {
                        currentCoroutineContext().ensureActive()
                        val mtgJsonUuid = parser.currentName()
                        parser.nextToken() // START_OBJECT for this card UUID
                        val scryfallId = uuidToScryfallId[mtgJsonUuid]
                        if (scryfallId == null || parser.currentToken != JsonToken.START_OBJECT) {
                            parser.skipChildren()
                            continue
                        }

                        parseCardFormatsObject(parser, scryfallId, updatedAtMillis, batch)
                        if (batch.size >= batchSize) {
                            totalPrices += batch.size
                            onBatch(batch.toList(), totalPrices)
                            batch.clear()
                        }
                    }
                } else {
                    parser.skipChildren()
                }
            }
        }

        if (batch.isNotEmpty()) {
            totalPrices += batch.size
            onBatch(batch.toList(), totalPrices)
            batch.clear()
        }
        return totalPrices
    }

    private fun parseCardFormatsObject(
        parser: JsonParser,
        scryfallId: String,
        updatedAtMillis: Long,
        out: MutableList<CardPriceRecord>,
    ) {
        while (parser.nextToken() != JsonToken.END_OBJECT) {
            val formatType = parser.currentName() // "paper" or "mtgo"
            parser.nextToken()
            if ((formatType == "paper" || formatType == "mtgo") && parser.currentToken == JsonToken.START_OBJECT) {
                parseProvidersObject(parser, formatType, scryfallId, updatedAtMillis, out)
            } else {
                parser.skipChildren()
            }
        }
    }

    private fun parseProvidersObject(
        parser: JsonParser,
        formatType: String,
        scryfallId: String,
        updatedAtMillis: Long,
        out: MutableList<CardPriceRecord>,
    ) {
        while (parser.nextToken() != JsonToken.END_OBJECT) {
            val providerName = parser.currentName()
            parser.nextToken()
            val store = mapProvider(formatType, providerName)
            if (store == null || parser.currentToken != JsonToken.START_OBJECT) {
                parser.skipChildren()
                continue
            }

            var currency = store.nativeCurrency
            val retailByFinish = HashMap<CardFinish, Double>()
            val buylistByFinish = HashMap<CardFinish, Double>()

            while (parser.nextToken() != JsonToken.END_OBJECT) {
                val field = parser.currentName()
                parser.nextToken()
                when (field) {
                    "currency" -> {
                        val raw = parser.valueAsString
                        if (store != PriceStore.CARDHOARDER && !raw.isNullOrBlank()) {
                            currency = Currency.fromCode(raw)
                        }
                    }

                    "retail" -> if (parser.currentToken == JsonToken.START_OBJECT) {
                        parseFinishMap(parser, retailByFinish)
                    } else {
                        parser.skipChildren()
                    }

                    "buylist" -> if (parser.currentToken == JsonToken.START_OBJECT) {
                        parseFinishMap(parser, buylistByFinish)
                    } else {
                        parser.skipChildren()
                    }

                    else -> parser.skipChildren()
                }
            }

            val allFinishes = retailByFinish.keys + buylistByFinish.keys
            allFinishes.forEach { finish ->
                val retail = retailByFinish[finish]
                val buylist = buylistByFinish[finish]
                if (retail != null || buylist != null) {
                    out.add(
                        CardPriceRecord(
                            scryfallId = scryfallId,
                            provider = store,
                            finish = finish,
                            currency = currency,
                            pricePrimary = retail,
                            priceLow = null,
                            priceAvg = null,
                            priceBuylist = buylist,
                            updatedAt = updatedAtMillis,
                        ),
                    )
                }
            }
        }
    }

    private fun parseFinishMap(
        parser: JsonParser,
        target: MutableMap<CardFinish, Double>,
    ) {
        while (parser.nextToken() != JsonToken.END_OBJECT) {
            val finishKey = parser.currentName() // normal, foil, etched
            parser.nextToken()
            val finish = when (finishKey) {
                "normal", "nonfoil" -> CardFinish.NONFOIL
                "foil" -> CardFinish.FOIL
                "etched" -> CardFinish.ETCHED
                else -> null
            }
            if (finish == null || parser.currentToken != JsonToken.START_OBJECT) {
                parser.skipChildren()
                continue
            }
            var latestDate = ""
            var latestPrice: Double? = null
            while (parser.nextToken() != JsonToken.END_OBJECT) {
                val dateKey = parser.currentName()
                parser.nextToken()
                val priceValue = when (parser.currentToken) {
                    JsonToken.VALUE_NUMBER_FLOAT, JsonToken.VALUE_NUMBER_INT -> parser.doubleValue
                    else -> null
                }
                if (priceValue != null && dateKey >= latestDate) {
                    latestDate = dateKey
                    latestPrice = priceValue
                }
            }
            if (latestPrice != null) {
                target[finish] = latestPrice
            }
        }
    }

    private fun mapProvider(formatType: String, providerName: String): PriceStore? = when {
        formatType == "paper" && providerName == "cardmarket" -> PriceStore.CARDMARKET
        formatType == "paper" && providerName == "tcgplayer" -> PriceStore.TCGPLAYER
        formatType == "paper" && providerName == "cardkingdom" -> PriceStore.CARD_KINGDOM
        formatType == "mtgo" && providerName == "cardhoarder" -> PriceStore.CARDHOARDER
        else -> null
    }
}

class MtgJsonApiClient(
    private val httpClient: HttpClient,
    private val streamDownloadClient: StreamDownloadClient,
) {
    suspend fun fetchMeta(): MtgJsonMetaDataDto {
        val envelope: MtgJsonMetaEnvelopeDto = httpClient.get(NetworkConfig.MTGJSON_META_URL) {
            header("User-Agent", NetworkConfig.USER_AGENT)
            header("Accept", NetworkConfig.ACCEPT_JSON)
        }.body()
        return envelope.data
    }

    suspend fun streamCardIdentifiers(
        ifNoneMatch: String?,
        batchSize: Int = 4000,
        onDownloadProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
        onBatch: suspend (batch: List<Pair<String, String>>, totalMapped: Long) -> Unit,
    ): StreamSyncOutcome = withContext(Dispatchers.IO) {
        when (
            val downloaded = streamDownloadClient.downloadToTempFile(
                url = NetworkConfig.MTGJSON_IDENTIFIERS_CSV_GZ_URL,
                prefix = "mtgjson-identifiers-",
                ifNoneMatch = ifNoneMatch,
                onProgress = onDownloadProgress,
            )
        ) {
            is FileDownloadResult.NotModified -> StreamSyncOutcome(true, 0L, ifNoneMatch, null)
            is FileDownloadResult.Downloaded -> {
                try {
                    val total = streamDownloadClient.openDecodedFile(downloaded.file).use { stream ->
                        MtgJsonStreamParser.parseCardIdentifiersCsv(
                            inputStream = stream,
                            batchSize = batchSize,
                            onBatch = onBatch,
                        )
                    }
                    StreamSyncOutcome(false, total, downloaded.etag, downloaded.lastModified)
                } finally {
                    runCatching { downloaded.file.delete() }
                }
            }
        }
    }

    suspend fun streamAllPricesToday(
        ifNoneMatch: String?,
        uuidToScryfallId: Map<String, String>,
        updatedAtMillis: Long,
        batchSize: Int = 2000,
        onDownloadProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
        onBatch: suspend (batch: List<CardPriceRecord>, totalPrices: Long) -> Unit,
    ): StreamSyncOutcome = withContext(Dispatchers.IO) {
        when (
            val downloaded = streamDownloadClient.downloadToTempFile(
                url = NetworkConfig.MTGJSON_ALL_PRICES_TODAY_GZ_URL,
                prefix = "mtgjson-prices-",
                ifNoneMatch = ifNoneMatch,
                onProgress = onDownloadProgress,
            )
        ) {
            is FileDownloadResult.NotModified -> StreamSyncOutcome(true, 0L, ifNoneMatch, null)
            is FileDownloadResult.Downloaded -> {
                try {
                    val total = streamDownloadClient.openDecodedFile(downloaded.file).use { stream ->
                        MtgJsonStreamParser.parseAllPricesToday(
                            inputStream = stream,
                            uuidToScryfallId = uuidToScryfallId,
                            updatedAtMillis = updatedAtMillis,
                            batchSize = batchSize,
                            onBatch = onBatch,
                        )
                    }
                    StreamSyncOutcome(false, total, downloaded.etag, downloaded.lastModified)
                } finally {
                    runCatching { downloaded.file.delete() }
                }
            }
        }
    }
}
