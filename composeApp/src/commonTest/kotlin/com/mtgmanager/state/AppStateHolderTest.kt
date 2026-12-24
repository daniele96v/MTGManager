package com.mtgmanager.state

import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.sync.BackgroundSyncScheduler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppStateHolderTest {
    @Test
    fun defaultPreferencesUseDarkThemeAndCardmarketEur() {
        val state = AppStateHolder().uiState.value
        assertEquals(AppThemeMode.DARK, state.themeMode)
        assertEquals(PriceStore.CARDMARKET, state.priceStore)
        assertEquals(Currency.EUR, state.displayCurrency)
    }

    @Test
    fun switchingStoreUpdatesDefaultCurrencyAppropriately() {
        val holder = AppStateHolder()
        holder.updatePriceStore(PriceStore.TCGPLAYER)
        assertEquals(PriceStore.TCGPLAYER, holder.uiState.value.priceStore)
        assertEquals(Currency.USD, holder.uiState.value.displayCurrency)

        holder.updatePriceStore(PriceStore.CARDHOARDER)
        assertEquals(Currency.TIX, holder.uiState.value.displayCurrency)

        holder.updatePriceStore(PriceStore.CARDMARKET)
        assertEquals(Currency.EUR, holder.uiState.value.displayCurrency)
    }

    @Test
    fun manualSyncAndCancelDelegateToBackgroundSyncScheduler() {
        val events = mutableListOf<String>()
        val fakeScheduler = object : BackgroundSyncScheduler {
            override fun schedulePeriodicSync(wifiOnly: Boolean) = Unit
            override fun triggerStartupCheckIfStale(wifiOnly: Boolean) = Unit
            override fun cancelPeriodicSync() = Unit
            override fun triggerImmediateSync(pricesOnly: Boolean, forceRefresh: Boolean) {
                events += "sync:pricesOnly=$pricesOnly:force=$forceRefresh"
            }

            override fun triggerImmediateLegalitySync(forceRefresh: Boolean) {
                events += "sync:legalitiesOnly:force=$forceRefresh"
            }

            override fun cancelImmediateSync() {
                events += "cancel"
            }
        }

        val holder = AppStateHolder(backgroundSyncScheduler = fakeScheduler)
        holder.syncCatalogAndPrices(forceRefresh = false)
        holder.syncPricesOnly(forceRefresh = true)
        holder.syncLegalitiesOnly(forceRefresh = true)
        holder.cancelCatalogSync()
        holder.close()

        assertEquals(
            listOf(
                "sync:pricesOnly=false:force=false",
                "sync:pricesOnly=true:force=true",
                "sync:legalitiesOnly:force=true",
                "cancel",
            ),
            events,
        )
        assertTrue(events.size == 4)
    }

    @Test
    fun checkDecksLegalityNowShowsBracketRulesSourceAndDatePopup() {
        val events = mutableListOf<String>()
        val fakeScheduler = object : BackgroundSyncScheduler {
            override fun schedulePeriodicSync(wifiOnly: Boolean) = Unit
            override fun triggerStartupCheckIfStale(wifiOnly: Boolean) = Unit
            override fun cancelPeriodicSync() = Unit
            override fun triggerImmediateSync(pricesOnly: Boolean, forceRefresh: Boolean) = Unit
            override fun triggerImmediateLegalitySync(forceRefresh: Boolean) {
                events += "legality:force=$forceRefresh"
            }
            override fun cancelImmediateSync() = Unit
        }

        val holder = AppStateHolder(backgroundSyncScheduler = fakeScheduler)
        holder.checkDecksLegalityNow()
        val banner = holder.uiState.value.importStatusBanner.orEmpty()
        holder.close()

        assertEquals(listOf("legality:force=true"), events)
        assertTrue(banner.contains("Wizards of the Coast"), "Banner missing WotC source: $banner")
        assertTrue(banner.contains("Commander Spellbook"), "Banner missing Spellbook source: $banner")
        assertTrue(banner.contains("Scryfall"), "Banner missing Scryfall source: $banner")
        assertTrue(
            banner.contains("14 dicembre 2026") || banner.contains("December 14, 2026"),
            "Banner missing rules update date: $banner",
        )
    }
}
