import Foundation
import Observation
import WatchKit

@Observable
final class Metronome {
    static let beatCountRange = 1...16

    var tempo: Int { didSet { onSettingChanged(tempo, key: .tempo) } }
    var beatCount: Int { didSet { onSettingChanged(beatCount, key: .beatCount) } }
    var isSoundOn: Bool { didSet { onSettingChanged(isSoundOn, key: .sound) } }
    var isVibrationOn: Bool { didSet { onSettingChanged(isVibrationOn, key: .vibration) } }

    private(set) var isPlaying = false
    private(set) var currentBeat: Beat?
    private(set) var previousBeat: Beat?

    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private let player = BeatPlayer()
    @ObservationIgnored private let runtimeSession = RuntimeSession()
    @ObservationIgnored private var tapTempo = TapTempo()

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        tempo = defaults.object(forKey: Key.tempo.rawValue) as? Int ?? 120
        beatCount = defaults.object(forKey: Key.beatCount.rawValue) as? Int ?? 4
        isSoundOn = defaults.object(forKey: Key.sound.rawValue) as? Bool ?? true
        isVibrationOn = defaults.object(forKey: Key.vibration.rawValue) as? Bool ?? true
        player.onBeat = { [weak self] beat in self?.show(beat) }
        player.onInterrupted = { [weak self] in
            DispatchQueue.main.async { self?.stop() }
        }
        runtimeSession.onEnded = { [weak self] in
            if WKApplication.shared().applicationState != .active { self?.stop() }
        }
    }

    func togglePlay() {
        if isPlaying { stop() } else { start() }
    }

    func changeTempo(by difference: Int) {
        tempo = Tempo.clamped(tempo + difference)
    }

    func tap() {
        if let tempo = tapTempo.addTap(at: ProcessInfo.processInfo.systemUptime) {
            self.tempo = tempo
        }
    }

    func beat(at time: TimeInterval) -> Beat? {
        [currentBeat, previousBeat].compactMap { $0 }.first { $0.time <= time }
    }

    func onBecameActive() {
        if isPlaying { runtimeSession.renew() }
    }

    func onMovedToBackground() {
        if !runtimeSession.isRunning { stop() }
    }

    private func start() {
        isPlaying = true
        runtimeSession.renew()
        player.play(settings)
    }

    private func stop() {
        guard isPlaying else { return }
        isPlaying = false
        player.stop()
        runtimeSession.end()
        currentBeat = nil
        previousBeat = nil
    }

    private func show(_ beat: Beat) {
        guard isPlaying else { return }
        previousBeat = currentBeat
        currentBeat = beat
    }

    private var settings: BeatSettings {
        BeatSettings(tempo: tempo, beatCount: beatCount, isSoundOn: isSoundOn, isVibrationOn: isVibrationOn)
    }

    private func onSettingChanged(_ value: Any, key: Key) {
        defaults.set(value, forKey: key.rawValue)
        if isPlaying { player.play(settings) }
    }

    private enum Key: String {
        case tempo = "metronome_tempo"
        case beatCount = "metronome_beat_count"
        case sound = "metronome_sound"
        case vibration = "metronome_vibration"
    }
}
