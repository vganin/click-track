import ActivityKit
import Foundation

@available(iOS 17.0, *)
struct PlaybackActivityAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        let bpm: Int?
        let title: String
        let caption: String
        let toggleLabel: String
        let url: String
        let strip: [Int]
    }
}
