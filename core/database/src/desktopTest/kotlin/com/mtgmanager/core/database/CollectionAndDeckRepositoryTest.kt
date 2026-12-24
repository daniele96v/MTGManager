package com.mtgmanager.core.database

import com.mtgmanager.core.database.repository.CatalogRepository
import com.mtgmanager.core.database.repository.CloudSyncLocalStore
import com.mtgmanager.core.database.repository.CollectionRepository
import com.mtgmanager.core.database.repository.DeckRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.database.user.Valuation_snapshots
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardPriceRecord
import com.mtgmanager.core.model.CardScanCandidate
import com.mtgmanager.core.model.CatalogCardImportItem
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckInCollectionGuardException
import com.mtgmanager.core.model.DisassembleDeckMode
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
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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

        // Adding another copy on the same day updates today's single point in-place (still 1 daily point!)
        collectionRepo.addToCollection(
            AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 1, finish = CardFinish.NONFOIL, condition = CardCondition.NEAR_MINT),
        )
        collectionRepo.recordDailyValuationSnapshots(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)
        val updatedHistory = collectionRepo.observeValuationHistory(binderId = null, store = PriceStore.CARDMARKET).first()
        assertEquals(1, updatedHistory.size)
        assertEquals(240.0, updatedHistory.first().totalValue)
        assertEquals(10, updatedHistory.first().snapshotDate.length) // YYYY-MM-DD daily key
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

    private suspend fun seedBoltPrintings(catalogRepo: CatalogRepository) {
        catalogRepo.upsertSets(
            listOf(
                SetRecord("2x2", "Double Masters 2022", "masters", "2022-07-08", 579, null, null, false),
                SetRecord("m11", "Magic 2011", "core", "2010-07-16", 249, null, null, false),
            ),
        )
        fun bolt(scryId: String, setCode: String, collector: String, released: String) = CatalogCardImportItem(
            scryfallId = scryId,
            oracleId = "ora-bolt",
            name = "Lightning Bolt",
            printedName = null,
            lang = "en",
            setCode = setCode,
            collectorNumber = collector,
            layout = "normal",
            manaCost = "{R}",
            cmc = 1.0,
            typeLine = "Instant",
            oracleText = "Lightning Bolt deals 3 damage to any target.",
            colorsMask = ManaColor.RED.bit,
            colorIdentityMask = ManaColor.RED.bit,
            keywordsCsv = "",
            rarity = "common",
            finishesMask = CardFinish.NONFOIL.bit or CardFinish.FOIL.bit,
            frameEffectsCsv = "",
            borderColor = "black",
            artist = "Christopher Moeller",
            releasedAt = released,
            power = null,
            toughness = null,
            loyalty = null,
            defense = null,
            edhrecRank = 10,
            isToken = false,
            isReserved = false,
            isPromo = false,
            imageUriSmall = null,
            imageUriNormal = null,
            imageUriLarge = null,
            imageUriArtCrop = null,
            cardmarketId = null,
            tcgplayerId = null,
            faces = emptyList(),
            parts = emptyList(),
            legalities = mapOf("modern" to "legal", "commander" to "legal"),
            basePrices = listOf(
                CardPriceRecord(
                    scryfallId = scryId,
                    provider = PriceStore.CARDMARKET,
                    finish = CardFinish.NONFOIL,
                    currency = Currency.EUR,
                    pricePrimary = 2.0,
                    priceLow = 1.5,
                    priceAvg = 2.0,
                    priceBuylist = null,
                    updatedAt = 1000L,
                ),
            ),
        )
        catalogRepo.upsertCardsBatch(
            cards = listOf(
                bolt("scry-bolt-2x2", "2x2", "117", "2022-07-08"),
                bolt("scry-bolt-m11", "m11", "149", "2010-07-16"),
            ),
            updatedAtMillis = 1000L,
        )
    }

    @Test
    fun collectionDeckLifecycleBuildReconcileSyncAndOneTapDisassemble() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 60.0)
        seedBoltPrintings(catalogRepo)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "test-pc")
        val deckRepo = DeckRepository(bundle.userDatabase, catalogRepo, collectionRepo, deviceId = "test-pc")

        val binders = collectionRepo.observeActiveBinders().first()
        val mainBinder = binders.first { it.type == BinderType.COLLECTION }
        val tradeBinder = binders.first { it.type == BinderType.TRADE }

        // Put 2x Ring in Main and 2x Bolt (M11) in Trade
        collectionRepo.addToCollection(AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 2))
        collectionRepo.addToCollection(AddToCollectionRequest(tradeBinder.id, "scry-bolt-m11", "ora-bolt", quantity = 2))

        // Deck requests 2x Ring + 2x real Bolt + 1x proxy Bolt (2x2 printing -> 2 real + 1 proxy = 3 total)
        val deck = deckRepo.createOrUpdateDeck(name = "Burn Ring", format = MtgFormat.MODERN, description = null)
        deckRepo.addCardToDeck(deck.id, "scry-ring", "ora-ring", DeckBoard.MAIN, quantity = 2)
        val boltDeckCard = deckRepo.addCardToDeck(deck.id, "scry-bolt-2x2", "ora-bolt", DeckBoard.MAIN, quantity = 2, proxyQuantity = 1)
        assertEquals(1, boltDeckCard.proxyQuantity)
        assertEquals(3, boltDeckCard.totalQuantity)

        // Plan build: 4 physical real cards found across regular binders + 1 proxy missing from collection
        val plan = collectionRepo.planBuildCollectionDeck(deck.id)
        assertNotNull(plan)
        assertEquals(5, plan.totalRequiredCards)
        assertEquals(4, plan.fromBindersCount)
        assertEquals(1, plan.missingCount)

        // Build Collection Deck (Deck -> Collection, creating the 1 proxy card in the deck binder)
        val deckBinder = collectionRepo.buildOrSyncCollectionDeckFromDecklist(
            deckId = deck.id,
            includeOtherDecks = false,
            createMissingCards = true,
        )
        assertNotNull(deckBinder)
        assertEquals(BinderType.DECK_BINDER, deckBinder.type)
        assertEquals(deck.id, deckBinder.linkedDeckId)

        // Verify source_binder_id tracking & sync state
        val deckBinderEntries = collectionRepo.observeEntriesForBinder(deckBinder.id, PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertEquals(3, deckBinderEntries.size) // 2x Ring (real), 2x Bolt (real), 1x Bolt (proxy)
        assertEquals(mainBinder.id, deckBinderEntries.first { it.entry.oracleId == "ora-ring" }.entry.sourceBinderId)
        assertEquals(tradeBinder.id, deckBinderEntries.first { it.entry.oracleId == "ora-bolt" && !it.entry.isProxy }.entry.sourceBinderId)
        val initialDiff = collectionRepo.computeCollectionDeckDiff(deck.id)
        assertNotNull(initialDiff)
        assertTrue(initialDiff.isInSync)

        // Guard: deleting mounted deck OR raw-deleting its DECK_BINDER must throw DeckInCollectionGuardException
        assertFailsWith<DeckInCollectionGuardException> { deckRepo.deleteDeck(deck.id) }
        assertFailsWith<DeckInCollectionGuardException> { collectionRepo.deleteBinder(deckBinder.id) }

        // Mutating decklist does NOT mutate inventory; diff detects mismatch explicitly
        deckRepo.addCardToDeck(deck.id, "scry-ring", "ora-ring", DeckBoard.MAIN, quantity = 1)
        val mismatchDiff = collectionRepo.computeCollectionDeckDiff(deck.id)
        assertNotNull(mismatchDiff)
        assertEquals(1, mismatchDiff.missingInCollectionCount)
        assertEquals(1, mismatchDiff.mismatches.count { it.delta > 0 })

        // Sync Collection -> Deck aligns decklist back to physical cards in DECK_BINDER
        deckRepo.syncDecklistFromCollectionDeck(deck.id)
        val resyncedDiff = collectionRepo.computeCollectionDeckDiff(deck.id)
        assertNotNull(resyncedDiff)
        assertTrue(resyncedDiff.isInSync)

        // 1-tap Disassemble (RETURN_TO_SOURCE_BINDERS) returns each card to its exact origin binder
        val returnedCount = collectionRepo.disassembleCollectionDeck(
            deckId = deck.id,
            mode = DisassembleDeckMode.RETURN_TO_SOURCE_BINDERS,
        )
        assertEquals(5, returnedCount)
        assertNull(collectionRepo.computeCollectionDeckDiff(deck.id))

        val mainAfter = collectionRepo.observeEntriesForBinder(mainBinder.id, PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        val tradeAfter = collectionRepo.observeEntriesForBinder(tradeBinder.id, PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertEquals(2, mainAfter.first { it.entry.oracleId == "ora-ring" }.entry.quantity)
        assertEquals(2, tradeAfter.first { it.entry.oracleId == "ora-bolt" && !it.entry.isProxy }.entry.quantity)

        // After disassembling, deleting the deck now succeeds cleanly
        deckRepo.deleteDeck(deck.id)
        assertTrue(deckRepo.observeDeckSummaries(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first().isEmpty())
    }

    @Test
    fun collectionProxyEntriesContributeZeroToValuationAndOwnedCount() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 60.0)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "test-pc")
        val mainBinder = collectionRepo.observeActiveBinders().first().first { it.type == BinderType.COLLECTION }

        collectionRepo.addToCollection(AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 1, isProxy = false))
        collectionRepo.addToCollection(AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 2, isProxy = true))

        val overview = collectionRepo.observeCollectionOverview(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertEquals(60.0, overview.totalValue) // 1 real copy * 60€, 2 proxies = 0€
        assertEquals(1, collectionRepo.getOwnedQuantityForOracle("ora-ring"))
    }

    @Test
    fun valuationSnapshotsUseDeterministicDailyIdsAndResolveRemoteKeyConflicts() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 50.0)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "pc-a")
        val localStore = CloudSyncLocalStore(bundle.userDatabase)
        val mainBinder = collectionRepo.observeActiveBinders().first().first { it.type == BinderType.COLLECTION }

        collectionRepo.addToCollection(AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 1))
        collectionRepo.recordDailyValuationSnapshots(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR)

        val localSnaps = bundle.userDatabase.userDataQueries.selectAllValuationSnapshotsRaw().executeAsList()
        val localBinderSnap = localSnaps.first { it.scope_type == "binder" && it.scope_id == mainBinder.id }
        val localTotalSnap = localSnaps.first { it.scope_type == "total" && it.scope_id == null }

        assertEquals(
            "binder:${mainBinder.id}:${localBinderSnap.snapshot_date}:cardmarket",
            localBinderSnap.id,
        )
        assertEquals(
            "total:all:${localTotalSnap.snapshot_date}:cardmarket",
            localTotalSnap.id,
        )

        // Simulate newer remote rows with different UUIDs on the exact same daily unique key
        val remoteBinder = Valuation_snapshots(
            id = "remote-uuid-binder",
            scope_type = "binder",
            scope_id = mainBinder.id,
            snapshot_date = localBinderSnap.snapshot_date,
            provider = localBinderSnap.provider,
            currency = "EUR",
            total_value = 99.0,
            card_count = 2L,
            priced_card_count = 2L,
            created_at = localBinderSnap.created_at,
            updated_at = localBinderSnap.updated_at + 10_000L,
            deleted_at = null,
            updated_by_device = "phone-b",
        )
        val remoteTotal = Valuation_snapshots(
            id = "remote-uuid-total",
            scope_type = "total",
            scope_id = null,
            snapshot_date = localTotalSnap.snapshot_date,
            provider = localTotalSnap.provider,
            currency = "EUR",
            total_value = 123.0,
            card_count = 3L,
            priced_card_count = 3L,
            created_at = localTotalSnap.created_at,
            updated_at = localTotalSnap.updated_at + 10_000L,
            deleted_at = null,
            updated_by_device = "phone-b",
        )

        val applied = localStore.applyRemoteValuationSnapshots(listOf(remoteBinder, remoteTotal))
        assertEquals(2, applied)

        val afterSnaps = bundle.userDatabase.userDataQueries.selectAllValuationSnapshotsRaw().executeAsList()
        val binderAfter = afterSnaps.filter { it.scope_type == "binder" && it.scope_id == mainBinder.id }
        val totalAfter = afterSnaps.filter { it.scope_type == "total" && it.scope_id == null }

        assertEquals(1, binderAfter.size)
        assertEquals("remote-uuid-binder", binderAfter.first().id)
        assertEquals(99.0, binderAfter.first().total_value)

        assertEquals(1, totalAfter.size)
        assertEquals("remote-uuid-total", totalAfter.first().id)
        assertEquals(123.0, totalAfter.first().total_value)

        // Replaced local snapshot outbox entries must be removed so stale UUIDs aren't re-pushed
        val pendingOutbox = localStore.getPendingOutboxBatch()
        assertTrue(pendingOutbox.none { it.entity_type == CloudSyncLocalStore.ENTITY_VALUATION_SNAPSHOTS && it.entity_id == localBinderSnap.id })
        assertTrue(pendingOutbox.none { it.entity_type == CloudSyncLocalStore.ENTITY_VALUATION_SNAPSHOTS && it.entity_id == localTotalSnap.id })
    }

    @Test
    fun scannerSetLockingSnapsMatchedCardToLockedSetPrinting() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        seedBoltPrintings(catalogRepo)

        val lockedResult = catalogRepo.matchScannedCard(
            candidate = CardScanCandidate(titleCandidates = listOf("Lightning Bolt")),
            lockedSetCodes = setOf("M11"),
        )
        assertNotNull(lockedResult)
        assertEquals("scry-bolt-m11", lockedResult.scryfallId)
        assertEquals("M11", lockedResult.setCode)
    }

    @Test
    fun smartOwnershipAndShoppingBindersTrackSharedAndMissingCardsWithoutMutatingDecks() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 60.0)
        seedBoltPrintings(catalogRepo)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "test-pc")
        val deckRepo = DeckRepository(bundle.userDatabase, catalogRepo, collectionRepo, deviceId = "test-pc")
        val mainBinder = collectionRepo.observeActiveBinders().first().first { it.type == BinderType.COLLECTION }

        // Own 1x Ring, 0x Bolt
        collectionRepo.addToCollection(AddToCollectionRequest(mainBinder.id, "scry-ring", "ora-ring", quantity = 1))

        val deckA = deckRepo.createOrUpdateDeck(name = "Deck Alpha", format = MtgFormat.COMMANDER, description = null)
        val deckB = deckRepo.createOrUpdateDeck(name = "Deck Beta", format = MtgFormat.COMMANDER, description = null)
        deckRepo.addCardToDeck(deckA.id, "scry-ring", "ora-ring", DeckBoard.MAIN, quantity = 1)
        deckRepo.addCardToDeck(deckA.id, "scry-bolt-2x2", "ora-bolt", DeckBoard.MAIN, quantity = 1)
        deckRepo.addCardToDeck(deckB.id, "scry-ring", "ora-ring", DeckBoard.MAIN, quantity = 1)

        // observeDeckCards reflects SHARED Ring (with Deck Beta) and MISSING Bolt
        val cardsA = deckRepo.observeDeckCards(deckA.id, MtgFormat.COMMANDER, PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        val ringA = cardsA.first { it.entry.oracleId == "ora-ring" }
        val boltA = cardsA.first { it.entry.oracleId == "ora-bolt" }
        assertEquals(com.mtgmanager.core.model.DeckCardOwnershipStatus.SHARED, ringA.ownershipStatus)
        assertEquals(listOf("Deck Beta"), ringA.sharedWithDecks.map { it.deckName })
        assertEquals(com.mtgmanager.core.model.DeckCardOwnershipStatus.MISSING, boltA.ownershipStatus)

        // observeDeckSummaries reflects counts accurately
        val summaryA = deckRepo.observeDeckSummaries(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
            .first { it.deck.id == deckA.id }
        assertEquals(0, summaryA.ownedCardCount)
        assertEquals(1, summaryA.sharedCardCount)
        assertEquals(1, summaryA.missingCardCount)

        // Smart shopping overview splits MISSING (Bolt) and EXTRA_SHARED (Ring)
        val shopping = collectionRepo.observeSmartShoppingOverview(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertEquals(listOf("Lightning Bolt"), shopping.missingItems.map { it.cardName })
        assertEquals(1, shopping.missingTotalCopies)
        assertEquals(listOf("The One Ring"), shopping.extraSharedItems.map { it.cardName })
        assertEquals(1, shopping.extraTotalCopies)

        // Non-destructive addMissingDeckCardsToBinder adds missing Bolt + extra shared Ring and NEVER alters decklists
        val added = collectionRepo.addMissingDeckCardsToBinder(
            deckId = deckA.id,
            targetBinderId = mainBinder.id,
            includeSharedShortfall = true,
        )
        assertEquals(2, added)

        val cardsAAfter = deckRepo.observeDeckCards(deckA.id, MtgFormat.COMMANDER, PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        val cardsBAfter = deckRepo.observeDeckCards(deckB.id, MtgFormat.COMMANDER, PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertEquals(2, cardsAAfter.size)
        assertEquals(1, cardsBAfter.size)
        assertTrue(cardsAAfter.all { it.ownershipStatus == com.mtgmanager.core.model.DeckCardOwnershipStatus.OWNED })

        val shoppingAfter = collectionRepo.observeSmartShoppingOverview(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
        assertTrue(shoppingAfter.missingItems.isEmpty())
        assertTrue(shoppingAfter.extraSharedItems.isEmpty())
    }

    @Test
    fun customDeckCoverPersistsAcrossCardEditsAndResetsToDefault() = runTest {
        val bundle = DesktopDatabaseDriverFactory.createInMemory()
        val catalogRepo = CatalogRepository(bundle.catalogDatabase)
        val settingsRepo = UserSettingsRepository(bundle.userDatabase)
        settingsRepo.ensureInitialized()
        seedOneRing(catalogRepo, modernLegality = "legal", priceEur = 60.0)
        seedBoltPrintings(catalogRepo)

        val collectionRepo = CollectionRepository(bundle.userDatabase, catalogRepo, deviceId = "test-pc")
        val deckRepo = DeckRepository(bundle.userDatabase, catalogRepo, collectionRepo, deviceId = "test-pc")

        val deck = deckRepo.createOrUpdateDeck(name = "Custom Cover Test", format = MtgFormat.COMMANDER, description = null)
        deckRepo.addCardToDeck(deck.id, "scry-ring", "ora-ring", DeckBoard.COMMANDER, quantity = 1)
        deckRepo.addCardToDeck(deck.id, "scry-bolt-2x2", "ora-bolt", DeckBoard.MAIN, quantity = 1)

        // Default cover is the commander
        val initial = deckRepo.observeDeckSummaries(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
            .first { it.deck.id == deck.id }
        assertEquals("scry-ring", initial.deck.coverScryfallId)

        // Set custom cover to Lightning Bolt (M11) and add another card -> custom cover MUST stay intact
        deckRepo.updateDeckCover(deck.id, "scry-bolt-m11")
        deckRepo.addCardToDeck(deck.id, "scry-bolt-m11", "ora-bolt", DeckBoard.MAYBEBOARD, quantity = 1)
        val afterCustom = deckRepo.observeDeckSummaries(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
            .first { it.deck.id == deck.id }
        assertEquals("scry-bolt-m11", afterCustom.deck.coverScryfallId)

        // Reset to automatic -> returns to commander
        deckRepo.updateDeckCover(deck.id, null)
        val afterReset = deckRepo.observeDeckSummaries(PriceStore.CARDMARKET, PriceMetric.TREND, Currency.EUR).first()
            .first { it.deck.id == deck.id }
        assertEquals("scry-ring", afterReset.deck.coverScryfallId)
    }
}
