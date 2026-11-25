package io.github.smellouk.littlebloom.core.data.maintenance

import com.russhwolf.settings.MapSettings
import io.github.smellouk.littlebloom.core.data.InMemoryMasterKeyStore
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.repository.EncryptedAttachmentStore
import io.github.smellouk.littlebloom.core.data.settings.SettingsRepositoryImpl
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** CLAUDE.md rule 4: no plaintext health data may outlive app start or "Delete all data". */
class PlaintextCacheCleanupTest {
    private val temp = TempDirs()
    private val db = inMemoryDatabase()

    @AfterTest
    fun tearDown() = temp.close()

    private fun TestScope.dispatchers() = TestDispatchers(UnconfinedTestDispatcher(testScheduler))

    /** Leftovers of a process that died mid-flow, one per plaintext cache directory. */
    private fun plaintextLeftovers(): List<File> =
        listOf("import/recording.m4a", "import/picked.lbbackup", "export/report.pdf", "attachments-plain/photo.jpg")
            .map { File(temp.dirs.cacheDir, it).apply { parentFile!!.mkdirs() }.apply { writeText("plain") } }

    @Test
    fun clearCache_onAppStart_deletesExportsAndDecryptedFiles() =
        runTest {
            // Imports are emptied synchronously by TempFiles at startup, not by this async cleanup.
            val leftovers = plaintextLeftovers().filterNot { it.parentFile!!.name == "import" }
            val store =
                EncryptedAttachmentStore(
                    db,
                    AttachmentCipher(InMemoryMasterKeyStore()),
                    AttachmentFiles(temp.dirs),
                    temp.dirs,
                    TestClock(),
                    dispatchers(),
                )

            store.clearCache()

            leftovers.forEach { assertFalse(it.exists(), it.path) }
        }

    @Test
    fun wipeAll_deletesImportsExportsAndDecryptedFiles() =
        runTest {
            val leftovers = plaintextLeftovers()
            val encrypted = File(temp.dirs.filesDir, "attachments/a.bin").apply { parentFile!!.mkdirs() }
            encrypted.writeText("x")
            val settings = SettingsRepositoryImpl(MapSettings(), dispatchers())

            DataWiperImpl(db, settings, temp.dirs, dispatchers()).wipeAll()

            leftovers.forEach { assertFalse(it.exists(), it.path) }
            assertFalse(encrypted.exists())
            assertTrue(File(temp.dirs.cacheDir).listFiles().orEmpty().isEmpty())
        }
}
