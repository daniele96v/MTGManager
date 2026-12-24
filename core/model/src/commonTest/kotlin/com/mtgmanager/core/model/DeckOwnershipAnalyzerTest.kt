package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckOwnershipAnalyzerTest {

    private val mainBinder = BinderRecord(id = "b-main", name = "Main", type = BinderType.COLLECTION)
    private val wishlistBinder = BinderRecord(id = "b-wish", name = "Wishlist", type = BinderType.WISHLIST)
    private val deckA = DeckRecord(id = "d-a", name = "Urza", format = MtgFormat.COMMANDER)
    private val deckB = DeckRecord(id = "d-b", name = "Teval", format = MtgFormat.COMMANDER)

    private fun entry(
        id: String,
        binderId: String,
        oracleId: String,
        qty: Int,
        isProxy: Boolean = false,
    ) = CollectionEntryRecord(
        id = id,
        binderId = binderId,
        scryfallId = "scry-$oracleId",
        oracleId = oracleId,
        quantity = qty,
        isProxy = isProxy,
    )

    private fun deckCard(
        id: String,
        deckId: String,
        oracleId: String,
        qty: Int = 1,
        proxyQty: Int = 0,
        board: DeckBoard = DeckBoard.MAIN,
        updatedAt: Long = 100L,
    ) = DeckCardRecord(
        id = id,
        deckId = deckId,
        scryfallId = "scry-$oracleId-$id",
        oracleId = oracleId,
        board = board,
        quantity = qty,
        proxyQuantity = proxyQty,
        updatedAt = updatedAt,
    )

    @Test
    fun classifiesOwnedSharedAndMissingAndExcludesWishlistAndProxies() {
        val binders = listOf(mainBinder, wishlistBinder)
        val entries = listOf(
            entry("e1", mainBinder.id, "sol-ring", qty = 1),
            entry("e2", mainBinder.id, "arcane-signet", qty = 2),
            entry("e3", wishlistBinder.id, "mana-vault", qty = 1), // Wishlist must NOT count as owned
            entry("e4", mainBinder.id, "rhystic-study", qty = 1, isProxy = true), // Proxy must NOT count as owned
        )

        val ownedByOracle = DeckOwnershipAnalyzer.computeOwnedByOracle(binders, entries)
        assertEquals(1, ownedByOracle["sol-ring"])
        assertEquals(2, ownedByOracle["arcane-signet"])
        assertEquals(null, ownedByOracle["mana-vault"])
        assertEquals(null, ownedByOracle["rhystic-study"])

        val solA = deckCard("c1", deckA.id, "sol-ring")
        val solB = deckCard("c2", deckB.id, "sol-ring")
        val signetA = deckCard("c3", deckA.id, "arcane-signet")
        val signetB = deckCard("c4", deckB.id, "arcane-signet")
        val vaultA = deckCard("c5", deckA.id, "mana-vault")
        val rhysticA = deckCard("c6", deckA.id, "rhystic-study")
        val maybeB = deckCard("c7", deckB.id, "mana-vault", board = DeckBoard.MAYBEBOARD)

        val allDeckCards = listOf(solA, solB, signetA, signetB, vaultA, rhysticA, maybeB)
        val demand = DeckOwnershipAnalyzer.computeDeckDemandByOracle(listOf(deckA, deckB), allDeckCards)

        // Sol Ring: 1 owned, used in 2 decks -> SHARED with Teval
        val solInfo = DeckOwnershipAnalyzer.evaluateCardOwnership(deckA.id, solA, 1, ownedByOracle, demand)
        assertEquals(DeckCardOwnershipStatus.SHARED, solInfo.status)
        assertEquals(1, solInfo.ownedQuantity)
        assertEquals(2, solInfo.totalDemandAcrossDecks)
        assertEquals(listOf("Teval"), solInfo.otherDecks.map { it.deckName })
        assertEquals(1, solInfo.extraCopiesNeededGlobally)

        // Arcane Signet: 2 owned, used in 2 decks -> OWNED
        val signetInfo = DeckOwnershipAnalyzer.evaluateCardOwnership(deckA.id, signetA, 1, ownedByOracle, demand)
        assertEquals(DeckCardOwnershipStatus.OWNED, signetInfo.status)
        assertEquals(0, signetInfo.extraCopiesNeededGlobally)

        // Mana Vault: only in wishlist -> MISSING; maybeboard excluded from demand
        val vaultInfo = DeckOwnershipAnalyzer.evaluateCardOwnership(deckA.id, vaultA, 1, ownedByOracle, demand)
        assertEquals(DeckCardOwnershipStatus.MISSING, vaultInfo.status)
        assertEquals(1, vaultInfo.totalDemandAcrossDecks)
        assertTrue(vaultInfo.otherDecks.isEmpty())

        // Rhystic Study: only proxy in collection -> MISSING
        val rhysticInfo = DeckOwnershipAnalyzer.evaluateCardOwnership(deckA.id, rhysticA, 1, ownedByOracle, demand)
        assertEquals(DeckCardOwnershipStatus.MISSING, rhysticInfo.status)

        // Smart shopping drafts split accurately
        val drafts = DeckOwnershipAnalyzer.computeShoppingDrafts(listOf(deckA, deckB), allDeckCards, ownedByOracle)
        val missingDrafts = drafts.filter { it.bucket == SmartShoppingBinderType.MISSING_COMPLETELY }
        val extraDrafts = drafts.filter { it.bucket == SmartShoppingBinderType.EXTRA_SHARED_COPIES }
        assertEquals(setOf("mana-vault", "rhystic-study"), missingDrafts.map { it.oracleId }.toSet())
        assertEquals(setOf("sol-ring"), extraDrafts.map { it.oracleId }.toSet())
        assertEquals(1, extraDrafts.first().shortfallQuantity)
    }

    @Test
    fun partialPlaysetAndProxyInDeckMarkCardAsMissingAndFormatShoppingTxt() {
        val binders = listOf(mainBinder)
        val entries = listOf(
            entry("e1", mainBinder.id, "bolt", qty = 2),
        )
        val ownedByOracle = DeckOwnershipAnalyzer.computeOwnedByOracle(binders, entries)
        val boltDeck = DeckRecord(id = "d-mod", name = "Burn", format = MtgFormat.MODERN)
        val boltCard = deckCard("c1", boltDeck.id, "bolt", qty = 4)
        val proxyCard = deckCard("c2", boltDeck.id, "bolt", qty = 0, proxyQty = 1)
        val demand = DeckOwnershipAnalyzer.computeDeckDemandByOracle(listOf(boltDeck), listOf(boltCard))

        val info = DeckOwnershipAnalyzer.evaluateCardOwnership(boltDeck.id, boltCard, 4, ownedByOracle, demand)
        assertEquals(DeckCardOwnershipStatus.MISSING, info.status)
        assertEquals(2, info.missingForThisDeck)

        val proxyInfo = DeckOwnershipAnalyzer.evaluateCardOwnership(boltDeck.id, proxyCard, 1, ownedByOracle, demand)
        assertEquals(DeckCardOwnershipStatus.MISSING, proxyInfo.status)
        assertTrue(proxyInfo.isMarkedProxy)

        val items = listOf(
            SmartShoppingItem(
                oracleId = "bolt",
                representativeScryfallId = "scry-bolt",
                cardName = "Lightning Bolt",
                setCode = "2X2",
                collectorNumber = "117",
                manaCost = "{R}",
                typeLine = "Instant",
                imageUriSmall = null,
                imageUriNormal = null,
                unitPrice = 2.0,
                priceCurrency = Currency.EUR,
                ownedQuantity = 2,
                totalUsedAcrossDecks = 4,
                shortfallQuantity = 2,
                usedInDecks = listOf(DeckUsageEntry(boltDeck.id, boltDeck.name, 4)),
                bucket = SmartShoppingBinderType.EXTRA_SHARED_COPIES,
            ),
            SmartShoppingItem(
                oracleId = "sol",
                representativeScryfallId = "scry-sol",
                cardName = "Arcane Signet",
                setCode = "CMM",
                collectorNumber = "1",
                manaCost = "{2}",
                typeLine = "Artifact",
                imageUriSmall = null,
                imageUriNormal = null,
                unitPrice = 1.0,
                priceCurrency = Currency.EUR,
                ownedQuantity = 0,
                totalUsedAcrossDecks = 1,
                shortfallQuantity = 1,
                usedInDecks = listOf(DeckUsageEntry(boltDeck.id, boltDeck.name, 1)),
                bucket = SmartShoppingBinderType.MISSING_COMPLETELY,
            ),
        )
        assertEquals("1 Arcane Signet\n2 Lightning Bolt", DeckOwnershipAnalyzer.formatShoppingListTxt(items))
    }
}
