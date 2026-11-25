package io.github.smellouk.littlebloom.core.data.db

import app.cash.sqldelight.db.SqlDriver

internal const val DATABASE_NAME: String = "littlebloom.db"

/**
 * Opens the platform driver for [LittleBloomDatabase]: SQLCipher on Android, the system SQLite
 * with iOS Data Protection on iOS (ADR-0003, MVP update).
 */
public expect class DatabaseFactory {
    public fun createDriver(): SqlDriver
}

public fun createDatabase(driver: SqlDriver): LittleBloomDatabase = LittleBloomDatabase(driver)
