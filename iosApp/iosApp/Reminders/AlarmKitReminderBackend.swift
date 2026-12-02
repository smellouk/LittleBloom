import AlarmKit
@preconcurrency import Shared
import SwiftUI
import UIKit

@available(iOS 26, *)
struct FeedingReminderMetadata: AlarmMetadata {
    let slot: String
    let babyId: String
}

/// iOS 26+: alarm-style alert that breaks through Silent/Focus (REMINDERS.md §4).
/// Stop dismisses; the secondary button is Snooze (custom App Intent, so the domain records the
/// snooze as its own SNOOZE slot of that baby). Tapping the alarm opens the app.
///
/// Ids are per baby: one stable UUID per baby and slot, one per baby and upcoming instant
/// (`ReminderIds`). A registry in UserDefaults maps every id we scheduled to its baby and slot, so
/// a ringing alarm can be routed to the right baby and alarms of the single-baby version (not in
/// the registry) can be removed.
@available(iOS 26, *)
@MainActor
final class AlarmKitReminderBackend {
    static let shared = AlarmKitReminderBackend()

    private static func tint(babyId: String) -> Color {
        let rgb = Int(IosReminderBridge.shared.notificationAccent(babyId: babyId))
        return Color(red: Double((rgb >> 16) & 255) / 255,
                     green: Double((rgb >> 8) & 255) / 255,
                     blue: Double(rgb & 255) / 255)
    }

    /// AlarmKit's `alarms`, `cancel` and `stop` are synchronous XPC calls. They must never run on
    /// the main thread: if the AlarmKit service doesn't answer (seen in the iOS Simulator) the UI
    /// would freeze. They run on this queue with a timeout instead.
    private static let queue = DispatchQueue(label: "io.github.smellouk.littlebloom.alarmkit")
    private static let timeout: TimeInterval = 4

    /// Set once AlarmKit failed to answer in time; the router then uses notifications for the rest
    /// of the session so reminders still work and the app never stalls again.
    private(set) var isUnresponsive = false

    private let registry = AlarmRegistry()
    private var upcomingNames: [String: String] = [:]

    /// Runs a blocking AlarmKit call off the main thread. Returns nil on timeout.
    private func offMain<T: Sendable>(_ body: @escaping @Sendable () -> T) async -> T? {
        if isUnresponsive { return nil }
        let result: T? = await withCheckedContinuation { (continuation: CheckedContinuation<T?, Never>) in
            let gate = ResumeOnce(continuation)
            Self.queue.async { gate.resume(body()) }
            DispatchQueue.global().asyncAfter(deadline: .now() + Self.timeout) { gate.resume(nil) }
        }
        if result == nil {
            isUnresponsive = true
            print("LittleBloom/AlarmKit: no answer within \(Self.timeout)s, falling back to notifications")
        }
        return result
    }

    var authorizationState: AlarmManager.AuthorizationState {
        AlarmManager.shared.authorizationState
    }

