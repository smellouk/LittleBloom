package io.github.smellouk.littlebloom.core.platform

import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Kotlin-side iOS ports. AlarmScheduler, ReminderHealthProvider, NotificationPermissionRequester, ReminderNotifier
 * and CrashReporter come from Swift
 * (iosApp) and are bound separately at startup.
 */
public val iosPlatformModule: Module =
    module {
        single<ExternalActions> { IosExternalActions() }
    }
