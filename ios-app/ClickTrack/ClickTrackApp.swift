import SwiftUI
import ClickTrackMultiplatform
import FirebaseCore
import FirebaseCrashlytics

@main
struct ClickTrackApp: App {
    
    @UIApplicationDelegateAdaptor(AppDelegate.self)
    var appDelegate: AppDelegate
    
    private let applicationComponent = MainKt.createApplicationComponent(
        playbackActivity: createPlaybackActivity(),
        exportBackgroundTasks: ContinuedExportTasks()
    )
    
    var body: some Scene {
        WindowGroup {
            ContentView(
                applicationComponent: applicationComponent,
                decomposeComponentContext: appDelegate.componentContext
            )
            .ignoresSafeArea()
            .onOpenURL { url in
                applicationComponent.appLinks.open(url: url.absoluteString)
            }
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
    
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey : Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        #if DEBUG
        Crashlytics.crashlytics().deleteUnsentReports()
        #endif
        return true
      }
    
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
