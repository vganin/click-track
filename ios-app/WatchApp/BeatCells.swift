import SwiftUI

struct BeatCells: View {
    let metronome: Metronome

    private static let flashLength = 0.35

    var body: some View {
        TimelineView(.animation(paused: !metronome.isPlaying)) { _ in
            let now = ProcessInfo.processInfo.systemUptime
            let beat = metronome.isPlaying ? metronome.beat(at: now) : nil
            HStack(spacing: metronome.beatCount > 8 ? 2 : 4) {
                ForEach(0..<metronome.beatCount, id: \.self) { index in
                    Capsule()
                        .fill(index == 0 ? Color.bloodRed : Color.idleBeat)
                        .overlay {
                            if let beat, beat.index == index {
                                Capsule().fill(Color.brightRed)
                                Capsule().fill(Color.boneWhite).opacity(flash(of: beat, at: now))
                            }
                        }
                }
            }
        }
        .accessibilityHidden(true)
    }

    private func flash(of beat: Beat, at time: TimeInterval) -> Double {
        max(0, 1 - (time - beat.time) / beat.interval / Self.flashLength)
    }
}
