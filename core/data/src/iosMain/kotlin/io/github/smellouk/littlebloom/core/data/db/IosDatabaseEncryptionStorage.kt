package io.github.smellouk.littlebloom.core.data.db

import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.DatabaseConnection
import co.touchlab.sqliter.JournalMode
import co.touchlab.sqliter.NO_VERSION_CHECK
import co.touchlab.sqliter.createDatabaseManager
import co.touchlab.sqliter.interop.Logger
import co.touchlab.sqliter.longForQuery
import co.touchlab.sqliter.stringForQuery
import co.touchlab.sqliter.withStatement
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSFileManager
import platform.posix.O_RDONLY
import platform.posix.O_WRONLY
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.close
import platform.posix.fsync
import platform.posix.link
import platform.posix.lseek
import platform.posix.open
import platform.posix.read
import platform.posix.rename
import platform.posix.unlink
import platform.posix.write

/** Runs before SQLDelight opens any connections. Export preserves the existing schema version. */
@OptIn(ExperimentalForeignApi::class)
internal class IosDatabaseEncryptionStorage(
    private val directory: String,
    private val rawKey: String,
) : DatabaseEncryptionStorage {
    private val database = "$directory/$DATABASE_NAME"
    private val exported = "$database.encrypted"
    private val plaintext = "$database.plaintext"
    private val fm = NSFileManager.defaultManager

    override fun databaseExists(): Boolean = fm.fileExistsAtPath(database)

    override fun isPlaintext(): Boolean {
        val descriptor = open(database, O_RDONLY)
        check(descriptor >= 0) { "Cannot inspect database" }
        try {
            val header = ByteArray(16)
            val count = header.usePinned { read(descriptor, it.addressOf(0), 16u) }
            return count == 16L && header.contentEquals("SQLite format 3\u0000".encodeToByteArray())
        } finally {
            close(descriptor)
        }
    }

    override fun exportAndVerify() {
        // A crash before replacement leaves the source authoritative. Remove only scratch files;
        // .plaintext may be a hard link to the source, so it must NOT be overwritten here.
        removeFamily(exported)
        remove(plaintext)
        val source = connection(DATABASE_NAME, null)
        try {
            check(source.stringForQuery("PRAGMA cipher_version").isNotEmpty()) { "SQLCipher unavailable" }
            // Opening in DELETE mode recovers/checkpoints any legacy WAL before file replacement.
            check(source.stringForQuery("PRAGMA journal_mode") == "delete") { "Database is busy" }
            source.rawExecSql("PRAGMA temp_store = MEMORY")
            val version = source.longForQuery("PRAGMA user_version")
            source.withStatement("ATTACH DATABASE ? AS encrypted KEY ?") {
                bindString(1, exported)
                bindString(2, rawKey)
                execute()
            }
            try {
                source.stringForQuery("SELECT sqlcipher_export('encrypted')")
                source.rawExecSql("PRAGMA encrypted.user_version = $version")
                check(
                    source.stringForQuery("PRAGMA encrypted.integrity_check") == "ok",
                ) { "Encrypted export is invalid" }
                val tables = mutableListOf<String>()
                source.withStatement(
                    "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'",
                ) {
                    val cursor = query()
                    while (cursor.next()) tables += cursor.getString(0)
                }
                tables.forEach { table ->
                    val quoted = "\"${table.replace("\"", "\"\"")}\""
                    check(
                        source.longForQuery("SELECT count(*) FROM main.$quoted") ==
                            source.longForQuery("SELECT count(*) FROM encrypted.$quoted"),
                    ) { "Encrypted export row count mismatch" }
                }
            } finally {
                source.rawExecSql("DETACH DATABASE encrypted")
            }
        } finally {
            source.close()
        }
        verify(EXPORT_NAME)
        sync(exported)
    }

    override fun replaceAtomically() {
        // Keep the old inode for erasure only after the encrypted file is durable and verified.
        check(link(database, plaintext) == 0) { "Cannot retain migration source" }
        sync(directory)
        check(rename(exported, database) == 0) { "Cannot replace database" }
        sync(directory)
    }

    override fun verifyEncrypted() {
        check(!isPlaintext()) { "Database is not encrypted" }
        verify(DATABASE_NAME)
    }

    override fun removeMigrationFiles() {
        // No live connection can refer to these legacy sidecars after the DELETE-mode export.
        listOf("-wal", "-shm", "-journal").forEach { eraseAndRemove(database + it) }
        eraseAndRemove(plaintext)
        removeFamily(exported)
        sync(directory)
    }

    private fun verify(name: String) {
        val encrypted = connection(name, rawKey)
        try {
            check(encrypted.stringForQuery("PRAGMA cipher_version").isNotEmpty()) { "SQLCipher unavailable" }
            check(encrypted.stringForQuery("PRAGMA integrity_check") == "ok") { "Encrypted database is invalid" }
            encrypted.withStatement("PRAGMA cipher_integrity_check") {
                check(!query().next()) { "Encrypted database authentication failed" }
            }
        } finally {
            encrypted.close()
        }
    }

    private fun connection(name: String, key: String?): DatabaseConnection =
        createDatabaseManager(
            DatabaseConfiguration(
                name = name,
                version = NO_VERSION_CHECK,
                create = {},
                journalMode = JournalMode.DELETE,
                extendedConfig = DatabaseConfiguration.Extended(basePath = directory),
                encryptionConfig = DatabaseConfiguration.Encryption(key = key),
                loggingConfig = silentDatabaseLogging,
            ),
        ).createSingleThreadedConnection()

    private fun removeFamily(path: String) {
        listOf("", "-wal", "-shm", "-journal").forEach { remove(path + it) }
    }

    private fun remove(path: String) {
        if (fm.fileExistsAtPath(path)) check(unlink(path) == 0) { "Cannot remove migration file" }
    }

    private fun eraseAndRemove(path: String) {
        if (!fm.fileExistsAtPath(path)) return
        val descriptor = open(path, O_WRONLY)
        check(descriptor >= 0) { "Cannot erase migration file" }
        try {
            val size = lseek(descriptor, 0, SEEK_END)
            check(size >= 0 && lseek(descriptor, 0, SEEK_SET) == 0L) { "Cannot inspect migration file" }
            val zeros = ByteArray(64 * 1024)
            var remaining = size.toULong()
            zeros.usePinned { buffer ->
                while (remaining > 0uL) {
                    val count = minOf(remaining, zeros.size.toULong())
                    val written = write(descriptor, buffer.addressOf(0), count)
                    check(written > 0) { "Cannot erase migration file" }
                    remaining -= written.toULong()
                }
            }
            check(fsync(descriptor) == 0) { "Cannot sync migration file" }
        } finally {
            close(descriptor)
        }
        remove(path)
    }

    private fun sync(path: String) {
        val descriptor = open(path, O_RDONLY)
        check(descriptor >= 0) { "Cannot open migration file for sync" }
        try {
            check(fsync(descriptor) == 0) { "Cannot sync database migration" }
        } finally {
            close(descriptor)
        }
    }

    private companion object {
        const val EXPORT_NAME = "$DATABASE_NAME.encrypted"
    }
}

// SQLiter's default logger and exceptions may include SQL text (including the key).
internal val silentDatabaseLogging: DatabaseConfiguration.Logging =
    DatabaseConfiguration.Logging(
        logger =
            object : Logger {
                override val vActive: Boolean = false
                override val eActive: Boolean = false

                override fun trace(message: String) = Unit

                override fun vWrite(message: String) = Unit

                override fun eWrite(message: String, exception: Throwable?) = Unit
            },
    )
