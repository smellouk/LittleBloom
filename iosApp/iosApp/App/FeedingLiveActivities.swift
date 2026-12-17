import ActivityKit
import Foundation
@preconcurrency import Shared
import UIKit

@MainActor
final class FeedingLiveActivities {
    private typealias State = FeedingActivityAttributes.ContentState
    private typealias Feed = Activity<FeedingActivityAttributes>
    private var desired: [String: State]?
    private var requested = Set<String>()
    private var syncing = false
    private var needsSync = false

    func start() {
        IosFeedingActivityBridge.shared.observe { [weak self] sessions in
            // The shared observer delivers complete snapshots on its MainScope.
            MainActor.assumeIsolated {
                self?.desired = Self.states(sessions)
                self?.refresh()
            }
        }
    }

    private static func states(_ sessions: [IosFeedingActivityState]) -> [String: State] {
        Dictionary(uniqueKeysWithValues: sessions.map { session in
            (session.sessionId, State(
                babyID: session.babyId, sleeping: session.sleeping, babyName: session.babyName,
                side: session.side, paused: session.paused,
                timerStart: Date(timeIntervalSince1970: Double(session.timerStartMillis) / 1000),
                accumulatedSeconds: Int(session.accumulatedMillis / 1000),
                artwork: session.artwork, accentRGB: Int(session.accentRgb),
                light: DaySnapshot.Cover(art: session.light.art, rgb: Int(session.light.rgb)),
                dark: DaySnapshot.Cover(art: session.dark.art, rgb: Int(session.dark.rgb)),
                animations: session.animations
            ))
        })
    }

    func updateAfterAction() async {
        guard let sessions = try? await IosFeedingActivityBridge.shared.currentSessions() else { return }
        let states = Self.states(sessions)
        desired = states
        await reconcile(states, fromIntent: true)
    }

    func refresh() {
        needsSync = true
        guard !syncing, desired != nil else { return }
        syncing = true
        Task {
            while needsSync, let desired {
                needsSync = false
                await reconcile(desired)
            }
            syncing = false
        }
    }

    private func reconcile(_ sessions: [String: State], fromIntent: Bool = false) async {
        requested.formIntersection(sessions.keys)
        var existing = Set<String>()
        for activity in Feed.activities {
            let id = activity.attributes.sessionID
            guard let state = sessions[id], existing.insert(id).inserted else {
                await activity.end(nil, dismissalPolicy: .immediate)
                continue
            }
            requested.insert(id)
            if activity.content.state != state {
                await activity.update(ActivityContent(state: state, staleDate: nil))
            }
        }
        guard fromIntent || UIApplication.shared.applicationState == .active,
              ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        for (id, state) in sessions where !requested.contains(id) {
            // A manual dismissal lasts for the rest of this session. A stopped session can be undone.
            do {
                _ = try Feed.request(attributes: FeedingActivityAttributes(sessionID: id),
                                     content: ActivityContent(state: state, staleDate: nil), pushType: nil)
                requested.insert(id)
            } catch {
                // The system can refuse a new activity. Retry on the next foreground or session change.
                NSLog("Little Bloom could not present a feeding Live Activity.")
            }
        }
    }
}
