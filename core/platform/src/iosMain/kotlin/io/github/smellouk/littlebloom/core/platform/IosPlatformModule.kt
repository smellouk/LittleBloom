package io.github.smellouk.littlebloom.core.platform

import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Kotlin-side iOS ports. AlarmScheduler, ReminderHealthProvider, NotificationPermissionRequester
 * and CrashReporter come from Swift (iosApp) and are bound separately at startup.
 */
public val iosPlatformModule: Module =
    module {
        single<ExternalActions> { IosExternalActions() }
        single<ReminderNotifier> { IosReminderNotifier }
    }

/** Swift presents reminder alerts and mirrors ongoing sessions with ActivityKit. */
internal object IosReminderNotifier : ReminderNotifier {
    override fun showReminder(babyId: RecordId, babyName: String, suggestedSide: BreastSide?): Unit = Unit

    override fun cancelReminder(babyId: RecordId): Unit = Unit

    override fun showRunningFeeding(timer: RunningFeedingTimer, babyName: String?): Unit = Unit

    override fun hideRunningFeeding(babyId: RecordId): Unit = Unit
}
