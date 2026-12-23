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
    private var shownContent: ActivityContent<PlaybackActivityAttributes.ContentState>?
    private var updates: Task<Void, Never>?
    private var changeCount = 0

    init() {
        Self.endAll()
        NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            self?.synchronize()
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
        shownContent = content
        if let activity, [.active, .stale].contains(activity.activityState) || activity.content.state.url == state.url {
            changeCount += 1
            enqueue { await activity.update(content) }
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
        endWithRetry(activity)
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

    private func endWithRetry(_ activity: PlaybackLiveActivity) {
        changeCount += 1
        let change = changeCount
        enqueue { await activity.end(nil, dismissalPolicy: .immediate) }
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.retryDelay) { [weak self] in
            guard let self, self.changeCount == change else { return }
            self.enqueue { await activity.end(nil, dismissalPolicy: .immediate) }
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
        state.remainingSeconds.map { Date().addingTimeInterval($0.doubleValue) }
    }

    private static let retryDelay: TimeInterval = 1

    private func contentState(_ state: PlaybackActivityState) -> PlaybackActivityAttributes.ContentState {
        PlaybackActivityAttributes.ContentState(
            bpm: state.bpm?.intValue,
            title: state.title,
            caption: state.caption,
            toggleLabel: state.toggleLabel,
            url: state.url,
            strip: state.strip.map(\.intValue)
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
