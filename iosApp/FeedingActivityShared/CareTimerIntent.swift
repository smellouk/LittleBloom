import AppIntents
import Foundation
#if LITTLEBLOOM_APP
@preconcurrency import Shared
#endif

struct CareTimerIntent: LiveActivityIntent {
    static let title: LocalizedStringResource = "Little Bloom timer"
    static let isDiscoverable = false
    @Parameter(title: "Baby") var baby: String
    @Parameter(title: "Session") var session: String
    @Parameter(title: "Action") var action: String

    init() {}
    init(baby: String, session: String = "", action: String) {
        self.baby = baby
        self.session = session
        self.action = action
    }

    @MainActor
    func perform() async throws -> some IntentResult {
#if LITTLEBLOOM_APP
        try await IosFeedingActivityBridge.shared.perform(baby: baby, session: session, action: action)
        await CareWidgetUpdates.afterAction()
#endif
        return .result()
    }
}
