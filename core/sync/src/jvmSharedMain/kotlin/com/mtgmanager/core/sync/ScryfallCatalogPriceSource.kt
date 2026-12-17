package com.mtgmanager.core.sync

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CatalogSyncMetaRecord
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CatalogSyncStage
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.network.ScryfallApiClient

class ScryfallCatalogPriceSource(
    private val scryfallApiClient: ScryfallApiClient,
    private val catalogRepository: CatalogRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : PriceSource {

    override val id: String = CatalogRepository.SOURCE_SCRYFALL_DEFAULT_CARDS
    override val displayName: String = "Scryfall Bulk (Catalogo + Legalità + Prezzi base)"
    override val supportsCatalogMetadata: Boolean = true

    override suspend fun sync(
        forceRefresh: Boolean,
        onProgress: (CatalogSyncProgress) -> Unit,
    ): PriceSourceSyncResult {
        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.CHECKING,
                isRunning = true,
                message = tr("Verifica disponibilità bulk Scryfall…", "Checking Scryfall bulk data…"),
            ),
        )

        val descriptor = scryfallApiClient.fetchBulkDataDescriptor(type = "default_cards")
        val existingMeta = catalogRepository.getSyncMeta(CatalogRepository.SOURCE_SCRYFALL_DEFAULT_CARDS)

        if (!forceRefresh && existingMeta?.remoteUpdatedAt == descriptor.updatedAt && existingMeta.recordCount > 0L) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = existingMeta.recordCount,
                summary = tr("Catalogo Scryfall già aggiornato (${descriptor.updatedAt})", "Scryfall catalog already up to date (${descriptor.updatedAt})"),
            )
        }

        val now = clockMillis()

        // 1. Sync sets metadata first so set names & release dates are ready
        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.SYNCING_SETS,
                isRunning = true,
                message = tr("Download lista espansioni MTG da Scryfall…", "Downloading MTG sets list from Scryfall…"),
            ),
        )
        val sets = scryfallApiClient.fetchAllSets()
        catalogRepository.upsertSets(sets)
        catalogRepository.saveSyncMeta(
            CatalogSyncMetaRecord(
                sourceKey = CatalogRepository.SOURCE_SCRYFALL_SETS,
                etag = null,
                lastModified = null,
                remoteUpdatedAt = descriptor.updatedAt,
                localSyncedAt = now,
                recordCount = sets.size.toLong(),
                lastStatus = "ok",
            ),
        )

        // 2. Stream default_cards JSONL.gz with O(1) RAM overhead
        val downloadUri = descriptor.preferredDownloadUri
        if (downloadUri.isBlank()) {
            error(tr("URL di download bulk Scryfall mancante", "Missing Scryfall bulk download URL"))
        }

        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.SYNCING_CATALOG,
                isRunning = true,
                message = tr("Download pacchetto Scryfall (~80 MB)…", "Downloading Scryfall bundle (~80 MB)…"),
                processedItems = 0L,
            ),
        )

        val seenOracleIds = HashSet<String>(40_000)
        val outcome = scryfallApiClient.streamDefaultCardsBulk(
            downloadUrl = downloadUri,
            ifNoneMatch = if (forceRefresh) null else existingMeta?.etag,
            updatedAtMillis = now,
            batchSize = 2000,
            onDownloadProgress = { read, total ->
                val mbRead = read / (1024 * 1024)
                val mbTotal = if (total > 0L) total / (1024 * 1024) else 80L
                val dlFraction = if (total > 0L) (read.toFloat() / total.toFloat()).coerceIn(0f, 1f) * 0.40f else null
                onProgress(
                    CatalogSyncProgress(
                        stage = CatalogSyncStage.SYNCING_CATALOG,
                        isRunning = true,
                        message = tr("Download Scryfall: $mbRead / $mbTotal MB…", "Downloading Scryfall: $mbRead / $mbTotal MB…"),
                        progressFraction = dlFraction,
                    ),
                )
            },
        ) { batch, totalParsed ->
            catalogRepository.upsertCardsBatch(
                cards = batch,
                updatedAtMillis = now,
                seenOracleIds = seenOracleIds,
                updateFtsPerCard = false,
            )
            // 40% download + 55% DB import + 5% FTS5 rebuild
            val importFraction = 0.40f + (totalParsed.toFloat() / 110_000f).coerceIn(0f, 1f) * 0.55f
            onProgress(
                CatalogSyncProgress(
                    stage = CatalogSyncStage.SYNCING_CATALOG,
                    isRunning = true,
                    message = tr("Importazione Scryfall: $totalParsed carte salvate…", "Importing Scryfall: $totalParsed cards saved…"),
                    processedItems = totalParsed,
                    progressFraction = importFraction,
                ),
            )
        }

        if (outcome.notModified) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = existingMeta?.recordCount ?: 0L,
                summary = tr("Catalogo Scryfall invariato (HTTP 304)", "Scryfall catalog unchanged (HTTP 304)"),
            )
        }

        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.SYNCING_CATALOG,
                isRunning = true,
                message = tr("Costruzione indice ricerca veloce FTS5…", "Building fast FTS5 search index…"),
                processedItems = outcome.recordCount,
                progressFraction = 0.96f,
            ),
        )
        catalogRepository.rebuildFtsIndex()

        catalogRepository.saveSyncMeta(
            CatalogSyncMetaRecord(
                sourceKey = CatalogRepository.SOURCE_SCRYFALL_DEFAULT_CARDS,
                etag = outcome.etag,
                lastModified = outcome.lastModified,
                remoteUpdatedAt = descriptor.updatedAt,
                localSyncedAt = clockMillis(),
                recordCount = outcome.recordCount,
                lastStatus = "ok",
            ),
        )

        return PriceSourceSyncResult(
            sourceId = id,
            updated = true,
            recordCount = outcome.recordCount,
            summary = tr("Importate ${outcome.recordCount} carte e ${sets.size} espansioni da Scryfall", "Imported ${outcome.recordCount} cards and ${sets.size} sets from Scryfall"),
        )
    }
}
