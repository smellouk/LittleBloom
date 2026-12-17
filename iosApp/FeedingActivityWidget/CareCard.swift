import SwiftUI
import WidgetKit

// The parts the Home Screen widget and the Live Activity share.

/// "Mila · Feeding · Left", or "Today" without a timer. One stop for VoiceOver.
struct CardTitle: View {
    let babyName: String?
    let timer: DaySnapshot.Timer?

    var body: some View {
        HStack(spacing: 4) {
            if let babyName {
                Text(verbatim: babyName).privacySensitive()
                Text(verbatim: "·").accessibilityHidden(true)
            }
            status
        }
        .lineLimit(1)
        .accessibilityElement(children: .combine)
    }

    private var status: Text {
        guard let timer else { return Text("Today") }
        return switch (timer.sleeping, timer.paused, timer.side) {
        case (true, true, _): Text("Sleep paused")
        case (true, false, _): Text("Sleeping")
        case (false, true, _): Text("Feeding paused")
        case (false, false, "LEFT"): Text("Feeding · Left")
        case (false, false, "RIGHT"): Text("Feeding · Right")
        default: Text("Feeding")
        }
    }
}

extension View {
    /// One short change when the timer or a count changes. The system draws it between two states.
    /// `state` is what the card shows: without animations, each new state replaces the whole view.
    func moves(_ animations: Bool?, state: some Hashable) -> some View {
        modifier(Moves(allowed: animations ?? true, state: state))
    }

    /// A content transition that stops with the animations setting and with Reduce Motion.
    func change(_ transition: ContentTransition) -> some View { modifier(Change(transition: transition)) }
}

private extension EnvironmentValues {
    @Entry var still = false
}

/// WidgetKit ignores a disabled transaction, so a still card gets transitions that do nothing.
private struct Moves<State: Hashable>: ViewModifier {
    let allowed: Bool
    let state: State
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        if allowed && !reduceMotion {
            content
        } else {
            content
                .environment(\.still, true)
                .contentTransition(.identity)
                .id(state)
                .transition(.identity)
        }
    }
}

private struct Change: ViewModifier {
    let transition: ContentTransition
    @Environment(\.still) private var still
    func body(content: Content) -> some View { content.contentTransition(still ? .identity : transition) }
}

struct TimerClock: View {
    let timer: DaySnapshot.Timer
    var size: CGFloat = 42
    private var paused: Duration { .seconds(timer.accumulatedSeconds) }

    var body: some View {
        Group {
            if timer.paused {
                Text(verbatim: paused.formatted(
                    .time(pattern: timer.accumulatedSeconds >= 3600 ? .hourMinuteSecond : .minuteSecond)
                ))
            } else {
                Text(timerInterval: timer.start...Date.distantFuture, countsDown: false)
            }
        }
        .font(.system(size: size, weight: .semibold, design: .rounded)).monospacedDigit()
        .lineLimit(1).minimumScaleFactor(0.6).multilineTextAlignment(.leading)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text("Elapsed time"))
        .accessibilityValue(timer.paused ? Text(verbatim: spoken) : Text(timer.start, style: .timer))
    }

    /// VoiceOver would read "07:05" as a time of day.
    private var spoken: String {
        paused.formatted(.units(allowed: [.hours, .minutes, .seconds], width: .wide))
    }
}

struct Icon: View {
    let name: String
    let size: CGFloat
    var body: some View {
        Image(name).renderingMode(.template).resizable().scaledToFit().frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}

/// Left, Right and Sleep. A feed keeps the sides to switch them, next to round Pause and Stop buttons.
struct Controls: View {
    let baby: String
    let timer: DaySnapshot.Timer?
    let light: DaySnapshot.Cover?
    let dark: DaySnapshot.Cover?

    var body: some View {
        HStack(spacing: 8) {
            if timer?.sleeping != true {
                side("left", label: "Left", hint: "Feed left", selected: timer?.side == "LEFT")
                side("right", label: "Right", hint: "Feed right", selected: timer?.side == "RIGHT")
            }
            if let timer {
                let round = !timer.sleeping
                button(timer.paused ? "resume" : "pause", hint: timer.paused ? "Resume" : "Pause",
                       style: ControlStyle(main: cover, round: round)) {
                    Image(systemName: timer.paused ? "play.fill" : "pause.fill")
                        .change(.symbolEffect(.replace))
                    if !round { Text(timer.paused ? "Resume" : "Pause") }
                }
                button("stop", hint: "Stop and save", style: ControlStyle(round: round)) {
                    Image(systemName: "stop.fill")
                    if !round { Text("Stop") }
                }
            } else {
                button("sleep", hint: "Start sleep", style: ControlStyle()) {
                    Image(systemName: "moon.fill")
                    Text("Sleep")
                }
            }
        }
    }

