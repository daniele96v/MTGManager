package com.mtgmanager.core.sync

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CatalogSyncMetaRecord
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CatalogSyncStage
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.tr
import com.mtgmanager.core.network.FxRatesApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CatalogAndPriceSyncOrchestrator(
    private val catalogRepository: CatalogRepository,
    private val fxRatesApiClient: FxRatesApiClient,
    private val catalogSources: List<PriceSource>,
    private val priceOnlySources: List<PriceSource>,
    private val legalityOnlySources: List<PriceSource> = emptyList(),
    private val onPostSync: suspend () -> Unit = {},
    private val clockMillis: () -> Long = ::currentEpochMillis,
) {
    private val syncMutex = Mutex()
    private val _progress = MutableStateFlow(CatalogSyncProgress())
    val progress: StateFlow<CatalogSyncProgress> = _progress.asStateFlow()

    val isRunning: Boolean
        get() = syncMutex.isLocked || _progress.value.isRunning

    fun markQueued(message: String = tr("Avvio aggiornamento in background…", "Starting background update…")) {
        if (!syncMutex.isLocked && !_progress.value.isRunning) {
            _progress.value = CatalogSyncProgress(
                stage = CatalogSyncStage.CHECKING,
                isRunning = true,
                message = message,
            )
        }
    }

    fun markCancelledIfIdle() {
        if (!syncMutex.isLocked && _progress.value.isRunning) {
            _progress.value = CatalogSyncProgress(
                stage = CatalogSyncStage.IDLE,
                isRunning = false,
                message = tr("Aggiornamento annullato", "Update cancelled"),
            )
        }
    }

    /**
     * Full catalog + legalities + FX + multi-store prices sync.
     * Safe to invoke repeatedly: checks remote timestamps/ETags to avoid redundant downloads.
     */
    suspend fun syncAll(forceRefresh: Boolean = false): Result<List<PriceSourceSyncResult>> =
        runGuarded {
            val results = mutableListOf<PriceSourceSyncResult>()

            // 1. Catalog & Legalities (Scryfall Bulk)
            catalogSources.forEach { source ->
                results += source.sync(forceRefresh = forceRefresh) { p -> _progress.value = p }
            }

            // 2. Live EUR/USD FX rate (non-fatal if offline/unreachable)
            refreshFxRatesSafe()

            // 3. Multi-store prices (MTGJSON / future Supabase Delta)
            priceOnlySources.forEach { source ->
                results += source.sync(forceRefresh = forceRefresh) { p -> _progress.value = p }
            }

            results
        }

    /**
     * Lightweight daily update focused on FX rates and multi-store prices.
     */
    suspend fun syncPricesAndFxOnly(forceRefresh: Boolean = false): Result<List<PriceSourceSyncResult>> =
        runGuarded {
            val results = mutableListOf<PriceSourceSyncResult>()
            refreshFxRatesSafe()
            priceOnlySources.forEach { source ->
                results += source.sync(forceRefresh = forceRefresh) { p -> _progress.value = p }
            }
            results
        }

    /**
     * Lightweight update focused on card legalities (Scryfall `oracle_cards` bulk).
     * Automatically reconciles saved decks legality via [onPostSync].
     */
    suspend fun syncLegalitiesOnly(forceRefresh: Boolean = false): Result<List<PriceSourceSyncResult>> =
        runGuarded {
            val results = mutableListOf<PriceSourceSyncResult>()
            legalityOnlySources.forEach { source ->
                results += source.sync(forceRefresh = forceRefresh) { p -> _progress.value = p }
            }
            results
        }

    private suspend fun refreshFxRatesSafe() {
        _progress.value = CatalogSyncProgress(
            stage = CatalogSyncStage.SYNCING_FX,
            isRunning = true,
            message = tr("Aggiornamento tasso di cambio EUR ↔ USD…", "Updating EUR ↔ USD exchange rate…"),
        )
        runCatching {
            val rate = fxRatesApiClient.fetchEurToUsdRate()
            val now = clockMillis()
            catalogRepository.upsertFxRates(rate, now)
            catalogRepository.saveSyncMeta(
                CatalogSyncMetaRecord(
                    sourceKey = CatalogRepository.SOURCE_FX_RATES,
                    etag = null,
                    lastModified = null,
                    remoteUpdatedAt = null,
                    localSyncedAt = now,
                    recordCount = 2L,
                    lastStatus = "ok",
                ),
            )
        }
    }

    private suspend fun runGuarded(
        block: suspend () -> List<PriceSourceSyncResult>,
    ): Result<List<PriceSourceSyncResult>> {
        if (!syncMutex.tryLock()) {
            return Result.success(emptyList())
        }
        return try {
            val results = block()
            runCatching { onPostSync() }
            val completedAt = clockMillis()
            val summaryText = results
                .filter { it.summary.isNotBlank() }
                .joinToString(" · ") { it.summary }
                .ifBlank { tr("Tutti i dati sono aggiornati", "All data is up to date") }
            _progress.value = CatalogSyncProgress(
                stage = CatalogSyncStage.COMPLETED,
                isRunning = false,
                message = summaryText,
                progressFraction = 1f,
                lastCompletedAt = completedAt,
            )
            Result.success(results)
        } catch (ce: CancellationException) {
            _progress.value = CatalogSyncProgress(
                stage = CatalogSyncStage.IDLE,
                isRunning = false,
                message = tr("Aggiornamento annullato", "Update cancelled"),
            )
            throw ce
        } catch (t: Throwable) {
            _progress.value = CatalogSyncProgress(
                stage = CatalogSyncStage.ERROR,
                isRunning = false,
                message = tr("Aggiornamento interrotto", "Update interrupted"),
                errorMessage = t.message ?: t::class.simpleName ?: tr("Errore sconosciuto", "Unknown error"),
            )
            Result.failure(t)
        } finally {
            syncMutex.unlock()
        }
    }
}
