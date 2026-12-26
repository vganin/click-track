import AppIntents

enum WidgetAction: String, Codable {
    case startMetronome
    case pause
    case resume
    case stop
    case slower
    case faster
    case previousCue
    case nextCue
}

@available(iOS 17.0, *)
struct PlaybackWidgetIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Control playback from the widget"
    static let isDiscoverable = false

    @MainActor static var onAction: ((WidgetAction) async -> Void)?

    @Parameter(title: "Action")
    var action: String

    init() {}

    init(_ action: WidgetAction) {
        self.action = action.rawValue
    }

    @MainActor
    func perform() async throws -> some IntentResult {
        if let action = WidgetAction(rawValue: action) {
            await Self.onAction?(action)
        }
        return .result()
    }
}

@available(iOS 17.0, *)
struct PlaybackWidgetStartIntent: AudioPlaybackIntent, LiveActivityIntent {
    static let title: LocalizedStringResource = "Start playback from the widget"
    static let isDiscoverable = false

    @MainActor
    func perform() async throws -> some IntentResult {
        await PlaybackWidgetIntent.onAction?(.startMetronome)
        return .result()
    }
}
