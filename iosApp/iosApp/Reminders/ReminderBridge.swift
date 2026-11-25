@preconcurrency import Shared

/// async wrappers around the Kotlin `IosReminderBridge` (whose completions run on the main thread).
/// Slots cross concurrency boundaries as their Kotlin enum `name` (a Sendable String).
enum ReminderBridge {
    static func alarmFired(slotName: String) async {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            guard let slot = AlarmSlot.named(slotName) else { return continuation.resume() }
            IosReminderBridge.shared.onAlarmFired(slot: slot) { continuation.resume() }
        }
    }

    static func snooze(firedSlotName: String?) async {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            IosReminderBridge.shared.onSnooze(firedSlot: firedSlotName.flatMap(AlarmSlot.named)) {
                continuation.resume()
            }
        }
    }

    static func startFeeding(firedSlotName: String?) async {
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            // side nil = the app picks the suggested side; never invent one here.
            IosReminderBridge.shared.onStartFeeding(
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
