package io.github.smellouk.littlebloom.core.platform

import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.model.BreastSide
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Instant

/**
 * Kotlin-side iOS ports. AlarmScheduler, ReminderHealthProvider, NotificationPermissionRequester
 * and CrashReporter come from Swift (iosApp) and are bound separately at startup.
 */
public val iosPlatformModule: Module =
    module {
        single<ExternalActions> { IosExternalActions() }
        single<ReminderNotifier> { IosReminderNotifier }
    }

/**
 * iOS shows no notification for a running timer in the MVP (SCREENS.md §3; Time-Sensitive is
 * reserved for reminders, Live Activity is future scope), and reminder alerts are scheduled by Swift.
 */
internal object IosReminderNotifier : ReminderNotifier {
    override fun showReminder(suggestedSide: BreastSide?): Unit = Unit

    override fun cancelReminder(): Unit = Unit

    override fun showRunningFeeding(startedAt: Instant, side: BreastSide?): Unit = Unit

    override fun hideRunningFeeding(): Unit = Unit
}
