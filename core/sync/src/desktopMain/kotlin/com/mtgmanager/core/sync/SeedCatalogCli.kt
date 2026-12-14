package com.mtgmanager.core.sync

import com.mtgmanager.core.database.DatabaseBundle
import com.mtgmanager.core.database.DesktopDatabaseDriverFactory
import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.network.FxRatesApiClient
import com.mtgmanager.core.network.MtgJsonApiClient
import com.mtgmanager.core.network.NetworkClientFactory
import com.mtgmanager.core.network.ScryfallApiClient
import com.mtgmanager.core.network.ScryfallRateLimiter
import com.mtgmanager.core.network.StreamDownloadClient
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Standalone CLI utility to pre-download and populate `catalog.db` (Scryfall Bulk + MTGJSON + FX)
 * before opening the app.
 *
 * Usage via Gradle:
 *   ./gradlew :core:sync:seedCatalog
 */
fun main(args: Array<String>) = runBlocking {
    val forceRefresh = args.any { it == "--force" }
    val customDir = args.firstOrNull { it.startsWith("--dir=") }?.removePrefix("--dir=")?.let(::File)
    val storageDir = customDir ?: DesktopDatabaseDriverFactory.defaultStorageDirectory()

    println("=== MTGManager Catalog Pre-Seeder ===")
    println("Target directory: ${storageDir.absolutePath}")

    val dbBundle = DatabaseBundle.create(DesktopDatabaseDriverFactory(storageDir))
    val catalogRepo = CatalogRepository(dbBundle.catalogDatabase)

    val okHttp = NetworkClientFactory.createOkHttpClient()
    val ktor = NetworkClientFactory.createKtorClient(okHttp)
    val streamClient = StreamDownloadClient(okHttp)
    val scryfallClient = ScryfallApiClient(ktor, streamClient, ScryfallRateLimiter())
    val mtgJsonClient = MtgJsonApiClient(ktor, streamClient)
    val fxClient = FxRatesApiClient(ktor)

    val orchestrator = CatalogAndPriceSyncOrchestrator(
        catalogRepository = catalogRepo,
        fxRatesApiClient = fxClient,
        catalogSources = listOf(ScryfallCatalogPriceSource(scryfallClient, catalogRepo)),
        priceOnlySources = listOf(MtgJsonMultiStorePriceSource(mtgJsonClient, catalogRepo)),
    )

    val startMs = System.currentTimeMillis()
    var lastPrinted = ""
    val observer = launch {
        orchestrator.progress.collect { p ->
            if (p.message.isNotBlank() && p.message != lastPrinted) {
                lastPrinted = p.message
                val pct = p.progressFraction?.let { " [${(it * 100).toInt()}%]" }.orEmpty()
                println("  ${p.stage.name}$pct: ${p.message}")
            }
        }
    }

    val result = orchestrator.syncAll(forceRefresh = forceRefresh)
    observer.cancel()
    ktor.close()
    okHttp.dispatcher.executorService.shutdown()
    okHttp.connectionPool.evictAll()

    val elapsedSec = (System.currentTimeMillis() - startMs) / 1000.0
    result.fold(
        onSuccess = { outcomes ->
            println("\nCompletato in ${String.format(java.util.Locale.US, "%.1f", elapsedSec)}s!")
            outcomes.forEach { println("  - ${it.sourceId}: ${it.summary}") }
        },
        onFailure = { error ->
            System.err.println("\nERRORE: ${error.message}")
            error.printStackTrace()
            kotlin.system.exitProcess(1)
        },
    )
}
