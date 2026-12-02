@preconcurrency import Shared
import UserNotifications

/// Identifiers shared by the notification backend and the notification delegate. Every request
/// id contains the baby id, so babies never replace each other's reminders.
enum ReminderNotifications {
    static let categoryId = "FEEDING_REMINDER"
    static let startFeedingActionId = "START_FEEDING"
    static let snoozeActionId = "SNOOZE"
    static let slotKey = "slot"
    static let babyKey = "babyId"

    private static let prefix = "io.github.smellouk.littlebloom.reminder."

    static func requestId(babyId: String, slot: String) -> String {
        "\(prefix)\(babyId).\(slot)"
    }

    /// Upcoming fixed-time reminders: one request per baby and instant (whole seconds since 1970).
    static func upcomingIdPrefix(babyId: String) -> String {
        "\(prefix)upcoming.\(babyId)."
    }

    static func upcomingRequestId(babyId: String, at date: Date) -> String {
        "\(upcomingIdPrefix(babyId: babyId))\(Int64(date.timeIntervalSince1970.rounded()))"
    }

    /// Ids of the single-baby version: `….reminder.PLANNED`, `….reminder.SNOOZE` and
    /// `….reminder.upcoming.<seconds>` (no baby id).
    static func isLegacy(_ id: String) -> Bool {
        guard id.hasPrefix(prefix) else { return false }
        let rest = id.dropFirst(prefix.count)
        if rest == "PLANNED" || rest == "SNOOZE" { return true }
        let upcoming = "upcoming."
        guard rest.hasPrefix(upcoming) else { return false }
        return rest.dropFirst(upcoming.count).allSatisfy(\.isNumber)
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
    func schedule(_ target: ReminderTarget, slot: String, at date: Date) async throws {
        await removeNamedDeliveredIfHidden(target)
        // Same identifier replaces the pending request: scheduling a baby's slot is idempotent.
        try await add(id: ReminderNotifications.requestId(babyId: target.babyId, slot: slot), target: target, slot: slot, at: date)
    }

    /// Makes [target]'s pending upcoming fixed-time reminders match [dates]. They fire as that
    /// baby's PLANNED, so the delegate records them like the planned reminder. Replacing retained
    /// requests also refreshes their titles after privacy/name changes; other babies are untouched.
    func syncUpcoming(_ target: ReminderTarget, dates: [Date]) async throws {
        await removeNamedDeliveredIfHidden(target)
        let center = UNUserNotificationCenter.current()
        var wanted: [String: Date] = [:]
        for date in dates where date.timeIntervalSinceNow >= 1 {
            wanted[ReminderNotifications.upcomingRequestId(babyId: target.babyId, at: date)] = date
        }
        let pending = await pendingUpcomingIds(babyId: target.babyId)
        center.removePendingNotificationRequests(withIdentifiers: pending.filter { wanted[$0] == nil })
        for (id, date) in wanted.sorted(by: { $0.value < $1.value }) {
            try await add(id: id, target: target, slot: AlarmSlot.planned.name, at: date)
        }
    }

    func cancelUpcoming(babyId: String) async {
        let pending = await pendingUpcomingIds(babyId: babyId)
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: pending)
        let prefix = ReminderNotifications.upcomingIdPrefix(babyId: babyId)
        let delivered = await center.deliveredNotifications()
            .map { $0.request.identifier }.filter { $0.hasPrefix(prefix) }
        center.removeDeliveredNotifications(withIdentifiers: delivered)
    }

