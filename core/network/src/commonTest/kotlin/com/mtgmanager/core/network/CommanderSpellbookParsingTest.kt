package com.mtgmanager.core.network

import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardRecord
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.LegalityStatus
import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CommanderSpellbookParsingTest {
    private fun deckCard(name: String, board: DeckBoard = DeckBoard.MAIN) = DeckCardView(
        entry = DeckCardRecord("id-$name", "deck-1", "scry-$name", "ora-$name", board, 1),
        cardName = name,
        manaCost = "{U}",
        cmc = 1.0,
        typeLine = "Instant",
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
    fun `parses and merges Commander Spellbook estimate-bracket and find-my-combos`() {
        val estimateJson = """
            {
              "bracketTag": "R",
              "cards": [
                {"card": {"name": "Thassa's Oracle"}, "quantity": 1, "banned": false, "gameChanger": true, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Demonic Consultation"}, "quantity": 1, "banned": false, "gameChanger": true, "massLandDenial": false, "extraTurn": false}
              ],
              "combos": [
                {
                  "combo": {
                    "id": "450-1234",
                    "uses": [
                      {"card": {"name": "Thassa's Oracle", "imageUriFrontSmall": "https://img/thoracle.jpg"}, "quantity": 1},
                      {"card": {"name": "Demonic Consultation", "imageUriFrontSmall": "https://img/consult.jpg"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Win the game"}, "quantity": 1}],
                    "manaNeeded": "{U}{U}{B}",
                    "manaValueNeeded": 3,
                    "description": "Cast Oracle, respond with Consultation.",
                    "bracketTag": "R",
                    "popularity": 150000,
                    "salt": 3.47
                  },
                  "relevant": true,
                  "definitelyTwoCard": true,
                  "arguablyTwoCard": true,
                  "speed": 3,
                  "massLandDenial": false,
                  "extraTurn": false,
                  "lock": false
                }
              ]
            }
        """.trimIndent()

        val combosJson = """
            {
              "count": 1,
              "results": {
                "identity": "UB",
                "included": [
                  {
                    "id": "450-1234",
                    "uses": [
                      {"card": {"name": "Thassa's Oracle"}, "quantity": 1},
                      {"card": {"name": "Demonic Consultation"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Win the game"}, "quantity": 1}],
                    "manaNeeded": "{U}{U}{B}",
                    "manaValueNeeded": 3,
                    "description": "Cast Oracle, respond with Consultation.",
                    "bracketTag": "R",
                    "popularity": 150000,
                    "salt": 3.47
                  }
                ],
                "almostIncluded": [
                  {
                    "id": "999-almost",
                    "uses": [
                      {"card": {"name": "Thassa's Oracle"}, "quantity": 1},
                      {"card": {"name": "Tainted Pact"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Win the game"}, "quantity": 1}],
                    "manaNeeded": "{1}{U}{U}{B}",
                    "manaValueNeeded": 4,
                    "description": "Cast Oracle and Tainted Pact.",
                    "bracketTag": "R",
                    "popularity": 95000,
                    "salt": 3.1
                  }
                ]
              }
            }
        """.trimIndent()

        val client = CommanderSpellbookClient(HttpClient())
        val analysis = client.parseAndMergeForTest(
            cards = listOf(
                deckCard("Y'shtola, Night's Blessed", DeckBoard.COMMANDER),
                deckCard("Thassa's Oracle"),
                deckCard("Demonic Consultation"),
            ),
            estimateJson = estimateJson,
            combosJson = combosJson,
            analyzedAtMillis = 12345L,
        )

        assertEquals(CommanderBracket.HIGH_POWER, analysis.calculatedBracket)
        assertEquals("R", analysis.spellbookBracketTag)
        assertTrue(analysis.isFromOnlineSpellbook)
        assertEquals(listOf("Demonic Consultation", "Thassa's Oracle"), analysis.gameChangers)
        assertEquals(1, analysis.includedCombos.size)
        assertEquals(1, analysis.twoCardCombos.size)
        assertEquals(3, analysis.includedCombos.first().speed)
        assertEquals(3.47, analysis.averageComboSalt)
        assertEquals(1, analysis.almostIncludedCombos.size)
        assertEquals(listOf("Tainted Pact"), analysis.almostIncludedCombos.first().missingCardNames)
    }

    @Test
    fun `trusts online Spellbook card flags and avoids inflating benign two-card synergies`() {
        val estimateJson = """
            {
              "bracketTag": "P",
              "cards": [
                {"card": {"name": "Teval, the Balanced Scale"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Armageddon"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Kheru Goldkeeper"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Tortured Existence"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false}
              ],
              "combos": [
                {
                  "combo": {
                    "id": "1445-6462",
                    "uses": [
                      {"card": {"name": "Kheru Goldkeeper"}, "quantity": 1},
                      {"card": {"name": "Tortured Existence"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Synergy"}, "quantity": 1}],
                    "bracketTag": "E"
                  },
                  "relevant": false,
                  "definitelyTwoCard": false,
                  "arguablyTwoCard": false,
                  "speed": 4,
                  "massLandDenial": false,
                  "extraTurn": false,
                  "lock": false
                }
              ]
            }
        """.trimIndent()

        val combosJson = """
            {
              "count": 1,
              "results": {
                "identity": "UBG",
                "included": [
                  {
                    "id": "1445-6462",
                    "uses": [
                      {"card": {"name": "Kheru Goldkeeper"}, "quantity": 1},
                      {"card": {"name": "Tortured Existence"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Synergy"}, "quantity": 1}],
                    "bracketTag": "E"
                  }
                ],
                "almostIncluded": []
              }
            }
        """.trimIndent()

        val client = CommanderSpellbookClient(HttpClient())
        val analysis = client.parseAndMergeForTest(
            cards = listOf(
                deckCard("Teval, the Balanced Scale", DeckBoard.COMMANDER),
                deckCard("Armageddon"),
                deckCard("Kheru Goldkeeper"),
                deckCard("Tortured Existence"),
            ),
            estimateJson = estimateJson,
            combosJson = combosJson,
        )

        // Online estimate says Armageddon is NOT MLD in this mock response -> trust online response
        assertTrue(analysis.massLandDenial.isEmpty())
        // Benign 2-card synergy with definitelyTwoCard=false, arguablyTwoCard=false -> NOT a Bracket 4 combo
        assertTrue(analysis.twoCardCombos.isEmpty())
        assertEquals(CommanderBracket.BATTLECRUISER, analysis.calculatedBracket)
    }

    @Test
    fun `elevates bracket for online MLD and extra turn combos`() {
        val mldEstimateJson = """
            {
              "bracketTag": "R",
              "cards": [
                {"card": {"name": "Card A"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Card B"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false}
              ],
              "combos": [
                {
                  "combo": {
                    "id": "mld-1",
                    "uses": [
                      {"card": {"name": "Card A"}, "quantity": 1},
                      {"card": {"name": "Card B"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Destroy all lands"}, "quantity": 1}],
                    "bracketTag": "R"
                  },
                  "relevant": true,
                  "definitelyTwoCard": false,
                  "arguablyTwoCard": false,
                  "massLandDenial": true,
                  "extraTurn": false
                }
              ]
            }
        """.trimIndent()

        val extraTurnEstimateJson = """
            {
              "bracketTag": "R",
              "cards": [
                {"card": {"name": "Card A"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Card B"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false}
              ],
              "combos": [
                {
                  "combo": {
                    "id": "xt-1",
                    "uses": [
                      {"card": {"name": "Card A"}, "quantity": 1},
                      {"card": {"name": "Card B"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Infinite turns"}, "quantity": 1}],
                    "bracketTag": "R"
                  },
                  "relevant": true,
                  "definitelyTwoCard": false,
                  "arguablyTwoCard": false,
                  "massLandDenial": false,
                  "extraTurn": true
                }
              ]
            }
        """.trimIndent()

        val emptyCombos = """{"count": 0, "results": {"identity": "U", "included": [], "almostIncluded": []}}"""
        val client = CommanderSpellbookClient(HttpClient())
        val deck = listOf(deckCard("Card A"), deckCard("Card B"))

        val mldAnalysis = client.parseAndMergeForTest(deck, mldEstimateJson, emptyCombos)
        assertEquals(CommanderBracket.UNLIMITED, mldAnalysis.calculatedBracket)

        val xtAnalysis = client.parseAndMergeForTest(deck, extraTurnEstimateJson, emptyCombos)
        assertEquals(CommanderBracket.HIGH_POWER, xtAnalysis.calculatedBracket)
    }

    @Test
    fun `treats 3-card commander combos with arguablyTwoCard as commanderCombos without raising bracket to B4`() {
        val estimateJson = """
            {
              "bracketTag": "S",
              "cards": [
                {"card": {"name": "Ashling, the Limitless"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Greenwarden of Murasa"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Animar, Soul of Elements"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Ashnod's Altar"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false}
              ],
              "combos": [
                {
                  "combo": {
                    "id": "3771-4477-7182",
                    "uses": [
                      {"card": {"name": "Ashling, the Limitless"}, "quantity": 1},
                      {"card": {"name": "Greenwarden of Murasa"}, "quantity": 1},
                      {"card": {"name": "Animar, Soul of Elements"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Infinite mana"}, "quantity": 1}],
                    "bracketTag": "E"
                  },
                  "relevant": true,
                  "borderlineRelevant": true,
                  "definitelyTwoCard": false,
                  "arguablyTwoCard": true,
                  "speed": 5,
                  "massLandDenial": false,
                  "extraTurn": false,
                  "lock": false
                },
                {
                  "combo": {
                    "id": "2034-4477-7182",
                    "uses": [
                      {"card": {"name": "Ashling, the Limitless"}, "quantity": 1},
                      {"card": {"name": "Ashnod's Altar"}, "quantity": 1},
                      {"card": {"name": "Greenwarden of Murasa"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Infinite mana"}, "quantity": 1}],
                    "bracketTag": "E"
                  },
                  "relevant": false,
                  "borderlineRelevant": false,
                  "definitelyTwoCard": false,
                  "arguablyTwoCard": true,
                  "speed": 4,
                  "massLandDenial": false,
                  "extraTurn": false,
                  "lock": false
                }
              ]
            }
        """.trimIndent()

        val emptyCombos = """{"count": 0, "results": {"identity": "URG", "included": [], "almostIncluded": []}}"""
        val client = CommanderSpellbookClient(HttpClient())
        val deck = listOf(
            deckCard("Ashling, the Limitless", DeckBoard.COMMANDER),
            deckCard("Greenwarden of Murasa"),
            deckCard("Animar, Soul of Elements"),
            deckCard("Ashnod's Altar"),
        )

        val analysis = client.parseAndMergeForTest(deck, estimateJson, emptyCombos)
        assertTrue(analysis.twoCardCombos.isEmpty(), "3-card commander combos must not be counted as 2-card combos")
        assertEquals(2, analysis.commanderCombos.size)
        assertTrue(analysis.commanderCombos.all { it.includesCommander })
        assertEquals(CommanderBracket.BATTLECRUISER, analysis.calculatedBracket)
    }

    @Test
    fun `counts genuine 2-card combo with commander as twoCardCombo and elevates to B4`() {
        val estimateJson = """
            {
              "bracketTag": "R",
              "cards": [
                {"card": {"name": "Godo, Bandit Warlord"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false},
                {"card": {"name": "Helm of the Host"}, "quantity": 1, "banned": false, "gameChanger": false, "massLandDenial": false, "extraTurn": false}
              ],
              "combos": [
                {
                  "combo": {
                    "id": "godo-helm",
                    "uses": [
                      {"card": {"name": "Godo, Bandit Warlord"}, "quantity": 1},
                      {"card": {"name": "Helm of the Host"}, "quantity": 1}
                    ],
                    "produces": [{"feature": {"name": "Infinite combat phases"}, "quantity": 1}],
                    "bracketTag": "R"
                  },
                  "relevant": true,
                  "borderlineRelevant": false,
                  "definitelyTwoCard": true,
                  "arguablyTwoCard": true,
                  "speed": 4,
                  "massLandDenial": false,
                  "extraTurn": false,
                  "lock": false
                }
              ]
            }
        """.trimIndent()

        val emptyCombos = """{"count": 0, "results": {"identity": "R", "included": [], "almostIncluded": []}}"""
        val client = CommanderSpellbookClient(HttpClient())
        val deck = listOf(
            deckCard("Godo, Bandit Warlord", DeckBoard.COMMANDER),
            deckCard("Helm of the Host"),
        )

        val analysis = client.parseAndMergeForTest(deck, estimateJson, emptyCombos)
        assertEquals(1, analysis.twoCardCombos.size)
        assertTrue(analysis.twoCardCombos.first().includesCommander)
        assertTrue(analysis.commanderCombos.isEmpty())
        assertEquals(CommanderBracket.HIGH_POWER, analysis.calculatedBracket)
    }
}
