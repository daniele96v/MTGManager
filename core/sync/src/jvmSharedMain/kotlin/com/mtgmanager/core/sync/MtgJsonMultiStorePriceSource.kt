package com.mtgmanager.core.sync

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CatalogSyncMetaRecord
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CatalogSyncStage
import com.mtgmanager.core.network.MtgJsonApiClient

class MtgJsonMultiStorePriceSource(
    private val mtgJsonApiClient: MtgJsonApiClient,
    private val catalogRepository: CatalogRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : PriceSource {

    override val id: String = CatalogRepository.SOURCE_MTGJSON_PRICES_TODAY
    override val displayName: String = "MTGJSON Multi-Negozio (Cardmarket, TCGplayer, Card Kingdom, Cardhoarder)"
    override val supportsCatalogMetadata: Boolean = false

    override suspend fun sync(
        forceRefresh: Boolean,
        onProgress: (CatalogSyncProgress) -> Unit,
    ): PriceSourceSyncResult {
        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.CHECKING,
                isRunning = true,
                message = "Verifica versione MTGJSON (Meta.json)…",
            ),
        )

        val meta = mtgJsonApiClient.fetchMeta()
        val existingPricesMeta = catalogRepository.getSyncMeta(CatalogRepository.SOURCE_MTGJSON_PRICES_TODAY)
        if (!forceRefresh && existingPricesMeta?.remoteUpdatedAt == meta.version && existingPricesMeta.recordCount > 0L) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = existingPricesMeta.recordCount,
                summary = "Listini MTGJSON già aggiornati (${meta.date})",
            )
        }

        // Ensure mtgjson_uuid -> scryfall_id bridge exists for cards in catalog.db
        var uuidMap = catalogRepository.getMtgJsonToScryfallMap()
        val identifiersMeta = catalogRepository.getSyncMeta(CatalogRepository.SOURCE_MTGJSON_IDENTIFIERS)
        if (uuidMap.isEmpty() || identifiersMeta?.remoteUpdatedAt != meta.date) {
            onProgress(
                CatalogSyncProgress(
                    stage = CatalogSyncStage.SYNCING_IDENTIFIERS,
                    isRunning = true,
                    message = "Mappatura identificatori MTGJSON ↔ Scryfall…",
                ),
            )
            val idOutcome = mtgJsonApiClient.streamCardIdentifiers(
                ifNoneMatch = if (forceRefresh || uuidMap.isEmpty()) null else identifiersMeta?.etag,
                batchSize = 2000,
            ) { batch, totalMapped ->
                catalogRepository.updateMtgJsonMappingsBatch(batch)
                onProgress(
                    CatalogSyncProgress(
                        stage = CatalogSyncStage.SYNCING_IDENTIFIERS,
                        isRunning = true,
                        message = "Mappatura MTGJSON: $totalMapped identificatori…",
                        processedItems = totalMapped,
                    ),
                )
            }
            catalogRepository.saveSyncMeta(
                CatalogSyncMetaRecord(
                    sourceKey = CatalogRepository.SOURCE_MTGJSON_IDENTIFIERS,
                    etag = idOutcome.etag,
                    lastModified = idOutcome.lastModified,
                    remoteUpdatedAt = meta.date,
                    localSyncedAt = clockMillis(),
                    recordCount = idOutcome.recordCount,
                    lastStatus = "ok",
                ),
            )
            uuidMap = catalogRepository.getMtgJsonToScryfallMap()
        }

        if (uuidMap.isEmpty()) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = 0L,
                summary = "Catalogo locale vuoto: importa prima il catalogo Scryfall",
            )
        }

        val now = clockMillis()
        onProgress(
            CatalogSyncProgress(
                stage = CatalogSyncStage.SYNCING_PRICES,
                isRunning = true,
                message = "Streaming AllPricesToday.json.gz (Cardmarket / TCGplayer / CK / Cardhoarder)…",
            ),
        )

        val priceOutcome = mtgJsonApiClient.streamAllPricesToday(
            ifNoneMatch = if (forceRefresh) null else existingPricesMeta?.etag,
            uuidToScryfallId = uuidMap,
            updatedAtMillis = now,
            batchSize = 1000,
        ) { batch, totalPrices ->
            catalogRepository.upsertPricesBatch(batch)
            onProgress(
                CatalogSyncProgress(
                    stage = CatalogSyncStage.SYNCING_PRICES,
                    isRunning = true,
                    message = "Listini multi-negozio: $totalPrices quotazioni aggiornate…",
                    processedItems = totalPrices,
                ),
            )
        }

        if (priceOutcome.notModified) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = existingPricesMeta?.recordCount ?: 0L,
                summary = "Listini MTGJSON invariati (HTTP 304)",
            )
        }

        catalogRepository.saveSyncMeta(
            CatalogSyncMetaRecord(
                sourceKey = CatalogRepository.SOURCE_MTGJSON_PRICES_TODAY,
                etag = priceOutcome.etag,
                lastModified = priceOutcome.lastModified,
                remoteUpdatedAt = meta.version,
                localSyncedAt = clockMillis(),
                recordCount = priceOutcome.recordCount,
                lastStatus = "ok",
            ),
        )

        return PriceSourceSyncResult(
            sourceId = id,
            updated = true,
            recordCount = priceOutcome.recordCount,
            summary = "Aggiornate ${priceOutcome.recordCount} quotazioni multi-negozio (${meta.date})",
        )
    }
}
