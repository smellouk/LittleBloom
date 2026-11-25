package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

/**
 * Asks the OS for permission to post notifications (onboarding step 5, SCREENS.md §2).
 *
 * TODO(integration): move to core:domain/platform once the port exists there and drop this copy.
 */
interface NotificationPermissionRequester {
    /** Shows the system prompt if the user hasn't decided yet. Returns whether alerts are allowed. */
    suspend fun request(): Boolean
}

/**
 * iOS entry point for the DI graph. Swift implements the iOS-only ports (AlarmKit, notifications,
 * Crashlytics) and passes them in here once at app start, before the first Compose frame.
 *
 * Swift: `KoinIos.shared.start(alarmScheduler:reminderHealthProvider:crashReporter:...)`.
 */
object KoinIos {
    private var started = false

    fun start(
        alarmScheduler: AlarmScheduler,
        reminderHealthProvider: ReminderHealthProvider,
        crashReporter: CrashReporter,
        notificationPermissionRequester: NotificationPermissionRequester,
        buildInfo: BuildInfo,
    ) {
        // SwiftUI may re-create the App struct; starting Koin twice throws.
        if (started || KoinPlatform.getKoinOrNull() != null) return
        started = true
        initKoin(
            platformModules = listOf(
                module {
                    single<AlarmScheduler> { alarmScheduler }
                    single<ReminderHealthProvider> { reminderHealthProvider }
                    single<CrashReporter> { crashReporter }
                    single<NotificationPermissionRequester> { notificationPermissionRequester }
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