    @Environment(\.colorScheme) private var scheme
    private var cover: Color { Color(rgb: ((scheme == .dark ? dark : light) ?? .standard).rgb) }

    private func side(
        _ action: String, label: LocalizedStringKey, hint: LocalizedStringKey, selected: Bool
    ) -> some View {
        button(action, hint: hint, style: ControlStyle(selected: selected)) {
            // Mirrored for the right side; the baby lies on that side.
            Icon(name: "widget_feeding", size: 20).scaleEffect(x: action == "right" ? -1 : 1)
            Text(label)
        }
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func button(
        _ action: String, hint: LocalizedStringKey, style: ControlStyle, @ViewBuilder label: () -> some View
    ) -> some View {
        Button(intent: CareTimerIntent(baby: baby, session: timer?.session ?? "", action: action)) {
            HStack(spacing: 6, content: label)
        }
        .buttonStyle(style)
        .accessibilityLabel(Text(hint))
    }
}

/// With `main`, the colour of its content, the button is filled white like a player's play button.
private struct ControlStyle: ButtonStyle {
    var main: Color?
    var selected = false
    var round = false
    @Environment(\.widgetRenderingMode) private var mode

    func makeBody(configuration: Configuration) -> some View {
        // A tinted Home Screen gives everything one colour, so a filled button would hide its icon.
        let filled = main != nil && mode == .fullColor
        configuration.label
            .font(.subheadline.weight(.semibold)).lineLimit(1).minimumScaleFactor(0.6)
            .padding(.horizontal, round ? 0 : 8)
            .frame(maxWidth: round ? nil : .infinity)
            .frame(width: round ? 48 : nil, height: 48)
            .foregroundStyle(filled ? main ?? .white : .white)
            .background(.white.opacity(filled ? 1 : main != nil ? 0.3 : selected ? 0.2 : 0.16), in: Capsule())
            .overlay { if selected { Capsule().strokeBorder(.white, lineWidth: 2) } }
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}

/// The artwork at the end of the widget, fading into the colour behind the text and the buttons.
struct CoverView: View {
    let light: DaySnapshot.Cover?
    let dark: DaySnapshot.Cover?
    @Environment(\.colorScheme) private var scheme
    @Environment(\.layoutDirection) private var direction

    private var cover: DaySnapshot.Cover { (scheme == .dark ? dark : light) ?? .standard }

    var body: some View {
        let color = Color(rgb: cover.rgb)
        GeometryReader { proxy in
            let side = min(max(proxy.size.height, proxy.size.width * 0.6), proxy.size.width)
            ZStack(alignment: .trailing) {
                color
                if let path = Bundle.main.path(forResource: cover.art, ofType: "webp"),
                   // Live Activities refuse pictures much larger than they show.
                   let art = UIImage(contentsOfFile: path)?.preparingThumbnail(of: CGSize(width: 600, height: 600)) {
                    Image(uiImage: art).resizable().frame(width: side, height: side)
                        .overlay(
                            LinearGradient(
                                stops: zip([0, 0.12, 0.23, 0.35, 0.47, 0.58, 0.7], [1, 0.96, 0.8, 0.5, 0.2, 0.04, 0])
                                    .map { .init(color: color.opacity($1), location: $0) },
                                startPoint: direction == .rightToLeft ? .trailing : .leading,
                                endPoint: direction == .rightToLeft ? .leading : .trailing
                            )
                        )
                }
                VStack(spacing: 0) {
                    Spacer(minLength: 0)
                    LinearGradient(colors: [color.opacity(0), color.opacity(0.9)], startPoint: .top, endPoint: .bottom)
                        .frame(height: 40)
                    color.opacity(0.9).frame(height: 66)
                }
            }
            .frame(width: proxy.size.width, height: proxy.size.height)
            .clipped()
        }
        .accessibilityHidden(true)
    }
}

private extension DaySnapshot.Cover {
    /// Before the app has stored a theme.
    static let standard = DaySnapshot.Cover(art: "studio_tide_family", rgb: 0x46337E)
}

extension Color {
    init(rgb: Int) {
        self.init(red: Double((rgb >> 16) & 255) / 255, green: Double((rgb >> 8) & 255) / 255,
                  blue: Double(rgb & 255) / 255)
    }
}
