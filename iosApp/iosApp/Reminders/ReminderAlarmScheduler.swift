import CryptoKit
import Foundation
@preconcurrency import Shared

/// Swift implementation of the Kotlin `IosAlarmBackend` (bound to the `AlarmScheduler` and
/// `UpcomingAlarmScheduler` ports in Kotlin). Kotlin's `suspend` functions arrive as Objective-C
/// completion handlers, which Swift lets us implement as `async throws`.
///
/// Every alarm belongs to one baby (REMINDERS.md §4 iOS): its ids are derived from the baby id
/// plus the slot, so they are stable across launches and never collide between babies.
final class ReminderAlarmScheduler: NSObject, IosAlarmBackend {
    func schedule(babyId: String, babyName: String, slot: AlarmSlot, at: KotlinInstant) async throws {
        let target = ReminderTarget(babyId: babyId, babyName: babyName)
        try await ReminderAlarmRouter.shared.schedule(target, slot: slot.name, at: Self.date(at))
    }

    func cancel(babyId: String, slot: AlarmSlot) async throws {
        await ReminderAlarmRouter.shared.cancel(babyId: babyId, slot: slot.name)
    }

    func scheduleUpcoming(babyId: String, babyName: String, at: [KotlinInstant]) async throws {
        let target = ReminderTarget(babyId: babyId, babyName: babyName)
        try await ReminderAlarmRouter.shared.scheduleUpcoming(target, dates: at.map(Self.date))
    }

    func cancelUpcoming(babyId: String) async throws {
        await ReminderAlarmRouter.shared.cancelUpcoming(babyId: babyId)
    }

    private static func date(_ instant: KotlinInstant) -> Date {
        Date(timeIntervalSince1970: TimeInterval(instant.toEpochMilliseconds()) / 1000)
    }
}

/// Whose reminder an alarm is: the id routes actions back to the baby, the name is shown.
struct ReminderTarget: Sendable {
    let babyId: String
    let babyName: String
}

/// Stable identifiers per baby and slot (or per baby and upcoming instant).
enum ReminderIds {
    /// A name-based UUID (SHA-256, RFC 4122 variant): the same baby and slot always give the same
    /// AlarmKit id, different babies never share one.
    static func alarmId(babyId: String, slot: String) -> UUID {
        uuid("littlebloom.alarm|\(babyId)|\(slot)")
    }

    static func upcomingAlarmId(babyId: String, at date: Date) -> UUID {
        uuid("littlebloom.upcoming|\(babyId)|\(Int64(date.timeIntervalSince1970.rounded()))")
    }

    private static func uuid(_ name: String) -> UUID {
        var bytes = Array(SHA256.hash(data: Data(name.utf8)).prefix(16))
        bytes[6] = (bytes[6] & 0x0F) | 0x50 // version 5 (name-based)
        bytes[8] = (bytes[8] & 0x3F) | 0x80 // RFC 4122 variant
        return UUID(uuid: (
            bytes[0], bytes[1], bytes[2], bytes[3], bytes[4], bytes[5], bytes[6], bytes[7],
            bytes[8], bytes[9], bytes[10], bytes[11], bytes[12], bytes[13], bytes[14], bytes[15]
        ))
    }
}

/// Picks AlarmKit (iOS 26+, authorized) or time-sensitive notifications at runtime and makes sure
/// a baby's slot (or upcoming fixed-time reminder) only ever lives in one of them.
@MainActor
final class ReminderAlarmRouter {
    static let shared = ReminderAlarmRouter()

    private let notifications = NotificationReminderBackend()
    private var legacyRemoved = false

    func schedule(_ target: ReminderTarget, slot: String, at date: Date) async throws {
        await removeLegacyOnce()
        if #available(iOS 26, *) {
            let alarmKit = AlarmKitReminderBackend.shared
            if await alarmKit.isAuthorized(requestIfNeeded: true) {
                do {
                    try await alarmKit.schedule(target, slot: slot, at: date)
                    notifications.cancel(babyId: target.babyId, slot: slot)
                    return
                } catch {
                    // e.g. maximumLimitReached: a notification is better than no reminder.
                    print("LittleBloom/ReminderAlarmRouter: AlarmKit scheduling failed, using a notification")
                }
            }
            await alarmKit.cancel(babyId: target.babyId, slot: slot)
        }
        try await notifications.schedule(target, slot: slot, at: date)
    }

    func cancel(babyId: String, slot: String) async {
        await removeLegacyOnce()
        if #available(iOS 26, *) {
            await AlarmKitReminderBackend.shared.cancel(babyId: babyId, slot: slot)
        }
        notifications.cancel(babyId: babyId, slot: slot)
    }

    /// Fixed-time reminders after the PLANNED one, scheduled ahead because neither backend wakes the
    /// app when it fires (REMINDERS.md §4 iOS). Dates AlarmKit refuses fall back to notifications.
    func scheduleUpcoming(_ target: ReminderTarget, dates: [Date]) async throws {
        var remaining = dates
        if #available(iOS 26, *) {
            let alarmKit = AlarmKitReminderBackend.shared
            // PLANNED was scheduled just before and already asked for authorization if needed.
            if await alarmKit.isAuthorized(requestIfNeeded: false) {
                remaining = await alarmKit.syncUpcoming(target, dates: dates)
                if !remaining.isEmpty {
                    print("LittleBloom/ReminderAlarmRouter: AlarmKit refused \(remaining.count) upcoming alarms")
                }
            } else {
                await alarmKit.cancelUpcoming(babyId: target.babyId)
            }
        }
        try await notifications.syncUpcoming(target, dates: remaining)
    }

    func cancelUpcoming(babyId: String) async {
        if #available(iOS 26, *) {
            await AlarmKitReminderBackend.shared.cancelUpcoming(babyId: babyId)
        }
        await notifications.cancelUpcoming(babyId: babyId)
    }

    /// The single-baby version used ids without a baby; the coordinator now schedules every
    /// baby's alarms itself, so those would fire twice. Removed once per launch.
    private func removeLegacyOnce() async {
        guard !legacyRemoved else { return }
        legacyRemoved = true
        await notifications.removeLegacy()
        if #available(iOS 26, *) {
            await AlarmKitReminderBackend.shared.removeLegacy()
        }
    }
}
