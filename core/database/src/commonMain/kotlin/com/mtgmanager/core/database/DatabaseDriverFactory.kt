package com.mtgmanager.core.database

import app.cash.sqldelight.db.SqlDriver
import com.mtgmanager.core.database.catalog.CatalogDatabase
import com.mtgmanager.core.database.user.UserDatabase

interface DatabaseDriverFactory {
    fun createCatalogDriver(): SqlDriver
    fun createUserDriver(): SqlDriver
}

class DatabaseBundle(
    val catalogDatabase: CatalogDatabase,
    val userDatabase: UserDatabase,
) {
    companion object {
        fun create(factory: DatabaseDriverFactory): DatabaseBundle {
            val catalogDriver = factory.createCatalogDriver()
            runCatching {
                catalogDriver.execute(
                    identifier = null,
                    sql = "CREATE INDEX IF NOT EXISTS idx_cards_name_nocase ON cards(name COLLATE NOCASE);",
                    parameters = 0,
                )
            }
            return DatabaseBundle(
                catalogDatabase = CatalogDatabase(catalogDriver),
                userDatabase = UserDatabase(factory.createUserDriver()),
            )
        }
    }
}
