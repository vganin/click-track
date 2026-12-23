import ActivityKit
import AppIntents
import SwiftUI
import WidgetKit

struct PlaybackActivityWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: PlaybackActivityAttributes.self) { context in
            PlaybackView(state: context.state, isFinished: context.isStale)
                .padding(14)
                .activityBackgroundTint(.playbackBackground)
                .activitySystemActionForegroundColor(.playbackText)
                .widgetURL(URL(string: context.state.url))
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.bottom) {
                    PlaybackView(state: context.state, isFinished: context.isStale)
                }
            } compactLeading: {
                if context.state.strip.isEmpty {
                    PlaybackIcon()
                } else {
                    CueStripView(strip: context.state.strip)
                        .frame(width: 36, height: 14)
                }
            } compactTrailing: {
                if let bpm = context.state.bpm {
                    TempoText(bpm: bpm)
                } else {
                    PlaybackIcon()
                }
            } minimal: {
                if let bpm = context.state.bpm {
                    TempoText(bpm: bpm)
                        .minimumScaleFactor(0.6)
                } else {
                    PlaybackIcon()
                }
            }
            .widgetURL(URL(string: context.state.url))
            .keylineTint(.playbackCurrentCue)
        }
    }
}

private struct PlaybackIcon: View {
    var body: some View {
        Image(systemName: "metronome.fill")
            .foregroundStyle(Color.playbackCurrentCue)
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
    let isFinished: Bool

    var body: some View {
        VStack(spacing: 10) {
            HStack(spacing: 12) {
                if let bpm = state.bpm {
                    Text(verbatim: "\(bpm)")
                        .font(.system(size: 46, weight: .semibold))
                        .monospacedDigit()
                        .foregroundStyle(Color.playbackText)
                }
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
                ToggleButton(label: state.toggleLabel)
            }
            if !state.strip.isEmpty {
                CueStripView(strip: state.strip)
                    .frame(height: 24)
                    .opacity(isFinished ? 0.38 : 1)
            }
        }
    }
}

private struct ToggleButton: View {
    let label: String

    var body: some View {
        Button(intent: TogglePlaybackIntent()) {
            Image(systemName: "playpause.fill")
                .font(.system(size: 20, weight: .semibold))
                .foregroundStyle(Color.playbackText)
                .frame(width: 46, height: 46)
                .background(Color.playbackButton, in: Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(verbatim: label))
    }
}

private struct CueStripView: View {
    let strip: [Int]

    var body: some View {
        Canvas { context, size in
            let count = strip.count / 3
            let gap = min(2, size.width / CGFloat(max(count, 1)) / 4)
            for index in 0..<count {
                let start = CGFloat(strip[index * 3]) / 1000
                let end = CGFloat(strip[index * 3 + 1]) / 1000
                let fill = CGFloat(strip[index * 3 + 2]) / 1000
                let width = (end - start) * size.width - (index == count - 1 ? 0 : gap)
                guard width > 0 else { continue }

                let frame = CGRect(x: start * size.width, y: 0, width: width, height: size.height)
                var segment = context
                segment.clip(to: Path(roundedRect: frame, cornerRadius: min(4, width / 3)))
                segment.fill(Path(frame), with: .color(.playbackText.opacity(0.12)))
                segment.fill(
                    Path(CGRect(x: frame.minX, y: size.height * (1 - fill), width: width, height: size.height * fill)),
                    with: .color(.playbackCurrentCue)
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
