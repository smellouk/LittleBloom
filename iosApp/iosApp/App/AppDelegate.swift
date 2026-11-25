@preconcurrency import Shared
import UIKit
import UserNotifications

/// Wires the Swift implementations of the Kotlin ports into Koin before the first Compose frame.
final class AppDelegate: NSObject, UIApplicationDelegate {
    private let healthProvider = IosReminderHealthProvider()
    private var systemTimeObserver: SystemTimeObserver?

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // Firebase must be configured before anything can record a crash.
        let crashReporting = CrashReporting.makeReporter()

        // The delegate must be set before launch finishes to receive the action that launched us.
        ReminderNotifications.registerCategories()
        UNUserNotificationCenter.current().delegate = ReminderNotificationDelegate.shared

        let koin = KoinIos.shared
        koin.start(
            alarmScheduler: ReminderAlarmScheduler(),
            reminderHealthProvider: healthProvider,
            crashReporter: crashReporting.reporter,
            notificationPermissionRequester: IosNotificationPermissionRequester(healthProvider: healthProvider),
            buildInfo: koin.buildInfo(
                versionName: Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "",
                versionCode: Int32(Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "") ?? 0,
                isDebug: Self.isDebug,
                hasCrashReporting: crashReporting.isAvailable
            )
        )
        AppStartup.shared.run()

        let healthProvider = self.healthProvider
        systemTimeObserver = SystemTimeObserver {
            IosReminderBridge.shared.reconcile()
            healthProvider.refresh()
        }
        return true
    }

    /// Foreground (and launch): recompute alarms and re-check permissions (REMINDERS.md §4).
    func appDidBecomeActive() {
        IosReminderBridge.shared.reconcile()
        healthProvider.refresh()
    }

    private static var isDebug: Bool {
        #if DEBUG
        true
        #else
        false
        #endif
    }
}

/// Calls [onChange] when the user or the network changes the clock or the time zone.
private final class SystemTimeObserver {
    private var tokens: [NSObjectProtocol] = []

    init(onChange: @escaping @Sendable () -> Void) {
        for name in [Notification.Name.NSSystemClockDidChange, .NSSystemTimeZoneDidChange] {
            tokens.append(
                NotificationCenter.default.addObserver(forName: name, object: nil, queue: .main) { _ in
                    onChange()
                }
            )
        }
    }

    deinit {
        tokens.forEach(NotificationCenter.default.removeObserver)
    }
}
