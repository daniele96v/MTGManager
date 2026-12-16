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

            override fun cancelImmediateSync() {
                events += "cancel"
            }
        }

        val holder = AppStateHolder(backgroundSyncScheduler = fakeScheduler)
        holder.syncCatalogAndPrices(forceRefresh = false)
        holder.syncPricesOnly(forceRefresh = true)
        holder.cancelCatalogSync()
        holder.close()

        assertEquals(
            listOf(
                "sync:pricesOnly=false:force=false",
                "sync:pricesOnly=true:force=true",
                "cancel",
            ),
            events,
        )
        assertTrue(events.size == 3)
    }
}
