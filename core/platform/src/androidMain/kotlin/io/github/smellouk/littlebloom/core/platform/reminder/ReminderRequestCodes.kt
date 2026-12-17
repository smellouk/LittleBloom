package io.github.smellouk.littlebloom.core.platform.reminder

import android.content.Context
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.RecordId

/**
 * Stable, collision-free PendingIntent request codes and notification ids per baby
 * (docs/REMINDERS.md §4 Android).
 *
 * Each baby id gets a small number the first time it is seen; numbers are persisted (plain
 * SharedPreferences, they hold only random UUIDs) and never reused, so codes survive app restarts
 * and two babies can never share a code. Hashing the id instead could collide. Every code is
 * `base + number * STRIDE + offset`, with the bases far apart and the offsets below [STRIDE].
 */
internal class ReminderRequestCodes(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The baby's number, assigned on first use. */
    @Synchronized
    fun numberOf(babyId: RecordId): Int {
        val key = KEY_PREFIX + babyId.value
        prefs.getInt(key, -1).takeIf { it >= 0 }?.let { return it }
        val number = prefs.getInt(KEY_NEXT, 0)
        // commit(): the number must be on disk before any PendingIntent is created with it.
        prefs
            .edit()
            .putInt(key, number)
            .putInt(KEY_NEXT, number + 1)
            .commit()
        return number
    }

    fun alarm(
        babyId: RecordId,
        slot: AlarmSlot,
    ): Int =
        ALARM_BASE + numberOf(babyId) * STRIDE +
            when (slot) {
                // Never derive from `ordinal`: reordering the enum would orphan scheduled alarms.
                AlarmSlot.PLANNED -> 1
                AlarmSlot.SNOOZE -> 2
            }

    fun reminderNotificationId(babyId: RecordId): Int = NOTIFICATION_BASE + numberOf(babyId) * STRIDE + 1

    fun sleepNotificationId(babyId: RecordId): Int = NOTIFICATION_BASE + numberOf(babyId) * STRIDE + 3

    fun runningNotificationId(babyId: RecordId): Int = NOTIFICATION_BASE + numberOf(babyId) * STRIDE + 2

    fun action(
        babyId: RecordId,
        action: Action,
    ): Int = ACTION_BASE + numberOf(babyId) * STRIDE + action.offset

    enum class Action(
        val offset: Int,
    ) {
        OPEN_ALARM(1),
        FULL_SCREEN(2),
        OPEN_APP(3),
        START_LEFT(4),
        START_RIGHT(5),
        SNOOZE(6),
        OPEN_SLEEP(7),
    }

    companion object {
        private const val PREFS = "lb_reminder_request_codes"
        private const val KEY_PREFIX = "baby."
        private const val KEY_NEXT = "next"
        const val STRIDE = 10
        const val ALARM_BASE = 10_000_000
        const val NOTIFICATION_BASE = 20_000_000
        const val ACTION_BASE = 30_000_000

        /** Schema-1 codes (one baby, before PRD FR-25); cancelled once after the update. */
        const val LEGACY_PLANNED = 1001
        const val LEGACY_SNOOZE = 1002
        const val LEGACY_REMINDER_NOTIFICATION = 1
        const val LEGACY_RUNNING_NOTIFICATION = 2
    }
}
