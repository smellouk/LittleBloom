package io.github.smellouk.littlebloom.core.platform

import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.platform.reminder.AndroidAlarmScheduler
import io.github.smellouk.littlebloom.core.platform.reminder.AndroidReminderHealthProvider
import io.github.smellouk.littlebloom.core.platform.reminder.AndroidReminderNotifier
import io.github.smellouk.littlebloom.core.platform.reminder.RunningTimerCard
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Android implementations of the platform ports. Needs `androidContext()` in the Koin app.
 * The receivers additionally `get()` a `ReminderActions` (bound by the domain/shared modules) and,
 * optionally, a `CrashReporter` (androidApp's flavorModule). A [RunningTimerCard] is optional too.
 *
 * The concrete Android types are bound too, for MainActivity: [AndroidNotificationPermissionRequester]
 * (attach the ActivityResult launcher) and [AndroidScreenSecurity] (apply FLAG_SECURE).
 */
public val androidPlatformModule: Module =
    module {
        single {
            val settings = get<SettingsRepository>()
            AndroidReminderNotifier(
                androidContext(),
                currentDesign = { settings.currentSettings.themeFor(it) },
                card = getOrNull(),
                showNamesOnLockScreen = { settings.currentSettings.showBabyNameOnLockScreen },
            )
        } bind ReminderNotifier::class
        single<AlarmScheduler> { AndroidAlarmScheduler(androidContext()) }
        single<ReminderHealthProvider> { AndroidReminderHealthProvider(androidContext(), get()) }
        single<ExternalActions> { AndroidExternalActions(androidContext()) }
        single { AndroidNotificationPermissionRequester(androidContext()) } bind NotificationPermissionRequester::class
        single { AndroidScreenSecurity() } bind ScreenSecurity::class
    }