    /// Asks for authorization only while the app is on screen, where the prompt makes sense.
    func isAuthorized(requestIfNeeded: Bool) async -> Bool {
        if isUnresponsive { return false }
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

    func schedule(_ target: ReminderTarget, slot: String, at date: Date) async throws {
        let id = ReminderIds.alarmId(babyId: target.babyId, slot: slot)
        guard await cancel(babyId: target.babyId, slot: slot) else { throw AlarmKitUnresponsive() }
        registry.add(id, babyId: target.babyId, slot: slot, upcoming: false)
        try await schedule(id: id, target: target, slot: slot, at: date)
    }

    /// Makes [target]'s upcoming fixed-time alarms (firing as that baby's PLANNED) match [dates]:
    /// keeps the ones already scheduled, cancels the rest and returns the dates AlarmKit refused
    /// (e.g. maximumLimitReached), so the caller can fall back to notifications for them. Other
    /// babies' alarms are never touched. A ringing alarm is never cancelled here.
    func syncUpcoming(_ target: ReminderTarget, dates: [Date]) async -> [Date] {
        let wanted = Dictionary(
            dates.filter { $0.timeIntervalSinceNow >= 1 }.map { (ReminderIds.upcomingAlarmId(babyId: target.babyId, at: $0), $0) },
            uniquingKeysWith: { first, _ in first }
        )
        guard let existing = await upcomingAlarms(babyId: target.babyId) else { return dates }
        let nameChanged = upcomingNames[target.babyId] != target.babyName
        var kept = Set<UUID>()
        var toCancel: [UUID] = []
        for alarm in existing where alarm.state != .alerting {
            if wanted[alarm.id] != nil && !nameChanged {
                kept.insert(alarm.id)
            } else {
                toCancel.append(alarm.id)
            }
        }
        if !toCancel.isEmpty {
            let ids = toCancel
            guard await offMain({ () -> Bool in ids.forEach { try? AlarmManager.shared.cancel(id: $0) }; return true }) != nil
            else { return dates }
            ids.forEach(registry.remove)
        }
        var failed: [Date] = []
        for (id, date) in wanted.sorted(by: { $0.value < $1.value }) where !kept.contains(id) {
            do {
                registry.add(id, babyId: target.babyId, slot: AlarmSlot.planned.name, upcoming: true)
                try await schedule(id: id, target: target, slot: AlarmSlot.planned.name, at: date)
            } catch {
                registry.remove(id)
                failed.append(date)
            }
        }
        upcomingNames[target.babyId] = failed.isEmpty ? target.babyName : nil
        return failed
    }

    func cancelUpcoming(babyId: String) async {
        guard let existing = await upcomingAlarms(babyId: babyId) else { return }
        let ids = existing.filter { $0.state != .alerting }.map(\.id)
        guard !ids.isEmpty else { return }
        if await offMain({ () -> Bool in ids.forEach { try? AlarmManager.shared.cancel(id: $0) }; return true }) != nil {
            ids.forEach(registry.remove)
        }
    }

    /// Stops one alarm that is ringing right now and returns its baby and slot. Called when the app
    /// becomes active over a ringing alarm: that baby's in-app alarm screen takes over. Another
    /// baby's alarm ringing at the same time keeps ringing, so it is never silently dismissed.
    /// Stopping a one-off alarm removes only that alarm; later occurrences have their own UUIDs.
    /// An alarm not in the registry (single-baby version) has no baby id: nil means the active baby.
    func stopAlerting() async -> (babyId: String?, slot: String)? {
        guard !isUnresponsive, AlarmManager.shared.authorizationState == .authorized else { return nil }
        let firstId: UUID?? = await offMain {
            let first = ((try? AlarmManager.shared.alarms) ?? []).first { $0.state == .alerting }
            if let first { try? AlarmManager.shared.stop(id: first.id) }
            return first?.id
        }
        guard let first = firstId ?? nil else { return nil }
        guard let entry = registry.entry(first) else { return (nil, AlarmSlot.planned.name) }
        return (entry.babyId, entry.slot)
    }

    /// Cancels alarms of the single-baby version: every alarm of ours that isn't in the registry.
    func removeLegacy() async {
        guard !isUnresponsive, AlarmManager.shared.authorizationState == .authorized else { return }
        let known = registry.ids
        _ = await offMain { () -> Bool in
            ((try? AlarmManager.shared.alarms) ?? [])
                .filter { $0.state != .alerting && !known.contains($0.id) }
                .forEach { try? AlarmManager.shared.cancel(id: $0.id) }
            return true
        }
        ["PLANNED", "SNOOZE"].forEach { UserDefaults.standard.removeObject(forKey: "reminder.alarmKit.id.\($0)") }
    }

    private func schedule(id: UUID, target: ReminderTarget, slot: String, at date: Date) async throws {
        let attributes = AlarmAttributes<FeedingReminderMetadata>(
            presentation: AlarmPresentation(alert: Self.alert(babyName: target.babyName)),
            metadata: FeedingReminderMetadata(slot: slot, babyId: target.babyId),
            tintColor: Self.tint(babyId: target.babyId)
        )
        let configuration = AlarmManager.AlarmConfiguration<FeedingReminderMetadata>.alarm(
            schedule: .fixed(max(date, Date().addingTimeInterval(1))),
            attributes: attributes,
            stopIntent: StopReminderIntent(slot: slot, babyId: target.babyId),
            secondaryIntent: SnoozeReminderIntent(slot: slot, babyId: target.babyId),
            sound: .default
        )
        _ = try await AlarmManager.shared.schedule(id: id, configuration: configuration)
    }

    /// The baby's upcoming fixed-time alarms (registered as upcoming for [babyId]).
    /// nil = AlarmKit didn't answer in time.
    private func upcomingAlarms(babyId: String) async -> [Alarm]? {
        guard AlarmManager.shared.authorizationState == .authorized else { return [] }
        let ids = registry.upcomingIds(babyId: babyId)
        return await offMain { ((try? AlarmManager.shared.alarms) ?? []).filter { ids.contains($0.id) } }
    }

    /// Returns false if AlarmKit didn't answer in time.
    @discardableResult
    func cancel(babyId: String, slot: String) async -> Bool {
        let id = ReminderIds.alarmId(babyId: babyId, slot: slot)
        guard AlarmManager.shared.authorizationState == .authorized else { return true }
        let done: Bool? = await offMain { () -> Bool in
            if (try? AlarmManager.shared.alarms)?.contains(where: { $0.id == id }) == true {
                try? AlarmManager.shared.cancel(id: id)
            }
            return true
        }
        return done != nil
    }

    private static func alert(babyName: String) -> AlarmPresentation.Alert {
        let title: LocalizedStringResource = babyName.isEmpty ? "reminder.title" : "reminder.title.baby \(babyName)"
        let snooze = AlarmButton(
            text: "reminder.action.snooze",
            textColor: .white,
            systemImageName: "zzz"
        )
        if #available(iOS 26.1, *) {
            return AlarmPresentation.Alert(
                title: title,
                secondaryButton: snooze,
                secondaryButtonBehavior: .custom
            )
        }
        return AlarmPresentation.Alert(
            title: title,
            stopButton: AlarmButton(text: "reminder.action.stop", textColor: .white, systemImageName: "stop.circle"),
            secondaryButton: snooze,
            secondaryButtonBehavior: .custom
        )
    }
}

