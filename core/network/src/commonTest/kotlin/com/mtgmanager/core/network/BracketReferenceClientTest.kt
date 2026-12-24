package com.mtgmanager.core.network

import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.GameChangerPillar
import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BracketReferenceClientTest {

    @Test
    fun `parses Scryfall search response including DFC card_faces fallback`() {
        val rawJson = """
            {
              "has_more": false,
              "data": [
                {
                  "id": "gc-1",
                  "name": "Ancient Tomb",
                  "mana_cost": "",
                  "type_line": "Land",
                  "image_uris": {
                    "small": "https://img/ancient.jpg",
                    "normal": "https://img/ancient-normal.jpg",
                    "art_crop": "https://img/ancient-art.jpg"
                  }
                },
                {
                  "id": "gc-2",
                  "name": "Tergrid, God of Fright // Tergrid's Lantern",
                  "type_line": "Legendary Creature — God // Legendary Artifact",
                  "card_faces": [
                    {
                      "mana_cost": "{3}{B}{B}",
                      "type_line": "Legendary Creature — God",
                      "image_uris": {
                        "small": "https://img/tergrid.jpg",
                        "normal": "https://img/tergrid-normal.jpg",
                        "art_crop": "https://img/tergrid-art.jpg"
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val client = BracketReferenceClient(HttpClient())
        val parsed = client.parseScryfallSearchForTest(rawJson)

        assertEquals(2, parsed.size)
        val tomb = parsed[0]
        assertEquals("Ancient Tomb", tomb.name)
        assertEquals("https://img/ancient.jpg", tomb.imageUriSmall)
        assertEquals("https://img/ancient-normal.jpg", tomb.imageUriNormal)
        assertEquals("https://img/ancient-art.jpg", tomb.imageUriArtCrop)
        assertEquals(GameChangerPillar.PERMANENT_FAST_MANA, tomb.pillar)
        assertTrue(tomb.isPermanentFastMana)

        val tergrid = parsed[1]
        assertEquals("{3}{B}{B}", tergrid.manaCost)
        assertEquals("https://img/tergrid.jpg", tergrid.imageUriSmall)
        assertEquals("https://img/tergrid-normal.jpg", tergrid.imageUriNormal)
        assertEquals("https://img/tergrid-art.jpg", tergrid.imageUriArtCrop)
        assertEquals(GameChangerPillar.DISRUPTION, tergrid.pillar)
    }

    @Test
    fun `computes runtime Game Changer diff against Dec 14 2026 baseline`() {
        val client = BracketReferenceClient(HttpClient())

        val (addedSame, removedSame) = client.computeGameChangerDiff(
            CommanderBracketKnowledge.OFFICIAL_GAME_CHANGERS.toList(),
        )
        assertTrue(addedSame.isEmpty())
        assertTrue(removedSame.isEmpty())

        val modified = CommanderBracketKnowledge.OFFICIAL_GAME_CHANGERS
            .filterNot { it == "Rhystic Study" }
            .plus("Sol Ring")
        val (added, removed) = client.computeGameChangerDiff(modified)
        assertEquals(listOf("Sol Ring"), added)
        assertEquals(listOf("Rhystic Study"), removed)
    }
}
