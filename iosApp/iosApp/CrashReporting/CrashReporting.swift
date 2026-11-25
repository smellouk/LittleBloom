import Foundation
@preconcurrency import Shared
#if canImport(FirebaseCrashlytics)
import FirebaseCore
import FirebaseCrashlytics
#endif

/// Crashlytics behind the Kotlin `CrashReporter` port (ADR-0004).
///
/// - Only active when a real `GoogleService-Info.plist` is bundled (it's git-ignored; CI injects it).
///   Otherwise, and in builds without the Firebase package, the reporter is a no-op.
/// - Collection is off by default (`FirebaseCrashlyticsCollectionEnabled` = NO in Info.plist) and
///   only `setEnabled(true)` after the parent opts in turns it on.
/// - No custom keys, logs or breadcrumbs.
enum CrashReporting {
    struct Setup {
        let reporter: any CrashReporter
        let isAvailable: Bool
    }

    @MainActor
    static func makeReporter() -> Setup {
        #if canImport(FirebaseCrashlytics)
        if let options = firebaseOptions() {
            FirebaseApp.configure(options: options)
            return Setup(reporter: FirebaseCrashReporter(), isAvailable: true)
        }
        #endif
        return Setup(reporter: CrashReporterNoOp.shared, isAvailable: false)
    }

    #if canImport(FirebaseCrashlytics)
    /// Rejects a missing file and the placeholder used for PR builds (ARCHITECTURE.md §8).
    private static func firebaseOptions() -> FirebaseOptions? {
        guard let path = Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist"),
              let options = FirebaseOptions(contentsOfFile: path)
        else { return nil }
        let appId = options.googleAppID
        let isReal = appId.range(of: #"^\d+:\d+:ios:[0-9a-f]+$"#, options: .regularExpression) != nil
            && !appId.hasSuffix(":ios:0000000000000000")
            && !(options.apiKey ?? "").isEmpty
            && !(options.projectID ?? "").lowercased().contains("placeholder")
        return isReal ? options : nil
    }
    #endif
}

#if canImport(FirebaseCrashlytics)
private final class FirebaseCrashReporter: NSObject, CrashReporter {
    func setEnabled(enabled: Bool) {
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(enabled)
    }

    func recordNonFatal(throwable: KotlinThrowable) {
        // Only the exception type is sent: messages and userInfo could carry user data
        // (SECURITY_MODEL.md T5). Full Kotlin stack traces need CrashKiOS (follow-up).
        let type = String(describing: Swift.type(of: throwable))
        Crashlytics.crashlytics().record(error: NSError(domain: type, code: 0))
    }
}
#endif
