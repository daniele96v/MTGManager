package com.mtgmanager.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.mtgmanager.core.database.catalog.CatalogDatabase
import com.mtgmanager.core.database.user.UserDatabase

class AndroidDatabaseDriverFactory(
    private val context: Context,
) : DatabaseDriverFactory {

    override fun createCatalogDriver(): SqlDriver = AndroidSqliteDriver(
        schema = CatalogDatabase.Schema,
        context = context,
        name = "catalog.db",
        callback = object : AndroidSqliteDriver.Callback(CatalogDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.enableWriteAheadLogging()
                db.setForeignKeyConstraintsEnabled(true)
                runCatching { db.query("PRAGMA busy_timeout = 10000").close() }
            }
        },
    )

    override fun createUserDriver(): SqlDriver = AndroidSqliteDriver(
        schema = UserDatabase.Schema,
        context = context,
        name = "user_data.db",
        callback = object : AndroidSqliteDriver.Callback(UserDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.enableWriteAheadLogging()
                db.setForeignKeyConstraintsEnabled(true)
                runCatching { db.query("PRAGMA busy_timeout = 10000").close() }
            }
        },
    )
}
