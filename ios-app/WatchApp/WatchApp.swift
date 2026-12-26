import SwiftUI

@main
struct WatchApp: App {
    @State private var metronome = Metronome()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            NavigationStack {
                MetronomeView(metronome: metronome)
            }
        }
        .onChange(of: scenePhase) { _, phase in
            switch phase {
            case .active: metronome.onBecameActive()
            case .background: metronome.onMovedToBackground()
            default: break
            }
        }
    }
}
