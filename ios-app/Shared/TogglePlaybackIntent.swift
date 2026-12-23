import AppIntents

@available(iOS 17.0, *)
struct TogglePlaybackIntent: AudioPlaybackIntent, LiveActivityIntent {
    static let title: LocalizedStringResource = "Play or pause"
    static let isDiscoverable = false

    @MainActor static var onToggle: (() -> Void)?

    @MainActor
    func perform() async throws -> some IntentResult {
        Self.onToggle?()
        return .result()
    }
}
