package io.github.smellouk.littlebloom.di

import co.touchlab.kermit.Logger
import io.github.smellouk.littlebloom.core.data.backup.RestoreRecovery
import io.github.smellouk.littlebloom.core.data.maintenance.DataPurger
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderCoordinator
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/**
 * One-time work after DI starts: crash-reporting consent, reminder coordinator, cache/snapshot
 * cleanup and purge of old soft-deleted rows. Called from the Android Application and iOS AppDelegate.
 */
object AppStartup {
    private var started = false

    fun run() {
        if (started) return
        started = true
        val koin = KoinPlatform.getKoin()
        val scope = koin.get<CoroutineScope>(AppScope)
        val crashReporter = koin.get<CrashReporter>()
        // Synchronously, before any UI: creating TempFiles deletes plaintext imports left by a
        // previous process (see CacheTempFiles); doing it later could delete a file just picked.
        koin.get<TempFiles>()

        scope.launch {
            koin
                .get<SettingsRepository>()
                .observeSettings()
                .map { it.crashReportingEnabled }
                .distinctUntilChanged()
                .collect { crashReporter.setEnabled(it) }
        }
        scope.launch {
            koin
                .get<SettingsRepository>()
                .observeSettings()
                .map { it.showBabyNameOnLockScreen }
                .distinctUntilChanged()
                .collect { koin.get<ReminderNotifier>().refreshLockScreenPrivacy() }
        }
        koin.get<ReminderCoordinator>().start()
        koin.get<RunningFeedingNotificationSync>().start()
        scope.launch {
            runCatching {
                // First and on its own: plaintext exports and decrypted attachments of a
                // previous process must never outlive a restart.
                koin.get<AttachmentStore>().clearCache()
            }.onFailure {
                Logger.w { "Startup cache cleanup failed: ${it::class.simpleName}" }
                crashReporter.recordNonFatal(it)
            }
            runCatching {
                koin.get<RestoreRecovery>().deleteExpiredSnapshot()
                koin.get<DataPurger>().purgeDeleted()
            }.onFailure {
                Logger.w { "Startup maintenance failed: ${it::class.simpleName}" }
                crashReporter.recordNonFatal(it)
            }
        }
    }
}
