import Foundation
@preconcurrency import Shared

/// Swift implementation of the Kotlin `AlarmScheduler` port. Kotlin's `suspend` functions arrive
/// as Objective-C completion handlers, which Swift lets us implement as `async throws`.
final class ReminderAlarmScheduler: NSObject, AlarmScheduler {
    func schedule(slot: AlarmSlot, at: KotlinInstant) async throws {
        let slotName = slot.name
        let date = Date(timeIntervalSince1970: TimeInterval(at.toEpochMilliseconds()) / 1000)
        try await ReminderAlarmRouter.shared.schedule(slot: slotName, at: date)
    }

    func cancel(slot: AlarmSlot) async throws {
        let slotName = slot.name
        await ReminderAlarmRouter.shared.cancel(slot: slotName)
    }
}

/// Picks AlarmKit (iOS 26+, authorized) or time-sensitive notifications at runtime and makes sure
/// a slot only ever lives in one of them.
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
            alarmKit.cancel(slot: slot)
        }
        try await notifications.schedule(slot: slot, at: date)
    }

    func cancel(slot: String) {
        if #available(iOS 26, *) {
            AlarmKitReminderBackend.shared.cancel(slot: slot)
        }
        notifications.cancel(slot: slot)
    }
}
