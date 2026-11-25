package io.github.smellouk.littlebloom.di

import co.touchlab.kermit.Logger
import io.github.smellouk.littlebloom.core.data.backup.RestoreRecovery
import io.github.smellouk.littlebloom.core.data.maintenance.DataPurger
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderCoordinator
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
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

        scope.launch {
            koin
                .get<SettingsRepository>()
                .observeSettings()
                .map { it.crashReportingEnabled }
                .distinctUntilChanged()
                .collect { crashReporter.setEnabled(it) }
        }
        koin.get<ReminderCoordinator>().start()
        scope.launch {
            runCatching {
                // First and on its own: plaintext leftovers (imports, recordings, exports,
                // decrypted attachments) of a previous process must never outlive a restart.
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
