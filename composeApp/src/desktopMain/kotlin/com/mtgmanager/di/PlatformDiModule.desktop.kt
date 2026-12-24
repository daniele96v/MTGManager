package com.mtgmanager.di

import com.mtgmanager.core.database.DatabaseDriverFactory
import com.mtgmanager.core.database.DesktopDatabaseDriverFactory
import com.mtgmanager.core.network.MtgJsonApiClient
import com.mtgmanager.core.network.NetworkClientFactory
import com.mtgmanager.core.network.ScryfallApiClient
import com.mtgmanager.core.network.ScryfallRateLimiter
import com.mtgmanager.core.network.StreamDownloadClient
import com.mtgmanager.core.sync.BackgroundSyncScheduler
import com.mtgmanager.core.sync.CloudSessionStore
import com.mtgmanager.core.sync.DesktopBackgroundSyncScheduler
import com.mtgmanager.core.sync.DesktopCloudSessionStore
import com.mtgmanager.core.sync.MtgJsonMultiStorePriceSource
import com.mtgmanager.core.sync.PriceSource
import com.mtgmanager.core.sync.ScryfallCatalogPriceSource
import com.mtgmanager.core.sync.ScryfallLegalitySource
import com.mtgmanager.platform.AppUpdateInstaller
import com.mtgmanager.platform.DesktopAppUpdateInstaller
import com.mtgmanager.platform.NoOpScanSessionStore
import com.mtgmanager.platform.ScanSessionStore
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.net.InetAddress

actual fun platformDiModule(): Module = module {
    single(named("device_id")) {
        val host = runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("desktop")
        "desktop-$host"
    }
    single<DatabaseDriverFactory> { DesktopDatabaseDriverFactory() }

    single { NetworkClientFactory.createOkHttpClient() }
    single { NetworkClientFactory.createKtorClient(get()) }
    single { StreamDownloadClient(get()) }
    single { ScryfallRateLimiter() }
    single { ScryfallApiClient(get(), get(), get()) }
    single { MtgJsonApiClient(get(), get()) }

    single<PriceSource>(named(QUALIFIER_CATALOG_SOURCE)) {
        ScryfallCatalogPriceSource(get(), get())
    }
    single<PriceSource>(named(QUALIFIER_MTGJSON_SOURCE)) {
        MtgJsonMultiStorePriceSource(get(), get())
    }
    single<PriceSource>(named(QUALIFIER_LEGALITY_SOURCE)) {
        ScryfallLegalitySource(get(), get())
    }

    single<BackgroundSyncScheduler> { DesktopBackgroundSyncScheduler(get(), get()) }
    single<CloudSessionStore> { DesktopCloudSessionStore() }
    single<AppUpdateInstaller> { DesktopAppUpdateInstaller() }
    single<ScanSessionStore> { NoOpScanSessionStore }
}
