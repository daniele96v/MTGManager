package com.mtgmanager.core.sync

import com.mtgmanager.core.database.repository.CatalogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight Desktop background scheduler:
 * - Checks staleness once after startup (only auto-refreshes if local catalog already exists and is > 18h old)
 * - Runs a gentle periodic check every 6 hours while the Desktop window remains open
 */
class DesktopBackgroundSyncScheduler(
    private val catalogRepository: CatalogRepository,
    private val orchestrator: CatalogAndPriceSyncOrchestrator,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : BackgroundSyncScheduler {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var periodicJob: Job? = null
    private var immediateJob: Job? = null

    override fun schedulePeriodicSync(wifiOnly: Boolean) {
        if (periodicJob?.isActive == true) return
        periodicJob = scope.launch {
            while (isActive) {
                delay(CHECK_INTERVAL_MILLIS)
                syncIfStale()
            }
        }
    }

    override fun triggerStartupCheckIfStale(wifiOnly: Boolean) {
        schedulePeriodicSync(wifiOnly)
        scope.launch {
            delay(3_000L)
            syncIfStale()
        }
    }

    override fun cancelPeriodicSync() {
        periodicJob?.cancel()
        periodicJob = null
    }

    override fun triggerImmediateSync(pricesOnly: Boolean, forceRefresh: Boolean) {
        if (orchestrator.isRunning) return
        immediateJob = scope.launch {
            if (pricesOnly) {
                orchestrator.syncPricesAndFxOnly(forceRefresh = forceRefresh)
            } else {
                orchestrator.syncAll(forceRefresh = forceRefresh)
            }
        }
    }

    override fun triggerImmediateLegalitySync(forceRefresh: Boolean) {
        if (orchestrator.isRunning) return
        immediateJob = scope.launch {
            orchestrator.syncLegalitiesOnly(forceRefresh = forceRefresh)
        }
    }

    override fun cancelImmediateSync() {
        immediateJob?.cancel()
        immediateJob = null
        orchestrator.markCancelledIfIdle()
    }

    private suspend fun syncIfStale() {
        val catalogMeta = catalogRepository.getSyncMeta(CatalogRepository.SOURCE_SCRYFALL_DEFAULT_CARDS)
        if (catalogMeta == null || catalogMeta.recordCount == 0L) {
            // Let the user explicitly trigger the initial bulk catalog download from the UI
            return
        }
        val pricesMeta = catalogRepository.getSyncMeta(CatalogRepository.SOURCE_MTGJSON_PRICES_TODAY)
        val lastPriceUpdate = pricesMeta?.localSyncedAt ?: catalogMeta.localSyncedAt ?: 0L
        if (clockMillis() - lastPriceUpdate >= STALE_THRESHOLD_MILLIS) {
            orchestrator.syncPricesAndFxOnly(forceRefresh = false)
        }
    }

    companion object {
        private const val STALE_THRESHOLD_MILLIS = 18L * 60L * 60L * 1000L // 18 hours
        private const val CHECK_INTERVAL_MILLIS = 6L * 60L * 60L * 1000L  // 6 hours
    }
}
