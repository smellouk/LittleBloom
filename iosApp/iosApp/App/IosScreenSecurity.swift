@preconcurrency import Shared
import UIKit

/// The Kotlin `ScreenSecurity` port on iOS. iOS doesn't let apps block screenshots, so this only
/// keeps health data out of the app-switcher snapshot: while the setting is on, every window is
/// covered with a blur as soon as the app resigns active, and uncovered when it is active again.
final class IosScreenSecurity: NSObject, ScreenSecurity, @unchecked Sendable {
    // Main thread only.
    private var enabled = false
    private var covers: [UIView] = []
    private var tokens: [NSObjectProtocol] = []

    override init() {
        super.init()
        let center = NotificationCenter.default
        tokens = [
            center.addObserver(forName: UIApplication.willResignActiveNotification, object: nil, queue: .main) {
                [weak self] _ in MainActor.assumeIsolated { self?.cover() }
            },
            center.addObserver(forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main) {
                [weak self] _ in MainActor.assumeIsolated { self?.uncover() }
            },
        ]
    }

    deinit {
        tokens.forEach(NotificationCenter.default.removeObserver)
    }

    func setSecure(enabled: Bool) {
        DispatchQueue.main.async { [self] in
            MainActor.assumeIsolated {
                self.enabled = enabled
                if !enabled { uncover() }
            }
        }
    }

    @MainActor
    private func cover() {
        guard enabled, covers.isEmpty else { return }
        let windows = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
        for window in windows {
            let blur = UIVisualEffectView(effect: UIBlurEffect(style: .systemMaterial))
            blur.frame = window.bounds
            blur.autoresizingMask = [.flexibleWidth, .flexibleHeight]
            window.addSubview(blur)
            covers.append(blur)
        }
    }

    @MainActor
    private func uncover() {
        covers.forEach { $0.removeFromSuperview() }
        covers.removeAll()
    }
}
