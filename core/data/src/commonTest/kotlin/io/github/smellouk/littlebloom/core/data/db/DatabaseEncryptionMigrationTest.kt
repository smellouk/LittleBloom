package io.github.smellouk.littlebloom.core.data.db

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseEncryptionMigrationTest {
    @Test
    fun migrate_newInstall_doesNotExport() {
        val storage = Storage(exists = false)
        migrateDatabaseEncryption(storage)
        assertTrue(storage.calls.isEmpty())
    }

    @Test
    fun migrate_plaintext_verifiesBeforeReplacingAndErasing() {
        val storage = Storage()
        migrateDatabaseEncryption(storage)
        assertEquals(listOf("export", "replace", "verify", "cleanup"), storage.calls)
        assertFalse(storage.plaintext)
        assertFalse(storage.oldCopy)
    }

    @Test
    fun migrate_encrypted_verifiesBeforeCleaningInterruptedMigration() {
        val storage = Storage(plaintext = false, oldCopy = true)
        migrateDatabaseEncryption(storage)
        assertEquals(listOf("verify", "cleanup"), storage.calls)
    }

    @Test
    fun migrate_exportFailure_keepsOriginalAndRetriesExport() {
        val storage = Storage(failAt = "export")
        assertFailsWith<IllegalStateException> { migrateDatabaseEncryption(storage) }
        assertTrue(storage.plaintext)
        storage.failAt = null
        migrateDatabaseEncryption(storage)
        assertEquals(listOf("export", "export", "replace", "verify", "cleanup"), storage.calls)
    }

    @Test
    fun migrate_crashBeforeReplacement_retriesFromOriginal() {
        val storage = Storage(failAt = "replace")
        assertFailsWith<IllegalStateException> { migrateDatabaseEncryption(storage) }
        assertTrue(storage.plaintext)
        storage.failAt = null
        migrateDatabaseEncryption(storage)
        assertFalse(storage.plaintext)
        assertFalse(storage.oldCopy)
    }

    @Test
    fun migrate_crashAfterReplacement_verifiesAndErasesWithoutExportingAgain() {
        val storage = Storage(failAt = "verify")
        assertFailsWith<IllegalStateException> { migrateDatabaseEncryption(storage) }
        assertFalse(storage.plaintext)
        assertTrue(storage.oldCopy)
        storage.failAt = null
        migrateDatabaseEncryption(storage)
        assertEquals(listOf("export", "replace", "verify", "verify", "cleanup"), storage.calls)
    }

    @Test
    fun migrate_wrongKey_keepsFilesAndFailsClosed() {
        val storage = Storage(plaintext = false, oldCopy = true, failAt = "verify")
        assertFailsWith<IllegalStateException> { migrateDatabaseEncryption(storage) }
        assertEquals(listOf("verify"), storage.calls)
        assertTrue(storage.oldCopy)
    }

    @Test
    fun migrate_cleanupFailure_retriesCleanupWithoutExporting() {
        val storage = Storage(failAt = "cleanup")
        assertFailsWith<IllegalStateException> { migrateDatabaseEncryption(storage) }
        storage.failAt = null
        migrateDatabaseEncryption(storage)
        assertEquals(listOf("export", "replace", "verify", "cleanup", "verify", "cleanup"), storage.calls)
    }

    private class Storage(
        val exists: Boolean = true,
        var plaintext: Boolean = true,
        var oldCopy: Boolean = false,
        var failAt: String? = null,
    ) : DatabaseEncryptionStorage {
        val calls = mutableListOf<String>()

        override fun databaseExists(): Boolean = exists

        override fun isPlaintext(): Boolean = plaintext

        override fun exportAndVerify() = step("export")

        override fun replaceAtomically() {
            step("replace")
            oldCopy = true
            plaintext = false
        }

        override fun verifyEncrypted() = step("verify")

        override fun removeMigrationFiles() {
            step("cleanup")
            oldCopy = false
        }

        private fun step(name: String) {
            calls += name
            check(failAt != name)
        }
    }
}
