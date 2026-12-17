import SwiftUI
import WidgetKit

private struct DayEntry: TimelineEntry {
    let date: Date
    let snapshot: DaySnapshot?
}

private struct DayProvider: TimelineProvider {
    func placeholder(in context: Context) -> DayEntry { DayEntry(date: .now, snapshot: nil) }
    func getSnapshot(in context: Context, completion: @escaping (DayEntry) -> Void) {
        completion(DayEntry(date: .now, snapshot: DaySnapshot.read()))
    }
    func getTimeline(in context: Context, completion: @escaping (Timeline<DayEntry>) -> Void) {
        let now = Date()
        let tomorrow = Calendar.current.startOfDay(for: Calendar.current.date(byAdding: .day, value: 1, to: now)!)
        // Reload at midnight, when the stored counts stop being today's.
        completion(Timeline(entries: [DayEntry(date: now, snapshot: DaySnapshot.read())], policy: .after(tomorrow)))
    }
}

struct DaySummaryWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "LittleBloomDay", provider: DayProvider()) { entry in
            DaySummaryView(day: entry.snapshot)
                .moves(entry.snapshot?.animations, state: entry.date)
                .containerBackground(for: .widget) { CoverView(light: entry.snapshot?.light, dark: entry.snapshot?.dark) }
        }
        .configurationDisplayName("Little Bloom · Today")
        .description("See today’s records and start a timer.")
        .supportedFamilies([.systemMedium, .systemLarge])
        .contentMarginsDisabled()
    }
}

/// Laid out like a music player: the baby's artwork as the cover, the day or the running timer as the
/// title, and the controls in one row at the bottom. The Android twin is DayWidgetContent.kt.
private struct DaySummaryView: View {
    let day: DaySnapshot?
    @Environment(\.widgetFamily) private var family

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            VStack(alignment: .leading, spacing: 2) {
                title.font(day?.timer == nil ? .title3.weight(.semibold) : .subheadline.weight(.medium))
                if let timer = day?.timer { TimerClock(timer: timer) }
                if let day, day.isToday, day.timer == nil || family == .systemLarge {
                    Summary(day: day).font(family == .systemLarge ? .body : .footnote)
                }
            }
            .minimumScaleFactor(0.7).privacySensitive()
            // The widget can't grow, so larger text would push the buttons out of it.
            .dynamicTypeSize(...(family == .systemLarge ? DynamicTypeSize.accessibility2 : .xLarge))
            .padding(.leading, 4)
            Spacer(minLength: 0)
            if let day { Controls(baby: day.baby, timer: day.timer, light: day.light, dark: day.dark) }
        }
        .foregroundStyle(.white)
        .padding(14)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }

    @ViewBuilder private var title: some View {
        if let day {
            CardTitle(babyName: day.babyName, timer: day.timer)
        } else {
            Text("Open Little Bloom to refresh today’s summary.").frame(maxWidth: 200, alignment: .leading)
        }
    }
}

/// The day in lines: counts, sleep and the last feed.
private struct Summary: View {
    let day: DaySnapshot
    @ScaledMetric(relativeTo: .footnote) private var iconSize = 15

    var body: some View {
        let hours = day.minutes / 60
        let minutes = day.minutes % 60
        VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 12) {
                line(Icon(name: "widget_feeding", size: iconSize)) { Text("Feeds: \(day.feeds)").change(.numericText(value: Double(day.feeds))) }
                line(Icon(name: "widget_diaper", size: iconSize)) { Text("Diapers: \(day.diapers)").change(.numericText(value: Double(day.diapers))) }
            }
            line(symbol("moon.fill")) {
                if hours > 0 { Text("Sleep: \(hours) h \(minutes) min") } else { Text("Sleep: \(minutes) min") }
            }
            if let start = day.lastFeed {
                let time = start.formatted(date: .omitted, time: .shortened)
                line(symbol("clock")) {
                    switch day.lastFeedSide {
                    case "LEFT": Text("Last feed: \(time) · Left")
                    case "RIGHT": Text("Last feed: \(time) · Right")
                    default: Text("Last feed: \(time)")
                    }
                }
            }
        }
        .lineLimit(1)
    }

    private func line(_ icon: some View, @ViewBuilder text: () -> some View) -> some View {
        HStack(spacing: 6) {
            icon.accessibilityHidden(true)
            text()
        }
    }

    private func symbol(_ name: String) -> some View {
        Image(systemName: name).resizable().scaledToFit().padding(1).frame(width: iconSize, height: iconSize)
    }
}
