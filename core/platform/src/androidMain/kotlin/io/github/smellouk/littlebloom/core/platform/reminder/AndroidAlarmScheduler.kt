package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.platform.AppIntents
import kotlin.time.Instant

/**
 * [AlarmScheduler] on `AlarmManager` (docs/REMINDERS.md §4, ADR-0007).
 *
 * Uses `setAlarmClock` (Doze-exempt) when exact alarms are allowed, otherwise the inexact
 * `setAndAllowWhileIdle`; the health banner tells the parent about the second case. Each baby and
 * [AlarmSlot] has its own PendingIntent with a stable, collision-free request code
 * ([ReminderRequestCodes]), so scheduling a slot replaces the previous alarm of that baby only.
 */
public class AndroidAlarmScheduler internal constructor(
    private val context: Context,
    private val codes: ReminderRequestCodes,
) : AlarmScheduler {
    public constructor(context: Context) : this(context, ReminderRequestCodes(context))

    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    @Volatile private var legacyCancelled = false

    override suspend fun schedule(
        babyId: RecordId,
        babyName: String,
        slot: AlarmSlot,
        at: Instant,
    ) {
        cancelLegacyAlarmsOnce()
        val operation = firePendingIntent(context, codes, babyId, slot)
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

    override suspend fun cancel(
        babyId: RecordId,
        slot: AlarmSlot,
    ) {
        cancelLegacyAlarmsOnce()
        val operation = firePendingIntent(context, codes, babyId, slot)
        alarmManager.cancel(operation)
        operation.cancel()
    }

    /**
     * Alarms of the single-baby version used request codes 1001/1002 without a baby id. The
     * coordinator now schedules them per baby, so the old ones would fire twice: drop them.
     */
    private fun cancelLegacyAlarmsOnce() {
        if (legacyCancelled) return
        legacyCancelled = true
        listOf(ReminderRequestCodes.LEGACY_PLANNED, ReminderRequestCodes.LEGACY_SNOOZE).forEach { code ->
            PendingIntent
                .getBroadcast(
                    context,
                    code,
                    Intent(context, ReminderAlarmReceiver::class.java).setAction(ACTION_ALARM_FIRED),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
                )?.let {
                    alarmManager.cancel(it)
                    it.cancel()
                }
        }
    }

    private fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    internal companion object {
        const val ACTION_ALARM_FIRED = "io.github.smellouk.littlebloom.action.ALARM_FIRED"
        const val EXTRA_SLOT = "io.github.smellouk.littlebloom.extra.ALARM_SLOT"
        const val EXTRA_BABY_ID = "io.github.smellouk.littlebloom.extra.BABY_ID"
        private const val SHOW_REQUEST_CODE = 1000

        fun fireIntent(
            context: Context,
            babyId: RecordId,
            slot: AlarmSlot,
        ): Intent =
            Intent(context, ReminderAlarmReceiver::class.java)
                .setAction(ACTION_ALARM_FIRED)
                .putExtra(EXTRA_SLOT, slot.name)
                .putExtra(EXTRA_BABY_ID, babyId.value)

        fun firePendingIntent(
            context: Context,
            codes: ReminderRequestCodes,
            babyId: RecordId,
            slot: AlarmSlot,
        ): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                codes.alarm(babyId, slot),
                fireIntent(context, babyId, slot),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
