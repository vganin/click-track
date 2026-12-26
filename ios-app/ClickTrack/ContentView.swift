import SwiftUI
import ClickTrackMultiplatform

struct ContentView: UIViewControllerRepresentable {
    
    let playerServiceComponent: any PlayerServiceComponent
    let decomposeComponentContext: DecomposeComponentContext
    
    func makeUIViewController(context: Context) -> some UIViewController {
        return MainKt.createMainViewController(
            playerServiceComponent: playerServiceComponent,
            componentContext: decomposeComponentContext,
        )
    }

    func updateUIViewController(_ uiViewController: UIViewControllerType, context: Context) {
        uiViewController.view.setNeedsLayout()
    }
    
}
