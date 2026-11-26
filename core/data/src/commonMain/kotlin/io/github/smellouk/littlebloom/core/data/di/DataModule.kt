package io.github.smellouk.littlebloom.core.data.di

import app.cash.sqldelight.db.SqlDriver
import io.github.smellouk.littlebloom.core.data.backup.BackupServiceImpl
import io.github.smellouk.littlebloom.core.data.backup.RestoreRecovery
import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.db.DatabaseFactory
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.export.ExportServiceImpl
import io.github.smellouk.littlebloom.core.data.maintenance.DataPurger
import io.github.smellouk.littlebloom.core.data.maintenance.DataWiperImpl
import io.github.smellouk.littlebloom.core.data.maintenance.SqlDataPurger
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.repository.EncryptedAttachmentStore
import io.github.smellouk.littlebloom.core.data.repository.SqlBabyRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlDiaperRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlFeedingRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlLegalConsentRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlMeasurementRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlObservationRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlReminderRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlSleepRepository
import io.github.smellouk.littlebloom.core.data.settings.SettingsRepositoryImpl
import io.github.smellouk.littlebloom.core.domain.backup.BackupService
import io.github.smellouk.littlebloom.core.domain.backup.ExportService
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.DataWiper
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.LegalConsentRepository
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.domain.repository.ObservationRepository
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module

/**
 * Platform bindings: [SqlDriver] (via [DatabaseFactory]), `MasterKeyStore`, `DataDirectories`
 * and `com.russhwolf.settings.Settings`. Android requires `androidContext()`.
 */
public expect fun platformDataModule(): Module

/**
 * Everything in core:data. Includes [platformDataModule]. The app graph must also provide
 * `kotlin.time.Clock`, `TimeZoneProvider`, `DispatcherProvider`, `BuildInfo` and
 * `ReportStringsProvider` (localized export labels).
 */
public val dataModule: Module =
    module {
        includes(platformDataModule())

        single { LittleBloomDatabase(get<SqlDriver>()) }
        single { AttachmentCipher(get()) }
        single { AttachmentFiles(get()) }

        single<BabyRepository> { SqlBabyRepository(get(), get(), get(), get()) }
        single<FeedingRepository> { SqlFeedingRepository(get(), get(), get()) }
        single<DiaperRepository> { SqlDiaperRepository(get(), get(), get()) }
        single<SleepRepository> { SqlSleepRepository(get(), get(), get()) }
        single<MeasurementRepository> { SqlMeasurementRepository(get(), get(), get()) }
        single<ObservationRepository> { SqlObservationRepository(get(), get(), get(), get()) }
        single<AttachmentStore> { EncryptedAttachmentStore(get(), get(), get(), get(), get(), get()) }
        single<ReminderRepository> { SqlReminderRepository(get(), get(), get()) }
        single<LegalConsentRepository> { SqlLegalConsentRepository(get(), get(), get()) }
        single { SettingsRepositoryImpl(get(), get()) } bind SettingsRepository::class

        single {
            BackupServiceImpl(
                db = get(),
                cipher = get(),
                files = get(),
                dirs = get(),
                keyStore = get(),
                clock = get(),
                timeZone = get(),
                dispatchers = get(),
                appVersion = get<BuildInfo>().versionName,
            )
        } binds arrayOf(BackupService::class, RestoreRecovery::class)
        single<ExportService> { ExportServiceImpl(get(), get(), get(), get(), get(), get()) }
        single<DataPurger> { SqlDataPurger(get(), get(), get(), get()) }
        single<DataWiper> { DataWiperImpl(get(), get(), get(), get()) }
    }
