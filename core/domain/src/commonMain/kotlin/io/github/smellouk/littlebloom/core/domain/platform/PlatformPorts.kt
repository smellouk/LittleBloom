package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/*
 * Ports implemented by core:platform (Android) or by Swift code in iosApp (iOS).
 */

/** Schedules OS-level alarms. Scheduling a slot replaces any alarm already in that slot. */
public interface AlarmScheduler {
    public suspend fun schedule(slot: AlarmSlot, at: Instant)

    public suspend fun cancel(slot: AlarmSlot)
}

/** Reports device conditions that can prevent reminders from firing, most important first. */
public interface ReminderHealthProvider {
    public fun observeIssues(): Flow<List<ReminderIssue>>

    /** Re-check now (e.g. when the app returns to the foreground). */
    public fun refresh()

    /** Opens the system settings screen that fixes [issue]. */
    public fun openSettingsFor(issue: ReminderIssue)
}

/** Crash reporting. No-op in the foss flavor. Must never receive user data. */
public interface CrashReporter {
    public fun setEnabled(enabled: Boolean)

    public fun recordNonFatal(throwable: Throwable)

    public object NoOp : CrashReporter {
        override fun setEnabled(enabled: Boolean): Unit = Unit

        override fun recordNonFatal(throwable: Throwable): Unit = Unit
    }
}

/** Opens system intents/URLs. */
public interface ExternalActions {
    /** Opens the dialer pre-filled with [number] (does not call directly). */
    public fun dial(number: String)

    public fun openUrl(url: String)
}
