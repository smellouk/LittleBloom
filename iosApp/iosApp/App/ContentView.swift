import Shared
import SwiftUI
import UIKit

/// Hosts the Compose Multiplatform UI full-screen; Compose handles insets itself.
struct ContentView: View {
    @State private var appearance: ColorScheme?
    @State private var darkCover = false

    var body: some View {
        ComposeView(darkCover: darkCover) { dark, cover in
            appearance = dark.map { $0.boolValue ? .dark : .light }
            darkCover = cover.boolValue
        }
        .ignoresSafeArea()
        // SwiftUI derives the status bar colour from the colour scheme: dark means light icons.
        .preferredColorScheme(darkCover ? .dark : appearance)
        .onOpenURL { url in
            guard url.scheme == "littlebloom", url.host == "feeding", url.pathComponents.count == 2 else { return }
            IosFeedingActivityBridge.shared.openTimer(sessionId: url.lastPathComponent)
        }
    }
}

private struct ComposeView: UIViewControllerRepresentable {
    let darkCover: Bool
    let onSystemBarAppearance: (KotlinBoolean?, KotlinBoolean) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onSystemBarAppearance: onSystemBarAppearance)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        // A dark cover only occurs in the light theme. Pin the content to light, or "follow system"
        // would take the dark status bar for a dark system and switch the whole app.
        uiViewController.overrideUserInterfaceStyle = darkCover ? .light : .unspecified
    }
}
