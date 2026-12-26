import SwiftUI

struct SettingsView: View {
    @Bindable var metronome: Metronome

    var body: some View {
        List {
            Stepper(value: $metronome.beatCount, in: Metronome.beatCountRange) {
                Text("beats_per_bar \(metronome.beatCount)")
                    .font(.headline)
                    .minimumScaleFactor(0.6)
                    .lineLimit(1)
            }
            Toggle("sound", isOn: $metronome.isSoundOn)
            Toggle("vibration", isOn: $metronome.isVibrationOn)
        }
        .tint(.bloodRed)
        .navigationTitle(Text("settings"))
    }
}
