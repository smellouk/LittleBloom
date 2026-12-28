package io.github.smellouk.littlebloom.core.data.backup

import io.github.smellouk.littlebloom.core.data.InMemoryMasterKeyStore
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.berlin
import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.crypto.ChunkedAead
import io.github.smellouk.littlebloom.core.data.crypto.Crypto
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.repository.SqlBabyRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlDiaperRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlFeedingRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlReminderRepository
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Backups with several babies (data version 2) and restoring single-baby (version 1) backups. */
class BackupMultiBabyTest {
    private val temp = TempDirs()
    private val keyStore = InMemoryMasterKeyStore()
    private val cipher = AttachmentCipher(keyStore)
    private val files = AttachmentFiles(temp.dirs)
    private val clock = TestClock(Instant.parse("2026-02-01T21:30:00Z"))
    private val t0 = Instant.parse("2026-01-15T08:00:00Z")
    private val password = "twins are double the joy"

    @AfterTest
    fun tearDown() = temp.close()

    private fun TestScope.dispatchers() = TestDispatchers(UnconfinedTestDispatcher(testScheduler))

    private fun TestScope.service(db: LittleBloomDatabase) =
        BackupServiceImpl(
            db = db,
            cipher = cipher,
            files = files,
            dirs = temp.dirs,
            keyStore = keyStore,
            clock = clock,
            timeZone = berlin,
            dispatchers = dispatchers(),
            appVersion = "0.2.0",
            iterations = 1_000,
        )

    @Test
    fun createAndRestore_twoBabies_keepsEveryRecordWithItsBaby() =
        runTest {
            val source = inMemoryDatabase()
            val d = dispatchers()
            val babies = SqlBabyRepository(source, files, clock, d)
            val mila = Baby(FixtureBabyId, "Mila", LocalDate(2026, 1, 1), color = BabyColor.SKY, position = 0)
            val leo =
                Baby(SecondBabyId, "Leo", LocalDate(2026, 1, 1), color = BabyColor.PEACH, archivedAt = t0, position = 1)
            babies.save(mila)
            babies.save(leo)
            SqlFeedingRepository(
                source,
                clock,
                d,
            ).upsert(Feeding(RecordId("f-mila"), FixtureBabyId, t0, t0 + 10.minutes))
            SqlDiaperRepository(source, clock, d).upsert(Diaper(RecordId("d-leo"), SecondBabyId, t0, DiaperKind.WET))
            SqlReminderRepository(
                source,
                clock,
                d,
            ).savePlan(FixtureBabyId, ReminderPlan(enabled = true, interval = 3.hours))
            SqlReminderRepository(
                source,
                clock,
                d,
            ).savePlan(
                SecondBabyId,
                ReminderPlan(
                    enabled = false,
                    interval = 2.hours,
                    quietHours = QuietHours(LocalTime(22, 0), LocalTime(7, 0)),
                ),
            )
            val bottle = Bottle(2.5, BottleUnit.US_FL_OZ, MilkType.MIXED)
            SqlFeedingRepository(
                source,
                clock,
                d,
            ).upsert(Feeding(RecordId("f-leo"), SecondBabyId, t0, t0, bottle = bottle))
            val backup = service(source).createBackup(password.toCharArray())
            assertIs<BackupResult.Success>(backup)

            val target = inMemoryDatabase()
            assertEquals(RestoreResult.Success, service(target).restore(backup.path, password.toCharArray()))

            assertEquals(listOf(mila, leo), SqlBabyRepository(target, files, clock, d).observeBabies().first())
            val feedings = SqlFeedingRepository(target, clock, d)
            assertEquals(listOf("f-mila"), feedings.observeAll(FixtureBabyId).first().map { it.id.value })
            assertEquals(listOf("f-leo"), feedings.observeAll(SecondBabyId).first().map { it.id.value })
            assertEquals(emptyList(), SqlDiaperRepository(target, clock, d).observeAll(FixtureBabyId).first())
            assertEquals(3.hours, SqlReminderRepository(target, clock, d).observePlan(FixtureBabyId).first().interval)
            assertEquals(
                bottle,
                feedings
                    .observeAll(SecondBabyId)
                    .first()
                    .single()
                    .bottle,
            )
            val restored = SqlReminderRepository(target, clock, d).observePlan(SecondBabyId).first()
            assertEquals(2.hours, restored.interval)
            assertEquals(QuietHours(LocalTime(22, 0), LocalTime(7, 0)), restored.quietHours)
        }

    @Test
    fun restore_dataVersion1Backup_assignsEverythingToItsBaby() =
        runTest {
            val path = writeArchive(dataVersion = 1, data = V1_DATA)
            val db = inMemoryDatabase()
            val d = dispatchers()

            assertEquals(RestoreResult.Success, service(db).restore(path, password.toCharArray()))

            val mila = RecordId("mila")
            assertEquals(listOf("Mila"), SqlBabyRepository(db, files, clock, d).observeBabies().first().map { it.name })
            assertEquals(listOf("f1"), SqlFeedingRepository(db, clock, d).observeAll(mila).first().map { it.id.value })
            assertEquals(listOf("d1"), SqlDiaperRepository(db, clock, d).observeAll(mila).first().map { it.id.value })
            val plan = SqlReminderRepository(db, clock, d).observePlan(mila).first()
            assertEquals(180.minutes, plan.interval)
        }