/// Every AlarmKit id we scheduled, with its baby and slot (UserDefaults; ids only, no names).
@MainActor
private final class AlarmRegistry {
    struct Entry {
        let babyId: String
        let slot: String
        let upcoming: Bool
    }

    private static let key = "reminder.alarmKit.registry"

    private var entries: [String: [String: String]] {
        get { UserDefaults.standard.dictionary(forKey: Self.key) as? [String: [String: String]] ?? [:] }
        set { UserDefaults.standard.set(newValue, forKey: Self.key) }
    }

    var ids: Set<UUID> { Set(entries.keys.compactMap(UUID.init(uuidString:))) }

    func add(_ id: UUID, babyId: String, slot: String, upcoming: Bool) {
        entries[id.uuidString] = ["baby": babyId, "slot": slot, "upcoming": upcoming ? "1" : "0"]
    }

    func remove(_ id: UUID) {
        entries[id.uuidString] = nil
    }

    func entry(_ id: UUID) -> Entry? {
        guard let value = entries[id.uuidString], let baby = value["baby"], let slot = value["slot"] else { return nil }
        return Entry(babyId: baby, slot: slot, upcoming: value["upcoming"] == "1")
    }

    func upcomingIds(babyId: String) -> Set<UUID> {
        Set(entries.compactMap { key, value in
            value["baby"] == babyId && value["upcoming"] == "1" ? UUID(uuidString: key) : nil
        })
    }
}

struct AlarmKitUnresponsive: Error {}

/// Resumes a continuation exactly once (result vs. timeout race).
private final class ResumeOnce<T: Sendable>: @unchecked Sendable {
    private let lock = NSLock()
    private var continuation: CheckedContinuation<T?, Never>?

    init(_ continuation: CheckedContinuation<T?, Never>) {
        self.continuation = continuation
    }

    func resume(_ value: T?) {
        lock.lock()
        let pending = continuation
        continuation = nil
        lock.unlock()
        pending?.resume(returning: value)
    }
}
