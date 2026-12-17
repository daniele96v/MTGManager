package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AppLocalizationTest {

    private fun sampleDeckCard(
        id: String,
        name: String,
        typeLine: String,
        manaCost: String? = "{1}",
        cmc: Double = 1.0,
        oracleText: String? = null,
        board: DeckBoard = DeckBoard.MAIN,
        quantity: Int = 1,
    ) = DeckCardView(
        entry = DeckCardRecord(
            id = id,
            deckId = "deck-i18n",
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
        colorsMask = ManaColor.BLUE.bit,
        colorIdentityMask = ManaColor.BLUE.bit,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 2.0,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = 1,
    )

    @Test
    fun appLanguageResolvesDbKeysAndSystemLocalesCorrectly() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromDbKey(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromDbKey("en"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromDbKey("ui:system"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.fromDbKey("ui:it"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromDbKey("ui:en"))

        assertEquals(ResolvedAppLanguage.IT, AppLanguage.SYSTEM.resolve("it-IT"))
        assertEquals(ResolvedAppLanguage.EN, AppLanguage.SYSTEM.resolve("en-US"))
        assertEquals(ResolvedAppLanguage.EN, AppLanguage.SYSTEM.resolve("fr-FR"))
        assertEquals(ResolvedAppLanguage.IT, AppLanguage.ITALIAN.resolve("en-US"))
        assertEquals(ResolvedAppLanguage.EN, AppLanguage.ENGLISH.resolve("it-IT"))

        assertEquals("Ciao", tr("Ciao", "Hello", ResolvedAppLanguage.IT))
        assertEquals("Hello", tr("Ciao", "Hello", ResolvedAppLanguage.EN))
    }

    @Test
    fun domainAnalyzersAndEnumsEmitDistinctItalianAndEnglishStrings() {
        val cards = listOf(
            sampleDeckCard(
                id = "cmd",
                name = "Urza, Lord High Artificer",
                typeLine = "Legendary Creature — Human Artificer",
                manaCost = "{2}{U}{U}",
                cmc = 4.0,
                board = DeckBoard.COMMANDER,
            ),
            sampleDeckCard(
                id = "rhystic",
                name = "Rhystic Study",
                typeLine = "Enchantment",
                manaCost = "{2}{U}",
                cmc = 3.0,
                oracleText = "Whenever an opponent casts a spell, you may draw a card unless that player pays {1}.",
            ),
            sampleDeckCard(
                id = "isl",
                name = "Island",
                typeLine = "Basic Land — Island",
                manaCost = null,
                cmc = 0.0,
                oracleText = "({T}: Add {U}.)",
                quantity = 35,
            ),
        )

        try {
            AppLocalization.setResolved(ResolvedAppLanguage.IT)
            assertEquals("Comandante", DeckBoard.COMMANDER.localizedLabel())
            assertEquals("Raccoglitore", BinderType.CUSTOM.localizedLabel())
            assertNotEquals(
                CardSortOption.MANA_VALUE.localizedLabel(ResolvedAppLanguage.IT),
                CardSortOption.MANA_VALUE.localizedLabel(ResolvedAppLanguage.EN),
            )

            val groupedIt = CardSortAndGroupEngine.groupAndSortDeckCards(
                cards = cards,
                groupBy = DeckGroupByOption.BOARD,
                sortBy = CardSortOption.NAME,
                ascending = true,
            )
            assertTrue("Comandante" in groupedIt.map { it.first })

            val issuesIt = DeckRuleValidator.validate(MtgFormat.COMMANDER, cards)
            assertTrue(issuesIt.any { it.message.contains("carte", ignoreCase = true) })

            val bracketIt = OfflineCommanderBracketEstimator.estimate(cards, lang = ResolvedAppLanguage.IT)
            val stats = DeckStatsCalculator.calculate(cards, Currency.EUR)
            val rolesIt = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, cards)
            val profileIt = DeckPowerProfileAnalyzer.analyze(
                deckName = "Urza",
                format = MtgFormat.COMMANDER,
                cards = cards,
                stats = stats,
                roleAnalysis = rolesIt,
                bracketAnalysis = bracketIt,
            )
            assertTrue("Chiusura" in profileIt.radarAxes.map { it.localizedShortLabel(ResolvedAppLanguage.IT) })

            AppLocalization.setResolved(ResolvedAppLanguage.EN)
            assertEquals("Commander", DeckBoard.COMMANDER.localizedLabel())
            assertEquals("Binder", BinderType.CUSTOM.localizedLabel())

            val groupedEn = CardSortAndGroupEngine.groupAndSortDeckCards(
                cards = cards,
                groupBy = DeckGroupByOption.BOARD,
                sortBy = CardSortOption.NAME,
                ascending = true,
            )
            assertTrue("Commander" in groupedEn.map { it.first })

            val issuesEn = DeckRuleValidator.validate(MtgFormat.COMMANDER, cards)
            assertTrue(issuesEn.any { it.message.contains("cards", ignoreCase = true) })

            val bracketEn = OfflineCommanderBracketEstimator.estimate(cards, lang = ResolvedAppLanguage.EN)
            assertNotEquals(bracketIt.reasonsIt, bracketEn.reasonsIt)

            val rolesEn = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, cards)
            val profileEn = DeckPowerProfileAnalyzer.analyze(
                deckName = "Urza",
                format = MtgFormat.COMMANDER,
                cards = cards,
                stats = stats,
                roleAnalysis = rolesEn,
                bracketAnalysis = bracketEn,
            )
            assertTrue("Closing" in profileEn.radarAxes.map { it.localizedShortLabel(ResolvedAppLanguage.EN) })
            assertNotEquals(profileIt.rule0SummaryText, profileEn.rule0SummaryText)
        } finally {
            AppLocalization.setResolved(ResolvedAppLanguage.IT)
        }
    }
}
