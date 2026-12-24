package com.mtgmanager.core.network

import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.network.dto.ScryfallBulkDataItemDto
import com.mtgmanager.core.network.dto.ScryfallBulkDataListDto
import com.mtgmanager.core.network.dto.ScryfallCardDto
import com.mtgmanager.core.network.dto.ScryfallCardLegalityDto
import com.mtgmanager.core.network.dto.ScryfallSetListDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

data class StreamSyncOutcome(
    val notModified: Boolean,
    val recordCount: Long,
    val etag: String?,
    val lastModified: String?,
)

object ScryfallBulkStreamParser {
    private val json: Json = NetworkClientFactory.sharedJson

    /**
     * Streams Scryfall NDJSON / JSONL (1 card JSON object per line) or a JSON array line-by-line
     * with O(1) memory overhead, delivering batches of [batchSize] cards to [onBatch].
     */
    suspend fun parseJsonLinesStream(
        inputStream: InputStream,
        updatedAtMillis: Long,
        batchSize: Int = 500,
        onBatch: suspend (batch: List<CatalogCardImportItem>, totalParsed: Long) -> Unit,
    ): Long {
        val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8), 64 * 1024)
        val batch = ArrayList<CatalogCardImportItem>(batchSize)
        var total = 0L

        while (true) {
            currentCoroutineContext().ensureActive()
            val rawLine = reader.readLine() ?: break
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed == "[" || trimmed == "]") continue
            val cleanLine = if (trimmed.endsWith(",")) trimmed.dropLast(1) else trimmed
            if (!cleanLine.startsWith("{")) continue

            val dto = runCatching {
                json.decodeFromString(ScryfallCardDto.serializer(), cleanLine)
            }.getOrNull() ?: continue

            batch.add(dto.toImportItem(updatedAtMillis))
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

    suspend fun parseLegalitiesJsonLinesStream(
        inputStream: InputStream,
        batchSize: Int = 2000,
        onBatch: suspend (batch: List<Pair<String, Map<String, String>>>, totalParsed: Long) -> Unit,
    ): Long {
        val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8), 64 * 1024)
        val batch = ArrayList<Pair<String, Map<String, String>>>(batchSize)
        var total = 0L

        while (true) {
            currentCoroutineContext().ensureActive()
            val rawLine = reader.readLine() ?: break
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed == "[" || trimmed == "]") continue
            val cleanLine = if (trimmed.endsWith(",")) trimmed.dropLast(1) else trimmed
            if (!cleanLine.startsWith("{")) continue

            val dto = runCatching {
                json.decodeFromString(ScryfallCardLegalityDto.serializer(), cleanLine)
            }.getOrNull() ?: continue

            val oracleId = dto.oracleId ?: dto.id
            if (dto.legalities.isEmpty()) continue
            batch.add(oracleId to dto.legalities)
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
}

class ScryfallApiClient(
    private val httpClient: HttpClient,
    private val streamDownloadClient: StreamDownloadClient,
    private val rateLimiter: ScryfallRateLimiter = ScryfallRateLimiter(),
) {
    suspend fun fetchBulkDataDescriptor(type: String = "default_cards"): ScryfallBulkDataItemDto {
        val list: ScryfallBulkDataListDto = rateLimiter.throttle {
            httpClient.get(NetworkConfig.SCRYFALL_BULK_DATA_URL) {
                header("User-Agent", NetworkConfig.USER_AGENT)
                header("Accept", NetworkConfig.ACCEPT_JSON)
            }.body()
        }
        return list.data.firstOrNull { it.type == type }
            ?: error(tr("Bulk data '$type' non trovato su Scryfall", "Bulk data '$type' not found on Scryfall"))
    }

    suspend fun fetchAllSets(): List<SetRecord> {
        val allSets = mutableListOf<SetRecord>()
        var nextUrl: String? = NetworkConfig.SCRYFALL_SETS_URL

        while (nextUrl != null) {
            val url = nextUrl
            val page: ScryfallSetListDto = rateLimiter.throttle {
                httpClient.get(url) {
                    header("User-Agent", NetworkConfig.USER_AGENT)
                    header("Accept", NetworkConfig.ACCEPT_JSON)
                }.body()
            }
            allSets.addAll(page.data.map { it.toSetRecord() })
            nextUrl = if (page.hasMore) page.nextPage else null
        }
        return allSets
    }

    suspend fun streamDefaultCardsBulk(
        downloadUrl: String,
        ifNoneMatch: String?,
        updatedAtMillis: Long,
        batchSize: Int = 2000,
        onDownloadProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
        onBatch: suspend (batch: List<CatalogCardImportItem>, totalParsed: Long) -> Unit,
    ): StreamSyncOutcome = withContext(Dispatchers.IO) {
        when (
            val downloaded = streamDownloadClient.downloadToTempFile(
                url = downloadUrl,
                prefix = "scryfall-default-cards-",
                ifNoneMatch = ifNoneMatch,
                onProgress = onDownloadProgress,
            )
        ) {
            is FileDownloadResult.NotModified -> StreamSyncOutcome(
                notModified = true,
                recordCount = 0L,
                etag = ifNoneMatch,
                lastModified = null,
            )

            is FileDownloadResult.Downloaded -> {
                try {
                    val total = streamDownloadClient.openDecodedFile(downloaded.file).use { stream ->
                        ScryfallBulkStreamParser.parseJsonLinesStream(
                            inputStream = stream,
                            updatedAtMillis = updatedAtMillis,
                            batchSize = batchSize,
                            onBatch = onBatch,
                        )
                    }
                    StreamSyncOutcome(
                        notModified = false,
                        recordCount = total,
                        etag = downloaded.etag,
                        lastModified = downloaded.lastModified,
                    )
                } finally {
                    runCatching { downloaded.file.delete() }
                }
            }
        }
    }

    suspend fun streamOracleCardsLegalities(
        downloadUrl: String,
        ifNoneMatch: String?,
        batchSize: Int = 2000,
        onDownloadProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
        onBatch: suspend (batch: List<Pair<String, Map<String, String>>>, totalParsed: Long) -> Unit,
    ): StreamSyncOutcome = withContext(Dispatchers.IO) {
        when (
            val downloaded = streamDownloadClient.downloadToTempFile(
                url = downloadUrl,
                prefix = "scryfall-oracle-legalities-",
                ifNoneMatch = ifNoneMatch,
                onProgress = onDownloadProgress,
            )
        ) {
            is FileDownloadResult.NotModified -> StreamSyncOutcome(
                notModified = true,
                recordCount = 0L,
                etag = ifNoneMatch,
                lastModified = null,
            )

            is FileDownloadResult.Downloaded -> {
                try {
                    val total = streamDownloadClient.openDecodedFile(downloaded.file).use { stream ->
                        ScryfallBulkStreamParser.parseLegalitiesJsonLinesStream(
                            inputStream = stream,
                            batchSize = batchSize,
                            onBatch = onBatch,
                        )
                    }
                    StreamSyncOutcome(
                        notModified = false,
                        recordCount = total,
                        etag = downloaded.etag,
                        lastModified = downloaded.lastModified,
                    )
                } finally {
                    runCatching { downloaded.file.delete() }
                }
            }
        }
    }
}
