package com.mtgmanager.core.database

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.StarterSeedData
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.model.AppAccentColor
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.CardFaceRecord
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.CatalogSearchFilter
import com.mtgmanager.core.model.CatalogSearchScope
import com.mtgmanager.core.model.CatalogSortOption
import com.mtgmanager.core.model.ColorMatchMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.LocalUiViewPrefs
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.ParsedWebCardDrop
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SavedCardViewMode
import com.mtgmanager.core.model.SavedGridSize
import com.mtgmanager.core.model.SetRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CatalogAndUserDatabaseTest {

    @Test
    fun fts5SearchMatchesDiacriticsOracleTextAndDoubleFacedBackFace() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val repo = CatalogRepository(bundle.catalogDatabase)

        repo.upsertSets(
            listOf(
                SetRecord("isd", "Innistrad", "expansion", "2011-09-30", 264, null, null, false),
                SetRecord("ice", "Ice Age", "expansion", "1995-06-03", 383, null, null, false),
            ),
        )

        repo.upsertCardsBatch(
            cards = listOf(
                CatalogCardImportItem(
                    scryfallId = "scry-delver",
                    oracleId = "ora-delver",
                    name = "Delver of Secrets // Insectile Aberration",
                    printedName = null,
                    lang = "en",
                    setCode = "isd",
                    collectorNumber = "51",
                    layout = "transform",
                    manaCost = "{U}",
                    cmc = 1.0,
                    typeLine = "Creature — Human Wizard // Creature — Human Insect",
                    oracleText = null,
                    colorsMask = ManaColor.BLUE.bit,
                    colorIdentityMask = ManaColor.BLUE.bit,
                    keywordsCsv = "Flying,Transform",
                    rarity = "common",
                    finishesMask = CardFinish.NONFOIL.bit or CardFinish.FOIL.bit,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Matt Stewart",
                    releasedAt = "2011-09-30",
                    power = "1",
                    toughness = "1",
                    loyalty = null,
                    defense = null,
                    edhrecRank = 420,
                    isToken = false,
                    isReserved = false,
                    isPromo = false,
                    imageUriSmall = null,
                    imageUriNormal = null,
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = 100L,
                    tcgplayerId = 200L,
                    faces = listOf(
                        CardFaceRecord(
                            scryfallId = "scry-delver",
                            faceIndex = 0,
                            name = "Delver of Secrets",
                            manaCost = "{U}",
                            typeLine = "Creature — Human Wizard",
                            oracleText = "At the beginning of your upkeep, look at the top card of your library.",
                            colorsMask = ManaColor.BLUE.bit,
                            power = "1",
                            toughness = "1",
                            loyalty = null,
                            defense = null,
                            imageUriSmall = null,
                            imageUriNormal = null,
                            imageUriLarge = null,
                        ),
                        CardFaceRecord(
                            scryfallId = "scry-delver",
                            faceIndex = 1,
                            name = "Insectile Aberration",
                            manaCost = null,
                            typeLine = "Creature — Human Insect",
                            oracleText = "Flying",
                            colorsMask = ManaColor.BLUE.bit,
                            power = "3",
                            toughness = "2",
                            loyalty = null,
                            defense = null,
                            imageUriSmall = null,
                            imageUriNormal = null,
                            imageUriLarge = null,
                        ),
                    ),
                    parts = emptyList(),
                    legalities = mapOf("commander" to "legal", "pauper" to "legal"),
                    basePrices = listOf(
                        CardPriceRecord(
                            scryfallId = "scry-delver",
                            provider = PriceStore.CARDMARKET,
                            finish = CardFinish.NONFOIL,
                            currency = Currency.EUR,
                            pricePrimary = 0.95,
                            priceLow = 0.50,
                            priceAvg = 0.90,
                            priceBuylist = null,
                            updatedAt = 1000L,
                        ),
                    ),
                ),
                CatalogCardImportItem(
                    scryfallId = "scry-limdul",
                    oracleId = "ora-limdul",
                    name = "Lim-Dûl's Vault",
                    printedName = null,
                    lang = "en",
                    setCode = "ice",
                    collectorNumber = "297",
                    layout = "normal",
                    manaCost = "{U}{B}",
                    cmc = 2.0,
                    typeLine = "Instant",
                    oracleText = "Look at the top five cards of your library.",
                    colorsMask = ManaColor.BLUE.bit or ManaColor.BLACK.bit,
                    colorIdentityMask = ManaColor.BLUE.bit or ManaColor.BLACK.bit,
                    keywordsCsv = "",
                    rarity = "uncommon",
                    finishesMask = CardFinish.NONFOIL.bit,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Rob Alexander",
                    releasedAt = "1995-06-03",
                    power = null,
                    toughness = null,
                    loyalty = null,
                    defense = null,
                    edhrecRank = 310,
                    isToken = false,
                    isReserved = false,
                    isPromo = false,
                    imageUriSmall = null,
                    imageUriNormal = null,
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = 101L,
                    tcgplayerId = 201L,
                    faces = emptyList(),
                    parts = emptyList(),
                    legalities = mapOf("commander" to "legal"),
                    basePrices = emptyList(),
                ),
            ),
            updatedAtMillis = 1000L,
        )

        // Search by DFC back face name
        val backFaceHits = repo.searchCards("Insectile", PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)
        assertEquals(1, backFaceHits.size)
        assertEquals("scry-delver", backFaceHits.first().scryfallId)
        assertEquals(0.95, backFaceHits.first().primaryPrice)

        // Search without diacritics ("Lim-Dul" matches "Lim-Dûl's Vault")
        val diacriticHits = repo.searchCards("Lim-Dul", PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)
        assertEquals(1, diacriticHits.size)
        assertEquals("scry-limdul", diacriticHits.first().scryfallId)

        // Detail includes faces, legalities, and reprints
        val detail = repo.getCardDetail("scry-delver")
        assertNotNull(detail)
        assertEquals(2, detail.faces.size)
        assertEquals(2, detail.legalities.size)
        assertEquals(1, detail.reprints.size)

        // Advanced filter: Commander identity mono-blue includes Delver (U) and excludes Lim-Dul (UB)
        val monoBlueCommander = repo.searchCards(
            filter = CatalogSearchFilter(
                selectedColorsMask = ManaColor.BLUE.bit,
                colorMatchMode = ColorMatchMode.COMMANDER_IDENTITY,
                legalFormat = MtgFormat.PAUPER,
                rarity = CardRarity.COMMON,
                sortBy = CatalogSortOption.NAME_ASC,
            ),
            store = PriceStore.CARDMARKET,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )

        // Artist filter returns only cards illustrated by the chosen artist (case-insensitive)
        val byArtist = repo.searchCards(
            filter = CatalogSearchFilter(artist = "rob alexander"),
            store = PriceStore.CARDMARKET,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        assertEquals(1, byArtist.size)
        assertEquals("scry-limdul", byArtist.first().scryfallId)
        assertEquals(1, monoBlueCommander.size)
        assertEquals("scry-delver", monoBlueCommander.first().scryfallId)
    }

    @Test
    fun nameAliasAndScopedSearchRankExactPlainsFirstAndSeparateTextMatches() = runTest {
        assertEquals("Plains", CatalogRepository.normalizeCardNameAlias("Pianura Base"))
        assertEquals("Forest", CatalogRepository.normalizeCardNameAlias("  foresta  "))
        assertEquals("Snow-Covered Plains", CatalogRepository.normalizeCardNameAlias("pianura innevata"))
        assertEquals("name:Plains*", CatalogRepository.buildFtsMatchQuery("Pianura Base", CatalogSearchScope.NAME))
        assertEquals("flying*", CatalogRepository.buildFtsMatchQuery("flying", CatalogSearchScope.TEXT_KEYWORDS))

        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val repo = CatalogRepository(bundle.catalogDatabase)
        repo.upsertSets(listOf(SetRecord("m21", "Core Set 2021", "core", "2020-07-03", 274, null, null, false)))
        repo.upsertCardsBatch(
            cards = listOf(
                CatalogCardImportItem(
                    scryfallId = "scry-plains",
                    oracleId = "ora-plains",
                    name = "Plains",
                    printedName = null,
                    lang = "en",
                    setCode = "m21",
                    collectorNumber = "260",
                    layout = "normal",
                    manaCost = null,
                    cmc = 0.0,
                    typeLine = "Basic Land — Plains",
                    oracleText = "({T}: Add {W}.)",
                    colorsMask = 0,
                    colorIdentityMask = ManaColor.WHITE.bit,
                    keywordsCsv = "",
                    rarity = "common",
                    finishesMask = CardFinish.NONFOIL.bit,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Sam Burley",
                    releasedAt = "2020-07-03",
                    power = null,
                    toughness = null,
                    loyalty = null,
                    defense = null,
                    edhrecRank = 10,
                    isToken = false,
                    isReserved = false,
                    isPromo = false,
                    imageUriSmall = null,
                    imageUriNormal = "https://example.com/plains.jpg",
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = 1L,
                    tcgplayerId = 1L,
                    faces = emptyList(),
                    parts = emptyList(),
                    legalities = mapOf("pauper" to "legal", "commander" to "legal"),
                    basePrices = emptyList(),
                ),
                CatalogCardImportItem(
                    scryfallId = "scry-tithe",
                    oracleId = "ora-tithe",
                    name = "Tithe",
                    printedName = null,
                    lang = "en",
                    setCode = "m21",
                    collectorNumber = "1",
                    layout = "normal",
                    manaCost = "{W}",
                    cmc = 1.0,
                    typeLine = "Instant",
                    oracleText = "Search your library for a Plains card.",
                    colorsMask = ManaColor.WHITE.bit,
                    colorIdentityMask = ManaColor.WHITE.bit,
                    keywordsCsv = "",
                    rarity = "rare",
                    finishesMask = CardFinish.NONFOIL.bit,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Jon Avon",
                    releasedAt = "2020-07-03",
                    power = null,
                    toughness = null,
                    loyalty = null,
                    defense = null,
                    edhrecRank = 1,
                    isToken = false,
                    isReserved = true,
                    isPromo = false,
                    imageUriSmall = null,
                    imageUriNormal = "https://example.com/tithe.jpg",
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = 2L,
                    tcgplayerId = 2L,
                    faces = emptyList(),
                    parts = emptyList(),
                    legalities = mapOf("commander" to "legal"),
                    basePrices = emptyList(),
                ),
            ),
            updatedAtMillis = 1000L,
        )

        val nameResults = repo.searchCards(
            filter = CatalogSearchFilter(query = "Pianura Base", searchScope = CatalogSearchScope.NAME),
            store = PriceStore.CARDMARKET,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        assertEquals(listOf("Plains"), nameResults.map { it.name })

        val textResults = repo.searchCards(
            filter = CatalogSearchFilter(query = "Plains", searchScope = CatalogSearchScope.TEXT_KEYWORDS),
            store = PriceStore.CARDMARKET,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        assertTrue(textResults.any { it.name == "Tithe" })
        assertTrue(repo.getRecentMajorSets().any { it.code == "m21" })
        assertTrue(repo.getFeaturedCardsForSet("m21", PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).isNotEmpty())
    }

    @Test
    fun userSettingsPersistAndCoalesceSyncOutbox() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val settingsRepo = UserSettingsRepository(bundle.userDatabase, deviceId = "test-pc")

        settingsRepo.ensureInitialized()
        val initial = settingsRepo.getCurrentSettings()
        assertEquals(PriceStore.CARDMARKET, initial.priceProvider)
        assertEquals(AppThemeMode.DARK, initial.themeMode)
        assertEquals(AppAccentColor.COBALT, initial.accentColor)

        // 3 consecutive updates should coalesce into 1 single sync_outbox entry
        settingsRepo.updateSettings { it.copy(themeMode = AppThemeMode.LIGHT, accentColor = AppAccentColor.AMBER) }
        settingsRepo.updateSettings { it.copy(priceProvider = PriceStore.TCGPLAYER, displayCurrency = Currency.USD) }
        settingsRepo.updateSettings { it.copy(autoUpdateWifiOnly = false) }

        val updated = settingsRepo.observeSettings().first()
        assertEquals(AppThemeMode.LIGHT, updated.themeMode)
        assertEquals(AppAccentColor.AMBER, updated.accentColor)
        assertEquals(PriceStore.TCGPLAYER, updated.priceProvider)
        assertEquals(Currency.USD, updated.displayCurrency)
        assertTrue(!updated.autoUpdateWifiOnly)

        val pendingOutbox = settingsRepo.observePendingOutboxCount().first()
        assertEquals(1L, pendingOutbox)

        // Switching back to native cobalt keeps backward-compatible theme key
        settingsRepo.updateSettings { it.copy(themeMode = AppThemeMode.OLED, accentColor = AppAccentColor.COBALT) }
        val oledNative = settingsRepo.getCurrentSettings()
        assertEquals(AppThemeMode.OLED, oledNative.themeMode)
        assertEquals(AppAccentColor.COBALT, oledNative.accentColor)
    }

    @Test
    fun firstRunStarterSeedPopulatesUrzaDeckAndThreeCollectionStaplesOnce() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val settingsRepo = UserSettingsRepository(bundle.userDatabase, deviceId = "fresh-install")
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)

        settingsRepo.ensureInitialized(seedStarterContent = true)

        val entries = bundle.userDatabase.userDataQueries.selectAllActiveEntries().executeAsList()
        assertEquals(3, entries.size)
        val lookups = catalogRepo.getCardsMetadataByIds(
            scryfallIds = entries.map { it.scryfall_id },
            store = PriceStore.CARDMARKET,
            metric = PriceMetric.TREND,
            displayCurrency = Currency.EUR,
        )
        val stapleNames = entries.map { lookups[it.scryfall_id]?.name }.toSet()
        assertEquals(setOf("Lightning Bolt", "Sol Ring", "Dark Ritual"), stapleNames)

        val decks = bundle.userDatabase.userDataQueries.selectActiveDecks().executeAsList()
        assertEquals(1, decks.size)
        assertEquals("Urza", decks.first().name)
        val deckCards = bundle.userDatabase.userDataQueries.selectActiveDeckCards(decks.first().id).executeAsList()
        assertEquals(100L, deckCards.sumOf { it.quantity })

        // Deleting starter deck and calling ensureInitialized again must NOT re-seed it
        bundle.userDatabase.userDataQueries.upsertDeck(
            id = StarterSeedData.STARTER_DECK_ID,
            name = StarterSeedData.STARTER_DECK_NAME,
            format = StarterSeedData.STARTER_DECK_FORMAT,
            description = StarterSeedData.STARTER_DECK_DESCRIPTION,
            cover_scryfall_id = StarterSeedData.STARTER_DECK_COVER_SCRYFALL_ID,
            color_identity_mask = StarterSeedData.STARTER_DECK_COLOR_MASK,
            created_at = 1L,
            updated_at = 999L,
            deleted_at = 999L,
            updated_by_device = "fresh-install",
        )
        settingsRepo.ensureInitialized(seedStarterContent = true)
        assertEquals(0, bundle.userDatabase.userDataQueries.selectActiveDecks().executeAsList().size)
    }

    @Test
    fun catalogBrowseAndSearchReturnSingleEntryPerOracleIdWhileDetailExposesAllReprints() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val repo = CatalogRepository(bundle.catalogDatabase)

        repo.upsertSets(
            listOf(
                SetRecord("sld", "Secret Lair Drop", "memorabilia", "2026-12-01", 10, null, null, false),
                SetRecord("cmm", "Commander Masters", "masters", "2023-08-04", 400, null, null, false),
            ),
        )
        repo.upsertCardsBatch(
            listOf(
                CatalogCardImportItem(
                    scryfallId = "sol-sld-unpriced",
                    oracleId = "ora-sol-ring",
                    name = "Sol Ring",
                    printedName = null,
                    lang = "en",
                    setCode = "sld",
                    collectorNumber = "2587",
                    layout = "normal",
                    manaCost = "{1}",
                    cmc = 1.0,
                    typeLine = "Artifact",
                    oracleText = "{T}: Add {C}{C}.",
                    colorsMask = 0,
                    colorIdentityMask = 0,
                    keywordsCsv = "",
                    rarity = "rare",
                    finishesMask = 1,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Artist A",
                    releasedAt = "2026-12-01",
                    power = null,
                    toughness = null,
                    loyalty = null,
                    defense = null,
                    edhrecRank = 1,
                    isToken = false,
                    isReserved = false,
                    isPromo = true,
                    imageUriSmall = "https://img/sld.jpg",
                    imageUriNormal = "https://img/sld.jpg",
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = null,
                    tcgplayerId = null,
                    faces = emptyList(),
                    parts = emptyList(),
                    legalities = mapOf("commander" to "legal"),
                    basePrices = emptyList(),
                ),
                CatalogCardImportItem(
                    scryfallId = "sol-cmm-priced",
                    oracleId = "ora-sol-ring",
                    name = "Sol Ring",
                    printedName = null,
                    lang = "en",
                    setCode = "cmm",
                    collectorNumber = "410",
                    layout = "normal",
                    manaCost = "{1}",
                    cmc = 1.0,
                    typeLine = "Artifact",
                    oracleText = "{T}: Add {C}{C}.",
                    colorsMask = 0,
                    colorIdentityMask = 0,
                    keywordsCsv = "",
                    rarity = "uncommon",
                    finishesMask = 1,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Mike Bierek",
                    releasedAt = "2023-08-04",
                    power = null,
                    toughness = null,
                    loyalty = null,
                    defense = null,
                    edhrecRank = 1,
                    isToken = false,
                    isReserved = false,
                    isPromo = false,
                    imageUriSmall = "https://img/cmm.jpg",
                    imageUriNormal = "https://img/cmm.jpg",
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = 720001L,
                    tcgplayerId = 500001L,
                    faces = emptyList(),
                    parts = emptyList(),
                    legalities = mapOf("commander" to "legal"),
                    basePrices = listOf(
                        CardPriceRecord("sol-cmm-priced", PriceStore.CARDMARKET, CardFinish.NONFOIL, Currency.EUR, 1.25, 1.0, 1.25, null, 1000L),
                    ),
                ),
            ),
            updatedAtMillis = 1000L,
        )

        val browseResults = repo.searchCards(CatalogSearchFilter(), PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)
        assertEquals(1, browseResults.size)
        assertEquals("sol-cmm-priced", browseResults.first().scryfallId)
        assertEquals(1.25, browseResults.first().primaryPrice)

        val ftsResults = repo.searchCards("Sol Ring", PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)
        assertEquals(1, ftsResults.size)
        assertEquals("sol-cmm-priced", ftsResults.first().scryfallId)

        val detail = repo.getCardDetail("sol-cmm-priced")
        assertNotNull(detail)
        assertEquals(2, detail.reprints.size)
    }

    @Test
    fun resolveWebCardDropMatchesExactUuidSetCollectorAndEdhrecSlugs() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val repo = CatalogRepository(bundle.catalogDatabase)

        repo.upsertSets(
            listOf(
                SetRecord("cmm", "Commander Masters", "masters", "2023-08-04", 400, null, null, false),
                SetRecord("cmr", "Commander Legends", "draft_innovation", "2020-11-20", 361, null, null, false),
                SetRecord("znr", "Zendikar Rising", "expansion", "2020-09-25", 280, null, null, false),
                SetRecord("dgm", "Dragon's Maze", "expansion", "2013-05-03", 156, null, null, false),
            ),
        )

        fun cardItem(
            id: String,
            oracle: String,
            name: String,
            set: String,
            num: String,
            layout: String = "normal",
        ) = CatalogCardImportItem(
            scryfallId = id,
            oracleId = oracle,
            name = name,
            printedName = null,
            lang = "en",
            setCode = set,
            collectorNumber = num,
            layout = layout,
            manaCost = "{1}",
            cmc = 1.0,
            typeLine = "Artifact",
            oracleText = "",
            colorsMask = 0,
            colorIdentityMask = 0,
            keywordsCsv = "",
            rarity = "rare",
            finishesMask = CardFinish.NONFOIL.bit or CardFinish.FOIL.bit,
            frameEffectsCsv = "",
            borderColor = "black",
            artist = "Artist",
            releasedAt = "2023-08-04",
            power = null,
            toughness = null,
            loyalty = null,
            defense = null,
            edhrecRank = 10,
            isToken = false,
            isReserved = false,
            isPromo = false,
            imageUriSmall = "https://img/$id.jpg",
            imageUriNormal = "https://img/$id.jpg",
            imageUriLarge = null,
            imageUriArtCrop = null,
            cardmarketId = null,
            tcgplayerId = null,
            faces = emptyList(),
            parts = emptyList(),
            legalities = mapOf("commander" to "legal"),
            basePrices = emptyList(),
        )

        repo.upsertCardsBatch(
            listOf(
                cardItem("11111111-1111-1111-1111-111111111111", "ora-sol", "Sol Ring", "cmm", "410"),
                cardItem("22222222-2222-2222-2222-222222222222", "ora-sol", "Sol Ring", "cmr", "332"),
                cardItem("atraxa-id", "ora-atraxa", "Atraxa, Praetor's Voice", "cmm", "33"),
                cardItem("limdul-id", "ora-limdul", "Lim-Dûl's Vault", "cmm", "345"),
                cardItem("wear-tear-id", "ora-wear", "Wear // Tear", "dgm", "135", layout = "split"),
                cardItem("balaged-id", "ora-balaged", "Bala Ged Recovery // Bala Ged Sanctuary", "znr", "180", layout = "modal_dfc"),
            ),
            updatedAtMillis = 1000L,
        )

        // 1. Exact UUID chooses the exact reprint
        val exactPrinting = repo.resolveWebCardDrop(
            ParsedWebCardDrop(
                scryfallId = "22222222-2222-2222-2222-222222222222",
                cardName = "Sol Ring",
            ),
        )
        assertNotNull(exactPrinting)
        assertEquals("22222222-2222-2222-2222-222222222222", exactPrinting.scryfallId)
        assertEquals("CMR", exactPrinting.setCode)

        // 2. Exact (setCode, collectorNumber)
        val bySetCollector = repo.resolveWebCardDrop(
            ParsedWebCardDrop(setCode = "cmm", collectorNumber = "410"),
        )
        assertNotNull(bySetCollector)
        assertEquals("11111111-1111-1111-1111-111111111111", bySetCollector.scryfallId)

        // 3. EDHREC slugs: apostrophe, diacritics, split, DFC
        val atraxa = repo.resolveWebCardDrop(ParsedWebCardDrop(edhrecSlug = "atraxa-praetors-voice"))
        assertNotNull(atraxa)
        assertEquals("Atraxa, Praetor's Voice", atraxa.name)

        val limdul = repo.resolveWebCardDrop(ParsedWebCardDrop(edhrecSlug = "lim-duls-vault"))
        assertNotNull(limdul)
        assertEquals("Lim-Dûl's Vault", limdul.name)

        val wearTear = repo.resolveWebCardDrop(ParsedWebCardDrop(edhrecSlug = "wear-tear"))
        assertNotNull(wearTear)
        assertEquals("Wear // Tear", wearTear.name)

        val balaGed = repo.resolveWebCardDrop(ParsedWebCardDrop(edhrecSlug = "bala-ged-recovery"))
        assertNotNull(balaGed)
        assertEquals("Bala Ged Recovery // Bala Ged Sanctuary", balaGed.name)
    }

    @Test
    fun localUiViewPrefsPersistWithoutEnqueuingOutbox() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val settingsRepo = UserSettingsRepository(bundle.userDatabase, deviceId = "test-device")
        settingsRepo.ensureInitialized(seedStarterContent = false)

        // Defaults match previous in-memory defaults
        val defaults = settingsRepo.getLocalUiViewPrefs()
        assertEquals(SavedCardViewMode.GRID, defaults.catalogViewMode)
        assertEquals(SavedGridSize.MEDIUM, defaults.catalogGridSize)
        assertEquals(SavedCardViewMode.GRID, defaults.collectionViewMode)
        assertEquals(SavedGridSize.MEDIUM, defaults.collectionGridSize)
        assertEquals(SavedCardViewMode.GRID, defaults.deckViewMode)
        assertEquals(SavedGridSize.MEDIUM, defaults.deckGridSize)

        val updated = LocalUiViewPrefs(
            catalogViewMode = SavedCardViewMode.LIST,
            catalogGridSize = SavedGridSize.LARGE,
            collectionViewMode = SavedCardViewMode.LIST,
            collectionGridSize = SavedGridSize.SMALL,
            deckViewMode = SavedCardViewMode.STACKS,
            deckGridSize = SavedGridSize.LARGE,
        )
        settingsRepo.saveLocalUiViewPrefs(updated)

        assertEquals(updated, settingsRepo.getLocalUiViewPrefs())
        assertEquals(updated, settingsRepo.observeLocalUiViewPrefs().first())
        assertEquals(0L, bundle.userDatabase.userDataQueries.countOutboxPending().executeAsOne())

        val tableUpdated = updated.copy(deckViewMode = SavedCardViewMode.TABLE)
        settingsRepo.saveLocalUiViewPrefs(tableUpdated)
        assertEquals(SavedCardViewMode.TABLE, settingsRepo.getLocalUiViewPrefs().deckViewMode)
        assertEquals(0L, bundle.userDatabase.userDataQueries.countOutboxPending().executeAsOne())
    }
}
