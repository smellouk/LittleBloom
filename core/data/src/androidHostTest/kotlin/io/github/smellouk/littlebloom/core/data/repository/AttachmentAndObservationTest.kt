package io.github.smellouk.littlebloom.core.data.repository

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.data.InMemoryMasterKeyStore
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.maintenance.SqlDataPurger
import io.github.smellouk.littlebloom.core.data.randomBytes
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.File
import java.security.MessageDigest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class AttachmentAndObservationTest {
    private val temp = TempDirs()
    private val db = inMemoryDatabase()
    private val clock = TestClock()
    private val cipher = AttachmentCipher(InMemoryMasterKeyStore())
    private val files = AttachmentFiles(temp.dirs)
    private val t0 = Instant.parse("2026-01-15T08:00:00Z")

    @AfterTest
    fun tearDown() = temp.close()

    private fun TestScope.store() =
        EncryptedAttachmentStore(
            db,
            cipher,
            files,
            temp.dirs,
            clock,
            TestDispatchers(UnconfinedTestDispatcher(testScheduler)),
        )

    private fun TestScope.observations() =
        SqlObservationRepository(db, files, clock, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))

    private fun observation(
        id: String,
        at: Instant,
    ) = Observation(RecordId(id), FixtureBabyId, at, ObservationCategory.NOISY_BREATHING, "stridor while feeding")

    private fun encryptedFiles(): List<File> = File(temp.dirs.filesDir, "attachments").listFiles().orEmpty().toList()

    @Test
    fun addThenDecrypt_multiChunkVideo_roundTripsAndDeletesSource() =
        runTest {
            val store = store()
            observations().upsert(observation("o1", t0))
            // Three full 64 KiB chunks plus a partial one.
            val content = randomBytes(3 * 64 * 1024 + 1234)
            val source = temp.file("video.mp4", content)

            val attachment = store.add(RecordId("o1"), AttachmentKind.VIDEO, "video/mp4", source.path)

            assertFalse(source.exists())
            assertEquals(content.size.toLong(), attachment.sizeBytes)
            val encrypted = encryptedFiles().single()
            assertEquals("${attachment.id.value}.bin", encrypted.name)
            val row = db.attachmentQueries.selectById(attachment.id.value).executeAsOne()
            assertEquals(sha256Hex(content), row.sha256)

            val plainPath = store.decryptToCache(attachment)
            assertTrue(plainPath.endsWith(".mp4"))
            assertContentEquals(content, File(plainPath).readBytes())

            store.clearCache()
            assertFalse(File(plainPath).exists())
        }

    @Test
    fun addThenDecrypt_exactChunkMultipleAndEmptyFile_roundTrip() =
        runTest {
            val store = store()
            observations().upsert(observation("o1", t0))
            listOf(64 * 1024 * 2, 0, 1).forEach { size ->
                val content = randomBytes(size)
                val attachment =
                    store.add(RecordId("o1"), AttachmentKind.PHOTO, "image/jpeg", temp.file("p$size", content).path)
                assertContentEquals(content, File(store.decryptToCache(attachment)).readBytes())
            }
        }

    @Test
    fun encryptedFile_doesNotContainPlaintextAndTamperingIsDetected() =
        runTest {
            val store = store()
            observations().upsert(observation("o1", t0))
            val content = ByteArray(100_000) { 'A'.code.toByte() }
            val attachment = store.add(RecordId("o1"), AttachmentKind.AUDIO, "audio/mp4", temp.file("a", content).path)
            val file = encryptedFiles().single()
            val bytes = file.readBytes()
            assertFalse(String(bytes, Charsets.ISO_8859_1).contains("AAAAAAAAAAAAAAAA"))

            val original = bytes.copyOf()
            bytes[bytes.size / 2] = (bytes[bytes.size / 2].toInt() xor 1).toByte()
            file.writeBytes(bytes)
            assertFailsWith<Exception> { store.decryptToCache(attachment) }

            // Truncation at a chunk boundary is detected too.
            file.writeBytes(original.copyOf(original.size - 100_000 % (64 * 1024) - 16))
            assertFailsWith<Exception> { store.decryptToCache(attachment) }
        }

    @Test
    fun sameContentTwice_producesDifferentCiphertexts() =
        runTest {
            val store = store()
            observations().upsert(observation("o1", t0))
            val content = randomBytes(1000)
            store.add(RecordId("o1"), AttachmentKind.PHOTO, "image/png", temp.file("1", content).path)
            store.add(RecordId("o1"), AttachmentKind.PHOTO, "image/png", temp.file("2", content).path)
            val (a, b) = encryptedFiles().map { it.readBytes() }
            assertNotEquals(a.toList(), b.toList())
        }

    @Test
    fun observeAll_populatesAttachmentsAndUpdatesOnAddAndRemove() =
        runTest {
            val store = store()
            val repo = observations()
            repo.upsert(observation("o1", t0))
            repo.upsert(observation("o2", t0 + 1.hours))
            repo.observeAll(FixtureBabyId).test {
                assertEquals(listOf("o2" to 0, "o1" to 0), awaitItem().map { it.id.value to it.attachments.size })
                val added =
                    store.add(
                        RecordId("o1"),
                        AttachmentKind.PHOTO,
                        "image/jpeg",
                        temp.file("x", randomBytes(10)).path,
                    )
                assertEquals(listOf("o2" to 0, "o1" to 1), awaitItem().map { it.id.value to it.attachments.size })
                store.remove(added.id)
                assertEquals(listOf("o2" to 0, "o1" to 0), awaitItem().map { it.id.value to it.attachments.size })
            }
            assertTrue(encryptedFiles().isEmpty())
        }

    @Test
    fun add_sourceCannotBeDeleted_keepsCommittedAttachmentReadable() =
        runTest {
            val store = store()
            observations().upsert(observation("o1", t0))
            val dir = File(temp.root, "readonly").apply { mkdirs() }
            val content = randomBytes(1000)
            val source = File(dir, "photo.jpg").apply { writeBytes(content) }
            dir.setWritable(false)
            try {
                val attachment = store.add(RecordId("o1"), AttachmentKind.PHOTO, "image/jpeg", source.path)
                assertContentEquals(content, File(store.decryptToCache(attachment)).readBytes())
            } finally {
                dir.setWritable(true)
            }
        }

    @Test
    fun observeRecent_limitsNewestFirst() =
        runTest {
            val repo = observations()
            (0 until 5).forEach { repo.upsert(observation("o$it", t0 + it.hours)) }
            repo.observeRecent(FixtureBabyId, 2).test {
                assertEquals(listOf("o4", "o3"), awaitItem().map { it.id.value })
            }
        }

    @Test
    fun deleteObservation_softDeletesItAndItsAttachmentsAndDeletesFiles() =
        runTest {
            val store = store()
            val repo = observations()
            repo.upsert(observation("o1", t0))
            val attachment =
                store.add(
                    RecordId("o1"),
                    AttachmentKind.PHOTO,
                    "image/jpeg",
                    temp.file("x", randomBytes(10)).path,
                )
            assertEquals(listOf(attachment), repo.get(RecordId("o1"))?.attachments)

            val decrypted = File(store.decryptToCache(attachment))

            repo.delete(RecordId("o1"))

            assertFalse(decrypted.exists())
            assertEquals(null, repo.get(RecordId("o1")))
            assertTrue(encryptedFiles().isEmpty())
            assertEquals(null, db.attachmentQueries.selectById(attachment.id.value).executeAsOneOrNull())
            repo.observeAll(FixtureBabyId).test { assertEquals(emptyList(), awaitItem()) }
        }

    @Test
    fun deleteWithUndo_persistsDeleteButKeepsFiles_andUndoBringsEverythingBack() =
        runTest {
            val store = store()
            val repo = observations()
            repo.upsert(observation("o1", t0))
            val removedEarlier =
                store.add(RecordId("o1"), AttachmentKind.PHOTO, "image/jpeg", temp.file("a", randomBytes(10)).path)
            store.remove(removedEarlier.id)
            clock.advanceBy(1.hours)
            val content = randomBytes(10)
            val photo = store.add(RecordId("o1"), AttachmentKind.PHOTO, "image/jpeg", temp.file("b", content).path)
            val decrypted = File(store.decryptToCache(photo))

            repo.deleteWithUndo(RecordId("o1"))

            // Persisted right away (a new repository instance = after process death).
            assertEquals(null, observations().get(RecordId("o1")))
            assertFalse(decrypted.exists())
            assertEquals(1, encryptedFiles().size)

            repo.undoDelete(RecordId("o1"))

            assertEquals(listOf(photo), repo.get(RecordId("o1"))?.attachments)
            assertContentEquals(content, File(store.decryptToCache(photo)).readBytes())
            // Finishing a delete that was undone must not touch the restored files.
            repo.finishDelete(RecordId("o1"))
            assertEquals(1, encryptedFiles().size)
        }

    @Test
    fun deleteWithUndo_thenFinishDelete_removesFiles() =
        runTest {
            val store = store()
            val repo = observations()
            repo.upsert(observation("o1", t0))
            store.add(RecordId("o1"), AttachmentKind.VIDEO, "video/mp4", temp.file("v", randomBytes(10)).path)

            repo.deleteWithUndo(RecordId("o1"))
            repo.finishDelete(RecordId("o1"))

            assertTrue(encryptedFiles().isEmpty())
            assertEquals(null, repo.get(RecordId("o1")))
        }

    @Test
    fun deleteWithUndo_processDiesInUndoWindow_nextPurgeRemovesFiles() =
        runTest {
            val store = store()
            val repo = observations()
            repo.upsert(observation("o1", t0))
            store.add(RecordId("o1"), AttachmentKind.AUDIO, "audio/mp4", temp.file("r", randomBytes(10)).path)
            repo.deleteWithUndo(RecordId("o1"))

            SqlDataPurger(db, files, clock, TestDispatchers(UnconfinedTestDispatcher(testScheduler))).purgeDeleted()

            assertTrue(encryptedFiles().isEmpty())
            assertEquals(null, repo.get(RecordId("o1")))
        }

    private fun sha256Hex(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
