import AlarmKit
@preconcurrency import Shared
import UIKit
import UserNotifications

/// Reports what can stop reminders on iOS (REMINDERS.md §5):
/// notifications not allowed → NOTIFICATIONS_DISABLED; AlarmKit denied (iOS 26+) →
/// EXACT_ALARMS_DENIED (the "alarms not authorized" row); notification sound off while reminders
/// go through notifications → CHANNEL_MUTED (the "reminder sound is off" row). The Kotlin base
/// class owns the Flow.
final class IosReminderHealthProvider: IosReminderHealthProviderBase, @unchecked Sendable {
    override init() {
        super.init()
        if #available(iOS 26, *) {
            Task { [weak self] in
                for await _ in AlarmManager.shared.authorizationUpdates {
                    self?.refresh()
                }
            }
        }
        refresh()
    }

    override func refresh() {
        Task { @MainActor in
            let settings = await UNUserNotificationCenter.current().notificationSettings()
            var issues: [ReminderIssue] = []
            switch settings.authorizationStatus {
            case .authorized, .provisional, .ephemeral:
                if settings.alertSetting == .disabled && settings.lockScreenSetting == .disabled {
                    issues.append(.notificationsDisabled)
                }
            default:
                // .notDetermined too: nothing can fire until the parent allows notifications.
                issues.append(.notificationsDisabled)
            }
            var usesAlarmKit = false
            if #available(iOS 26, *) {
                let alarmKitState = AlarmKitReminderBackend.shared.authorizationState
                usesAlarmKit = alarmKitState == .authorized
                if alarmKitState == .denied {
                    issues.append(.exactAlarmsDenied)
                }
            }
            // AlarmKit alarms play their own sound; a silent notification is easy to miss.
            if !usesAlarmKit, !issues.contains(.notificationsDisabled), settings.soundSetting != .enabled {
                issues.append(.channelMuted)
            }
            self.publish(current: issues)
        }
    }

    override func openSettingsFor(issue: ReminderIssue) {
        Task { @MainActor in
            guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
            await UIApplication.shared.open(url)
        }
    }
}

/// Shows the system notification prompt (onboarding step 5). Kotlin interface lives in
/// shared iosMain until core:domain has the port.
final class IosNotificationPermissionRequester: NSObject, NotificationPermissionRequester {
    private let healthProvider: IosReminderHealthProvider

    init(healthProvider: IosReminderHealthProvider) {
        self.healthProvider = healthProvider
    }

    func isGranted() async throws -> KotlinBoolean {
        let settings = await UNUserNotificationCenter.current().notificationSettings()
        let granted = settings.authorizationStatus == .authorized
            || settings.authorizationStatus == .provisional
            || settings.authorizationStatus == .ephemeral
        return KotlinBoolean(bool: granted)
    }

    func request() async throws -> KotlinBoolean {
        let granted = (try? await UNUserNotificationCenter.current()
            .requestAuthorization(options: [.alert, .sound, .badge])) ?? false
        healthProvider.refresh()
        return KotlinBoolean(bool: granted)
    }
}
