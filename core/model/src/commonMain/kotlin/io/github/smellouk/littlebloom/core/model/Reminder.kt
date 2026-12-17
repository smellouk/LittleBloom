package io.github.smellouk.littlebloom.core.model

import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Instant

public data class QuietHours(val start: LocalTime, val end: LocalTime) {
    init {
        require(start != end)
    }

    public operator fun contains(time: LocalTime): Boolean =
        if (start < end) time >= start && time < end else time >= start || time < end
}

public enum class IntervalAnchor { START, END }

/**
 * Parent-configured reminder plan. There is intentionally NO default interval: the app must not
 * prescribe feeding intervals (PRD FR-04).
 */
public data class ReminderPlan(
    val enabled: Boolean = false,
    val interval: Duration? = null,
    val intervalAnchor: IntervalAnchor = IntervalAnchor.START,
    val fixedTimes: List<LocalTime> = emptyList(),
    val pausedUntil: Instant? = null,
    val quietHours: QuietHours? = null,
) {
    public companion object {
        public val Initial: ReminderPlan = ReminderPlan()
    }
}

public data class ReminderState(
    /** The interval anchor-derived instant that already fired, to avoid re-firing an overdue reminder. */
    val lastFiredAt: Instant? = null,
    val snoozeUntil: Instant? = null,
    /** The fixed-time occurrence that fired last, so a duplicate or stale delivery isn't shown again. */
    val lastFixedFiredAt: Instant? = null,
)

/**
 * The two alarm slots the scheduler manages per baby (docs/REMINDERS.md §3). An OS alarm is
 * identified by the baby id plus the slot.
 */
public enum class AlarmSlot { PLANNED, SNOOZE }

/** Things on the device that can prevent a reminder from firing, most important first. */
public enum class ReminderIssue {
    NOTIFICATIONS_DISABLED,
    EXACT_ALARMS_DENIED,
    CHANNEL_MUTED,
    FULL_SCREEN_DENIED,
    BATTERY_OPTIMIZED,
}
