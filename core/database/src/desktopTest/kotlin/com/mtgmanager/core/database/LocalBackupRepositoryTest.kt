package com.mtgmanager.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mtgmanager.core.database.repository.CloudSyncLocalStore
import com.mtgmanager.core.database.repository.LocalBackupRepository
import com.mtgmanager.core.database.repository.UserSettingsRepository
import com.mtgmanager.core.database.user.UserDatabase
import com.mtgmanager.core.model.LocalBackupCodec
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocalBackupRepositoryTest {

    private fun createInMemoryUserDb(): UserDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        UserDatabase.Schema.create(driver)
        return UserDatabase(driver)
    }

    @Test
    fun exportAndRestoreRoundTripPreservesDecksBindersAndCollection() = runTest {
        val db = createInMemoryUserDb()
        val settingsRepo = UserSettingsRepository(db, deviceId = "test-pc")
        settingsRepo.ensureInitialized()

        val q = db.userDataQueries
        q.upsertDeck(
            id = "deck-1",
            name = "Yshtola Esper",
            format = "commander",
            description = "Control",
            cover_scryfall_id = null,
            color_identity_mask = 7L,
            created_at = 1000L,
            updated_at = 2000L,
            deleted_at = null,
            updated_by_device = "test-pc",
        )
        q.upsertDeckCard(
            id = "dc-1",
            deck_id = "deck-1",
            scryfall_id = "scry-sol-ring",
            oracle_id = "ora-sol-ring",
            board = "main",
            quantity = 2L,
            finish = "nonfoil",
            category_tag = "Ramp",
            is_proxy = 1L,
            proxy_quantity = 1L,
            created_at = 1000L,
            updated_at = 2000L,
            deleted_at = null,
            updated_by_device = "test-pc",
        )
        q.upsertBinder(
            id = "binder-deck-1",
            name = "Yshtola Esper",
            type = "deck_binder",
            description = "Mazzo in collezione",
            color_hex = "#3E8EDE",
            icon_name = "deck",
            sort_order = 10L,
            include_in_total_value = 1L,
            linked_deck_id = "deck-1",
            created_at = 1000L,
            updated_at = 2000L,
            deleted_at = null,
            updated_by_device = "test-pc",
        )
        q.upsertCollectionEntry(
            id = "ce-1",
            binder_id = "binder-deck-1",
            scryfall_id = "scry-bolt",
            oracle_id = "ora-bolt",
            quantity = 4L,
            finish = "foil",
            condition = "NM",
            language = "en",
            is_altered = 0L,
            is_signed = 0L,
            is_misprint = 0L,
            is_proxy = 1L,
            source_binder_id = "00000000-0000-7000-8000-000000000001",
            purchase_price = 1.5,
            purchase_currency = "EUR",
            purchased_at = null,
            notes = "Playset",
            created_at = 1000L,
            updated_at = 2000L,
            deleted_at = null,
            updated_by_device = "test-pc",
        )

        val localStore = CloudSyncLocalStore(db)
        val backupRepo = LocalBackupRepository(db, localStore)

        val (fileName, json) = backupRepo.exportBackup()
        assertTrue(fileName.startsWith("mtgmanager-backup-") && fileName.endsWith(".json"))

        val decoded = LocalBackupCodec.decode(json)
        assertEquals(2, decoded.schemaVersion)
        assertEquals(1, decoded.activeDecksCount)
        assertEquals(1, decoded.activeDeckCardsCount)
        assertEquals(1, decoded.activeCollectionEntriesCount)
        assertEquals(4, decoded.activeBindersCount)

        // Wipe and restore into fresh DB
        val db2 = createInMemoryUserDb()
        val localStore2 = CloudSyncLocalStore(db2)
        val backupRepo2 = LocalBackupRepository(db2, localStore2)

        val restored = backupRepo2.restoreBackup(decoded, mergeWithExisting = false)
        assertEquals(4, restored.bindersRestored)
        assertEquals(1, restored.decksRestored)
        assertEquals(1, restored.deckCardsRestored)
        assertEquals(1, restored.collectionEntriesRestored)

        assertEquals(1, db2.userDataQueries.selectActiveDecks().executeAsList().size)
        val restoredEntries = db2.userDataQueries.selectAllActiveEntries().executeAsList()
        assertEquals(1, restoredEntries.size)
        assertEquals(1L, restoredEntries.first().is_proxy)
        assertEquals("00000000-0000-7000-8000-000000000001", restoredEntries.first().source_binder_id)
        val restoredDeckBinder = db2.userDataQueries.selectActiveDeckBinderByDeckId("deck-1").executeAsOneOrNull()
        assertEquals("binder-deck-1", restoredDeckBinder?.id)
        val restoredDeckCard = db2.userDataQueries.selectActiveDeckCards("deck-1").executeAsList().first()
        assertEquals(1L, restoredDeckCard.proxy_quantity)
        assertTrue(db2.userDataQueries.countOutboxPending().executeAsOne() > 0L)
    }
}
