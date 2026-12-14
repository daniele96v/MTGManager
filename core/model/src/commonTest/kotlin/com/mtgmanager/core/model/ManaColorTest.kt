package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ManaColorTest {
    @Test
    fun bitmaskRoundTripPreservesWubrgOrder() {
        val esperMask = ManaColor.toMask(listOf(ManaColor.BLACK, ManaColor.WHITE, ManaColor.BLUE))
        assertEquals(listOf(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK), ManaColor.fromMask(esperMask))
    }

    @Test
    fun commanderIdentitySubsetCheckWorksCorrectly() {
        val grixisCommander = ManaColor.fromCodes(listOf("U", "B", "R"))
        val izzetCard = ManaColor.fromCodes(listOf("U", "R"))
        val colorlessArtifact = ManaColor.COLORLESS_MASK
        val borosCard = ManaColor.fromCodes(listOf("R", "W"))

        assertTrue(ManaColor.isSubsetOfIdentity(izzetCard, grixisCommander))
        assertTrue(ManaColor.isSubsetOfIdentity(colorlessArtifact, grixisCommander))
        assertFalse(ManaColor.isSubsetOfIdentity(borosCard, grixisCommander))
    }

    @Test
    fun moneyFormatterFormatsSupportedCurrencies() {
        assertEquals("€12,40", MoneyFormatter.format(12.4, Currency.EUR))
        assertEquals("$14.25", MoneyFormatter.format(14.25, Currency.USD))
        assertEquals("3.50 TIX", MoneyFormatter.format(3.5, Currency.TIX))
        assertEquals("N/D", MoneyFormatter.format(null, Currency.EUR))
    }
}
