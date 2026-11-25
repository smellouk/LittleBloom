package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.platform.AppIntents
import kotlin.time.Instant

/**
 * [AlarmScheduler] on `AlarmManager` (docs/REMINDERS.md §4, ADR-0007).
 *
 * Uses `setAlarmClock` (Doze-exempt) when exact alarms are allowed, otherwise the inexact
 * `setAndAllowWhileIdle`; the health banner tells the parent about the second case. Each
 * [AlarmSlot] has its own PendingIntent with a stable request code, so scheduling a slot replaces
 * the previous alarm in it.
 */
public class AndroidAlarmScheduler(
    private val context: Context,
) : AlarmScheduler {
    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    override suspend fun schedule(slot: AlarmSlot, at: Instant) {
        val operation = firePendingIntent(context, slot)
        val triggerAtMillis = at.toEpochMilliseconds()
        if (canScheduleExactAlarms()) {
            val showIntent =
                PendingIntent.getActivity(
                    context,
                    SHOW_REQUEST_CODE,
                    AppIntents.openApp(context),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            try {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), operation)
                return
            } catch (_: SecurityException) {
                // Permission revoked between the check and the call: fall through to inexact.
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
    }

    override suspend fun cancel(slot: AlarmSlot) {
        val operation = firePendingIntent(context, slot)
        alarmManager.cancel(operation)
        operation.cancel()
    }

    private fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    internal companion object {
        const val ACTION_ALARM_FIRED = "io.github.smellouk.littlebloom.action.ALARM_FIRED"
        const val EXTRA_SLOT = "io.github.smellouk.littlebloom.extra.ALARM_SLOT"
        private const val SHOW_REQUEST_CODE = 1000

        /** Stable per slot; never derive from `ordinal` so reordering the enum can't orphan alarms. */
        fun requestCode(slot: AlarmSlot): Int =
            when (slot) {
                AlarmSlot.PLANNED -> 1001
                AlarmSlot.SNOOZE -> 1002
            }

        fun fireIntent(context: Context, slot: AlarmSlot): Intent =
            Intent(context, ReminderAlarmReceiver::class.java)
                .setAction(ACTION_ALARM_FIRED)
                .putExtra(EXTRA_SLOT, slot.name)

        fun firePendingIntent(context: Context, slot: AlarmSlot): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                requestCode(slot),
                fireIntent(context, slot),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
