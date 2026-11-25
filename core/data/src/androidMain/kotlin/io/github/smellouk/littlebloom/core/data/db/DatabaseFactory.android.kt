package io.github.smellouk.littlebloom.core.data.db

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import io.github.smellouk.littlebloom.core.data.crypto.KeyAliases
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.crypto.toHex
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** SQLCipher-encrypted database with a random 256-bit raw key (SECURITY_MODEL §3). */
public actual class DatabaseFactory(
    private val context: Context,
    private val keyStore: MasterKeyStore,
) {
    public actual fun createDriver(): SqlDriver {
        System.loadLibrary("sqlcipher")
        val key = keyStore.getOrCreateKey(KeyAliases.DATABASE)
        // The x'<hex>' form makes SQLCipher use the bytes as the raw key (no passphrase KDF).
        val passphrase = "x'${key.toHex()}'".encodeToByteArray()
        key.fill(0)
        return AndroidSqliteDriver(
            schema = LittleBloomDatabase.Schema,
            context = context,
            name = DATABASE_NAME,
            factory = SupportOpenHelperFactory(passphrase),
        )
    }
}
