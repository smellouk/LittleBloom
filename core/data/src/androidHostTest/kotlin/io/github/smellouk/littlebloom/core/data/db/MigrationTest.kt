package io.github.smellouk.littlebloom.core.data.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.repository.SqlBabyRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlDiaperRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlFeedingRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlMeasurementRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlObservationRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlReminderRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlSleepRepository
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Schema 1 → 2 (multiple babies, `migrations/1.sqm`) on a copy of the real schema-1 database file
 * (`databases/1.db`), as testers' phones have it.
 */
class MigrationTest {
    private val temp = TempDirs()
    private val clock = TestClock()

    @AfterTest
    fun tearDown() = temp.close()

    /** A schema-1 database file opened with a JDBC driver. */
    private fun schema1(): SqlDriver {
        val copy = File(temp.root, "v1.db")
        File(SCHEMA_1).copyTo(copy)
        return JdbcSqliteDriver("jdbc:sqlite:${copy.path}")
    }

    private fun SqlDriver.exec(sql: String) {
        execute(null, sql, 0)
    }

    private fun SqlDriver.migrate(): LittleBloomDatabase {
        LittleBloomDatabase.Schema.migrate(this, 1, LittleBloomDatabase.Schema.version)
        return LittleBloomDatabase(this)
    }

    private fun seedV1(driver: SqlDriver) {
        driver.exec(
            "INSERT INTO baby VALUES ('mila', 'Mila', '2026-01-01', 3400, 510, 1000, 2000, NULL)",
        )
        driver.exec(
            "INSERT INTO feeding VALUES ('f1', $T0, ${T0 + 600_000}, 300, 300, 'LEFT', NULL, 'ok', 1, 1, NULL)",
        )
        // A feed that was running while the app was updated.
        driver.exec(
            "INSERT INTO feeding VALUES ('f2', ${T0 + 3_600_000}, NULL, 0, 0, 'RIGHT', ${T0 + 3_600_000}, NULL, 1, 1, NULL)",
        )
        driver.exec("INSERT INTO diaper VALUES ('d1', $T0, 'WET', NULL, 1, 1, NULL)")
        driver.exec("INSERT INTO sleep VALUES ('s1', $T0, ${T0 + 3_600_000}, NULL, 1, 1, NULL)")
        driver.exec("INSERT INTO measurement VALUES ('m1', $T0, 3600, 520, 360, NULL, 1, 1, NULL)")
        driver.exec("INSERT INTO observation VALUES ('o1', $T0, 'CHOKING', 'coughed', NULL, 1, 1, NULL)")
        driver.exec(
            "INSERT INTO attachment VALUES ('a1', 'o1', 'PHOTO', 'a1.bin', 'image/jpeg', 10, '${"0".repeat(
                64,
            )}', 1, 1, NULL)",
        )
        driver.exec("INSERT INTO reminder_plan VALUES (1, 1, 180, 'START', '[\"06:30\"]', NULL, 5, 6)")
        driver.exec("INSERT INTO reminder_state VALUES (1, $T0, NULL, NULL, 7, 8)")
    }

    @Test
    fun migrate_v1Data_isKeptUnderTheExistingBaby() =
        runTest {
            val driver = schema1()
            seedV1(driver)

            val db = driver.migrate()
            val d = TestDispatchers(UnconfinedTestDispatcher(testScheduler))
            val mila = RecordId("mila")

            val babies = SqlBabyRepository(db, AttachmentFiles(temp.dirs), clock, d).observeBabies().first()
            assertEquals(
                listOf(Baby(mila, "Mila", LocalDate(2026, 1, 1), 3400, 510, BabyColor.LAVENDER, null, 0)),
                babies,
            )
            assertEquals(
                listOf("f2", "f1"),
                SqlFeedingRepository(db, clock, d).observeAll(mila).first().map { it.id.value },
            )
            assertEquals(
                "f2",
                SqlFeedingRepository(db, clock, d)
                    .observeRunning(mila)
                    .first()
                    ?.id
                    ?.value,
            )
            assertEquals(1, SqlDiaperRepository(db, clock, d).observeAll(mila).first().size)
            assertEquals(1, SqlSleepRepository(db, clock, d).observeAll(mila).first().size)
            assertEquals(3600, SqlMeasurementRepository(db, clock, d).observeLatestWeight(mila).first()?.weightGrams)
            val observations =
                SqlObservationRepository(
                    db,
                    AttachmentFiles(temp.dirs),
                    clock,
                    d,
                ).observeAll(mila).first()
            assertEquals(listOf("o1"), observations.map { it.id.value })
            assertEquals(1, observations.single().attachments.size)
            val reminders = SqlReminderRepository(db, clock, d)
            assertEquals(180.minutes, reminders.observePlan(mila).first().interval)
            assertTrue(reminders.observePlan(mila).first().enabled)
            assertEquals(
                T0,
                reminders
                    .observeState(mila)
                    .first()
                    .lastFiredAt
                    ?.toEpochMilliseconds(),
            )
            // Timestamps of the moved plan survive.
            val planRow = db.reminderQueries.selectPlan("mila").executeAsOne()
            assertEquals(5L to 6L, planRow.created_at to planRow.updated_at)
        }

    @Test
    fun migrate_noRecordLeftWithoutBaby() {
        val driver = schema1()
        seedV1(driver)

        driver.migrate()

        TABLES_WITH_BABY.forEach { table ->
            val orphans =
                driver
                    .executeQuery(null, "SELECT count(*) FROM $table WHERE baby_id <> 'mila'", { cursor ->
                        cursor.next()
                        app.cash.sqldelight.db.QueryResult
                            .Value(cursor.getLong(0))
                    }, 0)
                    .value
            assertEquals(0L, orphans, table)
        }
    }

    @Test
    fun migrate_databaseWithoutBaby_dropsPlanAndFirstBabyAdoptsRecords() =
        runTest {
            val driver = schema1()
            driver.exec("INSERT INTO diaper VALUES ('d1', $T0, 'WET', NULL, 1, 1, NULL)")
            driver.exec("INSERT INTO reminder_plan VALUES (1, 0, 180, 'START', '[]', NULL, 5, 6)")

            val db = driver.migrate()
            val d = TestDispatchers(UnconfinedTestDispatcher(testScheduler))
            assertNull(db.reminderQueries.selectPlan("").executeAsOneOrNull())

            SqlBabyRepository(
                db,
                AttachmentFiles(temp.dirs),
                clock,
                d,
            ).save(Baby(RecordId("new"), "Ida", LocalDate(2026, 1, 2)))

            assertEquals(
                listOf("d1"),
                SqlDiaperRepository(db, clock, d).observeAll(RecordId("new")).first().map { it.id.value },
            )
        }

    @Test
    fun migrate_twoLiveBabyRowsInV1_assignsToTheNewestOne() =
        runTest {
            // Schema 1 showed the most recently updated baby; its data goes there.
            val driver = schema1()
            driver.exec("INSERT INTO baby VALUES ('old', 'Old', '2025-01-01', NULL, NULL, 1, 10, NULL)")
            driver.exec("INSERT INTO baby VALUES ('new', 'New', '2025-01-01', NULL, NULL, 2, 20, NULL)")
            driver.exec("INSERT INTO diaper VALUES ('d1', $T0, 'WET', NULL, 1, 1, NULL)")

            val db = driver.migrate()

            assertEquals(
                "new",
                db.diaperQueries
                    .selectAllBabies()
                    .executeAsList()
                    .single()
                    .baby_id,
            )
        }

    @Test
    fun migrate_resultingSchema_matchesFreshlyCreatedSchema() {
        val migrated = schema1().also { it.migrate() }
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { LittleBloomDatabase.Schema.create(it) }

        assertEquals(schemaOf(fresh), schemaOf(migrated))
    }

    @Test
    fun migrate_insertRawColumnOrder_matchesFreshSchema() {
        // Backup restore inserts whole rows (`INSERT INTO x VALUES ?`): column order must match.
        val migrated = schema1().also { it.migrate() }
        val fresh = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { LittleBloomDatabase.Schema.create(it) }

        listOf("baby", "feeding", "reminder_plan", "reminder_state").forEach { table ->
            assertEquals(columns(fresh, table), columns(migrated, table), table)
        }
        assertNotNull(columns(migrated, "feeding").lastOrNull { it == "baby_id" })
    }

    private fun columns(
        driver: SqlDriver,
        table: String,
    ): List<String> =
        driver
            .executeQuery(null, "PRAGMA table_info($table)", { cursor ->
                val names = mutableListOf<String>()
                while (cursor.next().value) names += cursor.getString(1)!!
                app.cash.sqldelight.db.QueryResult
                    .Value(names)
            }, 0)
            .value

    /** Tables with their columns (name, type, not null, default, pk) and index definitions. */
    private fun schemaOf(driver: SqlDriver): Map<String, Any> {
        val tables =
            driver
                .executeQuery(null, TABLES_SQL, { c ->
                    val names = mutableListOf<String>()
                    while (c.next().value) names += c.getString(0)!!
                    app.cash.sqldelight.db.QueryResult
                        .Value(names)
                }, 0)
                .value
        val result = sortedMapOf<String, Any>()
        tables.forEach { table ->
            result["table:$table"] =
                driver
                    .executeQuery(null, "PRAGMA table_info($table)", { c ->
                        val cols = mutableListOf<String>()
                        while (c.next().value) {
                            val name = c.getString(1)
                            cols += "$name ${c.getString(2)} nn=${c.getLong(3)} d=${c.getString(4)} pk=${c.getLong(5)}"
                        }
                        app.cash.sqldelight.db.QueryResult
                            .Value(cols.sorted())
                    }, 0)
                    .value
        }
        result["indexes"] =
            driver
                .executeQuery(null, INDEXES_SQL, { c ->
                    val idx = mutableListOf<String>()
                    while (c.next().value) idx += "${c.getString(0)}@${c.getString(1)}"
                    app.cash.sqldelight.db.QueryResult
                        .Value(idx.sorted())
                }, 0)
                .value
        return result
    }

    private companion object {
        /** The committed schema-1 database (SQLDelight `verifyMigrations` uses it too). */
        const val SCHEMA_1 = "src/commonMain/sqldelight/databases/1.db"
        const val T0 = 1_768_464_000_000L
        const val TABLES_SQL = "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'"
        const val INDEXES_SQL = "SELECT name, tbl_name FROM sqlite_master WHERE type = 'index' AND sql IS NOT NULL"
        val TABLES_WITH_BABY = listOf("feeding", "diaper", "sleep", "measurement", "observation")
    }
}
