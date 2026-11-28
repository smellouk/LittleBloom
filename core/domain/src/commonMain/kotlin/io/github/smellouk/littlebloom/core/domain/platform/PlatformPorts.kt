package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/*
 * Ports implemented by core:platform (Android) or by Swift code in iosApp (iOS).
 */

/**
 * Schedules OS-level alarms. An alarm is identified by `babyId` plus [AlarmSlot]; scheduling it
 * replaces the alarm already there, and alarms of other babies are never touched. Platform ids
 * are derived from both so they are stable across launches and never collide between babies
 * (docs/REMINDERS.md §4).
 */
public interface AlarmScheduler {
    /** [babyName] is the alert display name; empty means omit it for lock-screen privacy. */
    public suspend fun schedule(babyId: RecordId, babyName: String, slot: AlarmSlot, at: Instant)

    public suspend fun cancel(babyId: RecordId, slot: AlarmSlot)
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
