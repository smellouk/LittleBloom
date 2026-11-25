import AppIntents

/// AlarmKit secondary button: one-off snooze via the domain (SNOOZE slot); PLANNED is untouched.
@available(iOS 26, *)
struct SnoozeReminderIntent: LiveActivityIntent {
    static let title: LocalizedStringResource = "reminder.action.snooze"
    static let description = IntentDescription("reminder.intent.snooze.description")
    static let isDiscoverable = false

    @Parameter(title: "reminder.title")
    var slot: String

    init() {}

    init(slot: String) {
        self.slot = slot
    }

    func perform() async throws -> some IntentResult {
        await ReminderBridge.snooze(firedSlotName: slot)
        return .result()
    }
}

/// AlarmKit Stop: dismisses the alert and records that this slot fired, so the coordinator
/// schedules the next reminder.
@available(iOS 26, *)
struct StopReminderIntent: LiveActivityIntent {
    static let title: LocalizedStringResource = "reminder.action.stop"
    static let description = IntentDescription("reminder.intent.stop.description")
    static let isDiscoverable = false

    @Parameter(title: "reminder.title")
    var slot: String

    init() {}

    init(slot: String) {
        self.slot = slot
    }

    func perform() async throws -> some IntentResult {
        await ReminderBridge.alarmFired(slotName: slot)
        return .result()
    }
}

/// Opens the app and starts a feeding on the suggested side (Shortcuts, Siri, Action button).
struct StartFeedingIntent: AppIntent {
    static let title: LocalizedStringResource = "reminder.action.startFeeding"
    static let description = IntentDescription("reminder.intent.startFeeding.description")
    static let openAppWhenRun = true

    func perform() async throws -> some IntentResult {
        await ReminderBridge.startFeeding(firedSlotName: nil)
        return .result()
    }
}
