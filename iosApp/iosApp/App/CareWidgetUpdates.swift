import Foundation
@preconcurrency import Shared
import WidgetKit

@MainActor
enum CareWidgetUpdates {
    static let activities = FeedingLiveActivities()

    static func start() {
        activities.start()
        IosFeedingActivityBridge.shared.observeDay { day in
            MainActor.assumeIsolated {
                store(day)
            }
        }
    }

    static func store(_ day: IosWidgetDay?) {
        let snapshot = day.map {
            DaySnapshot(
                baby: $0.baby, babyName: $0.babyName, day: $0.date, feeds: Int($0.feeds),
                diapers: Int($0.diapers), minutes: Int($0.minutes),
                lastFeed: $0.lastFeedMillis.map { Date(timeIntervalSince1970: $0.doubleValue / 1000) },
                lastFeedSide: $0.lastFeedSide, timer: $0.timer.map(timer),
                light: cover($0.light), dark: cover($0.dark), animations: $0.animations
            )
        }
        guard snapshot != DaySnapshot.read() else { return }
        do {
            try DaySnapshot.write(snapshot)
            WidgetCenter.shared.reloadTimelines(ofKind: "LittleBloomDay")
        } catch {
            // No details: they could describe health data. The next change tries again.
            NSLog("Little Bloom could not update its widget.")
        }
    }

    private static func timer(_ timer: IosWidgetTimer) -> DaySnapshot.Timer {
        DaySnapshot.Timer(
            session: timer.session, sleeping: timer.sleeping, side: timer.side, paused: timer.paused,
            start: Date(timeIntervalSince1970: Double(timer.startMillis) / 1000),
            accumulatedSeconds: Int(timer.accumulatedMillis / 1000)
        )
    }

    private static func cover(_ cover: IosWidgetCover) -> DaySnapshot.Cover {
        DaySnapshot.Cover(art: cover.art, rgb: Int(cover.rgb))
    }

    static func afterAction() async {
        if let day = try? await IosFeedingActivityBridge.shared.currentDay() { store(day) }
        await activities.updateAfterAction()
    }
}
