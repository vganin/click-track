import Foundation

struct TapTempo {
    private static let window: TimeInterval = 3
    private static let minimumTapCount = 3
    private static let maximumTapCount = 10

    private var taps: [TimeInterval] = []

    mutating func addTap(at time: TimeInterval) -> Int? {
        taps = (taps + [time]).filter { time - $0 < Self.window }.suffix(Self.maximumTapCount)
        guard taps.count >= Self.minimumTapCount, let first = taps.first, time > first else { return nil }
        return Tempo.clamped(Int((60 / (time - first) * Double(taps.count - 1)).rounded()))
    }
}
