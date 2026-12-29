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
        .preferredColorScheme(appearance)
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
        context.coordinator.setVisible(darkCover, in: uiViewController.viewIfLoaded?.window?.windowScene)
    }

    func makeCoordinator() -> LightStatusBar { LightStatusBar() }
}

/// Light status bar icons over dark artwork in the light theme.
///
/// SwiftUI only offers `preferredColorScheme`, which also changes the system theme Compose reads and
/// would turn a "follow system" app dark. iOS asks the topmost window for the status bar style, so
/// an empty window that ignores touches sets it without affecting the content.
@MainActor
private final class LightStatusBar {
    private var window: UIWindow?

    func setVisible(_ visible: Bool, in scene: UIWindowScene?) {
        guard visible, let scene else {
            window?.isHidden = true
            window = nil
            return
        }
        guard window == nil else { return }
        let overlay = UIWindow(windowScene: scene)
        overlay.rootViewController = Controller()
        overlay.backgroundColor = .clear
        overlay.isUserInteractionEnabled = false
        overlay.windowLevel = .normal + 1
        overlay.isHidden = false
        window = overlay
    }

    private final class Controller: UIViewController {
        override var preferredStatusBarStyle: UIStatusBarStyle { .lightContent }
    }
}
