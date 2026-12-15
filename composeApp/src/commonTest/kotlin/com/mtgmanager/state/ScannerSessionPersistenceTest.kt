package com.mtgmanager.state

import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardLayout
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.PersistedScanSessionCodec
import com.mtgmanager.core.model.PersistedScanSessionItemDto
import com.mtgmanager.platform.InMemoryScanSessionStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ScannerSessionPersistenceTest {

    private fun fakeCard(
        scryfallId: String,
        oracleId: String,
        name: String,
        setCode: String,
        collectorNumber: String,
    ) = CatalogCardDetail(
        scryfallId = scryfallId,
        oracleId = oracleId,
        name = name,
        setCode = setCode,
        setName = setCode,
        collectorNumber = collectorNumber,
        manaCost = "{1}",
        cmc = 1.0,
        typeLine = "Artifact",
        oracleText = "{T}: Add {C}{C}.",
        rarity = CardRarity.UNCOMMON,
        layout = CardLayout.NORMAL,
        colorIdentityMask = 0,
        artist = "Test",
        releasedAt = "2024-01-01",
        power = null,
        toughness = null,
        loyalty = null,
        imageUriNormal = null,
        imageUriLarge = null,
        faces = emptyList(),
        parts = emptyList(),
        legalities = emptyMap(),
        prices = emptyList(),
    )

    @Test
    fun discardingScannerSessionClearsDiskStoreAndPreventsResurrection() = runBlocking {
        val initialPayload = PersistedScanSessionCodec.encode(
            listOf(
                PersistedScanSessionItemDto(
                    id = "scan-1-abc",
                    scryfallId = "abc",
                    quantity = 2,
                    finish = CardFinish.NONFOIL.dbKey,
                    board = DeckBoard.MAIN.dbKey,
                    isSelected = true,
                ),
            ),
        )
        val store = InMemoryScanSessionStore(payload = initialPayload)
        val holder = AppStateHolder(scanSessionStore = store)

        holder.openCardScanner()
        holder.discardScannerSessionAndClose()

        // Allow app-scoped Dispatchers.IO persistence coroutine to complete even though overlay is closed.
        repeat(20) {
            if (store.readSessionJson() == null) return@repeat
            delay(15)
        }

        assertFalse(holder.uiState.value.cardScanner.isOpen)
        assertEquals(0, holder.uiState.value.cardScanner.stagedItems.size)
        assertNull(store.readSessionJson(), "Discarding scanner session must delete persisted session file even after overlay closes")

        // Reopening scanner must start completely clean and never resurrect old items.
        holder.openCardScanner()
        delay(50)
        assertEquals(0, holder.uiState.value.cardScanner.stagedItems.size)
        holder.close()
    }

    @Test
    fun openingEmptyScannerWithNoDiskDataNeverReReadsDiskLater() = runBlocking {
        val store = InMemoryScanSessionStore(payload = null)
        val holder = AppStateHolder(scanSessionStore = store)

        holder.openCardScanner()
        delay(30)
        assertEquals(0, holder.uiState.value.cardScanner.stagedItems.size)

        holder.keepScannerSessionInMemoryAndClose()
        delay(30)
        assertNull(store.readSessionJson())
        holder.close()
    }

    @Test
    fun multiplePrintingsOfSameCardInRapidFramesUpgradeInPlaceWithoutDuplicates() {
        val holder = AppStateHolder()
        holder.openCardScanner()

        val solRingBlc = fakeCard("scry-blc", "ora-sol-ring", "Sol Ring", "BLC", "100")
        val solRingCmmGuess = fakeCard("scry-cmm-1", "ora-sol-ring", "Sol Ring", "CMM", "1")
        val solRingCmmExact = fakeCard("scry-cmm-410", "ora-sol-ring", "Sol Ring", "CMM", "410")
        val arcaneSignet = fakeCard("scry-signet", "ora-arcane-signet", "Arcane Signet", "CMM", "367")

        // Frame 1: blurry footer -> title-only match (specificity 0) queues 1x Sol Ring (BLC)
        holder.applyMatchedScannedCard(solRingBlc, printingSpecificity = 0, nowMs = 1_000L)
        assertEquals(1, holder.uiState.value.cardScanner.stagedItems.size)
        assertEquals(1, holder.uiState.value.cardScanner.totalStagedCards)
        assertEquals("scry-blc", holder.uiState.value.cardScanner.stagedItems.first().card.scryfallId)

        // Frame 2 (300ms later): set code read (specificity 1) -> upgrades in-place, NO duplicate!
        holder.applyMatchedScannedCard(solRingCmmGuess, printingSpecificity = 1, nowMs = 1_300L)
        assertEquals(1, holder.uiState.value.cardScanner.stagedItems.size)
        assertEquals(1, holder.uiState.value.cardScanner.totalStagedCards)
        assertEquals("scry-cmm-1", holder.uiState.value.cardScanner.stagedItems.first().card.scryfallId)

        // Frame 3 (600ms later): full set + collector # read (specificity 2) -> upgrades in-place, NO duplicate!
        holder.applyMatchedScannedCard(solRingCmmExact, printingSpecificity = 2, nowMs = 1_600L)
        assertEquals(1, holder.uiState.value.cardScanner.stagedItems.size)
        assertEquals(1, holder.uiState.value.cardScanner.totalStagedCards)
        assertEquals("scry-cmm-410", holder.uiState.value.cardScanner.stagedItems.first().card.scryfallId)

        // Frame 4 (900ms later): slight glare drops footer -> specificity 0 MUST NOT duplicate or downgrade!
        holder.applyMatchedScannedCard(solRingBlc, printingSpecificity = 0, nowMs = 1_900L)
        assertEquals(1, holder.uiState.value.cardScanner.stagedItems.size)
        assertEquals(1, holder.uiState.value.cardScanner.totalStagedCards)
        assertEquals("scry-cmm-410", holder.uiState.value.cardScanner.stagedItems.first().card.scryfallId)

        // Brief glare triggers onScannerFrameEmpty(), then Sol Ring reappears 600ms later -> blocked by 2s cooldown!
        holder.onScannerFrameEmpty()
        holder.applyMatchedScannedCard(solRingBlc, printingSpecificity = 0, nowMs = 2_500L)
        assertEquals(1, holder.uiState.value.cardScanner.stagedItems.size)
        assertEquals(1, holder.uiState.value.cardScanner.totalStagedCards)

        // Different card (Arcane Signet) appears immediately -> queues right away with 0 delay!
        holder.applyMatchedScannedCard(arcaneSignet, printingSpecificity = 2, nowMs = 2_800L)
        assertEquals(2, holder.uiState.value.cardScanner.stagedItems.size)
        assertEquals(2, holder.uiState.value.cardScanner.totalStagedCards)
        assertEquals("scry-signet", holder.uiState.value.cardScanner.stagedItems.first().card.scryfallId)

        holder.close()
    }
}
