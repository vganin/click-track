import XCTest
@testable import ClickTrackWatch

final class TapTempoTests: XCTestCase {
    func testTwoTapsAreNotEnough() {
        var tapTempo = TapTempo()

        let tempos = [0, 0.5].map { tapTempo.addTap(at: $0) }

        XCTAssertEqual(tempos, [nil, nil])
    }

    func testThreeTapsSetTheTempo() {
        var tapTempo = TapTempo()

        let tempo = [0, 0.5, 1].map { tapTempo.addTap(at: $0) }.last

        XCTAssertEqual(tempo, 120)
    }

    func testOldTapsAreForgotten() {
        var tapTempo = TapTempo()
        _ = [0, 0.5, 1].map { tapTempo.addTap(at: $0) }

        let tempos = [10, 11, 12].map { tapTempo.addTap(at: $0) }

        XCTAssertEqual(tempos, [nil, nil, 60])
    }

    func testVeryFastTapsStayInTheTempoRange() {
        var tapTempo = TapTempo()

        let tempo = [0, 0.01, 0.02].map { tapTempo.addTap(at: $0) }.last

        XCTAssertEqual(tempo, Tempo.range.upperBound)
    }
}
