import SwiftUI

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
        .onChange(of: scenePhase) { _, phase in
            // Also fires on launch, so this covers "reconcile on app start".
            if phase == .active {
                appDelegate.appDidBecomeActive()
            }
        }
    }
}
