package com.mtgmanager.core.sync

import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.tr

data class PriceSourceSyncResult(
    val sourceId: String,
    val updated: Boolean,
    val recordCount: Long,
    val summary: String,
)

/**
 * Modular contract for pluggable pricing & catalog data providers
 * (Scryfall Bulk, MTGJSON AllPricesToday, or future server-side Supabase Storage delta bundles).
 */
interface PriceSource {
    val id: String
    val displayName: String
    val supportsCatalogMetadata: Boolean

    suspend fun sync(
        forceRefresh: Boolean,
        onProgress: (CatalogSyncProgress) -> Unit,
    ): PriceSourceSyncResult
}

/**
 * Pre-wired hook for the future daily server-side Supabase Storage / Edge Function delta bundle
 * (`prices_and_legalities_latest.jsonl.gz` ~4MB). Remains a clean no-op until configured in Fase 6+.
 */
class SupabasePriceDeltaSource(
    private val deltaBundleUrl: String? = null,
) : PriceSource {
    override val id: String = "supabase_price_delta"
    override val displayName: String = "Supabase Price Delta CDN"
    override val supportsCatalogMetadata: Boolean = false

    override suspend fun sync(
        forceRefresh: Boolean,
        onProgress: (CatalogSyncProgress) -> Unit,
    ): PriceSourceSyncResult {
        if (deltaBundleUrl.isNullOrBlank()) {
            return PriceSourceSyncResult(
                sourceId = id,
                updated = false,
                recordCount = 0L,
                summary = tr("Delta CDN non configurato (uso diretto Scryfall/MTGJSON)", "Delta CDN not configured (using Scryfall/MTGJSON directly)"),
            )
        }
        return PriceSourceSyncResult(
            sourceId = id,
            updated = false,
            recordCount = 0L,
            summary = tr("Endpoint configurato: $deltaBundleUrl", "Configured endpoint: $deltaBundleUrl"),
        )
    }
}
