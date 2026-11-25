import Foundation
@preconcurrency import Shared

/// Swift implementation of the Kotlin `AlarmScheduler` and `UpcomingAlarmScheduler` ports. Kotlin's
/// `suspend` functions arrive as Objective-C completion handlers, which Swift lets us implement as
/// `async throws`.
final class ReminderAlarmScheduler: NSObject, AlarmScheduler, UpcomingAlarmScheduler {
    func schedule(slot: AlarmSlot, at: KotlinInstant) async throws {
        let slotName = slot.name
        let date = Self.date(at)
        try await ReminderAlarmRouter.shared.schedule(slot: slotName, at: date)
    }

    func cancel(slot: AlarmSlot) async throws {
        let slotName = slot.name
        await ReminderAlarmRouter.shared.cancel(slot: slotName)
    }

    func scheduleUpcoming(at: [KotlinInstant]) async throws {
        let dates = at.map(Self.date)
        try await ReminderAlarmRouter.shared.scheduleUpcoming(dates)
    }

    func cancelUpcoming() async throws {
        await ReminderAlarmRouter.shared.cancelUpcoming()
    }

    private static func date(_ instant: KotlinInstant) -> Date {
        Date(timeIntervalSince1970: TimeInterval(instant.toEpochMilliseconds()) / 1000)
    }
}

/// Picks AlarmKit (iOS 26+, authorized) or time-sensitive notifications at runtime and makes sure
/// a slot (or an upcoming fixed-time reminder) only ever lives in one of them.
@MainActor
final class ReminderAlarmRouter {
    static let shared = ReminderAlarmRouter()

    private let notifications = NotificationReminderBackend()

    func schedule(slot: String, at date: Date) async throws {
        if #available(iOS 26, *) {
            let alarmKit = AlarmKitReminderBackend.shared
            if await alarmKit.isAuthorized(requestIfNeeded: true) {
                do {
                    try await alarmKit.schedule(slot: slot, at: date)
                    notifications.cancel(slot: slot)
                    return
                } catch {
                    // e.g. maximumLimitReached: a notification is better than no reminder.
                    print("LittleBloom/ReminderAlarmRouter: AlarmKit scheduling failed, using a notification")
                }
            }
            await alarmKit.cancel(slot: slot)
        }
        try await notifications.schedule(slot: slot, at: date)
    }

    func cancel(slot: String) async {
        if #available(iOS 26, *) {
            await AlarmKitReminderBackend.shared.cancel(slot: slot)
        }
        notifications.cancel(slot: slot)
    }

    /// Fixed-time reminders after the PLANNED one, scheduled ahead because neither backend wakes the
    /// app when it fires (REMINDERS.md §4 iOS). Dates AlarmKit refuses fall back to notifications.
    func scheduleUpcoming(_ dates: [Date]) async throws {
        var remaining = dates
        if #available(iOS 26, *) {
            let alarmKit = AlarmKitReminderBackend.shared
            // PLANNED was scheduled just before and already asked for authorization if needed.
            if await alarmKit.isAuthorized(requestIfNeeded: false) {
                remaining = await alarmKit.syncUpcoming(dates)
                if !remaining.isEmpty {
                    print("LittleBloom/ReminderAlarmRouter: AlarmKit refused \(remaining.count) upcoming alarms")
                }
            } else {
                await alarmKit.cancelUpcoming()
            }
        }
        try await notifications.syncUpcoming(remaining)
    }

    func cancelUpcoming() async {
        if #available(iOS 26, *) {
            await AlarmKitReminderBackend.shared.cancelUpcoming()
        }
        await notifications.cancelUpcoming()
    }
}
