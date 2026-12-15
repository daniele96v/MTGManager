package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckRoleAnalyzerTest {
    private fun card(
        name: String,
        typeLine: String,
        oracleText: String? = null,
        board: DeckBoard = DeckBoard.MAIN,
        qty: Int = 1,
    ): DeckCardView = DeckCardView(
        entry = DeckCardRecord("id-$name", "deck-1", "scry-$name", "ora-$name", board, qty),
        cardName = name,
        manaCost = "{2}",
        cmc = 2.0,
        typeLine = typeLine,
        oracleText = oracleText,
        colorsMask = 0,
        colorIdentityMask = 0,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 1.0,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = 1,
    )

    @Test
    fun `classifies ramp draw removal wipes protection tutors recursion and lands accurately`() {
        val cards = listOf(
            card("Y'shtola, Night's Blessed", "Legendary Creature — Cat Warlock", "At the beginning of each end step, if a player lost 4 or more life this turn, you draw a card.", DeckBoard.COMMANDER),
            card("Sol Ring", "Artifact", "{T}: Add {C}{C}."),
            card("Llanowar Elves", "Creature — Elf Druid", "{T}: Add {G}."),
            card("Cultivate", "Sorcery", "Search your library for up to two basic land cards, reveal those cards, put one onto the battlefield tapped and the other into your hand, then shuffle."),
            card("Rhystic Study", "Enchantment", "Whenever an opponent casts a spell, you may draw a card unless that player pays {1}."),
            card("Swords to Plowshares", "Instant", "Exile target creature. Its controller gains life equal to its power."),
            card("Farewell", "Sorcery", "Choose one or more — Exile all artifacts. Exile all creatures. Exile all enchantments. Exile all graveyards."),
            card("Counterspell", "Instant", "Counter target spell."),
            card("Demonic Tutor", "Sorcery", "Search your library for a card, put that card into your hand, then shuffle."),
            card("Animate Dead", "Enchantment — Aura", "Enchant creature card in a graveyard. When Animate Dead enters, put enchanted creature card onto the battlefield under your control."),
            card("Island", "Basic Land — Island", "({T}: Add {U}.)", qty = 36),
        )

        val analysis = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, cards)
        val byRole = analysis.buckets.associateBy { it.role }

        assertEquals(36, byRole[DeckCardRole.LANDS]?.count)
        assertEquals(RoleTargetStatus.OPTIMAL, byRole[DeckCardRole.LANDS]?.status)
        assertEquals(3, byRole[DeckCardRole.RAMP]?.count)
        assertEquals(2, byRole[DeckCardRole.CARD_DRAW]?.count)
        assertEquals(1, byRole[DeckCardRole.SPOT_REMOVAL]?.count)
        assertEquals(1, byRole[DeckCardRole.BOARD_WIPES]?.count)
        assertEquals(1, byRole[DeckCardRole.PROTECTION_COUNTER]?.count)
        assertEquals(1, byRole[DeckCardRole.TUTORS]?.count)
        assertEquals(1, byRole[DeckCardRole.RECURSION]?.count)
        assertEquals(2, analysis.typeCounts["Creature"])
    }

    @Test
    fun `detects custom oracle text roles beyond staple names`() {
        val customWipe = card(
            name = "Custom Wrath",
            typeLine = "Sorcery",
            oracleText = "Destroy all creatures. They can't be regenerated.",
        )
        val customDraw = card(
            name = "Custom Engine",
            typeLine = "Enchantment",
            oracleText = "Whenever a creature enters under your control, draw a card.",
        )
        val customRamp = card(
            name = "Custom Mana Rock",
            typeLine = "Artifact",
            oracleText = "{T}: Add one mana of any color.",
        )

        assertTrue(DeckCardRole.BOARD_WIPES in DeckRoleAnalyzer.classifyCard(customWipe))
        assertTrue(DeckCardRole.CARD_DRAW in DeckRoleAnalyzer.classifyCard(customDraw))
        assertTrue(DeckCardRole.RAMP in DeckRoleAnalyzer.classifyCard(customRamp))
    }

    @Test
    fun `formats EDHREC commander slugs cleanly`() {
        assertEquals("yshtola-nights-blessed", DeckRoleAnalyzer.toEdhrecSlug("Y'shtola, Night's Blessed"))
        assertEquals("atraxa-praetors-voice", DeckRoleAnalyzer.toEdhrecSlug("Atraxa, Praetors' Voice"))
        assertEquals("tergrid-god-of-fright", DeckRoleAnalyzer.toEdhrecSlug("Tergrid, God of Fright // Tergrid's Lantern"))
    }
}
