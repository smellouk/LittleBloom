package io.github.smellouk.littlebloom.core.data.backup

import io.github.smellouk.littlebloom.core.data.InMemoryMasterKeyStore
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.berlin
import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.maintenance.deleteAllRows
import io.github.smellouk.littlebloom.core.data.randomBytes
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.repository.EncryptedAttachmentStore
import io.github.smellouk.littlebloom.core.data.repository.SqlBabyRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlDiaperRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlFeedingRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlMeasurementRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlObservationRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlReminderRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlSleepRepository
import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BackupServiceTest {
    private val temp = TempDirs()
    private val db = inMemoryDatabase()
    private val keyStore = InMemoryMasterKeyStore()
    private val cipher = AttachmentCipher(keyStore)
    private val files = AttachmentFiles(temp.dirs)
    private val clock = TestClock(Instant.parse("2026-02-01T21:30:00Z"))
    private val t0 = Instant.parse("2026-01-15T08:00:00Z")
    private val password = "correct horse ünïcode".toCharArray()

    @AfterTest
    fun tearDown() = temp.close()

    private fun TestScope.dispatchers() = TestDispatchers(UnconfinedTestDispatcher(testScheduler))

    private fun TestScope.service(
        database: LittleBloomDatabase = db,
        beforeSwap: () -> Unit = {},
    ) = BackupServiceImpl(
        db = database,
        cipher = cipher,
        files = files,
        dirs = temp.dirs,
        keyStore = keyStore,
        clock = clock,
        timeZone = berlin,
        dispatchers = dispatchers(),
        appVersion = "0.1.0",
        iterations = 1_000,
        beforeSwap = beforeSwap,
    )

    private fun TestScope.store() = EncryptedAttachmentStore(db, cipher, files, temp.dirs, clock, dispatchers())

    private class Seeded(
        val photo: ByteArray,
        val video: ByteArray,
    )

    private suspend fun TestScope.seed(): Seeded {
        val d = dispatchers()
        SqlBabyRepository(
            db,
            AttachmentFiles(temp.dirs),
            clock,
            d,
        ).save(Baby(FixtureBabyId, "Mila", LocalDate(2026, 1, 1), 3400, 510))
        SqlFeedingRepository(
            db,
            clock,
            d,
        ).upsert(Feeding(RecordId("f1"), FixtureBabyId, t0, t0 + 20.minutes, 10.minutes, 10.minutes, note = "ok"))
        SqlDiaperRepository(db, clock, d).upsert(Diaper(RecordId("d1"), FixtureBabyId, t0, DiaperKind.BOTH))
        SqlSleepRepository(db, clock, d).upsert(Sleep(RecordId("s1"), FixtureBabyId, t0, t0 + 2.hours))
        SqlMeasurementRepository(
            db,
            clock,
            d,
        ).upsert(Measurement(RecordId("m1"), FixtureBabyId, t0, weightGrams = 3600))
        SqlReminderRepository(
            db,
            clock,
            d,
        ).savePlan(FixtureBabyId, ReminderPlan(enabled = true, interval = 180.minutes))
        val observations = SqlObservationRepository(db, files, clock, d)
        observations.upsert(Observation(RecordId("o1"), FixtureBabyId, t0, ObservationCategory.CHOKING, "coughed"))
        val photo = randomBytes(5_000)
        val video = randomBytes(200_000)
        store().add(RecordId("o1"), AttachmentKind.PHOTO, "image/jpeg", temp.file("photo", photo).path)
        store().add(RecordId("o1"), AttachmentKind.VIDEO, "video/mp4", temp.file("video", video).path)
        // Deleted data must not be part of the backup.
        SqlDiaperRepository(db, clock, d).upsert(Diaper(RecordId("deleted"), FixtureBabyId, t0, DiaperKind.WET))
        SqlDiaperRepository(db, clock, d).delete(RecordId("deleted"))
        return Seeded(photo, video)
    }

    private suspend fun TestScope.backupFile(): File {
        val result = service().createBackup(password)
        assertIs<BackupResult.Success>(result)
        assertEquals("littlebloom-2026-02-01.lbbackup", result.fileName)
        return File(result.path)
    }

    private suspend fun TestScope.contentFingerprint(): List<Any?> {
        val d = dispatchers()
        val observations = SqlObservationRepository(db, files, clock, d).observeAll(FixtureBabyId).first()
        val attachmentBytes =
            observations
                .flatMap {
                    it.attachments
                }.sortedBy { it.mimeType }
                .map { File(store().decryptToCache(it)).readBytes().toList() }
        return listOf(
            SqlBabyRepository(db, AttachmentFiles(temp.dirs), clock, d).observeBabies().first(),
            SqlFeedingRepository(db, clock, d).observeAll(FixtureBabyId).first(),
            SqlDiaperRepository(db, clock, d).observeAll(FixtureBabyId).first(),
            SqlSleepRepository(db, clock, d).observeAll(FixtureBabyId).first(),
            SqlMeasurementRepository(db, clock, d).observeAll(FixtureBabyId).first(),
            SqlReminderRepository(db, clock, d).observePlan(FixtureBabyId).first(),
            observations.map { it.copy(attachments = emptyList()) },
            observations.flatMap { it.attachments }.map { it.copy(createdAt = Instant.DISTANT_PAST) }.toSet(),
            attachmentBytes,
        )
    }

    @Test
    fun createAndRestore_roundTripsAllDataIncludingAttachments() =
        runTest {
            val seeded = seed()
            val before = contentFingerprint()
            val backup = backupFile()
            assertFalse(String(backup.readBytes(), Charsets.ISO_8859_1).contains("Mila"))

            // Change everything after the backup.
            SqlFeedingRepository(db, clock, dispatchers()).delete(RecordId("f1"))
            SqlDiaperRepository(
                db,
                clock,
                dispatchers(),
            ).upsert(Diaper(RecordId("d2"), FixtureBabyId, t0, DiaperKind.WET))
            SqlObservationRepository(db, files, clock, dispatchers()).delete(RecordId("o1"))

            assertEquals(RestoreResult.Success, service().restore(backup.path, password))

            assertEquals(before, contentFingerprint())
            val attachments =
                SqlObservationRepository(
                    db,
                    files,
                    clock,
                    dispatchers(),
                ).get(RecordId("o1"))!!.attachments
            assertEquals(
                setOf(seeded.photo.size.toLong(), seeded.video.size.toLong()),
                attachments.map { it.sizeBytes }.toSet(),
            )
            // Only the restored attachments remain on disk.
            assertEquals(2, File(temp.dirs.filesDir, "attachments").listFiles()!!.size)
            assertNull(db.diaperQueries.selectById("deleted").executeAsOneOrNull())
        }

    @Test
    fun restore_intoFreshDatabase_works() =
        runTest {
            seed()
            val before = contentFingerprint()
            val backup = backupFile()
            db.transaction { db.deleteAllRows(includeDeviceState = true) }
            File(temp.dirs.filesDir, "attachments").deleteRecursively()

            assertEquals(RestoreResult.Success, service().restore(backup.path, password))
            assertEquals(before, contentFingerprint())
        }

    @Test
    fun restore_wrongPassword_failsAndKeepsCurrentData() =
        runTest {
            seed()
            val backup = backupFile()
            SqlDiaperRepository(
                db,
                clock,
                dispatchers(),
            ).upsert(Diaper(RecordId("d2"), FixtureBabyId, t0, DiaperKind.WET))
            val before = contentFingerprint()
            val filesBefore = File(temp.dirs.filesDir, "attachments").list()!!.toSet()

            val result = service().restore(backup.path, "wrong".toCharArray())

            assertEquals(RestoreResult.Failure(BackupError.WRONG_PASSWORD), result)
            assertEquals(before, contentFingerprint())
            assertEquals(filesBefore, File(temp.dirs.filesDir, "attachments").list()!!.toSet())
        }

    @Test
    fun restore_corruptedByteAnywhereInPayload_failsAsCorruptAndKeepsData() =
        runTest {
            seed()
            val backup = backupFile()
            val original = backup.readBytes()
            val before = contentFingerprint()
            val filesBefore = File(temp.dirs.filesDir, "attachments").list()!!.toSet()
            val headerSize = 4 + 2 + 1 + 4 + 1 + 16 + 8 + 4 + 16
            listOf(headerSize + 10, original.size / 2, original.size - 1).forEach { position ->
                val bytes = original.copyOf()
                bytes[position] = (bytes[position].toInt() xor 0x40).toByte()
                backup.writeBytes(bytes)

                assertEquals(RestoreResult.Failure(BackupError.CORRUPT_FILE), service().restore(backup.path, password))
            }
            assertEquals(before, contentFingerprint())
            assertEquals(filesBefore, File(temp.dirs.filesDir, "attachments").list()!!.toSet())
        }

    @Test
    fun restore_tamperedHeaderOrTruncatedOrGarbage_failsAsCorrupt() =
        runTest {
            seed()
            val backup = backupFile()
            val original = backup.readBytes()
            // Iteration count (part of the AAD) changed.
            val tampered = original.copyOf().also { it[10] = (it[10].toInt() xor 1).toByte() }
            backup.writeBytes(tampered)
            assertIs<RestoreResult.Failure>(service().restore(backup.path, password))

            backup.writeBytes(original.copyOf(original.size - 70_000))
            assertEquals(RestoreResult.Failure(BackupError.CORRUPT_FILE), service().restore(backup.path, password))

            backup.writeBytes(original + byteArrayOf(1, 2, 3))
            assertEquals(RestoreResult.Failure(BackupError.CORRUPT_FILE), service().restore(backup.path, password))

            backup.writeBytes("not a backup".encodeToByteArray())
            assertEquals(RestoreResult.Failure(BackupError.CORRUPT_FILE), service().restore(backup.path, password))
        }

    @Test
    fun restore_newerFormatVersion_failsAsUnsupported() =
        runTest {
            seed()
            val backup = backupFile()
            val bytes = backup.readBytes()
            bytes[4] = 0
            bytes[5] = 2
            backup.writeBytes(bytes)

            assertEquals(
                RestoreResult.Failure(BackupError.UNSUPPORTED_VERSION),
                service().restore(backup.path, password),
            )
        }

    @Test
    fun restore_missingFile_failsAsIoError() =
        runTest {
            assertEquals(
                RestoreResult.Failure(BackupError.IO_ERROR),
                service().restore(File(temp.root, "nope.lbbackup").path, password),
            )
        }

    @Test
    fun createBackup_usesRandomSaltAndNonce() =
        runTest {
            seed()
            val first = backupFile().readBytes()
            val second = backupFile().readBytes()
            assertFalse(first.copyOfRange(0, 64).contentEquals(second.copyOfRange(0, 64)))
            assertContentEquals("LBBK".encodeToByteArray(), first.copyOfRange(0, 4))
        }

    @Test
    fun undoLastRestore_bringsBackDataFromBeforeRestore() =
        runTest {
            seed()
            val backup = backupFile()
            SqlDiaperRepository(
                db,
                clock,
                dispatchers(),
            ).upsert(Diaper(RecordId("added-later"), FixtureBabyId, t0, DiaperKind.WET))
            val beforeRestore = contentFingerprint()

            assertEquals(RestoreResult.Success, service().restore(backup.path, password))
            assertNull(db.diaperQueries.selectById("added-later").executeAsOneOrNull())
            assertNotNull(service().lastSnapshotAt())

            assertEquals(RestoreResult.Success, service().undoLastRestore())
            assertEquals(beforeRestore, contentFingerprint())
            assertNull(service().lastSnapshotAt())
        }

    @Test
    fun restore_feedingStartedDuringRestore_abortsAndKeepsTheFeeding() =
        runTest {
            seed()
            val backup = backupFile()
            val running = Feeding(RecordId("from-notification"), FixtureBabyId, clock.now())
            // A reminder notification starts a feeding after the snapshot, before the swap.
            val service =
                service(beforeSwap = {
                    runBlocking {
                        SqlFeedingRepository(
                            db,
                            clock,
                            TestDispatchers(Dispatchers.Unconfined),
                        ).upsert(running)
                    }
                })

            assertEquals(RestoreResult.Failure(BackupError.TIMER_RUNNING), service.restore(backup.path, password))

            assertNotNull(db.feedingQueries.selectById("from-notification").executeAsOneOrNull())
            assertEquals(
                2,
                db.feedingQueries
                    .selectAllBabies()
                    .executeAsList()
                    .size,
            )
            // No undo is offered for a restore that didn't happen, and nothing staged is left.
            assertNull(service().lastSnapshotAt())
            assertTrue(File(temp.dirs.filesDir, "recovery").list().orEmpty().isEmpty())
            assertEquals(2, File(temp.dirs.filesDir, "attachments").listFiles()!!.size)
        }

    @Test
    fun restore_recordAddedDuringRestore_abortsAsDataChangedAndKeepsIt() =
        runTest {
            seed()
            val backup = backupFile()
            val before = contentFingerprint()
            val service =
                service(beforeSwap = {
                    runBlocking {
                        SqlDiaperRepository(db, clock, TestDispatchers(Dispatchers.Unconfined))
                            .upsert(Diaper(RecordId("during"), FixtureBabyId, t0, DiaperKind.WET))
                    }
                })

            assertEquals(RestoreResult.Failure(BackupError.DATA_CHANGED), service.restore(backup.path, password))

            assertNotNull(db.diaperQueries.selectById("during").executeAsOneOrNull())
            SqlDiaperRepository(db, clock, dispatchers()).delete(RecordId("during"))
            assertEquals(before, contentFingerprint())
            assertNull(service().lastSnapshotAt())
        }

    @Test
    fun restore_failedSwap_keepsPreviousUndoSnapshot() =
        runTest {
            seed()
            val backup = backupFile()
            assertEquals(RestoreResult.Success, service().restore(backup.path, password))
            val firstSnapshotAt = service().lastSnapshotAt()
            clock.advanceBy(1.hours)
            val service =
                service(beforeSwap = {
                    runBlocking {
                        SqlDiaperRepository(db, clock, TestDispatchers(Dispatchers.Unconfined))
                            .upsert(Diaper(RecordId("during"), FixtureBabyId, t0, DiaperKind.WET))
                    }
                })

            assertIs<RestoreResult.Failure>(service.restore(backup.path, password))
            assertEquals(firstSnapshotAt, service().lastSnapshotAt())
        }

    @Test
    fun restore_snapshotCannotBePromoted_offersNoStaleUndo() =
        runTest {
            seed()
            val backup = backupFile()
            assertEquals(RestoreResult.Success, service().restore(backup.path, password))
            assertNotNull(service().lastSnapshotAt())
            // Block promotion of the next snapshot: its target is now a non-empty directory.
            val target = File(temp.dirs.filesDir, "recovery/last-restore.lbsnap")
            target.delete()
            File(target, "blocker").apply { parentFile!!.mkdirs() }.writeText("x")

            assertEquals(RestoreResult.Success, service().restore(backup.path, password))

            // The older snapshot's time must not be advertised as "before this restore".
            assertNull(service().lastSnapshotAt())
            assertFalse(File(temp.dirs.filesDir, "recovery/pending-restore.lbsnap").exists())
        }

    @Test
    fun deleteExpiredSnapshot_removesSnapshotAfterSevenDays() =
        runTest {
            seed()
            val backup = backupFile()
            assertEquals(RestoreResult.Success, service().restore(backup.path, password))
            clock.advanceBy(6.days)
            service().deleteExpiredSnapshot()
            assertNotNull(service().lastSnapshotAt())
            clock.advanceBy(2.days)
            service().deleteExpiredSnapshot()
            assertNull(service().lastSnapshotAt())
            assertTrue(File(temp.dirs.filesDir, "recovery").list().orEmpty().isEmpty())
        }

    @Test
    fun restore_leavesFilesNotReferencedByReplacedRowsAlone() =
        runTest {
            seed()
            val backup = backupFile()
            // E.g. an attachment being encrypted concurrently, not yet in the database.
            val inFlight = File(File(temp.dirs.filesDir, "attachments"), "in-flight.bin.tmp").apply { writeText("x") }

            assertEquals(RestoreResult.Success, service().restore(backup.path, password))

            assertTrue(inFlight.exists())
            assertEquals(3, File(temp.dirs.filesDir, "attachments").listFiles()!!.size)
        }

    @Test
    fun restore_idThatIsNotPathSafe_failsAsCorrupt() =
        runTest {
            seed()
            db.babyQueries.insertRaw(
                io.github.smellouk.littlebloom.core.data.db
                    .Baby("../../evil", "x", "2026-01-01", null, null, 0, 0, null, null, null, 0),
            )
            val backup = backupFile()

            assertEquals(RestoreResult.Failure(BackupError.CORRUPT_FILE), service().restore(backup.path, password))
        }
}
