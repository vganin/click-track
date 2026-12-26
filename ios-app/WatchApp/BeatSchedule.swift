import Foundation

struct Beat: Equatable {
    let index: Int
    let time: TimeInterval
    let interval: TimeInterval

    var isStrong: Bool { index == 0 }
}

struct BeatSchedule {
    private var lastBeat: Beat?

    func nextBeat(tempo: Int, beatCount: Int, earliestTime: TimeInterval) -> Beat {
        let interval = 60 / TimeInterval(tempo)
        guard let lastBeat else {
            return Beat(index: 0, time: earliestTime, interval: interval)
        }
        return Beat(
            index: (lastBeat.index + 1) % beatCount,
            time: max(lastBeat.time + interval, earliestTime),
            interval: interval
        )
    }

    mutating func commit(_ beat: Beat) {
        lastBeat = beat
    }
}
