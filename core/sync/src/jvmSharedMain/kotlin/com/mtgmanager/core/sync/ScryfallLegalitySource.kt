package com.mtgmanager.core.sync

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CatalogSyncMetaRecord
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CatalogSyncStage
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.network.ScryfallApiClient

class ScryfallLegalitySource(
    private val scryfallApiClient: ScryfallApiClient,
    private val catalogRepository: CatalogRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : PriceSource {

    override val id: String = CatalogRepository.SOURCE_SCRYFALL_LEGALITIES
    override val displayName: String = "Scryfall Oracle Legalities"
    override val supportsCatalogMetadata: Boolean = false

    override suspend fun sync(
        forceRefresh: Boolean,
        onProgress: (CatalogSyncProgress) -> Unit,
    ): PriceSourceSyncResult {
        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.CHECKING,
                isRunning = true,
                message = tr("Verifica aggiornamento legalità Scryfall…", "Checking Scryfall legalities update…"),
            ),
        )

        val descriptor = scryfallApiClient.fetchBulkDataDescriptor(type = "oracle_cards")
        val existingMeta = catalogRepository.getSyncMeta(CatalogRepository.SOURCE_SCRYFALL_LEGALITIES)

        if (!forceRefresh && existingMeta?.remoteUpdatedAt == descriptor.updatedAt && existingMeta.recordCount > 0L) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = existingMeta.recordCount,
                summary = tr(
                    "Legalità Scryfall già aggiornate (${descriptor.updatedAt})",
                    "Scryfall legalities already up to date (${descriptor.updatedAt})",
                ),
            )
        }

        val downloadUri = descriptor.preferredDownloadUri
        if (downloadUri.isBlank()) {
            error(tr("URL di download oracle_cards Scryfall mancante", "Missing Scryfall oracle_cards download URL"))
        }

        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.SYNCING_LEGALITIES,
                isRunning = true,
                message = tr("Download legalità da Scryfall (oracle_cards)…", "Downloading legalities from Scryfall (oracle_cards)…"),
                processedItems = 0L,
            ),
        )

        val now = clockMillis()
        val outcome = scryfallApiClient.streamOracleCardsLegalities(
            downloadUrl = downloadUri,
            ifNoneMatch = if (forceRefresh) null else existingMeta?.etag,
            batchSize = 2000,
            onDownloadProgress = { read, total ->
                val mbRead = read / (1024 * 1024)
                val mbTotal = if (total > 0L) total / (1024 * 1024) else 30L
                val dlFraction = if (total > 0L) (read.toFloat() / total.toFloat()).coerceIn(0f, 1f) * 0.45f else null
                onProgress(
                    CatalogSyncProgress(
                        stage = CatalogSyncStage.SYNCING_LEGALITIES,
                        isRunning = true,
                        message = tr(
                            "Download legalità Scryfall: $mbRead / $mbTotal MB…",
                            "Downloading Scryfall legalities: $mbRead / $mbTotal MB…",
                        ),
                        progressFraction = dlFraction,
                    ),
                )
            },
        ) { batch, totalParsed ->
            catalogRepository.upsertLegalitiesBatch(
                entries = batch,
                updatedAtMillis = now,
            )
            val importFraction = 0.45f + (totalParsed.toFloat() / 38_000f).coerceIn(0f, 1f) * 0.55f
            onProgress(
                CatalogSyncProgress(
                    stage = CatalogSyncStage.SYNCING_LEGALITIES,
                    isRunning = true,
                    message = tr(
                        "Aggiornamento legalità: $totalParsed carte…",
                        "Updating legalities: $totalParsed cards…",
                    ),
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
                summary = tr("Legalità Scryfall invariate (HTTP 304)", "Scryfall legalities unchanged (HTTP 304)"),
            )
        }

        catalogRepository.saveSyncMeta(
            CatalogSyncMetaRecord(
                sourceKey = CatalogRepository.SOURCE_SCRYFALL_LEGALITIES,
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
            summary = tr(
                "Aggiornate legalità per ${outcome.recordCount} carte da Scryfall",
                "Updated legalities for ${outcome.recordCount} cards from Scryfall",
            ),
        )
    }
}
