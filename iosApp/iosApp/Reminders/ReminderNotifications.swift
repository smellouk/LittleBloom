@preconcurrency import Shared
import UserNotifications

/// Identifiers shared by the notification backend and the notification delegate.
enum ReminderNotifications {
    static let categoryId = "FEEDING_REMINDER"
    static let startFeedingActionId = "START_FEEDING"
    static let snoozeActionId = "SNOOZE"
    static let slotKey = "slot"

    static func requestId(slot: String) -> String {
        "io.github.smellouk.littlebloom.reminder.\(slot)"
    }

    /// Upcoming fixed-time reminders: one request per instant (whole seconds since 1970).
    static let upcomingIdPrefix = "io.github.smellouk.littlebloom.reminder.upcoming."

    static func upcomingRequestId(at date: Date) -> String {
        "\(upcomingIdPrefix)\(Int64(date.timeIntervalSince1970.rounded()))"
    }

    static func registerCategories() {
        let startFeeding = UNNotificationAction(
            identifier: startFeedingActionId,
            title: String(localized: "reminder.action.startFeeding"),
            options: [.foreground]
        )
        let snooze = UNNotificationAction(
            identifier: snoozeActionId,
            title: String(localized: "reminder.action.snooze"),
            options: []
        )
        let category = UNNotificationCategory(
            identifier: categoryId,
            actions: [startFeeding, snooze],
            intentIdentifiers: [],
            options: []
        )
        UNUserNotificationCenter.current().setNotificationCategories([category])
    }
}

/// iOS 17–25 (and iOS 26 without AlarmKit authorization): time-sensitive local notifications.
/// Can't bypass the mute switch; the UI says so (REMINDERS.md §4).
struct NotificationReminderBackend: Sendable {
    func schedule(slot: String, at date: Date) async throws {
        // Same identifier replaces the pending request: scheduling a slot is idempotent.
        try await add(id: ReminderNotifications.requestId(slot: slot), slot: slot, at: date)
    }

    /// Makes the pending upcoming fixed-time reminders match [dates]. They fire as PLANNED, so the
    /// delegate records them like the planned reminder. Pending ones that are still wanted are kept.
    func syncUpcoming(_ dates: [Date]) async throws {
        let center = UNUserNotificationCenter.current()
        var wanted: [String: Date] = [:]
        for date in dates where date.timeIntervalSinceNow >= 1 {
            wanted[ReminderNotifications.upcomingRequestId(at: date)] = date
        }
        let pending = await pendingUpcomingIds()
        center.removePendingNotificationRequests(withIdentifiers: pending.filter { wanted[$0] == nil })
        for (id, date) in wanted.sorted(by: { $0.value < $1.value }) where !pending.contains(id) {
            try await add(id: id, slot: AlarmSlot.planned.name, at: date)
        }
    }

    func cancelUpcoming() async {
        let pending = await pendingUpcomingIds()
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: pending)
    }

    private func pendingUpcomingIds() async -> [String] {
        await UNUserNotificationCenter.current().pendingNotificationRequests()
            .map(\.identifier)
            .filter { $0.hasPrefix(ReminderNotifications.upcomingIdPrefix) }
    }

    private func add(id: String, slot: String, at date: Date) async throws {
        let content = UNMutableNotificationContent()
        content.title = String(localized: "reminder.title")
        content.sound = .default
        content.categoryIdentifier = ReminderNotifications.categoryId
        content.interruptionLevel = .timeSensitive
        content.userInfo = [ReminderNotifications.slotKey: slot]

        let request = UNNotificationRequest(identifier: id, content: content, trigger: Self.trigger(for: date))
        try await UNUserNotificationCenter.current().add(request)
    }

    func cancel(slot: String) {
        let id = ReminderNotifications.requestId(slot: slot)
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: [id])
        center.removeDeliveredNotifications(withIdentifiers: [id])
    }

    private static func trigger(for date: Date) -> UNNotificationTrigger {
        guard date.timeIntervalSinceNow >= 1 else {
            // Already due (e.g. computed just before a clock change): alert right away.
            return UNTimeIntervalNotificationTrigger(timeInterval: 1, repeats: false)
        }
        // Components include the time zone, so the trigger is an absolute instant and survives
        // time-zone changes; clock changes are handled by reconcile().
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC") ?? .current
        let components = calendar.dateComponents(
            [.timeZone, .year, .month, .day, .hour, .minute, .second],
            from: date
        )
        return UNCalendarNotificationTrigger(dateMatching: components, repeats: false)
    }
}

/// Maps notification actions to `ReminderActions` and shows banners while in the foreground.
/// Uses the completion-handler variants: Kotlin calls the completion on the main thread, which
/// UIKit requires.
final class ReminderNotificationDelegate: NSObject, UNUserNotificationCenterDelegate, Sendable {
    static let shared = ReminderNotificationDelegate()

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        let options: UNNotificationPresentationOptions = [.banner, .list, .sound]
        guard let slot = Self.slot(of: notification) else { return completionHandler(options) }
        let done = MainThreadCallback { completionHandler(options) }
        IosReminderBridge.shared.onAlarmFired(slot: slot) { done.call() }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let slot = Self.slot(of: response.notification)
        let done = MainThreadCallback(completionHandler)
        switch response.actionIdentifier {
        case ReminderNotifications.startFeedingActionId:
            IosReminderBridge.shared.onStartFeeding(firedSlot: slot, side: nil) { done.call() }
        case ReminderNotifications.snoozeActionId:
            IosReminderBridge.shared.onSnooze(firedSlot: slot) { done.call() }
        case UNNotificationDefaultActionIdentifier:
            // Tap on the body opens the app: record the delivery and show the alarm screen
            // (SCREENS.md §6), like a tap on the Android reminder notification.
            guard let slot else { return done.call() }
            IosReminderBridge.shared.openAlarmScreen()
            IosReminderBridge.shared.onAlarmFired(slot: slot) { done.call() }
        default:
            // Dismissed: record the delivery only.
            guard let slot else { return done.call() }
            IosReminderBridge.shared.onAlarmFired(slot: slot) { done.call() }
        }
    }

    private static func slot(of notification: UNNotification) -> AlarmSlot? {
        guard notification.request.content.categoryIdentifier == ReminderNotifications.categoryId,
              let name = notification.request.content.userInfo[ReminderNotifications.slotKey] as? String
        else { return nil }
        return AlarmSlot.named(name)
    }
}

/// UIKit's delegate completion handlers aren't `Sendable`, but `IosReminderBridge` always invokes
/// its completion on the main thread, which is exactly where UIKit wants them called.
private struct MainThreadCallback: @unchecked Sendable {
    private let body: () -> Void

    init(_ body: @escaping () -> Void) {
        self.body = body
    }

    func call() {
        body()
    }
}
