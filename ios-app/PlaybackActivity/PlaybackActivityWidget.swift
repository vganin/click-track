import ActivityKit
import AppIntents
import SwiftUI
import WidgetKit

struct PlaybackActivityWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: PlaybackActivityAttributes.self) { context in
            PlaybackView(state: context.state, isStale: context.isStale)
                .padding(EdgeInsets(top: 12, leading: 14, bottom: 8, trailing: 14))
                .activityBackgroundTint(.playbackBackground)
                .activitySystemActionForegroundColor(.playbackText)
                .widgetURL(URL(string: context.state.url))
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    TempoText(bpm: context.state.bpm)
                        .font(.system(size: 28))
                        .padding(.leading, 4)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    VStack(alignment: .trailing, spacing: 0) {
                        CaptionText(text: context.state.caption)
                        if let track = context.state.track, !context.isStale {
                            RemainingTimeText(track: track)
                        }
                    }
                    .frame(maxHeight: .infinity)
                    .padding(.trailing, 4)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    VStack(alignment: .leading, spacing: 0) {
                        TitleView(state: context.state)
                            .padding(.horizontal, 4)
                        if let track = context.state.track, !track.strip.isEmpty {
                            CueStripView(track: track)
                                .frame(height: 8)
                                .padding(.top, 5)
                        }
                        PlaybackButtons(state: context.state, isStale: context.isStale)
                    }
                }
            } compactLeading: {
                if let track = context.state.track, !track.strip.isEmpty {
                    CueStripView(track: track)
                        .frame(width: 36, height: 14)
                } else {
                    Image(systemName: "metronome.fill")
                        .foregroundStyle(Color.playbackCurrentCue)
                }
            } compactTrailing: {
                TempoText(bpm: context.state.bpm)
            } minimal: {
                TempoText(bpm: context.state.bpm)
                    .minimumScaleFactor(0.6)
            }
            .widgetURL(URL(string: context.state.url))
            .keylineTint(.playbackCurrentCue)
        }
    }
}

private struct TempoText: View {
    let bpm: Int

    var body: some View {
        Text(verbatim: "\(bpm)")
            .fontWeight(.semibold)
            .monospacedDigit()
            .foregroundStyle(Color.playbackText)
    }
}

private struct PlaybackView: View {
    let state: PlaybackActivityAttributes.ContentState
    let isStale: Bool

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 12) {
                Text(verbatim: "\(state.bpm)")
                    .font(.system(size: 44, weight: .semibold))
                    .monospacedDigit()
                    .foregroundStyle(Color.playbackText)
                VStack(alignment: .leading, spacing: 0) {
                    TitleView(state: state)
                    CaptionText(text: state.caption)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            if let track = state.track {
                if !track.strip.isEmpty {
                    CueStripView(track: track)
                        .frame(height: 12)
                        .padding(.top, 5)
                }
                HStack(spacing: 8) {
                    CaptionText(text: track.nextLabel)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if !isStale {
                        RemainingTimeText(track: track)
                    }
                }
                .padding(.top, 3)
            }
            PlaybackButtons(state: state, isStale: isStale)
        }
    }
}

private struct TitleView: View {
    let state: PlaybackActivityAttributes.ContentState

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let trackName = state.trackName {
                CaptionText(text: trackName)
            }
            Text(verbatim: state.title)
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(Color.playbackText)
                .lineLimit(1)
        }
    }
}

private struct CaptionText: View {
    let text: String

    var body: some View {
        Text(verbatim: text)
            .font(.system(size: 13, weight: .medium))
            .foregroundStyle(Color.playbackSecondaryText)
            .lineLimit(1)
    }
}

private struct RemainingTimeText: View {
    let track: PlaybackActivityAttributes.ContentState.Track

    var body: some View {
        if let text {
            text
                .font(.system(size: 13, weight: .medium))
                .monospacedDigit()
                .multilineTextAlignment(.trailing)
                .foregroundStyle(Color.playbackSecondaryText)
                .frame(width: 64, alignment: .trailing)
        }
    }

