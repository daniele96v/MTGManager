package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebCardDropParserTest {

    @Test
    fun parsesEdhrecAnchorWithScryfallImageUuidAndAlt() {
        val html = """
            <a href="https://edhrec.com/cards/sol-ring">
              <img src="https://cards.scryfall.io/normal/front/a/a/aa6b1d2e-3f4a-4b5c-8d9e-0f1a2b3c4d5e.webp?1720000000" alt="Sol Ring" />
            </a>
        """.trimIndent()
        val parsed = WebCardDropParser.parse(WebCardDropPayload(rawHtml = html))
        assertNotNull(parsed)
        assertEquals("aa6b1d2e-3f4a-4b5c-8d9e-0f1a2b3c4d5e", parsed.scryfallId)
        assertEquals("Sol Ring", parsed.cardName)
        assertEquals("sol-ring", parsed.edhrecSlug)
        assertEquals("EDHREC", parsed.sourceLabel)
    }

    @Test
    fun parsesEdhrecCardAndCommanderLinks() {
        val cardLink = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://edhrec.com/cards/rhystic-study"),
        )
        assertNotNull(cardLink)
        assertEquals("rhystic-study", cardLink.edhrecSlug)
        assertEquals("EDHREC", cardLink.sourceLabel)

        val commanderLink = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://edhrec.com/commanders/atraxa-praetors-voice/infect"),
        )
        assertNotNull(commanderLink)
        assertEquals("atraxa-praetors-voice", commanderLink.edhrecSlug)
        assertEquals("EDHREC", commanderLink.sourceLabel)
    }

    @Test
    fun ignoresEdhrecNonCardPages() {
        assertNull(WebCardDropParser.parse(WebCardDropPayload(rawUriList = "https://edhrec.com/themes/artifacts")))
        assertNull(WebCardDropParser.parse(WebCardDropPayload(rawUriList = "https://edhrec.com/sets/cmm")))
        assertNull(WebCardDropParser.parse(WebCardDropPayload(rawUriList = "https://edhrec.com/combos/mono-blue")))
    }

    @Test
    fun decodesHtmlEntitiesInCardNames() {
        val urza = WebCardDropParser.parse(
            WebCardDropPayload(rawHtml = """<img src="https://example.com/x.png" alt="Urza&#39;s Saga">"""),
        )
        assertNotNull(urza)
        assertEquals("Urza's Saga", urza.cardName)

        val limDul = WebCardDropParser.parse(
            WebCardDropPayload(rawHtml = """<img alt="Lim-D&ucirc;l&#x27;s Vault - EDHREC">"""),
        )
        assertNotNull(limDul)
        assertEquals("Lim-Dûl's Vault", limDul.cardName)

        val amp = WebCardDropParser.parse(
            WebCardDropPayload(rawHtml = """<a href="https://edhrec.com/cards/fire-ice">Fire &amp; Ice</a>"""),
        )
        assertNotNull(amp)
        assertEquals("Fire & Ice", amp.cardName)
    }

    @Test
    fun parsesScryfallCardPageAndDirectCdnImage() {
        val page = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://scryfall.com/card/cmm/410/sol-ring"),
        )
        assertNotNull(page)
        assertEquals("cmm", page.setCode)
        assertEquals("410", page.collectorNumber)
        assertEquals("sol-ring", page.edhrecSlug)
        assertEquals("Scryfall", page.sourceLabel)

        val localizedPage = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://scryfall.com/card/cmm/410/it/anello-solare"),
        )
        assertNotNull(localizedPage)
        assertEquals("cmm", localizedPage.setCode)
        assertEquals("410", localizedPage.collectorNumber)
        assertEquals("Scryfall", localizedPage.sourceLabel)

        val cdn = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://cards.scryfall.io/large/front/1/2/12345678-1234-1234-1234-1234567890ab.jpg"),
        )
        assertNotNull(cdn)
        assertEquals("12345678-1234-1234-1234-1234567890ab", cdn.scryfallId)
    }

    @Test
    fun parsesOtherMtgSites() {
        val cm = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://www.cardmarket.com/en/Magic/Products/Singles/Commander-Masters/Cards/Sol-Ring-V-1"),
        )
        assertNotNull(cm)
        assertEquals("Sol Ring", cm.cardName)
        assertEquals("Cardmarket", cm.sourceLabel)

        val goldfish = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://www.mtggoldfish.com/price/Commander+Masters/Sol+Ring"),
        )
        assertNotNull(goldfish)
        assertEquals("Sol Ring", goldfish.cardName)
        assertEquals("MTGGoldfish", goldfish.sourceLabel)

        val gatherer = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://gatherer.wizards.com/Pages/Card/Details.aspx?name=Rhystic+Study"),
        )
        assertNotNull(gatherer)
        assertEquals("Rhystic Study", gatherer.cardName)
        assertEquals("Gatherer", gatherer.sourceLabel)

        val moxCard = WebCardDropParser.parse(
            WebCardDropPayload(rawUriList = "https://www.moxfield.com/cards/kP2x8-sol-ring"),
        )
        assertNotNull(moxCard)
        assertEquals("sol-ring", moxCard.edhrecSlug)
        assertEquals("Moxfield", moxCard.sourceLabel)
    }

    @Test
    fun parsesPlainTextAndRejectsFullDeckUrls() {
        val plain = WebCardDropParser.parse(WebCardDropPayload(rawText = "Sol Ring"))
        assertNotNull(plain)
        assertEquals("Sol Ring", plain.cardName)

        val withQtyAndSet = WebCardDropParser.parse(WebCardDropPayload(rawText = "1x Rhystic Study (WOT) 25"))
        assertNotNull(withQtyAndSet)
        assertEquals("Rhystic Study", withQtyAndSet.cardName)
        assertEquals("wot", withQtyAndSet.setCode)
        assertEquals("25", withQtyAndSet.collectorNumber)

        assertNull(WebCardDropParser.parse(WebCardDropPayload(rawUriList = "https://archidekt.com/decks/1234567/my-deck")))
        assertNull(WebCardDropParser.parse(WebCardDropPayload(rawUriList = "https://www.moxfield.com/decks/AbCdEf123")))
        assertNull(WebCardDropParser.parse(WebCardDropPayload(rawUriList = "https://example.com/random-page")))
    }

    @Test
    fun matchesEdhrecSlugsForApostrophesSplitAndDfcCards() {
        assertTrue(WebCardDropParser.matchesEdhrecSlug("Atraxa, Praetor's Voice", "atraxa-praetors-voice"))
        assertTrue(WebCardDropParser.matchesEdhrecSlug("Lim-Dûl's Vault", "lim-duls-vault"))
        assertTrue(WebCardDropParser.matchesEdhrecSlug("Wear // Tear", "wear-tear"))
        assertTrue(WebCardDropParser.matchesEdhrecSlug("Bala Ged Recovery // Bala Ged Sanctuary", "bala-ged-recovery"))
    }

    @Test
    fun dropZoneResolverMapsCommanderAndConstructedLayouts() {
        assertEquals(DeckBoard.MAIN, WebCardDropZoneResolver.resolveDeckDropBoard(0.1f, 0.2f, true))
        assertEquals(DeckBoard.MAIN, WebCardDropZoneResolver.resolveDeckDropBoard(0.9f, 0.71f, false))

        assertEquals(DeckBoard.MAYBEBOARD, WebCardDropZoneResolver.resolveDeckDropBoard(0.1f, 0.85f, true))
        assertEquals(DeckBoard.SIDEBOARD, WebCardDropZoneResolver.resolveDeckDropBoard(0.5f, 0.85f, true))
        assertEquals(DeckBoard.COMMANDER, WebCardDropZoneResolver.resolveDeckDropBoard(0.9f, 0.85f, true))

        assertEquals(DeckBoard.MAYBEBOARD, WebCardDropZoneResolver.resolveDeckDropBoard(0.25f, 0.85f, false))
        assertEquals(DeckBoard.SIDEBOARD, WebCardDropZoneResolver.resolveDeckDropBoard(0.75f, 0.85f, false))
    }
}
