import ActivityKit
import ClickTrackMultiplatform
import UIKit

final class UnavailablePlaybackActivity: PlaybackActivity {
    func handleActions(onAction: @escaping (PlayingNowAction) -> Void) {}

    func observeAvailability(onChange: @escaping (KotlinBoolean) -> Void) {}

    func show(state: PlaybackActivityState) -> Bool { false }

    func end() {}
}

@available(iOS 17.0, *)
final class PlaybackActivityController: PlaybackActivity {
    private typealias PlaybackLiveActivity = Activity<PlaybackActivityAttributes>

    private let authorization = ActivityAuthorizationInfo()
    private var activity: PlaybackLiveActivity?
    private var shownContent: ActivityContent<PlaybackActivityAttributes.ContentState>?
    private var updates: Task<Void, Never>?
    private var changeCount = 0

    init() {
        Self.endAll()
        for name in [UIApplication.didBecomeActiveNotification, UIApplication.protectedDataDidBecomeAvailableNotification] {
            NotificationCenter.default.addObserver(forName: name, object: nil, queue: .main) { [weak self] _ in
                self?.synchronize()
            }
        }
    }

    static func endAll() {
        let done = DispatchSemaphore(value: 0)
        Task.detached {
            for activity in PlaybackLiveActivity.activities {
                await activity.end(nil, dismissalPolicy: .immediate)
            }
            done.signal()
        }
        _ = done.wait(timeout: .now() + 1)
    }

    func handleActions(onAction: @escaping (PlayingNowAction) -> Void) {
        Task { @MainActor in PlaybackActionIntent.onAction = { onAction($0.playingNowAction) } }
    }

    func observeAvailability(onChange: @escaping (KotlinBoolean) -> Void) {
        onChange(KotlinBoolean(bool: authorization.areActivitiesEnabled))
        Task { @MainActor [authorization] in
            for await isEnabled in authorization.activityEnablementUpdates {
                onChange(KotlinBoolean(bool: isEnabled))
            }
        }
    }

    func show(state: PlaybackActivityState) -> Bool {
        let content = ActivityContent(state: contentState(state), staleDate: staleDate(state))
        shownContent = content
        if let activity, [.active, .stale].contains(activity.activityState) || activity.content.state.url == state.url {
            apply(retrying: state.isPaused) { await activity.update(content) }
            return true
        }
        do {
            activity = try PlaybackLiveActivity.request(attributes: PlaybackActivityAttributes(), content: content)
            changeCount += 1
            endOthers()
            return true
        } catch {
            NSLog("Failed to start the playback activity: %@", "\(error)")
            return false
        }
    }

    func end() {
        guard let activity else { return }
        self.activity = nil
        shownContent = nil
        apply(retrying: true) { await activity.end(nil, dismissalPolicy: .immediate) }
    }

    private func synchronize() {
        if let activity, let shownContent {
            enqueue { await activity.update(shownContent) }
        }
        endOthers()
    }

    private func endOthers() {
        let currentId = activity?.id
        enqueue {
            for other in PlaybackLiveActivity.activities where other.id != currentId {
                await other.end(nil, dismissalPolicy: .immediate)
            }
        }
    }

    private func apply(retrying: Bool, _ change: @escaping () async -> Void) {
        changeCount += 1
        let count = changeCount
        enqueue(change)
        guard retrying else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.retryDelay) { [weak self] in
            guard let self, self.changeCount == count else { return }
            self.enqueue(change)
        }
    }

    private func enqueue(_ update: @escaping () async -> Void) {
        let previous = updates
        let runningTime = BackgroundTime()
        updates = Task {
            await previous?.value
            await update()
            await runningTime.end()
        }
    }

    private func staleDate(_ state: PlaybackActivityState) -> Date? {
        guard !state.isPaused, let remaining = state.track?.cueRemainingSeconds?.doubleValue else { return nil }
        return Date().addingTimeInterval(remaining + Self.staleDelay)
    }

    private static let staleDelay: TimeInterval = 2
    private static let retryDelay: TimeInterval = 1

    private func contentState(_ state: PlaybackActivityState) -> PlaybackActivityAttributes.ContentState {
        PlaybackActivityAttributes.ContentState(
            bpm: Int(state.bpm),
            trackName: state.trackName,
            title: state.title,
            caption: state.caption,
            isPaused: state.isPaused,
            buttons: state.buttons.compactMap { button in
                PlaybackAction(button.action).map { .init(action: $0, label: button.label) }
            },
            staleToggleLabel: state.staleToggleLabel,
            tempoStep: Int(state.tempoStep),
            url: state.url,
            track: state.track.map { track in
                let now = Date()
                let remaining = track.cueRemainingSeconds?.doubleValue
                let cueEnd = remaining.map { now.addingTimeInterval($0) }
                return PlaybackActivityAttributes.ContentState.Track(
                    strip: track.strip.map(\.intValue),
                    cueIndex: Int(track.cueIndex),
                    nextLabel: track.nextLabel,
                    countdown: cueEnd.map { min(now, $0.addingTimeInterval(-track.cueDurationSeconds))...$0 },
                    pausedRemainingSeconds: state.isPaused ? remaining.map { Int($0.rounded(.up)) } : nil
                )
            }
        )
    }
}

private extension PlaybackAction {
    init?(_ action: PlayingNowAction) {
        guard let match = Self.allCases.first(where: { $0.playingNowAction == action }) else { return nil }
        self = match
    }

    var playingNowAction: PlayingNowAction {
        switch self {
        case .previousCue: .previousCue
        case .nextCue: .nextCue
        case .slower: .slower
        case .faster: .faster
        case .pause: .pause
        case .resume: .resume
        case .stop: .stop
        }
    }
}

private final class BackgroundTime {
    private var task = UIBackgroundTaskIdentifier.invalid

    init() {
        MainActor.assumeIsolated {
            task = UIApplication.shared.beginBackgroundTask(withName: "UpdatePlaybackActivity") { [weak self] in
                self?.end()
            }
        }
    }

    @MainActor
    func end() {
        guard task != .invalid else { return }
        UIApplication.shared.endBackgroundTask(task)
        task = .invalid
    }
}
