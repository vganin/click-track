import SwiftUI

struct MetronomeView: View {
    @Bindable var metronome: Metronome
    @Environment(\.isLuminanceReduced) private var isDimmed

    var body: some View {
        GeometryReader { geometry in
            let unit = min(geometry.size.width / 162, geometry.size.height / 160)
            Group {
                if isDimmed {
                    DimmedMetronome(tempo: metronome.tempo, unit: unit)
                } else {
                    controls(unit: unit)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .focusable()
        .digitalCrownRotation(
            crownTempo,
            from: Double(Tempo.range.lowerBound),
            through: Double(Tempo.range.upperBound),
            by: 1,
            sensitivity: .low,
            isContinuous: false,
            isHapticFeedbackEnabled: !metronome.isPlaying
        )
        .scrollIndicators(.hidden)
    }

    private var crownTempo: Binding<Double> {
        Binding(
            get: { Double(metronome.tempo) },
            set: { value in
                let tempo = Tempo.clamped(Int(value.rounded()))
                if tempo != metronome.tempo { metronome.tempo = tempo }
            }
        )
    }

    private func controls(unit: CGFloat) -> some View {
        VStack(spacing: 0) {
            BeatCells(metronome: metronome)
                .frame(height: unit * 12)
                .padding(.horizontal, unit * 6)
            Spacer(minLength: 0)
            Text(Tempo.marking(for: metronome.tempo))
                .font(.system(size: unit * 13))
                .foregroundStyle(Color.mutedText)
            HStack(spacing: 0) {
                RoundButton(symbol: "minus", label: "tempo_decrease", size: unit * 38) { metronome.changeTempo(by: -1) }
                Text(verbatim: "\(metronome.tempo)")
                    .font(.system(size: unit * 42, weight: .medium).monospacedDigit())
                    .foregroundStyle(Color.boneWhite)
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
                    .frame(maxWidth: .infinity)
                    .accessibilityLabel(Text("tempo \(metronome.tempo)"))
                RoundButton(symbol: "plus", label: "tempo_increase", size: unit * 38) { metronome.changeTempo(by: 1) }
            }
            Text("bpm")
                .font(.system(size: unit * 11))
                .foregroundStyle(Color.mutedText)
            Spacer(minLength: 0)
            HStack(alignment: .center) {
                Button(action: metronome.tap) {
                    Text("tap")
                        .font(.system(size: unit * 12, weight: .semibold))
                        .roundControl(size: unit * 38, color: .control)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Text("tap_description"))
                Spacer(minLength: 0)
                RoundButton(
                    symbol: metronome.isPlaying ? "stop.fill" : "play.fill",
                    label: metronome.isPlaying ? "stop" : "play",
                    size: unit * 52,
                    color: .bloodRed,
                    action: metronome.togglePlay
                )
                Spacer(minLength: 0)
                NavigationLink {
                    SettingsView(metronome: metronome)
                } label: {
                    Image(systemName: "slider.horizontal.3")
                        .font(.system(size: unit * 17, weight: .medium))
                        .roundControl(size: unit * 38, color: .control)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Text("settings"))
            }
        }
        .padding(.horizontal, unit * 4)
    }
}

private struct DimmedMetronome: View {
    let tempo: Int
    let unit: CGFloat

    var body: some View {
        VStack(spacing: 0) {
            Text(verbatim: "\(tempo)")
                .font(.system(size: unit * 52, weight: .light).monospacedDigit())
            Text("bpm")
                .font(.system(size: unit * 13))
        }
        .foregroundStyle(Color.mutedText)
    }
}

private struct RoundButton: View {
    let symbol: String
    let label: LocalizedStringKey
    let size: CGFloat
    var color: Color = .control
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: size * 0.45, weight: .medium))
                .roundControl(size: size, color: color)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(label))
    }
}

private extension View {
    func roundControl(size: CGFloat, color: Color) -> some View {
        frame(width: size, height: size)
            .foregroundStyle(Color.boneWhite)
            .background(color, in: Circle())
            .contentShape(Circle())
    }
}
