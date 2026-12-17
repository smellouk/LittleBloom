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
                .containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("Little Bloom · Today")
        .description("See today’s records and start a timer.")
        .supportedFamilies([.systemMedium, .systemLarge])
    }
}

private struct DaySummaryView: View {
    let day: DaySnapshot?

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("Little Bloom · Today").font(.headline)
                Spacer(minLength: 8)
                if let day {
                    Group {
                        if day.feeding { Text("Feeding now") } else if day.sleeping { Text("Sleeping now") }
                    }
                    .font(.subheadline).privacySensitive()
                }
            }
            .lineLimit(1).minimumScaleFactor(0.75)
            if let day {
                VStack(alignment: .leading, spacing: 2) {
                    if let name = day.babyName { Text(verbatim: name).bold() }
                    if day.isToday {
                        Text("Feeds: \(day.feeds) · Diapers: \(day.diapers) · Sleep: \(day.minutes / 60) h \(day.minutes % 60) min")
                    }
                }
                .font(.subheadline).lineLimit(2).minimumScaleFactor(0.75).privacySensitive()
                HStack {
                    StartButton(label: "Feed left", baby: day.baby, action: "left").disabled(day.feeding)
                    StartButton(label: "Feed right", baby: day.baby, action: "right").disabled(day.feeding)
                    StartButton(label: "Start sleep", baby: day.baby, action: "sleep")
                        .disabled(day.feeding || day.sleeping)
                }
            } else {
                Text("Open Little Bloom to refresh today’s summary.").font(.subheadline)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct StartButton: View {
    let label: LocalizedStringKey
    let baby: String
    let action: String
    @Environment(\.colorScheme) private var scheme

    /// The app's primary colour (ColorSchemes.kt) in light and dark.
    private var tint: Color {
        scheme == .dark
            ? Color(red: 0xA7 / 255, green: 0xD0 / 255, blue: 0xB9 / 255)
            : Color(red: 0x31 / 255, green: 0x5F / 255, blue: 0x50 / 255)
    }

    var body: some View {
        Button(intent: CareTimerIntent(baby: baby, action: action)) {
            Text(label)
                .font(.footnote.bold()).multilineTextAlignment(.center)
                .lineLimit(2).minimumScaleFactor(0.75)
                .frame(maxWidth: .infinity, minHeight: 36)
        }
        .buttonStyle(.bordered).tint(tint)
    }
}
