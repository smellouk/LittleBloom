package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlin.time.Duration

/**
 * Entry points the platform layer (Android receivers, iOS notification delegate) calls into.
 * Implemented by the reminder coordinator in core:domain. See docs/REMINDERS.md §3.
 *
 * Every alarm belongs to one baby; the platform passes the baby id it stored with the alarm.
 */
public interface ReminderActions {
    /**
     * Recompute and (re)schedule the alarms of every baby. Call on app start, boot, time/zone
     * change, app update.
     */
    public suspend fun reconcile()

    /**
     * [babyId]'s alarm in [slot] fired; record it and schedule the next one. Returns false if it
     * is stale (also when the baby was deleted or archived).
     */
    public suspend fun onAlarmFired(babyId: RecordId, slot: AlarmSlot): Boolean

    /** One-off snooze of [babyId]'s reminder. Never modifies the planned reminder. */
    public suspend fun snooze(babyId: RecordId, duration: Duration)

    /**
     * "Start feeding" from [babyId]'s alert. [side] null = let the app choose the suggested side.
     * Other babies' running feeds are never touched (tandem feeding).
     */
    public suspend fun startFeedingFromReminder(babyId: RecordId, side: BreastSide?)

    /** The name to show for [babyId]'s alert, or null if the baby doesn't exist anymore. */
    public suspend fun babyName(babyId: RecordId): String?
}
