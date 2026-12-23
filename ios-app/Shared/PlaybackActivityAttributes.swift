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

        let bpm: Int
        let title: String
        let caption: String
        let isPaused: Bool
        let toggleLabel: String
        let staleToggleLabel: String
        let url: String
        let track: Track?
    }
}
