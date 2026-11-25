@preconcurrency import Shared

/// async wrappers around the Kotlin `IosReminderBridge` (whose completions run on the main thread).
/// Slots cross concurrency boundaries as their Kotlin enum `name` (a Sendable String); a nil baby
/// id means the active baby (alarms of the single-baby version, Shortcuts).
enum ReminderBridge {
    static func alarmFired(babyId: String?, slotName: String) async {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            guard let slot = AlarmSlot.named(slotName) else { return continuation.resume() }
            IosReminderBridge.shared.onAlarmFired(babyId: babyId, slot: slot) { continuation.resume() }
        }
    }

    static func snooze(babyId: String?, firedSlotName: String?) async {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            IosReminderBridge.shared.onSnooze(babyId: babyId, firedSlot: firedSlotName.flatMap(AlarmSlot.named)) {
                continuation.resume()
            }
        }
    }

    static func startFeeding(babyId: String?, firedSlotName: String?) async {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            // side nil = the app picks the suggested side; never invent one here.
            IosReminderBridge.shared.onStartFeeding(
                babyId: babyId,
                firedSlot: firedSlotName.flatMap(AlarmSlot.named),
                side: nil
            ) { continuation.resume() }
        }
    }
}

extension AlarmSlot {
    static func named(_ name: String) -> AlarmSlot? {
        switch name {
        case AlarmSlot.planned.name: AlarmSlot.planned
        case AlarmSlot.snooze.name: AlarmSlot.snooze
        default: nil
        }
    }
}
