import ActivityKit
import SwiftUI
import WidgetKit

@main
struct FeedingActivityWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: FeedingActivityAttributes.self) { context in
            HStack(spacing: 12) {
                Artwork(state: context.state, size: 42).accessibilityHidden(true)
                VStack(alignment: .leading) {
                    FeedingTitle(state: context.state).font(.headline)
                    FeedingStatus(state: context.state).font(.subheadline)
                }
                Spacer(minLength: 4)
                ElapsedTime(state: context.state).font(.title2.bold())
            }
            .padding()
            .widgetURL(timerURL(context.attributes))
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    HStack {
                        Artwork(state: context.state, size: 30).accessibilityHidden(true)
                        FeedingTitle(state: context.state).font(.headline)
                    }
                }
                DynamicIslandExpandedRegion(.trailing) {
                    ElapsedTime(state: context.state).font(.title2.bold())
                }
                DynamicIslandExpandedRegion(.bottom) {
                    FeedingStatus(state: context.state)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.horizontal, 4)
                }
            } compactLeading: {
                ActivityMark(state: context.state)
            } compactTrailing: {
                ElapsedTime(state: context.state)
                    .font(.caption.bold()).frame(width: 49, alignment: .trailing)
            } minimal: {
                ActivityMark(state: context.state)
            }
            .keylineTint(accent(context.state.accentRGB))
            .widgetURL(timerURL(context.attributes))
        }
    }

    private func timerURL(_ attributes: FeedingActivityAttributes) -> URL? {
        URL(string: "littlebloom://feeding")?.appendingPathComponent(attributes.sessionID)
    }

    private func accent(_ rgb: Int) -> Color {
        Color(red: Double((rgb >> 16) & 255) / 255, green: Double((rgb >> 8) & 255) / 255,
              blue: Double(rgb & 255) / 255)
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
                .accessibilityLabel(Text("Feeding paused"))
        } else {
            Artwork(state: state, size: 21).accessibilityLabel(Text("Feeding"))
        }
    }
}

private struct FeedingTitle: View {
    let state: FeedState
    var body: some View {
        if let name = state.babyName {
            Text("Feeding · \(name)").privacySensitive()
        } else {
            Text("Feeding")
        }
    }
}

private struct FeedingStatus: View {
    let state: FeedState
    var body: some View {
        HStack(spacing: 6) {
            if state.paused {
                Label("Paused", systemImage: "pause.fill")
                if state.side != nil { Text(verbatim: "·").accessibilityHidden(true) }
            }
            switch state.side {
            case "LEFT": Text("Left side")
            case "RIGHT": Text("Right side")
            default: Text("In progress")
            }
        }
        .accessibilityElement(children: .combine)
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
        .accessibilityLabel(Text("Elapsed feeding time"))
        .accessibilityValue(state.paused ? Text(verbatim: pausedTime) : Text(state.timerStart, style: .timer))
    }
}
