import AppIntents

/// AlarmKit secondary button: one-off snooze of that baby's reminder via the domain (SNOOZE slot);
/// PLANNED is untouched.
@available(iOS 26, *)
struct SnoozeReminderIntent: LiveActivityIntent {
    static let title: LocalizedStringResource = "reminder.action.snooze"
    static let description = IntentDescription("reminder.intent.snooze.description")
    static let isDiscoverable = false

    @Parameter(title: "reminder.title")
    var slot: String

    /// Missing for alarms of the single-baby version (= the active baby).
    @Parameter(title: "reminder.title")
    var babyId: String?

    init() {}

    init(slot: String, babyId: String) {
        self.slot = slot
        self.babyId = babyId
    }

    func perform() async throws -> some IntentResult {
        await ReminderBridge.snooze(babyId: babyId, firedSlotName: slot)
        return .result()
    }
}

/// AlarmKit Stop: dismisses the alert and records that this baby's slot fired, so the
/// coordinator schedules that baby's next reminder.
@available(iOS 26, *)
struct StopReminderIntent: LiveActivityIntent {
    static let title: LocalizedStringResource = "reminder.action.stop"
    static let description = IntentDescription("reminder.intent.stop.description")
    static let isDiscoverable = false

    @Parameter(title: "reminder.title")
    var slot: String

    /// Missing for alarms of the single-baby version (= the active baby).
    @Parameter(title: "reminder.title")
    var babyId: String?

    init() {}

    init(slot: String, babyId: String) {
        self.slot = slot
        self.babyId = babyId
    }

    func perform() async throws -> some IntentResult {
        await ReminderBridge.alarmFired(babyId: babyId, slotName: slot)
        return .result()
    }
}

/// Opens the app and starts a feeding for the baby shown in the app, on the suggested side
/// (Shortcuts, Siri, Action button).
struct StartFeedingIntent: AppIntent {
    static let title: LocalizedStringResource = "reminder.action.startFeeding"
    static let description = IntentDescription("reminder.intent.startFeeding.description")
    static let openAppWhenRun = true

    func perform() async throws -> some IntentResult {
        await ReminderBridge.startFeeding(babyId: nil, firedSlotName: nil)
        return .result()
    }
}
