import AlarmKit
@preconcurrency import Shared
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

    /// AlarmKit's `alarms`, `cancel` and `stop` are synchronous XPC calls. They must never run on
    /// the main thread: if the AlarmKit service doesn't answer (seen in the iOS Simulator) the UI
    /// would freeze. They run on this queue with a timeout instead.
    private static let queue = DispatchQueue(label: "io.github.smellouk.littlebloom.alarmkit")
    private static let timeout: TimeInterval = 4

    /// Set once AlarmKit failed to answer in time; the router then uses notifications for the rest
    /// of the session so reminders still work and the app never stalls again.
    private(set) var isUnresponsive = false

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

    func schedule(slot: String, at date: Date) async throws {
        let id = alarmId(for: slot)
        guard await cancel(slot: slot) else { throw AlarmKitUnresponsive() }
        try await schedule(id: id, slot: slot, at: date)
    }

    /// Makes the upcoming fixed-time alarms (one fresh UUID each, firing as PLANNED) match [dates]:
    /// keeps the ones already scheduled, cancels the rest and returns the dates AlarmKit refused
    /// (e.g. maximumLimitReached), so the caller can fall back to notifications for them.
    /// A ringing alarm is never cancelled here; it goes away when the parent handles it.
    func syncUpcoming(_ dates: [Date]) async -> [Date] {
        let wanted = Set(dates.filter { $0.timeIntervalSinceNow >= 1 })
        guard let existing = await upcomingAlarms() else { return dates }
        var kept = Set<Date>()
        var toCancel: [UUID] = []
        for alarm in existing where alarm.state != .alerting {
            if case let .fixed(date)? = alarm.schedule, wanted.contains(date), !kept.contains(date) {
                kept.insert(date)
            } else {
                toCancel.append(alarm.id)
            }
        }
        if !toCancel.isEmpty {
            let ids = toCancel
            guard await offMain({ () -> Bool in ids.forEach { try? AlarmManager.shared.cancel(id: $0) }; return true }) != nil
            else { return dates }
        }
        var failed: [Date] = []
        for date in wanted.subtracting(kept).sorted() {
            do {
                try await schedule(id: UUID(), slot: AlarmSlot.planned.name, at: date)
            } catch {
                failed.append(date)
            }
        }
        return failed
    }

    func cancelUpcoming() async {
        guard let existing = await upcomingAlarms() else { return }
        let ids = existing.filter { $0.state != .alerting }.map(\.id)
        guard !ids.isEmpty else { return }
        _ = await offMain { () -> Bool in ids.forEach { try? AlarmManager.shared.cancel(id: $0) }; return true }
    }

    /// Stops every alarm that is ringing right now and returns the slot of the first one, or nil.
    /// Called when the app becomes active over a ringing alarm: the in-app alarm screen takes over,
    /// and nothing else would stop an upcoming alarm (only the two slot UUIDs get rescheduled).
    /// Stopping a one-off alarm removes only that alarm; later occurrences have their own UUIDs.
    func stopAlerting() async -> String? {
        guard !isUnresponsive, AlarmManager.shared.authorizationState == .authorized else { return nil }
        let snoozeId = alarmId(for: AlarmSlot.snooze.name)
        let firstId: UUID?? = await offMain {
            let alerting = ((try? AlarmManager.shared.alarms) ?? []).filter { $0.state == .alerting }
            alerting.forEach { try? AlarmManager.shared.stop(id: $0.id) }
            return alerting.first?.id
        }
        guard let first = firstId ?? nil else { return nil }
        return first == snoozeId ? AlarmSlot.snooze.name : AlarmSlot.planned.name
    }

    private func schedule(id: UUID, slot: String, at date: Date) async throws {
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

    /// Every alarm of ours that isn't one of the two slots. All alarms in AlarmManager belong to
    /// this app, so anything else is an upcoming fixed-time alarm.
    /// nil = AlarmKit didn't answer in time.
    private func upcomingAlarms() async -> [Alarm]? {
        guard AlarmManager.shared.authorizationState == .authorized else { return [] }
        let slotIds: Set<UUID> = [alarmId(for: AlarmSlot.planned.name), alarmId(for: AlarmSlot.snooze.name)]
        return await offMain { ((try? AlarmManager.shared.alarms) ?? []).filter { !slotIds.contains($0.id) } }
    }

    /// Returns false if AlarmKit didn't answer in time.
    @discardableResult
    func cancel(slot: String) async -> Bool {
        let id = alarmId(for: slot)
        guard AlarmManager.shared.authorizationState == .authorized else { return true }
        let done: Bool? = await offMain { () -> Bool in
            if (try? AlarmManager.shared.alarms)?.contains(where: { $0.id == id }) == true {
                try? AlarmManager.shared.cancel(id: id)
            }
            return true
        }
        return done != nil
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
