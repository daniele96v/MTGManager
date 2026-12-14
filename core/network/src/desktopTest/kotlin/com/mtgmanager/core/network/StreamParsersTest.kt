package com.mtgmanager.core.network

import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceStore
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StreamParsersTest {

    @Test
    fun scryfallJsonLinesParserStreamsNormalAndDoubleFacedCards() = runTest {
        val sampleJsonl = """
            {"id":"id-bolt","oracle_id":"ora-bolt","name":"Lightning Bolt","lang":"en","set":"2x2","collector_number":"117","layout":"normal","mana_cost":"{R}","cmc":1.0,"type_line":"Instant","oracle_text":"Lightning Bolt deals 3 damage to any target.","colors":["R"],"color_identity":["R"],"rarity":"uncommon","finishes":["nonfoil","foil"],"legalities":{"modern":"legal","commander":"legal"},"prices":{"eur":"1.45","eur_foil":"3.20","usd":"1.85","tix":"0.35"}}
            {"id":"id-delver","oracle_id":"ora-delver","name":"Delver of Secrets // Insectile Aberration","lang":"en","set":"isd","collector_number":"51","layout":"transform","cmc":1.0,"color_identity":["U"],"rarity":"common","finishes":["nonfoil"],"card_faces":[{"name":"Delver of Secrets","mana_cost":"{U}","type_line":"Creature — Human Wizard","oracle_text":"At the beginning of your upkeep...","colors":["U"],"power":"1","toughness":"1"},{"name":"Insectile Aberration","type_line":"Creature — Human Insect","oracle_text":"Flying","colors":["U"],"power":"3","toughness":"2"}],"legalities":{"pauper":"legal"},"prices":{"eur":"0.95"}}
        """.trimIndent()

        val collected = mutableListOf<CatalogCardImportItem>()
        val count = ScryfallBulkStreamParser.parseJsonLinesStream(
            inputStream = ByteArrayInputStream(sampleJsonl.toByteArray(StandardCharsets.UTF_8)),
            updatedAtMillis = 12345L,
            batchSize = 1,
        ) { batch, _ ->
            collected.addAll(batch)
        }

        assertEquals(2L, count)
        assertEquals(2, collected.size)

        val bolt = collected[0]
        assertEquals("Lightning Bolt", bolt.name)
        assertEquals(4, bolt.basePrices.size)
        assertEquals(1.45, bolt.basePrices.first { it.provider == PriceStore.CARDMARKET && it.finish == CardFinish.NONFOIL }.pricePrimary)

        val delver = collected[1]
        assertEquals(2, delver.faces.size)
        assertEquals("Insectile Aberration", delver.faces[1].name)
        assertEquals("{U}", delver.manaCost)
    }

    @Test
    fun mtgJsonParsersExtractIdentifiersAndMultiStorePrices() = runTest {
        val sampleCsv = """
            uuid,scryfallId,scryfallOracleId
            uuid-1,scry-1,ora-1
            uuid-2,scry-2,ora-2
        """.trimIndent()

        val mappings = mutableMapOf<String, String>()
        MtgJsonStreamParser.parseCardIdentifiersCsv(
            inputStream = ByteArrayInputStream(sampleCsv.toByteArray(StandardCharsets.UTF_8)),
            batchSize = 10,
        ) { batch, _ ->
            batch.forEach { (u, s) -> mappings[u] = s }
        }
        assertEquals(mapOf("uuid-1" to "scry-1", "uuid-2" to "scry-2"), mappings)

        val samplePricesJson = """
            {
              "meta": {"date": "2026-12-14", "version": "5.3.0"},
              "data": {
                "uuid-1": {
                  "paper": {
                    "cardmarket": {"currency": "EUR", "retail": {"normal": {"2026-12-14": 5.30}, "foil": {"2026-12-14": 12.10}}, "buylist": {}},
                    "tcgplayer": {"currency": "USD", "retail": {"normal": {"2026-12-14": 7.76}}, "buylist": {}},
                    "cardkingdom": {"currency": "USD", "retail": {"normal": {"2026-12-14": 8.49}}, "buylist": {"normal": {"2026-12-14": 4.20}}}
                  },
                  "mtgo": {
                    "cardhoarder": {"currency": "USD", "retail": {"normal": {"2026-12-14": 1.25}}}
                  }
                },
                "uuid-unmapped": {
                  "paper": {"cardmarket": {"currency": "EUR", "retail": {"normal": {"2026-12-14": 99.0}}}}
                }
              }
            }
        """.trimIndent()

        val prices = mutableListOf<CardPriceRecord>()
        val total = MtgJsonStreamParser.parseAllPricesToday(
            inputStream = ByteArrayInputStream(samplePricesJson.toByteArray(StandardCharsets.UTF_8)),
            uuidToScryfallId = mappings,
            updatedAtMillis = 999L,
            batchSize = 10,
        ) { batch, _ ->
            prices.addAll(batch)
        }

        assertEquals(5L, total)
        val cmNormal = prices.first { it.provider == PriceStore.CARDMARKET && it.finish == CardFinish.NONFOIL }
        assertEquals(5.30, cmNormal.pricePrimary)
        assertEquals(Currency.EUR, cmNormal.currency)

        val ckNormal = prices.first { it.provider == PriceStore.CARD_KINGDOM && it.finish == CardFinish.NONFOIL }
        assertEquals(8.49, ckNormal.pricePrimary)
        assertEquals(4.20, ckNormal.priceBuylist)

        val chNormal = prices.first { it.provider == PriceStore.CARDHOARDER && it.finish == CardFinish.NONFOIL }
        assertEquals(1.25, chNormal.pricePrimary)
        assertEquals(Currency.TIX, chNormal.currency)
    }

    @Test
    fun rateLimiterEnforcesMinimumDelayBetweenRequests() = runTest {
        var virtualTime = 1_000L
        val limiter = ScryfallRateLimiter(
            minIntervalMillis = 100L,
            clockMillis = { virtualTime },
        )
        limiter.throttle { "first" }
        virtualTime += 150L
        val second = limiter.throttle { "second" }
        assertTrue(second == "second")
    }
}
