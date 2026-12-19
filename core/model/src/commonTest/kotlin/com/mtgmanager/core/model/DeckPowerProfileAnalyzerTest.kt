package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckPowerProfileAnalyzerTest {

    private fun card(
        id: String,
        name: String,
        typeLine: String,
        manaCost: String? = null,
        cmc: Double = 2.0,
        oracleText: String? = null,
        colorsMask: Int = ManaColor.BLUE.bit,
        quantity: Int = 1,
        board: DeckBoard = DeckBoard.MAIN,
    ) = DeckCardView(
        entry = DeckCardRecord(
            id = id,
            deckId = "d1",
            scryfallId = "scry-$id",
            oracleId = "ora-$id",
            board = board,
            quantity = quantity,
        ),
        cardName = name,
        manaCost = manaCost,
        cmc = cmc,
        typeLine = typeLine,
        oracleText = oracleText,
        colorsMask = colorsMask,
        colorIdentityMask = colorsMask,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 3.0,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = 1,
    )

    @Test
    fun highPowerComboDeckScoresHigherThanBattlecruiserDeckAndGeneratesRule0Summary() {
        val casualDeck = listOf(
            card("cmd", "Ghalta", "Legendary Creature", "{10}{G}{G}", 12.0, "Trample", ManaColor.GREEN.bit, board = DeckBoard.COMMANDER),
            card("f", "Forest", "Basic Land — Forest", oracleText = "({T}: Add {G}.)", cmc = 0.0, colorsMask = ManaColor.GREEN.bit, quantity = 36),
        ) + (1..63).map { i ->
            card("c-$i", "Big Beast $i", "Creature — Beast", "{4}{G}", 5.0, "Trample", ManaColor.GREEN.bit)
        }

        val competitiveDeck = listOf(
            card("cmd2", "Urza, Lord High Artificer", "Legendary Creature", "{2}{U}{U}", 4.0, "Tap an untapped artifact you control: Add {U}.", ManaColor.BLUE.bit, board = DeckBoard.COMMANDER),
            card("isl", "Island", "Basic Land — Island", oracleText = "({T}: Add {U}.)", cmc = 0.0, colorsMask = ManaColor.BLUE.bit, quantity = 30),
            card("at", "Ancient Tomb", "Land", oracleText = "{T}: Add {C}{C}.", cmc = 0.0, colorsMask = 0),
            card("md", "Mox Diamond", "Artifact", "{0}", 0.0, "{T}: Add one mana of any color.", colorsMask = 0),
            card("cm", "Chrome Mox", "Artifact", "{0}", 0.0, "{T}: Add one mana of any of the exiled card's colors.", colorsMask = 0),
            card("mv", "Mana Vault", "Artifact", "{1}", 1.0, "{T}: Add {C}{C}{C}.", colorsMask = 0),
            card("sr", "Sol Ring", "Artifact", "{1}", 1.0, "{T}: Add {C}{C}.", colorsMask = 0),
            card("rs", "Rhystic Study", "Enchantment", "{2}{U}", 3.0, "Whenever an opponent casts a spell, you may draw a card unless that player pays {1}."),
            card("tor", "The One Ring", "Legendary Artifact", "{4}", 4.0, "Tap: Put a burden counter on The One Ring, then draw a card for each burden counter on it.", colorsMask = 0),
            card("fow", "Force of Will", "Instant", "{3}{U}{U}", 5.0, "Counter target spell."),
            card("fg", "Fierce Guardianship", "Instant", "{2}{U}", 3.0, "Counter target noncreature spell."),
            card("mdr", "Mana Drain", "Instant", "{U}{U}", 2.0, "Counter target spell."),
            card("cr", "Cyclonic Rift", "Instant", "{1}{U}", 2.0, "Return all nonland permanents you don't control to their owners' hands."),
            card("to", "Thassa's Oracle", "Creature", "{U}{U}", 2.0, "When Thassa's Oracle enters, look at the top X cards of your library."),
            card("mt", "Mystical Tutor", "Instant", "{U}", 1.0, "Search your library for an instant or sorcery card."),
        ) + (1..55).map { i ->
            card("u-$i", "Cantrip $i", "Instant", "{U}", 1.0, "Draw a card.")
        }

        val casualStats = DeckStatsCalculator.calculate(casualDeck, Currency.EUR)
        val casualRoles = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, casualDeck)
        val casualBracket = OfflineCommanderBracketEstimator.estimate(casualDeck)
        val casualProfile = DeckPowerProfileAnalyzer.analyze("Mono Green", MtgFormat.COMMANDER, casualDeck, casualStats, casualRoles, casualBracket)

        val compStats = DeckStatsCalculator.calculate(competitiveDeck, Currency.EUR)
        val compRoles = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, competitiveDeck)
        val compBracket = OfflineCommanderBracketEstimator.estimate(competitiveDeck)
        val compProfile = DeckPowerProfileAnalyzer.analyze("Urza High Power", MtgFormat.COMMANDER, competitiveDeck, compStats, compRoles, compBracket)

        assertEquals(6, casualProfile.radarAxes.size)
        assertEquals(6, compProfile.radarAxes.size)
        assertTrue(
            compProfile.powerLevel > casualProfile.powerLevel + 1.5,
            "Competitive deck (${compProfile.powerLevel}) must score significantly above casual (${casualProfile.powerLevel})",
        )
        assertTrue(compProfile.rule0SummaryText.contains("Scheda Rule 0 — Urza High Power"))
        assertTrue(compProfile.rule0SummaryText.contains("Salt Score"))
        assertTrue(casualProfile.improvements.isNotEmpty(), "Casual beast pile should receive actionable improvements")
    }

    @Test
    fun constructed60CardDeckProducesConstructedReportAndOpeningHandOdds() {
        val deck = listOf(
            card("m", "Mountain", "Basic Land — Mountain", oracleText = "({T}: Add {R}.)", cmc = 0.0, colorsMask = ManaColor.RED.bit, quantity = 20),
            card("lb", "Lightning Bolt", "Instant", "{R}", 1.0, "Lightning Bolt deals 3 damage to any target.", ManaColor.RED.bit, quantity = 4),
            card("sw", "Monastery Swiftspear", "Creature — Human Monk", "{R}", 1.0, "Haste, prowess", ManaColor.RED.bit, quantity = 4),
            card("gg", "Goblin Guide", "Creature — Goblin Scout", "{R}", 1.0, "Haste", ManaColor.RED.bit, quantity = 4),
            card("sk", "Searing Blaze", "Instant", "{R}{R}", 2.0, "Searing Blaze deals 1 damage to target player and 1 damage to target creature.", ManaColor.RED.bit, quantity = 4),
            card("rc", "Rift Bolt", "Sorcery", "{2}{R}", 3.0, "Rift Bolt deals 3 damage to any target.", ManaColor.RED.bit, quantity = 4),
            card("ls", "Lava Spike", "Sorcery", "{R}", 1.0, "Lava Spike deals 3 damage to target player.", ManaColor.RED.bit, quantity = 4),
            card("ei", "Eidolon of the Great Revel", "Enchantment Creature", "{R}{R}", 2.0, "Whenever a player casts a spell with mana value 3 or less...", ManaColor.RED.bit, quantity = 4),
            card("sc", "Skewer the Critics", "Sorcery", "{2}{R}", 3.0, "Skewer the Critics deals 3 damage to any target.", ManaColor.RED.bit, quantity = 4),
            card("cl", "Chain Lightning", "Sorcery", "{R}", 1.0, "Chain Lightning deals 3 damage to any target.", ManaColor.RED.bit, quantity = 4),
            card("fb", "Fireblast", "Instant", "{4}{R}{R}", 6.0, "Fireblast deals 4 damage to any target.", ManaColor.RED.bit, quantity = 4),
            card("sb1", "Smash to Smithereens", "Instant", "{1}{R}", 2.0, "Destroy target artifact.", ManaColor.RED.bit, quantity = 4, board = DeckBoard.SIDEBOARD),
        )
        val stats = DeckStatsCalculator.calculate(deck, Currency.EUR)
        val roles = DeckRoleAnalyzer.analyze(MtgFormat.MODERN, deck)
        val profile = DeckPowerProfileAnalyzer.analyze("Mono Red Burn", MtgFormat.MODERN, deck, stats, roles, null, lang = ResolvedAppLanguage.IT)

        assertTrue(profile.isConstructedMode)
        val constructed = profile.constructedReport
        assertTrue(constructed != null)
        assertEquals(10, constructed.playset4xCount)
        assertEquals(4, constructed.sideboardCount)
        assertTrue(constructed.openingHandPlayableLandProb in 0.5..0.95)
        assertTrue(constructed.openingHandFourOfT1Prob in 0.35..0.45)
        assertEquals(6, profile.radarAxes.size)
        assertTrue(profile.rule0SummaryText.contains("Report Modern — Mono Red Burn"))
        assertTrue(roles.detectedArchetype != null)
    }
}
