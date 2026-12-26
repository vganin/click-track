import SwiftUI
import ClickTrackMultiplatform
import FirebaseCore

@main
struct ClickTrackApp: App {
    
    @UIApplicationDelegateAdaptor(AppDelegate.self)
    var appDelegate: AppDelegate
    
    private let applicationComponent: any ApplicationComponent
    private let playerServiceComponent: any PlayerServiceComponent
    
    init() {
        FirebaseApp.configure()
        UnhandledExceptionsKt.reportUnhandledExceptions()
        applicationComponent = MainKt.createApplicationComponent(
            playbackActivity: createPlaybackActivity(),
            exportBackgroundTasks: ContinuedExportTasks(),
            homeScreenWidget: PlaybackWidgetStore()
        )
        playerServiceComponent = applicationComponent.playerServiceComponentFactory.create()
        handleWidgetActions()
    }
    
    var body: some Scene {
        WindowGroup {
            ContentView(
                playerServiceComponent: playerServiceComponent,
                decomposeComponentContext: appDelegate.componentContext
            )
            .ignoresSafeArea()
            .onOpenURL { url in
                applicationComponent.appLinks.open(url: url.absoluteString)
            }
        }
    }
}

private extension ClickTrackApp {
    func handleWidgetActions() {
        guard #available(iOS 17.0, *) else { return }
        PlaybackWidgetIntent.onAction = { [playerServiceComponent] action in
            try? await playerServiceComponent.homeScreenWidgetController.perform(action: action.playbackWidgetAction)
        }
    }
}

private func createPlaybackActivity() -> any PlaybackActivity {
    if #available(iOS 17.0, *) {
        return PlaybackActivityController()
    }
    return UnavailablePlaybackActivity()
}

class AppDelegate: NSObject, UIApplicationDelegate {
    
    var stateKeeper = StateKeeperUtilsKt.createStateKeeperDispatcher(savedState: nil)

    lazy var componentContext = ComponentContextKt.createComponentContext(stateKeeper: stateKeeper)
    
    func applicationWillTerminate(_ application: UIApplication) {
        if #available(iOS 17.0, *) {
            PlaybackActivityController.endAll()
        }
    }

    func application(_ application: UIApplication, shouldSaveSecureApplicationState coder: NSCoder) -> Bool {
        StateKeeperUtilsKt.save(coder: coder, state: stateKeeper.save())
        return true
    }
    
    func application(_ application: UIApplication, shouldRestoreSecureApplicationState coder: NSCoder) -> Bool {
        stateKeeper = StateKeeperUtilsKt.createStateKeeperDispatcher(savedState: StateKeeperUtilsKt.restore(coder: coder))
        return true
    }
}
