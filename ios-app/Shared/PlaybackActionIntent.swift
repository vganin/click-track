import AppIntents

enum PlaybackAction: String, Codable, CaseIterable {
    case previousCue
    case nextCue
    case slower
    case faster
    case pause
    case resume
    case stop
}

@available(iOS 17.0, *)
struct PlaybackActionIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Control playback"
    static let isDiscoverable = false

    @MainActor static var onAction: ((PlaybackAction) -> Void)?

    @Parameter(title: "Action")
    var action: String

    init() {}

    init(_ action: PlaybackAction) {
        self.action = action.rawValue
    }

    @MainActor
    func perform() async throws -> some IntentResult {
        if let action = PlaybackAction(rawValue: action) {
            Self.onAction?(action)
        }
        return .result()
    }
}
