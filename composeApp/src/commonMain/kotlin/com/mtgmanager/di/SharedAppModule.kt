package com.mtgmanager.di

import com.mtgmanager.core.database.DatabaseBundle
import com.mtgmanager.core.database.DatabaseDriverFactory
import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.network.FxRatesApiClient
import com.mtgmanager.core.sync.CatalogAndPriceSyncOrchestrator
import com.mtgmanager.core.sync.PriceSource
import com.mtgmanager.core.sync.SupabasePriceDeltaSource
import com.mtgmanager.state.AppStateHolder
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

const val QUALIFIER_CATALOG_SOURCE = "catalog_source"
const val QUALIFIER_MTGJSON_SOURCE = "mtgjson_source"

expect fun platformDiModule(): Module

val sharedAppModule: Module = module {
    single<DatabaseBundle> { DatabaseBundle.create(get<DatabaseDriverFactory>()) }
    single { get<DatabaseBundle>().catalogDatabase }
    single { get<DatabaseBundle>().userDatabase }

    single { CatalogRepository(get()) }
    single { UserSettingsRepository(db = get(), deviceId = get(named("device_id"))) }
    single { FxRatesApiClient(get()) }

    single { SupabasePriceDeltaSource() }

    single {
        CatalogAndPriceSyncOrchestrator(
            catalogRepository = get(),
            fxRatesApiClient = get(),
            catalogSources = listOf(get<PriceSource>(named(QUALIFIER_CATALOG_SOURCE))),
            priceOnlySources = listOf(
                get<PriceSource>(named(QUALIFIER_MTGJSON_SOURCE)),
                get<SupabasePriceDeltaSource>(),
            ),
        )
    }

    single {
        AppStateHolder(
            userSettingsRepository = get(),
            catalogRepository = get(),
            syncOrchestrator = get(),
            backgroundSyncScheduler = get(),
        )
    }
}
