import SwiftUI
import WidgetKit

struct PlaybackHomeWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: PlaybackWidgetState.widgetKind, provider: PlaybackWidgetProvider()) { entry in
            PlaybackHomeWidgetView(state: entry.state)
        }
        .configurationDisplayName("Playback")
        .description("See the tempo, start and stop the metronome, and control what’s playing.")
        .supportedFamilies([.systemSmall, .systemMedium])
        .contentMarginsDisabled()
    }
}

private struct PlaybackWidgetEntry: TimelineEntry {
    let date: Date
    let state: PlaybackWidgetState
}

private struct PlaybackWidgetProvider: TimelineProvider {
    func placeholder(in context: Context) -> PlaybackWidgetEntry {
        PlaybackWidgetEntry(date: .now, state: .initial)
    }

    func getSnapshot(in context: Context, completion: @escaping (PlaybackWidgetEntry) -> Void) {
        completion(currentEntry())
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<PlaybackWidgetEntry>) -> Void) {
        completion(Timeline(entries: [currentEntry()], policy: .never))
    }

    private func currentEntry() -> PlaybackWidgetEntry {
        PlaybackWidgetEntry(date: .now, state: .load() ?? .initial)
    }
}

private struct PlaybackHomeWidgetView: View {
    @Environment(\.widgetFamily) private var family

    let state: PlaybackWidgetState

    var body: some View {
        Group {
            if family == .systemSmall {
                SmallView(state: state)
            } else {
                MediumView(state: state)
            }
        }
        .padding(12)
        .containerBackground(Color.widgetBackground, for: .widget)
        .widgetURL(URL(string: state.url))
    }
}

private struct SmallView: View {
    let state: PlaybackWidgetState

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            TitleText(text: state.title)
            CaptionText(text: state.text)
            Spacer(minLength: 0)
            TempoView(state: state, size: 40)
            Spacer(minLength: 4)
            HStack(spacing: 6) {
                WidgetButton(button: state.previous, state: state)
                WidgetButton(button: state.play, state: state, isPrimary: true)
                WidgetButton(button: state.next, state: state)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }
}

private struct MediumView: View {
    let state: PlaybackWidgetState

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .top, spacing: 12) {
                TempoView(state: state, size: state.track == nil ? 52 : 36)
                Spacer(minLength: 0)
                VStack(alignment: .trailing, spacing: 0) {
                    TitleText(text: state.title)
                    CaptionText(text: state.text)
                }
            }
            Spacer(minLength: 0)
            if let track = state.track {
                WidgetCueStrip(track: track)
                    .frame(height: 12)
                CaptionText(text: track.nextCue)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.vertical, 4)
            }
            HStack(spacing: 8) {
                WidgetButton(button: state.previous, state: state)
                WidgetButton(button: state.play, state: state, isPrimary: true)
                WidgetButton(button: state.next, state: state)
                if let track = state.track {
                    WidgetButton(button: track.stop, state: state)
                }
            }
        }
    }
}

private struct TempoView: View {
    let state: PlaybackWidgetState
    let size: CGFloat

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 4) {
            Text(verbatim: state.tempo)
                .font(.system(size: size, weight: .semibold))
                .monospacedDigit()
                .foregroundStyle(Color.widgetText)
            CaptionText(text: state.tempoUnit)
        }
        .lineLimit(1)
        .minimumScaleFactor(0.6)
        .accessibilityElement(children: .combine)
    }
}

private struct TitleText: View {
    let text: String

    var body: some View {
        Text(verbatim: text)
            .font(.system(size: 15, weight: .semibold))
            .foregroundStyle(Color.widgetText)
            .lineLimit(1)
    }
}

private struct CaptionText: View {
    let text: String

    var body: some View {
        Text(verbatim: text)
            .font(.system(size: 13, weight: .medium))
            .foregroundStyle(Color.widgetSecondaryText)
            .lineLimit(1)
    }
}

private struct WidgetButton: View {
    @Environment(\.widgetRenderingMode) private var renderingMode

    let button: PlaybackWidgetState.Button
    let state: PlaybackWidgetState
    var isPrimary = false

    var body: some View {
        Group {
            if button.action == .startMetronome && state.startsLiveActivity == true {
                Button(intent: PlaybackWidgetStartIntent()) { label }
            } else {
                Button(intent: PlaybackWidgetIntent(button.action)) { label }
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(verbatim: button.label))
    }

    private var label: some View {
        icon
            .font(.system(size: 17, weight: .semibold))
            .foregroundStyle(isPrimary && renderingMode == .fullColor ? Color.widgetOnPlay : Color.widgetText)
            .frame(maxWidth: .infinity)
            .frame(height: 40)
            .background(background, in: Capsule())
            .contentShape(Rectangle())
    }

    private var background: Color {
        guard isPrimary else { return .widgetText.opacity(0.1) }
        return renderingMode == .fullColor ? .widgetPlay : .widgetText.opacity(0.25)
    }

    @ViewBuilder private var icon: some View {
        switch button.action {
        case .startMetronome, .resume: Image(systemName: "play.fill")
        case .pause: Image(systemName: "pause.fill")
        case .stop: Image(systemName: "stop.fill")
        case .slower: Text(verbatim: "\u{2212}\(state.tempoStep)")
        case .faster: Text(verbatim: "+\(state.tempoStep)")
        case .previousCue: Image(systemName: "backward.end.fill")
        case .nextCue: Image(systemName: "forward.end.fill")
        }
    }
}

private struct WidgetCueStrip: View {
    let track: PlaybackWidgetState.Track

    var body: some View {
        CueStripView(
            strip: track.strip,
            cueIndex: track.cueIndex,
            trackColor: .widgetText.opacity(0.12),
            currentColor: .widgetPlay,
            otherColor: .widgetText.opacity(0.38)
        )
    }
}

private extension PlaybackWidgetState {
    static var initial: PlaybackWidgetState {
        PlaybackWidgetState(
            title: String(localized: "Metronome"),
            text: "4/4",
            tempo: "120",
            tempoUnit: String(localized: "BPM"),
            tempoStep: 5,
            previous: Button(action: .slower, label: String(localized: "Slower by 5")),
            play: Button(action: .startMetronome, label: String(localized: "Play")),
            next: Button(action: .faster, label: String(localized: "Faster by 5")),
            track: nil,
            url: "clicktrack://metronome",
            startsLiveActivity: false
        )
    }
}

private extension Color {
    static let widgetBackground = Color(light: 0xEFEEEE, dark: 0x1B1A1A)
    static let widgetText = Color(light: 0x1B1A1A, dark: 0xEFEEEE)
    static let widgetSecondaryText = Color(light: 0x5B5A5A, dark: 0xAFAEAE)
    static let widgetPlay = Color(light: 0xA53030, dark: 0x982D2D)
    static let widgetOnPlay = Color(light: 0xEFEEEE, dark: 0xEFEEEE)

    init(light: UInt32, dark: UInt32) {
        self.init(UIColor { UIColor(rgb: $0.userInterfaceStyle == .dark ? dark : light) })
    }
}

private extension UIColor {
    convenience init(rgb: UInt32) {
        self.init(
            red: CGFloat(rgb >> 16 & 0xFF) / 255,
            green: CGFloat(rgb >> 8 & 0xFF) / 255,
            blue: CGFloat(rgb & 0xFF) / 255,
            alpha: 1
        )
    }
}
