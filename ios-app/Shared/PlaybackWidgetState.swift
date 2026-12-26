import Foundation

struct PlaybackWidgetState: Codable, Hashable {
    struct Button: Codable, Hashable {
        let action: WidgetAction
        let label: String
    }

    struct Track: Codable, Hashable {
        let strip: [Int]
        let cueIndex: Int
        let nextCue: String
        let stop: Button
    }

    let title: String
    let text: String
    let tempo: String
    let tempoUnit: String
    let tempoStep: Int
    let previous: Button
    let play: Button
    let next: Button
    let track: Track?
    let url: String
    let startsLiveActivity: Bool?

    static let widgetKind = "Playback"

    static func load() -> PlaybackWidgetState? {
        guard let fileURL, let data = try? Data(contentsOf: fileURL) else { return nil }
        return try? JSONDecoder().decode(PlaybackWidgetState.self, from: data)
    }

    func save() throws {
        guard let fileURL = Self.fileURL else { return }
        try JSONEncoder().encode(self).write(to: fileURL, options: .atomic)
    }

    private static var fileURL: URL? {
        guard let appGroup = Bundle.main.object(forInfoDictionaryKey: "AppGroupIdentifier") as? String else { return nil }
        return FileManager.default
            .containerURL(forSecurityApplicationGroupIdentifier: appGroup)?
            .appendingPathComponent("playback-widget.json")
    }
}
