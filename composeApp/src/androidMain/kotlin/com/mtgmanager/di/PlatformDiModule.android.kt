package com.mtgmanager.di

import android.os.Build
import com.mtgmanager.core.database.AndroidDatabaseDriverFactory
import com.mtgmanager.core.database.DatabaseDriverFactory
import com.mtgmanager.core.network.MtgJsonApiClient
import com.mtgmanager.core.network.NetworkClientFactory
import com.mtgmanager.core.network.ScryfallApiClient
import com.mtgmanager.core.network.ScryfallRateLimiter
import com.mtgmanager.core.network.StreamDownloadClient
import com.mtgmanager.core.sync.AndroidBackgroundSyncScheduler
import com.mtgmanager.core.sync.AndroidCloudSessionStore
import com.mtgmanager.core.sync.BackgroundSyncScheduler
import com.mtgmanager.core.sync.CloudSessionStore
import com.mtgmanager.core.sync.MtgJsonMultiStorePriceSource
import com.mtgmanager.core.sync.PriceSource
import com.mtgmanager.core.sync.ScryfallCatalogPriceSource
import com.mtgmanager.core.sync.ScryfallLegalitySource
import com.mtgmanager.platform.AndroidAppUpdateInstaller
import com.mtgmanager.platform.AndroidScanSessionStore
import com.mtgmanager.platform.AppUpdateInstaller
import com.mtgmanager.platform.ScanSessionStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.io.File

actual fun platformDiModule(): Module = module {
    single(named("device_id")) { "android-${Build.MODEL.replace(" ", "_")}" }
    single<DatabaseDriverFactory> { AndroidDatabaseDriverFactory(androidContext()) }

    single { NetworkClientFactory.createOkHttpClient() }
    single { NetworkClientFactory.createKtorClient(get()) }
    single { StreamDownloadClient(get(), tempDirectory = File(androidContext().cacheDir, "sync_tmp")) }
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

    single<BackgroundSyncScheduler> { AndroidBackgroundSyncScheduler(androidContext(), get()) }
    single<CloudSessionStore> { AndroidCloudSessionStore(androidContext()) }
    single<AppUpdateInstaller> { AndroidAppUpdateInstaller(androidContext(), get()) }
    single<ScanSessionStore> { AndroidScanSessionStore(androidContext()) }
}
