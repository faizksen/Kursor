package dev.faizksen.kursor.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MigrateToHistoryIndexTest {

    private val path = temporaryDatabasePath("kursor-history-index-test")

    @BeforeTest
    fun setUp() {
        deleteDatabaseFiles(path)
    }

    @AfterTest
    fun tearDown() {
        deleteDatabaseFiles(path)
    }

    @Test
    fun theStoredRatesSurviveTheMigration() = runTest {
        schemaEight {
            execSQL(
                "INSERT INTO rate (base, quote, date, sourceId, provider, value, fetchedAt) VALUES " +
                    "('EUR', 'PLN', '2026-12-21', 'FRANKFURTER', 'NBP', '4.4788', 1000), " +
                    "('EUR', 'PLN', '2026-12-18', 'FRANKFURTER', 'NBP', '4.4515', 1000), " +
                    "('EUR', 'RUB', '2026-12-21', 'FRANKFURTER', 'CBR', '90.0556', 1000)"
            )
        }

        migrated { database ->
            assertEquals(
                listOf("4.4515", "4.4788"),
                database.ratesDao.ratesOf("EUR", "PLN", "NBP").map { rate -> rate.value }.sorted(),
            )
            assertEquals(
                "2026-12-21",
                database.ratesDao.ratesOf("EUR", "RUB", "CBR").single().date,
            )
        }
    }

    @Test
    fun theSeriesIndexReplacesTheOneWithoutAProvider() = runTest {
        schemaEight {}

        migrated { database ->
            database.ratesDao.ratesOf("EUR", "PLN", "NBP")
        }

        val indices = indicesOfRate()

        assertTrue("index_rate_base_quote_provider_date" in indices)
        assertTrue("index_rate_base_quote_date" !in indices)
    }

    private fun indicesOfRate(): List<String> {
        val connection = BundledSQLiteDriver().open(path)

        return try {
            val statement = connection.prepare("PRAGMA index_list(`rate`)")

            try {
                buildList {
                    while (statement.step()) {
                        add(statement.getText(1))
                    }
                }
            } finally {
                statement.close()
            }
        } finally {
            connection.close()
        }
    }

    private fun schemaEight(fill: SQLiteConnection.() -> Unit) {
        val driver = BundledSQLiteDriver()
        val connection = driver.open(path)

        try {
            SCHEMA_EIGHT.forEach { statement -> connection.execSQL(statement) }
            connection.execSQL("PRAGMA user_version = 8")
            connection.fill()
        } finally {
            connection.close()
        }
    }

    private suspend fun migrated(assertions: suspend (KursorDatabase) -> Unit) {
        val database = fileBuilder(path)
            .addMigrations(*KursorMigrations)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Default)
            .build()

        try {
            assertions(database)
        } finally {
            database.close()
        }
    }

    private companion object {
        val SCHEMA_EIGHT = listOf(
            "CREATE TABLE IF NOT EXISTS `rate` (`base` TEXT NOT NULL, `quote` TEXT NOT NULL, `date` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `provider` TEXT NOT NULL, `value` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`base`, `quote`, `date`, `sourceId`, `provider`))",
            "CREATE INDEX IF NOT EXISTS `index_rate_base_quote_date` ON `rate` (`base` ASC, `quote` ASC, `date` DESC)",
            "CREATE TABLE IF NOT EXISTS `watched_pair` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `base` TEXT NOT NULL, `quote` TEXT NOT NULL, `provider` TEXT NOT NULL, `position` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, `inverted` INTEGER NOT NULL DEFAULT 0)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_watched_pair_base_quote_provider` ON `watched_pair` (`base`, `quote`, `provider`)",
            "CREATE TABLE IF NOT EXISTS `sync_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sourceId` TEXT NOT NULL, `trigger` TEXT NOT NULL, `startedAt` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL, `result` TEXT NOT NULL, `errorKind` TEXT, `updatedCount` INTEGER, `requestedCount` INTEGER, `attempt` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_sync_log_finishedAt` ON `sync_log` (`finishedAt` DESC)",
            "CREATE TABLE IF NOT EXISTS `currency` (`code` TEXT NOT NULL, `name` TEXT NOT NULL, `symbol` TEXT NOT NULL, `type` TEXT NOT NULL, PRIMARY KEY(`code`))",
            "CREATE TABLE IF NOT EXISTS `provider` (`providerKey` TEXT NOT NULL, `name` TEXT NOT NULL, `rateType` TEXT, `pivotCurrency` TEXT NOT NULL, `cadence` TEXT NOT NULL, `latestDate` TEXT, `dataUrl` TEXT, PRIMARY KEY(`providerKey`))",
            "CREATE TABLE IF NOT EXISTS `provider_coverage` (`providerKey` TEXT NOT NULL, `code` TEXT NOT NULL, PRIMARY KEY(`providerKey`, `code`))",
            "CREATE INDEX IF NOT EXISTS `index_provider_coverage_code` ON `provider_coverage` (`code`)",
            "CREATE TABLE IF NOT EXISTS `catalogue_meta` (`id` INTEGER NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `app_state` (`id` INTEGER NOT NULL, `defaultsSeededAt` INTEGER, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `sync_attempt` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `runId` INTEGER NOT NULL, `provider` TEXT NOT NULL, `result` TEXT NOT NULL, `errorKind` TEXT, `requestedCount` INTEGER NOT NULL, `coveredCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL, FOREIGN KEY(`runId`) REFERENCES `sync_log`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_sync_attempt_runId` ON `sync_attempt` (`runId`)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, 'c4be411424dde8105a95ff3966766954')",
        )
    }
}
