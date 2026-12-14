package com.mtgmanager.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mtgmanager.core.database.catalog.CatalogDatabase
import com.mtgmanager.core.database.user.UserDatabase
import java.io.File
import java.util.Properties

class DesktopDatabaseDriverFactory(
    private val storageDirectory: File = defaultStorageDirectory(),
) : DatabaseDriverFactory {

    override fun createCatalogDriver(): SqlDriver =
        openPersistentSqlite(File(storageDirectory, "catalog.db"), CatalogDatabase.Schema)

    override fun createUserDriver(): SqlDriver =
        openPersistentSqlite(File(storageDirectory, "user_data.db"), UserDatabase.Schema)

    private fun openPersistentSqlite(
        dbFile: File,
        schema: SqlSchema<QueryResult.Value<Unit>>,
    ): SqlDriver {
        storageDirectory.mkdirs()
        val properties = Properties().apply {
            put("foreign_keys", "true")
            put("journal_mode", "WAL")
            put("synchronous", "NORMAL")
            put("busy_timeout", "10000")
        }
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}", properties)
        initializeOrMigrate(driver, schema)
        return driver
    }

    private fun initializeOrMigrate(
        driver: SqlDriver,
        schema: SqlSchema<QueryResult.Value<Unit>>,
    ) {
        val currentVersion = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                val v = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(v)
            },
            parameters = 0,
        ).value

        if (currentVersion == 0L) {
            schema.create(driver)
            driver.execute(null, "PRAGMA user_version = ${schema.version};", 0)
        } else if (currentVersion < schema.version) {
            schema.migrate(driver, currentVersion, schema.version)
            driver.execute(null, "PRAGMA user_version = ${schema.version};", 0)
        }
    }

    companion object {
        fun defaultStorageDirectory(): File {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val base = when {
                os.contains("win") -> System.getenv("APPDATA")?.let(::File)
                    ?: File(System.getProperty("user.home"), "AppData/Roaming")
                os.contains("mac") -> File(System.getProperty("user.home"), "Library/Application Support")
                else -> System.getenv("XDG_DATA_HOME")?.let(::File)
                    ?: File(System.getProperty("user.home"), ".local/share")
            }
            return File(base, "MTGManager")
        }

        fun createInMemory(): DatabaseBundle {
            val catalogDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            CatalogDatabase.Schema.create(catalogDriver)
            catalogDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            val userDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            UserDatabase.Schema.create(userDriver)
            userDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            return DatabaseBundle(
                catalogDatabase = CatalogDatabase(catalogDriver),
                userDatabase = UserDatabase(userDriver),
            )
        }
    }
}
