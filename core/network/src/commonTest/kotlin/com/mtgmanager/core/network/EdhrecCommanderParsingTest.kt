package com.mtgmanager.core.network

import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertEquals

class EdhrecCommanderParsingTest {
    @Test
    fun `parses EDHREC commander page averages themes and bracket distribution`() {
        val sample = """
            {
              "creature": 15,
              "instant": 17,
              "sorcery": 8,
              "artifact": 13,
              "enchantment": 10,
              "planeswalker": 1,
              "land": 35,
              "basic": 12,
              "nonbasic": 23,
              "battle": 0,
              "bracket_counts": {"2": 13632, "3": 16595, "4": 17313, "5": 15258},
              "tag_counts": [
                {"count": 3549, "slug": "control", "value": "Control"},
                {"count": 2356, "slug": "spellslinger", "value": "Spellslinger"}
              ],
              "container": {
                "json_dict": {
                  "card": {
                    "name": "Y'shtola, Night's Blessed",
                    "num_decks": 62798,
                    "rank": 1,
                    "salt": 1.79,
                    "slug": "yshtola-nights-blessed"
                  },
                  "cardlists": [
                    {
                      "header": "Top Cards",
                      "tag": "topcards",
                      "cardviews": [
                        {
                          "id": "75bbe89f-09af-494e-b58e-271f64bde4b5",
                          "name": "Snuff Out",
                          "num_decks": 47599,
                          "potential_decks": 62798,
                          "synergy": 0.643
                        }
                      ]
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val client = EdhrecCommanderClient(HttpClient())
        val profile = client.parseCommanderPage("Y'shtola", "yshtola-nights-blessed", sample)

        assertEquals("Y'shtola, Night's Blessed", profile.commanderName)
        assertEquals(62798, profile.numDecks)
        assertEquals(1, profile.rank)
        assertEquals(15, profile.avgCreature)
        assertEquals(17, profile.avgInstant)
        assertEquals(35, profile.avgLand)
        assertEquals(2, profile.topThemes.size)
        assertEquals("Control", profile.topThemes.first().name)
        assertEquals(16595, profile.bracketDistribution[3])
        assertEquals(1, profile.recommendationSections.size)
        assertEquals("Top Cards", profile.recommendationSections.first().labelIt)
        assertEquals("Snuff Out", profile.recommendationSections.first().cards.first().name)
        assertEquals(76, profile.recommendationSections.first().cards.first().inclusionPercent)
        assertEquals(64, profile.recommendationSections.first().cards.first().synergyPercent)
    }
}
