package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.domain.platform.UpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.platform.iosPlatformModule
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

/**
 * iOS entry point for the DI graph. Swift implements the iOS-only ports (AlarmKit, notifications,
 * Crashlytics) and passes them in here once at app start, before the first Compose frame.
 *
 * Swift: `KoinIos.shared.start(alarmBackend:reminderHealthProvider:...)`.
 */
object KoinIos {
    private var started = false

    fun start(
        alarmBackend: IosAlarmBackend,
        reminderHealthProvider: ReminderHealthProvider,
        crashReporter: CrashReporter,
        notificationPermissionRequester: NotificationPermissionRequester,
        screenSecurity: ScreenSecurity,
        buildInfo: BuildInfo,
    ) {
        // SwiftUI may re-create the App struct; starting Koin twice throws.
        if (started || KoinPlatform.getKoinOrNull() != null) return
        started = true
        io.github.smellouk.littlebloom.core.platform.PendingAppIntent
            .updateDeviceLocked(false)
        initKoin(
            platformModules =
                listOf(
                    iosPlatformModule,
                    module {
                        single { IosAlarmSchedulers(alarmBackend) }
                        single<AlarmScheduler> { get<IosAlarmSchedulers>() }
                        single<UpcomingAlarmScheduler> { get<IosAlarmSchedulers>() }
                        single<ReminderHealthProvider> { reminderHealthProvider }
                        single<CrashReporter> { crashReporter }
                        single<NotificationPermissionRequester> { notificationPermissionRequester }
                        single<ScreenSecurity> { screenSecurity }
                        single<BuildInfo> { buildInfo }
                    },
                ),
        )
    }

    /** Builds [BuildInfo] for iOS so Swift doesn't have to repeat the defaults. */
    fun buildInfo(
        versionName: String,
        versionCode: Int,
        isDebug: Boolean,
        hasCrashReporting: Boolean,
    ): BuildInfo =
        BuildInfo(
            versionName = versionName,
            versionCode = versionCode,
            flavor = "ios",
            hasCrashReporting = hasCrashReporting,
            isDebug = isDebug,
            platform = BuildInfo.Platform.IOS,
        )
}
