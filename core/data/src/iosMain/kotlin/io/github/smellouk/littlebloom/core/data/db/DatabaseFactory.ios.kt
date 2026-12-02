package io.github.smellouk.littlebloom.core.data.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.stringForQuery
import io.github.smellouk.littlebloom.core.data.crypto.KeyAliases
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.crypto.toHex
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.DataProtection

/** SQLCipher with a Keychain raw key; legacy plaintext databases are exported before opening. */
public actual class DatabaseFactory(
    private val directories: DataDirectories,
    private val keyStore: MasterKeyStore,
) {
    public actual fun createDriver(): SqlDriver {
        val dir = directories.filesDir + "/databases"
        DataProtection.protectDirectory(dir)
        val key = keyStore.getOrCreateKey(KeyAliases.DATABASE)
        val rawKey =
            try {
                "x'${key.toHex()}'"
            } finally {
                key.fill(0)
            }
        try {
            migrateDatabaseEncryption(IosDatabaseEncryptionStorage(dir, rawKey))
            val driver =
                NativeSqliteDriver(
                    schema = LittleBloomDatabase.Schema,
                    name = DATABASE_NAME,
                    onConfiguration = { config ->
                        config.copy(
                            extendedConfig = config.extendedConfig.copy(basePath = dir),
                            encryptionConfig = DatabaseConfiguration.Encryption(key = rawKey),
                            loggingConfig = silentDatabaseLogging,
                            lifecycleConfig =
                                DatabaseConfiguration.Lifecycle(
                                    onCreateConnection = { connection ->
                                        check(connection.stringForQuery("PRAGMA cipher_version").isNotEmpty()) {
                                            "SQLCipher unavailable"
                                        }
                                    },
                                ),
                        )
                    },
                )
            // Force initialization now: missing SQLCipher must fail closed even on a fresh install.
            driver.executeQuery(
                null,
                "PRAGMA cipher_version",
                { cursor ->
                    check(cursor.next().value && !cursor.getString(0).isNullOrEmpty()) { "SQLCipher unavailable" }
                    app.cash.sqldelight.db.QueryResult.Unit
                },
                0,
            )
            listOf("", "-wal", "-shm", "-journal").forEach { DataProtection.protectFile("$dir/$DATABASE_NAME$it") }
            return driver
        } catch (_: Exception) {
            // Never forward SQLiter exceptions: they can contain SQL and key material.
            error("Cannot open encrypted database")
        }
    }
}
