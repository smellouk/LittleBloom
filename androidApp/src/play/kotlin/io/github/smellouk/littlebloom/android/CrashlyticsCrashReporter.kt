package io.github.smellouk.littlebloom.android

import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter

/**
 * Crashlytics behind the [CrashReporter] port. Collection starts disabled via manifest meta-data and
 * is only switched on by [setEnabled] after the user's opt-in. No custom keys, logs or user IDs are
 * ever set (CLAUDE.md rule 3).
 */
class CrashlyticsCrashReporter : CrashReporter {
    override fun setEnabled(enabled: Boolean) {
        val crashlytics = crashlyticsOrNull() ?: return
        crashlytics.setCrashlyticsCollectionEnabled(enabled)
        // Reports cached while opted out must never be sent later.
        if (!enabled) crashlytics.deleteUnsentReports()
    }

    override fun recordNonFatal(throwable: Throwable) {
        val crashlytics = crashlyticsOrNull() ?: return
        if (crashlytics.isCrashlyticsCollectionEnabled) crashlytics.recordException(throwable)
    }

    // Firebase may be uninitialised (e.g. a build with the placeholder config); never crash for it.
    private fun crashlyticsOrNull(): FirebaseCrashlytics? =
        runCatching { FirebaseCrashlytics.getInstance() }
            .getOrNull()
}
