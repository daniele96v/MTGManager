package com.mtgmanager.core.model

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckArchetypeAnalyzerTest {

    private fun card(
        id: String,
        name: String,
        typeLine: String,
        cmc: Double = 2.0,
        oracleText: String? = null,
        board: DeckBoard = DeckBoard.MAIN,
        qty: Int = 1,
    ) = DeckCardView(
        entry = DeckCardRecord(
            id = id,
            deckId = "d-arch",
            scryfallId = "scry-$id",
            oracleId = "ora-$id",
            board = board,
            quantity = qty,
        ),
        cardName = name,
        manaCost = null,
        cmc = cmc,
        typeLine = typeLine,
        oracleText = oracleText,
        colorsMask = ManaColor.GREEN.bit,
        colorIdentityMask = ManaColor.GREEN.bit,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 2.0,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = qty,
    )

    @Test
    fun elfTypalDeckDetectsKindredAndNormalizedShares() {
        val deck = listOf(
            card("cmd", "Lathril, Blade of the Elves", "Legendary Creature — Elf Noble", 4.0, "Whenever Lathril deals combat damage, create that many Elf tokens.", board = DeckBoard.COMMANDER),
        ) + (1..14).map { i ->
            card("elf-$i", "Elf $i", "Creature — Elf Druid", 2.0, "{T}: Add {G}. Create an Elf token.")
        } + (1..5).map { i ->
            card("pay-$i", "Elf Lord $i", "Creature — Elf Warrior", 3.0, "Other Elves you control get +1/+1.")
        }

        val roles = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, deck)
        val syn = DeckSynergyAnalyzer.analyze(deck)
        val stats = DeckStatsCalculator.calculate(deck, Currency.EUR)
        val arch = DeckArchetypeAnalyzer.analyzeArchetypes(deck, roles, null, syn)
        val fp = DeckArchetypeAnalyzer.buildFingerprint(deck, stats, roles, null, syn, arch)

        val sumShares = arch.majorShares.values.sum()
        assertTrue(abs(sumShares - 100.0) < 0.5, "Major shares should sum to ~100%, got $sumShares")
        assertTrue(arch.typalSignals.any { it.creatureType.equals("Elf", ignoreCase = true) })
        assertEquals(ArchetypeMajor.MIDRANGE, arch.primaryMajor)
        assertTrue(fp.nonLandCount > 0)
        assertTrue(fp.permanentPercent >= 80)
        assertTrue(fp.qualitativeTags.isNotEmpty())
    }
}
