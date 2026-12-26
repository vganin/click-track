import XCTest
@testable import ClickTrackWatch

final class BeatScheduleTests: XCTestCase {
    func testFirstBeatIsStrongAndStartsAtTheEarliestTime() {
        let schedule = BeatSchedule()

        let beat = schedule.nextBeat(tempo: 120, beatCount: 4, earliestTime: 10)

        XCTAssertEqual(beat, Beat(index: 0, time: 10, interval: 0.5))
        XCTAssertTrue(beat.isStrong)
    }

    func testBeatsKeepAnEvenGridWhenTimersAreLate() {
        var schedule = BeatSchedule()

        let beats = playBeats(5, in: &schedule, tempo: 120, beatCount: 4, lateness: 0.02)

        XCTAssertEqual(beats.map(\.index), [0, 1, 2, 3, 0])
        XCTAssertEqual(beats.map(\.time), [10, 10.5, 11, 11.5, 12])
    }

    func testTempoChangeCountsFromTheLastBeat() {
        var schedule = BeatSchedule()
        schedule.commit(schedule.nextBeat(tempo: 60, beatCount: 4, earliestTime: 10))

        let beat = schedule.nextBeat(tempo: 120, beatCount: 4, earliestTime: 10.2)

        XCTAssertEqual(beat, Beat(index: 1, time: 10.5, interval: 0.5))
    }

    func testBeatThatIsAlreadyOverdueComesAtTheEarliestTime() {
        var schedule = BeatSchedule()
        schedule.commit(schedule.nextBeat(tempo: 60, beatCount: 4, earliestTime: 10))

        let beat = schedule.nextBeat(tempo: 240, beatCount: 4, earliestTime: 10.8)

        XCTAssertEqual(beat.time, 10.8)
    }

    func testBarStartsAgainWhenItGetsShorterThanTheCurrentBeat() {
        var schedule = BeatSchedule()
        _ = playBeats(4, in: &schedule, tempo: 120, beatCount: 5, lateness: 0)

        let beat = schedule.nextBeat(tempo: 120, beatCount: 2, earliestTime: 11.6)

        XCTAssertEqual(beat.index, 0)
    }

    private func playBeats(
        _ count: Int,
        in schedule: inout BeatSchedule,
        tempo: Int,
        beatCount: Int,
        lateness: TimeInterval
    ) -> [Beat] {
        var beats: [Beat] = []
        for _ in 0..<count {
            let earliestTime = beats.last.map { $0.time + lateness } ?? 10
            let beat = schedule.nextBeat(tempo: tempo, beatCount: beatCount, earliestTime: earliestTime)
            schedule.commit(beat)
            beats.append(beat)
        }
        return beats
    }
}
