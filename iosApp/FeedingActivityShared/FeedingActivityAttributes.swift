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
    }
}