    /// Removes pending requests of the single-baby version (their ids carry no baby).
    func removeLegacy() async {
        let legacy = await UNUserNotificationCenter.current().pendingNotificationRequests()
            .map(\.identifier)
            .filter(ReminderNotifications.isLegacy)
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: legacy)
    }

    private func pendingUpcomingIds(babyId: String) async -> [String] {
        let prefix = ReminderNotifications.upcomingIdPrefix(babyId: babyId)
        return await UNUserNotificationCenter.current().pendingNotificationRequests()
            .map(\.identifier)
            .filter { $0.hasPrefix(prefix) }
    }

    private func removeNamedDeliveredIfHidden(_ target: ReminderTarget) async {
        guard target.babyName.isEmpty else { return }
        let center = UNUserNotificationCenter.current()
        let ids = await center.deliveredNotifications()
            .filter { ($0.request.content.userInfo[ReminderNotifications.babyKey] as? String) == target.babyId }
            .map { $0.request.identifier }
        center.removeDeliveredNotifications(withIdentifiers: ids)
    }

    private func add(id: String, target: ReminderTarget, slot: String, at date: Date) async throws {
        let content = UNMutableNotificationContent()
        content.title = target.babyName.isEmpty
            ? String(localized: "reminder.title")
            : String(localized: "reminder.title.baby \(target.babyName)")
        content.sound = .default
        content.categoryIdentifier = ReminderNotifications.categoryId
        content.interruptionLevel = .timeSensitive
        content.userInfo = [ReminderNotifications.slotKey: slot, ReminderNotifications.babyKey: target.babyId]

        let trigger = Self.trigger(for: date)
        let center = UNUserNotificationCenter.current()
        if let url = Bundle.main.url(forResource: IosReminderBridge.shared.notificationArtwork(babyId: target.babyId), withExtension: "png"),
           let attachment = try? UNNotificationAttachment(identifier: "illustration", url: url) {
            content.attachments = [attachment]
            do {
                try await center.add(UNNotificationRequest(identifier: id, content: content, trigger: trigger))
                return
            } catch {
                // A rejected attachment must never prevent delivery of a feeding reminder.
                content.attachments = []
            }
        }
        try await center.add(UNNotificationRequest(identifier: id, content: content, trigger: trigger))
    }

    func cancel(babyId: String, slot: String) {
        let id = ReminderNotifications.requestId(babyId: babyId, slot: slot)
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

/// Maps notification actions to `ReminderActions` (for the baby stored with the notification) and
/// shows banners while in the foreground. Uses the completion-handler variants: Kotlin calls the
/// completion on the main thread, which UIKit requires.
final class ReminderNotificationDelegate: NSObject, UNUserNotificationCenterDelegate, Sendable {
    static let shared = ReminderNotificationDelegate()

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        let options: UNNotificationPresentationOptions = [.banner, .list, .sound]
        guard let reminder = Self.reminder(of: notification) else { return completionHandler(options) }
        let done = MainThreadCallback { completionHandler(options) }
        IosReminderBridge.shared.onAlarmFired(babyId: reminder.babyId, slot: reminder.slot) { done.call() }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let reminder = Self.reminder(of: response.notification)
        let done = MainThreadCallback(completionHandler)
        switch response.actionIdentifier {
        case ReminderNotifications.startFeedingActionId:
            IosReminderBridge.shared.onStartFeeding(
                babyId: reminder?.babyId,
                firedSlot: reminder?.slot,
                side: nil
            ) { done.call() }
        case ReminderNotifications.snoozeActionId:
            IosReminderBridge.shared.onSnooze(babyId: reminder?.babyId, firedSlot: reminder?.slot) { done.call() }
        case UNNotificationDefaultActionIdentifier:
            // Tap on the body opens the app: record the delivery and show that baby's alarm screen
            // (SCREENS.md §6), like a tap on the Android reminder notification.
            guard let reminder else { return done.call() }
            IosReminderBridge.shared.openAlarmScreen(babyId: reminder.babyId)
            IosReminderBridge.shared.onAlarmFired(babyId: reminder.babyId, slot: reminder.slot) { done.call() }
        default:
            // Dismissed: record the delivery only.
            guard let reminder else { return done.call() }
            IosReminderBridge.shared.onAlarmFired(babyId: reminder.babyId, slot: reminder.slot) { done.call() }
        }
    }

    /// The slot and baby stored with one of our reminders. A notification of the single-baby
    /// version has no baby id (nil = the active baby).
    private static func reminder(of notification: UNNotification) -> (babyId: String?, slot: AlarmSlot)? {
        let content = notification.request.content
        guard content.categoryIdentifier == ReminderNotifications.categoryId,
              let name = content.userInfo[ReminderNotifications.slotKey] as? String,
              let slot = AlarmSlot.named(name)
        else { return nil }
        return (content.userInfo[ReminderNotifications.babyKey] as? String, slot)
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
