import ActivityKit
import Foundation

@available(iOS 17.0, *)
struct PlaybackActivityAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        struct Track: Codable, Hashable {
            let strip: [Int]
            let cueIndex: Int
            let nextLabel: String
            let cueStart: Date
            let cueEnd: Date
            let pausedRemainingSeconds: Int?
        }

        struct Button: Codable, Hashable {
            let action: PlaybackAction
            let label: String
        }

        let bpm: Int
        let trackName: String?
        let title: String
        let caption: String
        let isPaused: Bool
        let buttons: [Button]
        let staleToggleLabel: String
        let tempoStep: Int
        let url: String
        let track: Track?
    }
}
