import Foundation
import WatchKit

struct BeatSettings: Equatable {
    var tempo: Int
    var beatCount: Int
    var isSoundOn: Bool
    var isVibrationOn: Bool
}

final class BeatPlayer {
    var onBeat: ((Beat) -> Void)?
    var onInterrupted: (() -> Void)?

    private static let leadTime: TimeInterval = 0.1

    private let queue = DispatchQueue(label: "com.vsevolodganin.clicktrack.beats", qos: .userInteractive)
    private lazy var sound: ClickSound = {
        let sound = ClickSound()
        sound.onInterrupted = { [weak self] in self?.onInterrupted?() }
        return sound
    }()
    private var settings: BeatSettings?
    private var schedule = BeatSchedule()
    private var beatTimer: StrictTimer?
    private var hapticTimers: [Int: StrictTimer] = [:]
    private var beatNumber = 0

    func play(_ newSettings: BeatSettings) {
        queue.async { [self] in
            guard newSettings != settings else { return }
            settings = newSettings
            if newSettings.isSoundOn { sound.prepare() } else { sound.stop() }
            scheduleNextBeat()
        }
    }

    func stop() {
        queue.async { [self] in
            settings = nil
            beatTimer = nil
            hapticTimers = [:]
            schedule = BeatSchedule()
            sound.stop()
        }
    }

    private func scheduleNextBeat() {
        guard let settings else { return }
        let beat = schedule.nextBeat(
            tempo: settings.tempo,
            beatCount: settings.beatCount,
            earliestTime: ProcessInfo.processInfo.systemUptime + Self.leadTime
        )
        beatTimer = StrictTimer(at: beat.time - Self.leadTime, on: queue) { [weak self] in
            self?.play(beat)
        }
    }

    private func play(_ beat: Beat) {
        guard let settings else { return }
        schedule.commit(beat)
        if settings.isSoundOn { sound.play(isStrong: beat.isStrong, at: beat.time) }
        let heardBeat = Beat(index: beat.index, time: beat.time + sound.latency, interval: beat.interval)
        if settings.isVibrationOn { vibrate(on: heardBeat) }
        DispatchQueue.main.async { [weak self] in self?.onBeat?(heardBeat) }
        scheduleNextBeat()
    }

    private func vibrate(on beat: Beat) {
        beatNumber += 1
        let number = beatNumber
        hapticTimers[number] = StrictTimer(at: beat.time, on: queue) { [weak self] in
            self?.hapticTimers[number] = nil
            DispatchQueue.main.async {
                WKInterfaceDevice.current().play(beat.isStrong ? .start : .click)
            }
        }
    }
}