    @Test
    fun restore_dataVersion2RecordOfUnknownBaby_failsAsCorrupt() =
        runTest {
            val data =
                V1_DATA
                    .replace("\"dataVersion\":1", "\"dataVersion\":2")
                    .replace("\"id\":\"d1\",", "\"id\":\"d1\",\"babyId\":\"someone-else\",")
                    .replace("\"id\":\"f1\",", "\"id\":\"f1\",\"babyId\":\"mila\",")
                    .replace("\"reminderPlan\":{", "\"reminderPlanUnused\":{")
            val path = writeArchive(dataVersion = 2, data = data)

            assertEquals(
                RestoreResult.Failure(io.github.smellouk.littlebloom.core.domain.backup.BackupError.CORRUPT_FILE),
                service(inMemoryDatabase()).restore(path, password.toCharArray()),
            )
        }

    @Test
    fun migrated_version1WithRecordsButNoBaby_isRejected() {
        val data =
            BackupData(
                dataVersion = 1,
                diapers = listOf(DiaperDto("d1", at = 0, kind = "WET", createdAt = 0, updatedAt = 0)),
            )

        assertFailsWith<IllegalArgumentException> { data.migrated() }
    }

    @Test
    fun migrated_version1_movesPlanToTheBaby() {
        val plan =
            ReminderPlanDto(
                enabled = true,
                intervalAnchor = "START",
                fixedTimesJson = "[]",
                createdAt = 1,
                updatedAt = 2,
            )
        val data =
            BackupData(
                dataVersion = 1,
                babies = listOf(BabyDto("mila", "Mila", "2026-01-01", createdAt = 1, updatedAt = 2)),
                reminderPlan = plan,
            )

        val migrated = data.migrated()

        assertEquals(DATA_VERSION, migrated.dataVersion)
        assertEquals(listOf(plan.copy(babyId = "mila")), migrated.reminderPlans)
        assertEquals(null, migrated.reminderPlan)
        migrated.validate()
    }

    /** Writes a `.lbbackup` the way an older app version did, with the given data version. */
    private fun writeArchive(
        dataVersion: Int,
        data: String,
    ): String {
        val salt = Crypto.randomBytes(SALT_SIZE)
        val iterations = 1_000
        val key = Crypto.pbkdf2Sha256(password.encodeToByteArray(), salt, iterations)
        val header = BackupHeader.create(KDF_PBKDF2_SHA256, iterations, salt, key)
        val manifest =
            """{"formatVersion":${header.formatVersion},"dataVersion":$dataVersion,"schemaVersion":1,""" +
                """"appVersion":"0.1.0","createdAt":0,"counts":{"babies":1,"feedings":1,"diapers":1,""" +
                """"sleeps":0,"measurements":0,"observations":0,"attachments":0}}"""
        val target = File(temp.root, "old.lbbackup")
        val sink = SystemFileSystem.sink(Path(target.path)).buffered()
        sink.write(header.bytes)
        val aead = ChunkedAead(Crypto.gcmKey(key), header.noncePrefix, header.bytes, header.chunkSize)
        aead.encryptingSink(sink).buffered().use { out ->
            Container.writeEntry(out, Container.MANIFEST, manifest.encodeToByteArray())
            Container.writeEntry(out, Container.DATA, data.encodeToByteArray())
            Container.writeEnd(out)
        }
        return target.path
    }

    private companion object {
        /** data.json of a data-version-1 backup (one baby, a single reminder plan, no baby ids). */
        const val V1_DATA =
            """{"dataVersion":1,""" +
                """"babies":[{"id":"mila","name":"Mila","birthDate":"2026-01-01","birthWeightGrams":3400,""" +
                """"birthLengthMm":510,"createdAt":1,"updatedAt":2}],""" +
                """"feedings":[{"id":"f1","startedAt":1768464000000,"endedAt":1768464600000,"leftSeconds":300,""" +
                """"rightSeconds":300,"activeSide":"LEFT","activeSideStartedAt":null,"note":null,""" +
                """"createdAt":1,"updatedAt":1}],""" +
                """"diapers":[{"id":"d1","at":1768464000000,"kind":"WET","note":null,"createdAt":1,"updatedAt":1}],""" +
                """"sleeps":[],"measurements":[],"observations":[],"attachments":[],""" +
                """"reminderPlan":{"enabled":true,"intervalMinutes":180,"intervalAnchor":"START",""" +
                """"fixedTimesJson":"[]","pausedUntil":null,"createdAt":5,"updatedAt":6}}"""
    }
}
