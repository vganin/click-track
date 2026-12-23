import ActivityKit
import ClickTrackMultiplatform
import UIKit

final class UnavailablePlaybackActivity: PlaybackActivity {
    func handleToggle(onToggle: @escaping () -> Void) {}

    func observeAvailability(onChange: @escaping (KotlinBoolean) -> Void) {}

    func show(state: PlaybackActivityState) -> Bool { false }

    func end() {}
}

@available(iOS 17.0, *)
final class PlaybackActivityController: PlaybackActivity {
    private typealias PlaybackLiveActivity = Activity<PlaybackActivityAttributes>

    private let authorization = ActivityAuthorizationInfo()
    private var activity: PlaybackLiveActivity?
    private var updates: Task<Void, Never>?

    init() {
        Self.endAll()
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

    func handleToggle(onToggle: @escaping () -> Void) {
        Task { @MainActor in TogglePlaybackIntent.onToggle = onToggle }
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
        if let activity, activity.activityState == .active || activity.content.state.url == state.url {
            enqueue { await activity.update(content) }
            return true
        }
        do {
            activity = try PlaybackLiveActivity.request(attributes: PlaybackActivityAttributes(), content: content)
            return true
        } catch {
            NSLog("Failed to start the playback activity: %@", "\(error)")
            return false
        }
    }

    func end() {
        guard let activity else { return }
        self.activity = nil
        enqueue { await activity.end(nil, dismissalPolicy: .immediate) }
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
        guard !state.isPaused, let track = state.track else { return nil }
        return Date().addingTimeInterval(track.cueRemainingSeconds + Self.staleDelay)
    }

    private static let staleDelay: TimeInterval = 15

    private func contentState(_ state: PlaybackActivityState) -> PlaybackActivityAttributes.ContentState {
        PlaybackActivityAttributes.ContentState(
            bpm: Int(state.bpm),
            title: state.title,
            caption: state.caption,
            isPaused: state.isPaused,
            toggleLabel: state.toggleLabel,
            url: state.url,
            track: state.track.map { track in
                let now = Date()
                let cueEnd = now.addingTimeInterval(track.cueRemainingSeconds)
                return PlaybackActivityAttributes.ContentState.Track(
                    strip: track.strip.map(\.intValue),
                    cueIndex: Int(track.cueIndex),
                    nextLabel: track.nextLabel,
                    cueStart: min(now, cueEnd.addingTimeInterval(-track.cueDurationSeconds)),
                    cueEnd: cueEnd,
                    pausedRemainingSeconds: state.isPaused ? Int(track.cueRemainingSeconds.rounded(.up)) : nil
                )
            }
        )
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
