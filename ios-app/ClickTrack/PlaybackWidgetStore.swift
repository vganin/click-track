import ClickTrackMultiplatform
import WidgetKit

final class PlaybackWidgetStore: HomeScreenWidget {
    func update(state: HomeScreenWidgetState) {
        guard #available(iOS 17.0, *) else { return }
        do {
            try PlaybackWidgetState(state).save()
            WidgetCenter.shared.reloadTimelines(ofKind: PlaybackWidgetState.widgetKind)
        } catch {
            NSLog("Failed to update the home screen widget: %@", "\(error)")
        }
    }
}

private extension PlaybackWidgetState {
    init(_ state: HomeScreenWidgetState) {
        let content = state.content
        self.init(
            title: content.title,
            text: content.text,
            tempo: content.tempo,
            tempoUnit: content.tempoUnit,
            tempoStep: Int(PlayingNowButtonKt.PLAYING_NOW_TEMPO_STEP),
            previous: Button(content.previous),
            play: Button(content.play),
            next: Button(content.next),
            track: content.track.map { track in
                Track(
                    strip: state.strip.map(\.intValue),
                    cueIndex: Int(state.cueIndex),
                    nextCue: track.nextCue,
                    stop: Button(track.stop)
                )
            },
            url: state.url,
            startsLiveActivity: state.startsLiveActivity
        )
    }
}

private extension PlaybackWidgetState.Button {
    init(_ button: PlaybackWidgetButton) {
        self.init(action: WidgetAction(button.action), label: button.label)
    }
}

extension WidgetAction {
    init(_ action: PlaybackWidgetAction) {
        switch action {
        case .startMetronome: self = .startMetronome
        case .pause: self = .pause
        case .resume: self = .resume
        case .stop: self = .stop
        case .slower: self = .slower
        case .faster: self = .faster
        case .previousCue: self = .previousCue
        case .nextCue: self = .nextCue
        default: fatalError("Unknown widget action: \(action)")
        }
    }

    var playbackWidgetAction: PlaybackWidgetAction {
        switch self {
        case .startMetronome: .startMetronome
        case .pause: .pause
        case .resume: .resume
        case .stop: .stop
        case .slower: .slower
        case .faster: .faster
        case .previousCue: .previousCue
        case .nextCue: .nextCue
        }
    }
}
