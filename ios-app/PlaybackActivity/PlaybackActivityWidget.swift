import ActivityKit
import AppIntents
import SwiftUI
import WidgetKit

struct PlaybackActivityWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: PlaybackActivityAttributes.self) { context in
            PlaybackView(state: context.state, isStale: context.isStale)
                .padding(14)
                .activityBackgroundTint(.playbackBackground)
                .activitySystemActionForegroundColor(.playbackText)
                .widgetURL(URL(string: context.state.url))
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.bottom) {
                    PlaybackView(state: context.state, isStale: context.isStale)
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
        VStack(spacing: 10) {
            HStack(spacing: 12) {
                Text(verbatim: "\(state.bpm)")
                    .font(.system(size: 46, weight: .semibold))
                    .monospacedDigit()
                    .foregroundStyle(Color.playbackText)
                VStack(alignment: .leading, spacing: 2) {
                    Text(verbatim: state.title)
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(Color.playbackText)
                    Text(verbatim: state.caption)
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(Color.playbackSecondaryText)
                }
                .lineLimit(1)
                .frame(maxWidth: .infinity, alignment: .leading)
                Button(intent: TogglePlaybackIntent()) {
                    Image(systemName: toggleSymbol)
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(Color.playbackText)
                        .frame(width: 46, height: 46)
                        .background(Color.playbackButton, in: Circle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Text(verbatim: isStale ? state.staleToggleLabel : state.toggleLabel))
            }
            if let track = state.track {
                if !track.strip.isEmpty {
                    CueStripView(track: track)
                        .frame(height: 24)
                }
                HStack(spacing: 8) {
                    Text(verbatim: track.nextLabel)
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if !isStale {
                        remainingTime(track)
                            .monospacedDigit()
                            .multilineTextAlignment(.trailing)
                            .frame(width: 64, alignment: .trailing)
                    }
                }
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(Color.playbackSecondaryText)
            }
        }
    }

    private var toggleSymbol: String {
        if isStale { return "playpause.fill" }
        return state.isPaused ? "play.fill" : "pause.fill"
    }

    private func remainingTime(_ track: PlaybackActivityAttributes.ContentState.Track) -> Text {
        if let seconds = track.pausedRemainingSeconds {
            return Text(Duration.seconds(seconds), format: .time(pattern: .minuteSecond))
        }
        return Text(timerInterval: track.cueStart...track.cueEnd, countsDown: true)
    }
}

private struct CueStripView: View {
    let track: PlaybackActivityAttributes.ContentState.Track

    var body: some View {
        Canvas { context, size in
            let count = track.strip.count / 3
            let gap = min(2, size.width / CGFloat(max(count, 1)) / 4)
            for index in 0..<count {
                let start = CGFloat(track.strip[index * 3]) / 1000
                let end = CGFloat(track.strip[index * 3 + 1]) / 1000
                let fill = CGFloat(track.strip[index * 3 + 2]) / 1000
                let width = (end - start) * size.width - (index == count - 1 ? 0 : gap)
                guard width > 0 else { continue }

                let frame = CGRect(x: start * size.width, y: 0, width: width, height: size.height)
                var segment = context
                segment.clip(to: Path(roundedRect: frame, cornerRadius: min(4, width / 3)))
                segment.fill(Path(frame), with: .color(.playbackText.opacity(0.12)))
                segment.fill(
                    Path(CGRect(x: frame.minX, y: size.height * (1 - fill), width: width, height: size.height * fill)),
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
