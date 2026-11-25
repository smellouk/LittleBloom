package io.github.smellouk.littlebloom.core.data.di

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import io.github.smellouk.littlebloom.core.data.crypto.AndroidKeystoreMasterKeyStore
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.db.DatabaseFactory
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

public actual fun platformDataModule(): Module =
    module {
        single<MasterKeyStore> { AndroidKeystoreMasterKeyStore(androidContext()) }
        single { DatabaseFactory(androidContext(), get()) }
        single<SqlDriver> { get<DatabaseFactory>().createDriver() }
        single {
            val context = androidContext()
            DataDirectories(filesDir = context.filesDir.path, cacheDir = context.cacheDir.path)
        }
        single<Settings> {
            SharedPreferencesSettings(
                androidContext().getSharedPreferences("littlebloom_settings", Context.MODE_PRIVATE),
            )
        }
    }
