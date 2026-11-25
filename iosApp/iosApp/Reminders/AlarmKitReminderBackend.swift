import AlarmKit
import SwiftUI
import UIKit

@available(iOS 26, *)
struct FeedingReminderMetadata: AlarmMetadata {
    let slot: String
}

/// iOS 26+: alarm-style alert that breaks through Silent/Focus (REMINDERS.md §4).
/// Stop dismisses; the secondary button is Snooze (custom App Intent, so the domain records the
/// snooze as its own SNOOZE slot). Tapping the alarm opens the app.
@available(iOS 26, *)
@MainActor
final class AlarmKitReminderBackend {
    static let shared = AlarmKitReminderBackend()

    // Design system primary (light), DESIGN_SYSTEM.md.
    private static let tint = Color(red: 0x65 / 255, green: 0x49 / 255, blue: 0x9C / 255)

    var authorizationState: AlarmManager.AuthorizationState {
        AlarmManager.shared.authorizationState
    }

    /// Asks for authorization only while the app is on screen, where the prompt makes sense.
    func isAuthorized(requestIfNeeded: Bool) async -> Bool {
        switch AlarmManager.shared.authorizationState {
        case .authorized:
            return true
        case .denied:
            return false
        case .notDetermined:
            guard requestIfNeeded, UIApplication.shared.applicationState == .active else { return false }
            return (try? await AlarmManager.shared.requestAuthorization()) == .authorized
        @unknown default:
            return false
        }
    }

    func schedule(slot: String, at date: Date) async throws {
        let id = alarmId(for: slot)
        cancel(slot: slot)
        let attributes = AlarmAttributes<FeedingReminderMetadata>(
            presentation: AlarmPresentation(alert: Self.alert()),
            metadata: FeedingReminderMetadata(slot: slot),
            tintColor: Self.tint
        )
        let configuration = AlarmManager.AlarmConfiguration<FeedingReminderMetadata>.alarm(
            schedule: .fixed(max(date, Date().addingTimeInterval(1))),
            attributes: attributes,
            stopIntent: StopReminderIntent(slot: slot),
            secondaryIntent: SnoozeReminderIntent(slot: slot),
            sound: .default
        )
        _ = try await AlarmManager.shared.schedule(id: id, configuration: configuration)
    }

    func cancel(slot: String) {
        let id = alarmId(for: slot)
        guard AlarmManager.shared.authorizationState == .authorized,
              (try? AlarmManager.shared.alarms)?.contains(where: { $0.id == id }) == true
        else { return }
        try? AlarmManager.shared.cancel(id: id)
    }

    /// One stable UUID per slot, so re-scheduling replaces the alarm and survives relaunches.
    private func alarmId(for slot: String) -> UUID {
        let key = "reminder.alarmKit.id.\(slot)"
        let defaults = UserDefaults.standard
        if let stored = defaults.string(forKey: key), let id = UUID(uuidString: stored) {
            return id
        }
        let id = UUID()
        defaults.set(id.uuidString, forKey: key)
        return id
    }

    private static func alert() -> AlarmPresentation.Alert {
        let snooze = AlarmButton(
            text: "reminder.action.snooze",
            textColor: .white,
            systemImageName: "zzz"
        )
        if #available(iOS 26.1, *) {
            return AlarmPresentation.Alert(
                title: "reminder.title",
                secondaryButton: snooze,
                secondaryButtonBehavior: .custom
            )
        }
        return AlarmPresentation.Alert(
            title: "reminder.title",
            stopButton: AlarmButton(text: "reminder.action.stop", textColor: .white, systemImageName: "stop.circle"),
            secondaryButton: snooze,
            secondaryButtonBehavior: .custom
        )
    }
}
