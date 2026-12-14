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
        fun create(factory: DatabaseDriverFactory): DatabaseBundle = DatabaseBundle(
            catalogDatabase = CatalogDatabase(factory.createCatalogDriver()),
            userDatabase = UserDatabase(factory.createUserDriver()),
        )
    }
}