    private var text: Text? {
        if let seconds = track.pausedRemainingSeconds {
            return Text(Duration.seconds(seconds), format: .time(pattern: .minuteSecond))
        }
        return track.countdown.map { Text(timerInterval: $0, countsDown: true) }
    }
}

private struct PlaybackButtons: View {
    let state: PlaybackActivityAttributes.ContentState
    let isStale: Bool

    var body: some View {
        HStack(spacing: 8) {
            ForEach(state.buttons, id: \.action) { button in
                PlaybackButton(button: button, state: state, isStale: isStale)
            }
        }
        .padding(.top, 2)
    }
}

private struct PlaybackButton: View {
    let button: PlaybackActivityAttributes.ContentState.Button
    let state: PlaybackActivityAttributes.ContentState
    let isStale: Bool

    var body: some View {
        Button(intent: PlaybackActionIntent(button.action)) {
            icon
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(Color.playbackText)
                .frame(maxWidth: .infinity)
                .frame(height: 36)
                .background(isToggle ? Color.playbackButton : Color.playbackText.opacity(0.12), in: Capsule())
                .frame(height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(verbatim: isToggle && isStale ? state.staleToggleLabel : button.label))
    }

    private var isToggle: Bool {
        button.action == .pause || button.action == .resume
    }

    @ViewBuilder private var icon: some View {
        switch button.action {
        case .previousCue: Image(systemName: "backward.end.fill")
        case .nextCue: Image(systemName: "forward.end.fill")
        case .slower: Text(verbatim: "\u{2212}\(state.tempoStep)")
        case .faster: Text(verbatim: "+\(state.tempoStep)")
        case .pause: Image(systemName: isStale ? "playpause.fill" : "pause.fill")
        case .resume: Image(systemName: isStale ? "playpause.fill" : "play.fill")
        case .stop: Image(systemName: "stop.fill")
        }
    }
}

private struct CueStripView: View {
    let track: PlaybackActivityAttributes.ContentState.Track

    var body: some View {
        Canvas { context, size in
            let count = track.strip.count / 3
            let gap = min(2, size.width / CGFloat(max(count, 1)) / 4)
            for index in 0..<count {
                let start = index == 0 ? 0 : CGFloat(track.strip[index * 3 - 3]) / 1000
                let end = CGFloat(track.strip[index * 3]) / 1000
                let startFill = CGFloat(track.strip[index * 3 + 1]) / 1000
                let endFill = CGFloat(track.strip[index * 3 + 2]) / 1000
                let width = (end - start) * size.width - (index == count - 1 ? 0 : gap)
                guard width > 0 else { continue }

                let frame = CGRect(x: start * size.width, y: 0, width: width, height: size.height)
                var segment = context
                segment.clip(to: Path(roundedRect: frame, cornerRadius: min(4, width / 3)))
                segment.fill(Path(frame), with: .color(.playbackText.opacity(0.12)))
                segment.fill(
                    Path { path in
                        path.move(to: CGPoint(x: frame.minX, y: size.height * (1 - startFill)))
                        path.addLine(to: CGPoint(x: frame.maxX, y: size.height * (1 - endFill)))
                        path.addLine(to: CGPoint(x: frame.maxX, y: size.height))
                        path.addLine(to: CGPoint(x: frame.minX, y: size.height))
                        path.closeSubpath()
                    },
                    with: .color(.playbackCurrentCue.opacity(index == track.cueIndex ? 1 : 0.38))
                )
            }
        }
        .accessibilityHidden(true)
    }
}

private extension Color {
    static let playbackBackground = Color(red: 0x1B / 255, green: 0x1A / 255, blue: 0x1A / 255)
    static let playbackText = Color(red: 0xEF / 255, green: 0xEE / 255, blue: 0xEE / 255)
    static let playbackSecondaryText = Color(red: 0xAF / 255, green: 0xAE / 255, blue: 0xAE / 255)
    static let playbackButton = Color(red: 0x98 / 255, green: 0x2D / 255, blue: 0x2D / 255)
    static let playbackCurrentCue = Color(red: 0xD0 / 255, green: 0x45 / 255, blue: 0x45 / 255)
}
