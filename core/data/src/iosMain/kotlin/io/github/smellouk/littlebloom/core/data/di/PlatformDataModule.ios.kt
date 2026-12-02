package io.github.smellouk.littlebloom.core.data.di

import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import io.github.smellouk.littlebloom.core.data.crypto.KeychainMasterKeyStore
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.db.DatabaseFactory
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.DataProtection
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

public actual fun platformDataModule(): Module =
    module {
        single<MasterKeyStore> { KeychainMasterKeyStore() }
        single<DataDirectories> { DataProtection.defaultDirectories() }
        single { DatabaseFactory(get(), get()) }
        single<SqlDriver> { get<DatabaseFactory>().createDriver() }
        single<Settings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
    }
