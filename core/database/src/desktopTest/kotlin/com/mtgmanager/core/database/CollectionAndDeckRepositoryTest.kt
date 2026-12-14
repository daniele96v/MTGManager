package com.mtgmanager.core.database

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CollectionRepository
import com.mtgmanager.core.database.repository.DeckRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SetRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CollectionAndDeckRepositoryTest {

    private suspend fun seedOneRing(catalogRepo: CatalogRepository, modernLegality: String, priceEur: Double) {
        catalogRepo.upsertSets(
            listOf(SetRecord("ltr", "Tales of Middle-earth", "expansion", "2023-06-23", 281, null, null, false)),
        )
        catalogRepo.upsertCardsBatch(
            cards = listOf(
                CatalogCardImportItem(
                    scryfallId = "scry-ring",
                    oracleId = "ora-ring",
                    name = "The One Ring",
                    printedName = null,
                    lang = "en",
                    setCode = "ltr",
                    collectorNumber = "246",
                    layout = "normal",
                    manaCost = "{4}",
                    cmc = 4.0,
                    typeLine = "Legendary Artifact",
                    oracleText = "Indestructible.",
                    colorsMask = ManaColor.COLORLESS_MASK,
                    colorIdentityMask = ManaColor.COLORLESS_MASK,
                    keywordsCsv = "Indestructible",
                    rarity = "mythic",
                    finishesMask = CardFinish.NONFOIL.bit or CardFinish.FOIL.bit,
                    frameEffectsCsv = "",
                    borderColor = "black",
                    artist = "Veli Nyström",
                    releasedAt = "2023-06-23",
                    power = null,
                    toughness = null,
                    loyalty = null,
                    defense = null,
                    edhrecRank = 5,
                    isToken = false,
                    isReserved = false,
                    isPromo = false,
                    imageUriSmall = null,
                    imageUriNormal = null,
                    imageUriLarge = null,
                    imageUriArtCrop = null,
                    cardmarketId = 1L,
                    tcgplayerId = 2L,
                    faces = emptyList(),
                    parts = emptyList(),
                    legalities = mapOf("modern" to modernLegality, "commander" to "legal"),
                    basePrices = listOf(
                        CardPriceRecord(
                            scryfallId = "scry-ring",
                            provider = PriceStore.CARDMARKET,
                            finish = CardFinish.NONFOIL,
                            currency = Currency.EUR,
                            pricePrimary = priceEur,
                            priceLow = priceEur - 5.0,
                            priceAvg = priceEur,
                            priceBuylist = null,
                            updatedAt = 1000L,
                        ),
                    ),
                ),
            ),
            updatedAtMillis = 1000L,
        )
    }

    @Test
    fun collectionCrudMergesCopiesTracksValuationAndExcludesWishlist() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 60.0)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "test-pc")
        val binders = collectionRepo.observeActiveBinders().first()
        val mainBinder = binders.first { it.type == BinderType.COLLECTION }
        val wishlist = binders.first { it.type == BinderType.WISHLIST }

        // Add 2 copies + 1 matching copy -> should merge into 3 copies
        collectionRepo.addToCollection(
            AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 2, finish = CardFinish.NONFOIL, condition = CardCondition.NEAR_MINT),
        )
        collectionRepo.addToCollection(
            AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 1, finish = CardFinish.NONFOIL, condition = CardCondition.NEAR_MINT),
        )
        // Add 1 to Wishlist -> excluded from total value
        collectionRepo.addToCollection(
            AddToCollectionRequest(wishlist.id, "scry-ring", "ora-ring", quantity = 1),
        )

        val overview = collectionRepo.observeCollectionOverview(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertEquals(3, overview.totalCards)
        assertEquals(180.0, overview.totalValue)

        collectionRepo.recordDailyValuationSnapshots(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)
        val history = collectionRepo.observeValuationHistory(binderId = null, store = PriceStore.CARDMARKET).first()
        assertEquals(1, history.size)
        assertEquals(180.0, history.first().totalValue)
    }

    @Test
    fun reactiveLegalityReconcilerGeneratesAlertWhenCardBecomesBanned() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 60.0)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "test-pc")
        val deckRepo = DeckRepository(bundle.userDatabase, catalogRepo, collectionRepo, deviceId = "test-pc")

        val deck = deckRepo.createOrUpdateDeck(name = "Mono-Black Ring", format = MtgFormat.MODERN, description = null)
        deckRepo.addCardToDeck(deck.id, "scry-ring", "ora-ring", DeckBoard.MAIN, quantity = 4)

        // Initially legal -> 0 alerts
        assertEquals(0, deckRepo.reconcileAllDecksLegality())
        assertTrue(deckRepo.observeActiveLegalityAlerts().first().isEmpty())

        // Simulate Scryfall banlist update: The One Ring becomes BANNED in Modern
        seedOneRing(catalogRepo, modernLegality = "banned", priceEur = 45.0)

        val newAlerts = deckRepo.reconcileAllDecksLegality()
        assertEquals(1, newAlerts)

        val alerts = deckRepo.observeActiveLegalityAlerts().first()
        assertEquals(1, alerts.size)
        assertEquals("The One Ring", alerts.first().cardName)
        assertEquals(LegalityStatus.LEGAL, alerts.first().previousStatus)
        assertEquals(LegalityStatus.BANNED, alerts.first().newStatus)
        assertEquals(MtgFormat.MODERN, alerts.first().format)
    }
}
