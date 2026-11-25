package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import kotlin.time.Duration

/**
 * Entry points the platform layer (Android receivers, iOS notification delegate) calls into.
 * Implemented by the reminder coordinator in core:domain. See docs/REMINDERS.md §3.
 */
public interface ReminderActions {
    /** Recompute and (re)schedule all alarms. Call on app start, boot, time/zone change, app update. */
    public suspend fun reconcile()

    /** An alarm in [slot] fired; record it and schedule the next one. Returns false if it is stale. */
    public suspend fun onAlarmFired(slot: AlarmSlot): Boolean

    /** One-off snooze. Never modifies the planned reminder. */
    public suspend fun snooze(duration: Duration)

    /** "Start feeding" from the alert. [side] null = let the app choose the suggested side. */
    public suspend fun startFeedingFromReminder(side: BreastSide?)
}
