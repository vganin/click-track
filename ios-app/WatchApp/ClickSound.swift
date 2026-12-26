import AVFoundation

final class ClickSound {
    var onInterrupted: (() -> Void)?

    private static let voiceCount = 4

    private let session = AVAudioSession.sharedInstance()
    private let strongClick = ClickSound.load("beep_strong")
    private let weakClick = ClickSound.load("beep_weak")
    private var engine: AVAudioEngine?
    private var voices: [AVAudioPlayerNode] = []
    private var nextVoice = 0
    private var observers: [NSObjectProtocol] = []

    var latency: TimeInterval {
        engine == nil ? 0 : session.outputLatency
    }

    init() {
        let center = NotificationCenter.default
        observers = [
            center.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: nil) { [weak self] notification in
                let type = notification.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt
                if type == AVAudioSession.InterruptionType.began.rawValue {
                    self?.onInterrupted?()
                }
            },
        ]
    }

    deinit {
        observers.forEach(NotificationCenter.default.removeObserver)
    }

    func play(isStrong: Bool, at time: TimeInterval) {
        guard let click = isStrong ? strongClick : weakClick, prepare(for: click.format) else { return }
        let voice = voices[nextVoice]
        nextVoice = (nextVoice + 1) % voices.count
        voice.scheduleBuffer(click, at: AVAudioTime(hostTime: AVAudioTime.hostTime(forSeconds: time)))
    }

    func prepare() {
        guard let strongClick else { return }
        _ = prepare(for: strongClick.format)
    }

    func stop() {
        guard let engine else { return }
        engine.stop()
        self.engine = nil
        voices = []
        try? session.setActive(false, options: .notifyOthersOnDeactivation)
    }

    private func prepare(for format: AVAudioFormat) -> Bool {
        if let engine, engine.isRunning { return true }
        do {
            try session.setCategory(.playback)
            try session.setActive(true)
            let engine = AVAudioEngine()
            let voices = (0..<Self.voiceCount).map { _ in AVAudioPlayerNode() }
            for voice in voices {
                engine.attach(voice)
                engine.connect(voice, to: engine.mainMixerNode, format: format)
            }
            try engine.start()
            voices.forEach { $0.play() }
            self.engine = engine
            self.voices = voices
            nextVoice = 0
            return true
        } catch {
            engine = nil
            voices = []
            return false
        }
    }

    private static func load(_ name: String) -> AVAudioPCMBuffer? {
        guard
            let url = Bundle.main.url(forResource: name, withExtension: "wav"),
            let file = try? AVAudioFile(forReading: url),
            let buffer = AVAudioPCMBuffer(pcmFormat: file.processingFormat, frameCapacity: AVAudioFrameCount(file.length)),
            (try? file.read(into: buffer)) != nil
        else { return nil }
        return buffer
    }
}
