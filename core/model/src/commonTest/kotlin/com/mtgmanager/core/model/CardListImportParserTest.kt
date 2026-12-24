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

    @Test
    fun parsesManaBoxTxtExportWithBlankLineAfterCommander() {
        val txt = """
            // COMMANDER
            1 Teval, the Balanced Scale (TDC) 8

            1 Afterlife from the Loam (TDC) 25
            1 Animate Dead (30A) 92
            1 Cultivate (F11) 8 *F*
            3 Forest (DFT) 289
            1 Ramunap Excavator (PHOU) 129 *F*
            1 Sakura-Tribe Elder (PLG24) 1 *F*
            4 Swamp (DFT) 283
        """.trimIndent()

        val result = CardListImportParser.parse(txt, "Teval.txt")
        assertEquals("TXT", result.detectedFormat)
        assertEquals(8, result.items.size)

        val commanders = result.items.filter { it.board == DeckBoard.COMMANDER }
        val mainboard = result.items.filter { it.board == DeckBoard.MAIN }
        assertEquals(1, commanders.size)
        assertEquals(7, mainboard.size)

        val teval = commanders.first()
        assertEquals("Teval, the Balanced Scale", teval.cardName)
        assertEquals("tdc", teval.setCode)
        assertEquals("8", teval.collectorNumber)

        val cultivate = result.items.first { it.cardName == "Cultivate" }
        assertEquals("f11", cultivate.setCode)
        assertEquals("8", cultivate.collectorNumber)
        assertEquals(CardFinish.FOIL, cultivate.finish)

        val ramunap = result.items.first { it.cardName == "Ramunap Excavator" }
        assertEquals("phou", ramunap.setCode)
        assertEquals("129", ramunap.collectorNumber)
        assertEquals(CardFinish.FOIL, ramunap.finish)

        val steve = result.items.first { it.cardName == "Sakura-Tribe Elder" }
        assertEquals("plg24", steve.setCode)
        assertEquals("1", steve.collectorNumber)
        assertEquals(CardFinish.FOIL, steve.finish)

        val swamps = result.items.first { it.cardName == "Swamp" }
        assertEquals(4, swamps.quantity)
        assertEquals(DeckBoard.MAIN, swamps.board)
    }

    @Test
    fun parsesManaBoxPartnerCommandersCompanionAndExplicitSideboard() {
        val txt = """
            // COMMANDER
            1 Tymna the Weaver (CMR) 510
            1 Thrasios, Triton Hero (CMR) 508

            1 Sol Ring (TDC) 106

            // COMPANION
            1 Lurrus of the Dream-Den (IKO) 226

            1 Arcane Signet (TDC) 105

            // SIDEBOARD
            1 Rest in Peace (RTR) 18

            // MAYBEBOARD
            1 Rhystic Study (WOT) 25
        """.trimIndent()

        val result = CardListImportParser.parse(txt, "partners.txt")
        assertEquals(2, result.items.count { it.board == DeckBoard.COMMANDER })
        assertEquals(1, result.items.count { it.board == DeckBoard.COMPANION })
        assertEquals(2, result.items.count { it.board == DeckBoard.MAIN })
        assertEquals(1, result.items.count { it.board == DeckBoard.SIDEBOARD })
        assertEquals(1, result.items.count { it.board == DeckBoard.MAYBEBOARD })
    }

    @Test
    fun keepsCommanderBoardAcrossLeadingBlankLine() {
        val txt = """
            // COMMANDER

            1 Teval, the Balanced Scale (TDC) 8

            1 Sol Ring (TDC) 106
        """.trimIndent()

        val result = CardListImportParser.parse(txt, "leading_blank.txt")
        assertEquals(DeckBoard.COMMANDER, result.items[0].board)
        assertEquals(DeckBoard.MAIN, result.items[1].board)
    }

    @Test
    fun parsesManaBoxCsvExportHeader() {
        val csv = """
            Name,Set code,Set name,Collector number,Foil,Rarity,Quantity,ManaBox ID,Scryfall ID,Purchase price,Misprint,Altered,Condition,Language,Purchase price currency
            "Teval, the Balanced Scale",TDC,Tarkir: Dragonstorm Commander,8,foil,mythic,1,12345,scry-teval,12.34,false,false,near_mint,en,EUR
            Cultivate,F11,Friday Night Magic 2011,8,etched,common,2,67890,scry-cult,4.50,false,false,light_played,en,EUR
            Sol Ring,TDC,Tarkir: Dragonstorm Commander,106,normal,uncommon,1,11111,scry-sol,1.20,false,false,near_mint,it,EUR
        """.trimIndent()

        val result = CardListImportParser.parse(csv, "manabox.csv")
        assertEquals("CSV", result.detectedFormat)
        assertEquals(3, result.items.size)
        assertEquals(CardFinish.FOIL, result.items[0].finish)
        assertEquals(CardCondition.NEAR_MINT, result.items[0].condition)
        assertEquals(Currency.EUR, result.items[0].purchaseCurrency)
        assertEquals(CardFinish.ETCHED, result.items[1].finish)
        assertEquals(CardCondition.LIGHT_PLAYED, result.items[1].condition)
        assertEquals(CardFinish.NONFOIL, result.items[2].finish)
        assertEquals("it", result.items[2].language)
    }

    @Test
    fun exportsDeckInExactManaBoxTxtFormatAndRoundTrips() {
        fun cardView(
            name: String,
            board: DeckBoard,
            setCode: String,
            collectorNumber: String,
            qty: Int = 1,
            proxyQty: Int = 0,
            finish: CardFinish = CardFinish.NONFOIL,
        ) = DeckCardView(
            entry = DeckCardRecord(
                id = "id-$name",
                deckId = "deck-1",
                scryfallId = "scry-$name",
                oracleId = "ora-$name",
                board = board,
                quantity = qty,
                proxyQuantity = proxyQty,
                finish = finish,
            ),
            cardName = name,
            manaCost = null,
            cmc = 0.0,
            typeLine = "Card",
            colorsMask = 0,
            colorIdentityMask = 0,
            setCode = setCode,
            collectorNumber = collectorNumber,
            imageUriSmall = null,
            imageUriNormal = null,
            unitPrice = null,
            priceCurrency = Currency.EUR,
            legalityStatus = LegalityStatus.LEGAL,
            ownedQuantity = 0,
        )

        val deck = listOf(
            cardView("Sol Ring", DeckBoard.MAIN, "tdc", "106", qty = 1),
            cardView("Teval, the Balanced Scale", DeckBoard.COMMANDER, "tdc", "8", qty = 1),
            cardView("Cultivate", DeckBoard.MAIN, "f11", "8", qty = 1, finish = CardFinish.FOIL),
            cardView("Forest", DeckBoard.MAIN, "dft", "289", qty = 0, proxyQty = 3),
            cardView("Afterlife from the Loam", DeckBoard.MAIN, "tdc", "25", qty = 1, finish = CardFinish.ETCHED),
            cardView("Rest in Peace", DeckBoard.SIDEBOARD, "rtr", "18", qty = 1),
            cardView("Rhystic Study", DeckBoard.MAYBEBOARD, "wot", "25", qty = 1),
            cardView("Lurrus of the Dream-Den", DeckBoard.COMPANION, "iko", "226", qty = 1),
        )

        val exported = CardListExporter.exportDeckToTxt(deck).replace("\r\n", "\n").trimEnd()
        val expected = """
            // COMMANDER
            1 Teval, the Balanced Scale (TDC) 8

            1 Afterlife from the Loam (TDC) 25 *E*
            1 Cultivate (F11) 8 *F*
            3 Forest (DFT) 289
            1 Sol Ring (TDC) 106

            // SIDEBOARD
            1 Rest in Peace (RTR) 18

            // MAYBEBOARD
            1 Rhystic Study (WOT) 25

            // COMPANION
            1 Lurrus of the Dream-Den (IKO) 226
        """.trimIndent()
        assertEquals(expected, exported)

        val parsedBack = CardListImportParser.parse(exported, "Teval.txt")
        assertEquals(8, parsedBack.items.size)
        val cmdr = parsedBack.items.single { it.board == DeckBoard.COMMANDER }
        assertEquals("Teval, the Balanced Scale", cmdr.cardName)
        assertEquals("tdc", cmdr.setCode)
        assertEquals("8", cmdr.collectorNumber)
        assertEquals(4, parsedBack.items.count { it.board == DeckBoard.MAIN })
        assertEquals(3, parsedBack.items.single { it.cardName == "Forest" }.quantity)
        assertEquals(CardFinish.FOIL, parsedBack.items.single { it.cardName == "Cultivate" }.finish)
        assertEquals(CardFinish.ETCHED, parsedBack.items.single { it.cardName == "Afterlife from the Loam" }.finish)
        assertEquals(1, parsedBack.items.count { it.board == DeckBoard.SIDEBOARD })
        assertEquals(1, parsedBack.items.count { it.board == DeckBoard.MAYBEBOARD })
        assertEquals(1, parsedBack.items.count { it.board == DeckBoard.COMPANION })
    }
}
