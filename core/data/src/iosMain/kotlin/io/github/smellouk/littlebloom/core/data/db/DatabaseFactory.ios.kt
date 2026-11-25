package io.github.smellouk.littlebloom.core.data.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.DataProtection

/**
 * MVP: system SQLite, file protected by `NSFileProtectionCompleteUntilFirstUserAuthentication`
 * and excluded from backup (ADR-0003 update). SQLCipher on iOS is a follow-up spike.
 */
public actual class DatabaseFactory(
    private val directories: DataDirectories,
) {
    public actual fun createDriver(): SqlDriver {
        val dir = directories.filesDir + "/databases"
        // Files created inside inherit the directory's protection class.
        DataProtection.protectDirectory(dir)
        val driver =
            NativeSqliteDriver(
                schema = LittleBloomDatabase.Schema,
                name = DATABASE_NAME,
                onConfiguration = { config ->
                    config.copy(extendedConfig = config.extendedConfig.copy(basePath = dir))
                },
            )
        listOf("", "-wal", "-shm", "-journal").forEach { DataProtection.protectFile("$dir/$DATABASE_NAME$it") }
        return driver
    }
}
