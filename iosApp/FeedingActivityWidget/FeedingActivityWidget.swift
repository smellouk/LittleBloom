import ActivityKit
import SwiftUI
import WidgetKit

struct FeedingActivityWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: FeedingActivityAttributes.self) { context in
            CareCard(baby: context.state.babyID, name: context.state.babyName, timer: timer(context),
                     light: context.state.light, dark: context.state.dark)
                .moves(context.state.animations, state: context.state)
                .widgetURL(timerURL(context.attributes))
                .activitySystemActionForegroundColor(.white)
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    Artwork(state: context.state, size: 40).accessibilityHidden(true)
                }
                DynamicIslandExpandedRegion(.center) {
                    CardTitle(babyName: context.state.babyName, timer: timer(context))
                        .font(.headline).minimumScaleFactor(0.7)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    ElapsedTime(state: context.state).font(.title2.bold())
                }
                DynamicIslandExpandedRegion(.bottom) {
                    if let baby = context.state.babyID {
                        Controls(baby: baby, timer: timer(context), light: context.state.light, dark: context.state.dark)
                            .moves(context.state.animations, state: context.state)
                    }
                }
            } compactLeading: {
                ActivityMark(state: context.state)
            } compactTrailing: {
                ElapsedTime(state: context.state)
                    .font(.caption.bold()).frame(width: 49, alignment: .trailing)
            } minimal: {
                ActivityMark(state: context.state)
            }
            .keylineTint(Color(rgb: context.state.accentRGB))
            .widgetURL(timerURL(context.attributes))
        }
    }

    private func timerURL(_ attributes: FeedingActivityAttributes) -> URL? {
        URL(string: "littlebloom://feeding")?.appendingPathComponent(attributes.sessionID)
    }

    private func timer(_ context: ActivityViewContext<FeedingActivityAttributes>) -> DaySnapshot.Timer {
        let state = context.state
        return DaySnapshot.Timer(session: context.attributes.sessionID, sleeping: state.sleeping == true,
                                 side: state.side, paused: state.paused, start: state.timerStart,
                                 accumulatedSeconds: state.accumulatedSeconds)
    }
}

/// The Lock Screen shows the widget's card. The system gives it at most 160 points of height.
private struct CareCard: View {
    let baby: String?
    let name: String?
    let timer: DaySnapshot.Timer
    let light: DaySnapshot.Cover?
    let dark: DaySnapshot.Cover?

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            VStack(alignment: .leading, spacing: 0) {
                CardTitle(babyName: name, timer: timer)
                    .font(.subheadline.weight(.medium)).minimumScaleFactor(0.7)
                    .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
                TimerClock(timer: timer, size: 40)
            }
            .padding(.leading, 4)
            if let baby { Controls(baby: baby, timer: timer, light: light, dark: dark) }
        }
        .foregroundStyle(.white)
        .padding(14)
        .background { CoverView(light: light, dark: dark) }
    }
}

private typealias FeedState = FeedingActivityAttributes.ContentState

private struct Artwork: View {
    let state: FeedState
    let size: CGFloat
    var body: some View {
        Group {
            if let image = UIImage(named: state.artwork) {
                Image(uiImage: image).resizable().scaledToFill()
            } else {
                Image(systemName: "timer")
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: size * 0.3))
    }
}

private struct ActivityMark: View {
    let state: FeedState

    var body: some View {
        if state.paused {
            Image(systemName: "pause.fill").foregroundStyle(.white)
                .accessibilityLabel(Text("Paused"))
        } else {
            Artwork(state: state, size: 21).accessibilityLabel(state.sleeping == true ? Text("Sleep") : Text("Feeding"))
        }
    }
}

private struct ElapsedTime: View {
    let state: FeedState
    private var pausedTime: String {
        Duration.seconds(state.accumulatedSeconds).formatted(
            .time(pattern: state.accumulatedSeconds >= 3600 ? .hourMinuteSecond : .minuteSecond)
        )
    }

    var body: some View {
        Group {
            if state.paused {
                Text(verbatim: pausedTime)
            } else {
                Text(timerInterval: state.timerStart...Date.distantFuture, countsDown: false)
            }
        }
        .monospacedDigit().lineLimit(1).minimumScaleFactor(0.75).multilineTextAlignment(.trailing)
        .accessibilityLabel(Text("Elapsed time"))
        .accessibilityValue(state.paused ? Text(verbatim: pausedTime) : Text(state.timerStart, style: .timer))
    }
}

@main
struct CareWidgets: WidgetBundle {
    var body: some Widget {
        FeedingActivityWidget()
        DaySummaryWidget()
    }
}
