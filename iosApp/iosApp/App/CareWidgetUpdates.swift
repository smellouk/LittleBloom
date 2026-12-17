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
                diapers: Int($0.diapers), minutes: Int($0.minutes), feeding: $0.feeding, sleeping: $0.sleeping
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

    static func afterAction() async {
        if let day = try? await IosFeedingActivityBridge.shared.currentDay() { store(day) }
        await activities.updateAfterAction()
    }
}
