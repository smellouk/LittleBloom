package io.github.smellouk.littlebloom.core.data.db

import app.cash.sqldelight.db.SqlDriver

internal const val DATABASE_NAME: String = "littlebloom.db"

/**
 * Opens the SQLCipher platform driver for [LittleBloomDatabase] (ADR-0003).
 */
public expect class DatabaseFactory {
    public fun createDriver(): SqlDriver
}

public fun createDatabase(driver: SqlDriver): LittleBloomDatabase = LittleBloomDatabase(driver)
