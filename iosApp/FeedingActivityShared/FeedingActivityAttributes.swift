import ActivityKit
import Foundation

struct FeedingActivityAttributes: ActivityAttributes {
    let sessionID: String

    struct ContentState: Codable, Hashable, Sendable {
        let babyID: String?
        let sleeping: Bool?
        let babyName: String?
        let side: String?
        let paused: Bool
        let timerStart: Date
        let accumulatedSeconds: Int
        let artwork: String
        let accentRGB: Int
        /// The card behind the timer, as in the Home Screen widget.
        let light: DaySnapshot.Cover?
        let dark: DaySnapshot.Cover?
        let animations: Bool?
    }
}
