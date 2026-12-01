import Shared
import SwiftUI
import UIKit

/// Hosts the Compose Multiplatform UI full-screen; Compose handles insets itself.
struct ContentView: View {
    @State private var appearance: ColorScheme?

    var body: some View {
        ComposeView { dark in
            appearance = dark.map { $0.boolValue ? .dark : .light }
        }
        .ignoresSafeArea()
        .preferredColorScheme(appearance)
        .onOpenURL { url in
            guard url.scheme == "littlebloom", url.host == "feeding", url.pathComponents.count == 2 else { return }
            IosFeedingActivityBridge.shared.openTimer(sessionId: url.lastPathComponent)
        }
    }
}

private struct ComposeView: UIViewControllerRepresentable {
    let onSystemBarAppearance: (KotlinBoolean?) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onSystemBarAppearance: onSystemBarAppearance)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
