package com.mtgmanager.state

import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceStore
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
