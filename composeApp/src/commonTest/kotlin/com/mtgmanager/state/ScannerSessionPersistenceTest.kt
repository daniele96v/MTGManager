package com.mtgmanager.state

import com.mtgmanager.core.model.CardFinish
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
}
