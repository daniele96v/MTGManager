package com.mtgmanager.di

import com.mtgmanager.core.database.DatabaseBundle
import com.mtgmanager.core.database.DatabaseDriverFactory
import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CloudSyncLocalStore
import com.mtgmanager.core.database.repository.CollectionRepository
import com.mtgmanager.core.database.repository.DeckRepository
import com.mtgmanager.core.database.repository.LocalBackupRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.network.AppUpdateClient
import com.mtgmanager.core.network.BracketReferenceClient
import com.mtgmanager.core.network.CommanderSpellbookClient
import com.mtgmanager.core.network.DeckUrlImportClient
import com.mtgmanager.core.network.EdhrecCommanderClient
import com.mtgmanager.core.network.FxRatesApiClient
import com.mtgmanager.core.network.ScryfallLocalizedLookupClient
import com.mtgmanager.core.network.supabase.SupabaseRestClient
import com.mtgmanager.core.sync.CatalogAndPriceSyncOrchestrator
import com.mtgmanager.core.sync.CloudSyncEngine
import com.mtgmanager.core.sync.PriceSource
import com.mtgmanager.core.sync.SupabasePriceDeltaSource
import com.mtgmanager.state.AppStateHolder
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

const val QUALIFIER_CATALOG_SOURCE = "catalog_source"
const val QUALIFIER_MTGJSON_SOURCE = "mtgjson_source"
const val QUALIFIER_LEGALITY_SOURCE = "legality_source"

expect fun platformDiModule(): Module

val sharedAppModule: Module = module {
    single<DatabaseBundle> { DatabaseBundle.create(get<DatabaseDriverFactory>()) }
    single { get<DatabaseBundle>().catalogDatabase }
    single { get<DatabaseBundle>().userDatabase }

    single { CatalogRepository(get()) }
    single { UserSettingsRepository(db = get(), deviceId = get(named("device_id"))) }
    single {
        CollectionRepository(
            userDb = get(),
            catalogRepository = get(),
            deviceId = get(named("device_id")),
        )
    }
    single {
        DeckRepository(
            userDb = get(),
            catalogRepository = get(),
            collectionRepository = get(),
            deviceId = get(named("device_id")),
        )
    }
    single { FxRatesApiClient(get()) }
    single { ScryfallLocalizedLookupClient(get(), get()) }
    single { CommanderSpellbookClient(get()) }
    single { BracketReferenceClient(get(), get()) }
    single { EdhrecCommanderClient(get()) }
    single { DeckUrlImportClient(get()) }
    single { AppUpdateClient(get()) }
    single { SupabaseRestClient(get()) }
    single { CloudSyncLocalStore(userDb = get()) }
    single { LocalBackupRepository(userDb = get(), cloudSyncLocalStore = get()) }
    single { SupabasePriceDeltaSource() }

    single {
        val deckRepo: DeckRepository = get()
        val collectionRepo: CollectionRepository = get()
        val settingsRepo: UserSettingsRepository = get()
        CloudSyncEngine(
            supabaseClient = get(),
            localStore = get(),
            userSettingsRepository = settingsRepo,
            sessionStore = get(),
            onRemoteDataApplied = {
                runCatching {
                    val settings = settingsRepo.getCurrentSettings()
                    collectionRepo.recordDailyValuationSnapshots(
                        store = settings.priceProvider,
                        metric = settings.priceMetric,
                        displayCurrency = settings.displayCurrency,
                    )
                }
                runCatching { deckRepo.reconcileAllDecksLegality() }
            },
        )
    }

    single {
        val settingsRepo: UserSettingsRepository = get()
        val collectionRepo: CollectionRepository = get()
        val deckRepo: DeckRepository = get()
        CatalogAndPriceSyncOrchestrator(
            catalogRepository = get(),
            fxRatesApiClient = get(),
            catalogSources = listOf(get<PriceSource>(named(QUALIFIER_CATALOG_SOURCE))),
            priceOnlySources = listOf(
                get<PriceSource>(named(QUALIFIER_MTGJSON_SOURCE)),
                get<SupabasePriceDeltaSource>(),
            ),
            legalityOnlySources = listOf(
                get<PriceSource>(named(QUALIFIER_LEGALITY_SOURCE)),
            ),
            onPostSync = {
                val settings = settingsRepo.getCurrentSettings()
                collectionRepo.recordDailyValuationSnapshots(
                    store = settings.priceProvider,
                    metric = settings.priceMetric,
                    displayCurrency = settings.displayCurrency,
                )
                deckRepo.reconcileAllDecksLegality()
            },
        )
    }

    single {
        AppStateHolder(
            userSettingsRepository = get(),
            catalogRepository = get(),
            collectionRepository = get(),
            deckRepository = get(),
            syncOrchestrator = get(),
            backgroundSyncScheduler = get(),
            cloudSyncEngine = get(),
            localBackupRepository = get(),
            scryfallLocalizedLookupClient = get(),
            commanderSpellbookClient = get(),
            bracketReferenceClient = get(),
            edhrecCommanderClient = get(),
            appUpdateClient = get(),
            appUpdateInstaller = get(),
            scanSessionStore = get(),
            deckUrlImportClient = get(),
        )
    }
}
