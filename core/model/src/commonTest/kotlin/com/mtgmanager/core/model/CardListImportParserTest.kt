package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CardListImportParserTest {

    @Test
    fun parsesTxtDeckWithSectionsSetsCollectorsFoilAndTags() {
        val txt = """
            // My Commander Deck
            Commander
            1 Atraxa, Grand Unifier (ONE) 196 *F*

            Mainboard
            4x Lightning Bolt (LEA) 161
            1 Sol Ring (CMM) [Ramp]
            2 Island

            Sideboard
            SB: 1 Rest in Peace (RTR)
        """.trimIndent()

        val result = CardListImportParser.parse(txt, "atraxa.txt")
        assertEquals("TXT", result.detectedFormat)
        assertEquals(5, result.items.size)

        val atraxa = result.items[0]
        assertEquals(DeckBoard.COMMANDER, atraxa.board)
        assertEquals("Atraxa, Grand Unifier", atraxa.cardName)
        assertEquals("one", atraxa.setCode)
        assertEquals("196", atraxa.collectorNumber)
        assertEquals(CardFinish.FOIL, atraxa.finish)

        val bolt = result.items[1]
        assertEquals(4, bolt.quantity)
        assertEquals("Lightning Bolt", bolt.cardName)
        assertEquals("lea", bolt.setCode)
        assertEquals(DeckBoard.MAIN, bolt.board)

        val solRing = result.items[2]
        assertEquals("Sol Ring", solRing.cardName)
        assertEquals("Ramp", solRing.categoryTag)

        val rip = result.items[4]
        assertEquals(DeckBoard.SIDEBOARD, rip.board)
        assertEquals("Rest in Peace", rip.cardName)
    }

    @Test
    fun parsesStandardCollectionCsvWithQuotedCardNamesAndConditions() {
        val csv = """
            Name,Set code,Set name,Collector number,Foil,Rarity,Quantity,Scryfall ID,Purchase price,Purchase price currency,Condition,Language
            "Atraxa, Grand Unifier",ONE,"Phyrexia: All Will Be One",196,foil,mythic,2,scry-atraxa,16.50,EUR,NM,it
            Lightning Bolt,2X2,Double Masters 2022,117,normal,uncommon,4,scry-bolt,,,EX,en
        """.trimIndent()

        val result = CardListImportParser.parse(csv, "collection_export.csv")
        assertEquals("CSV", result.detectedFormat)
        assertEquals(2, result.items.size)

        val first = result.items[0]
        assertEquals("Atraxa, Grand Unifier", first.cardName)
        assertEquals("one", first.setCode)
        assertEquals(CardFinish.FOIL, first.finish)
        assertEquals(2, first.quantity)
        assertEquals("scry-atraxa", first.scryfallId)
        assertEquals(16.50, first.purchasePrice)
        assertEquals(Currency.EUR, first.purchaseCurrency)
        assertEquals("it", first.language)
    }
}
