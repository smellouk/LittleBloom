package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.single
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidAlarmSchedulerTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val shadowAlarms = shadowOf(alarmManager)
    private val scheduler = AndroidAlarmScheduler(context)

    private val mila = RecordId("6f7e0d3a-mila")
    private val leo = RecordId("1b2c3d4e-leo")
    private val at = Instant.fromEpochMilliseconds(1_764_072_000_000)

    @After
    fun tearDown() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun Intent.baby(): String? = getStringExtra(AndroidAlarmScheduler.EXTRA_BABY_ID)

    private fun Intent.slot(): String? = getStringExtra(AndroidAlarmScheduler.EXTRA_SLOT)

    @Test
    fun schedule_exactAlarmsAllowed_usesSetAlarmClockAtRequestedTime() =
        runTest {
            ShadowAlarmManager.setCanScheduleExactAlarms(true)

            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)

            val alarm = shadowAlarms.scheduledAlarms.single()
            assertThat(alarm.alarmClockInfo).isNotNull()
            assertThat(alarm.alarmClockInfo!!.triggerTime).isEqualTo(at.toEpochMilliseconds())
            assertThat(alarm.triggerAtMs).isEqualTo(at.toEpochMilliseconds())
            assertThat(alarm.type).isEqualTo(AlarmManager.RTC_WAKEUP)
        }

    @Test
    fun schedule_exactAlarmsDenied_fallsBackToInexactAllowWhileIdle() =
        runTest {
            ShadowAlarmManager.setCanScheduleExactAlarms(false)

            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)

            val alarm = shadowAlarms.scheduledAlarms.single()
            assertThat(alarm.alarmClockInfo).isNull()
            assertThat(alarm.isAllowWhileIdle).isTrue()
            assertThat(alarm.triggerAtMs).isEqualTo(at.toEpochMilliseconds())
            assertThat(alarm.type).isEqualTo(AlarmManager.RTC_WAKEUP)
        }

    @Test
    fun schedule_sameSlotTwice_replacesPreviousAlarm() =
        runTest {
            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)
            scheduler.schedule(
                mila,
                "Mila",
                AlarmSlot.PLANNED,
                Instant.fromEpochMilliseconds(
                    at.toEpochMilliseconds() + 60_000,
                ),
            )

            assertThat(shadowAlarms.scheduledAlarms)
                .single()
                .transform { it.triggerAtMs }
                .isEqualTo(at.toEpochMilliseconds() + 60_000)
        }

    @Test
    fun schedule_bothSlots_keepsOneAlarmPerSlot() =
        runTest {
            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)
            scheduler.schedule(
                mila,
                "Mila",
                AlarmSlot.SNOOZE,
                Instant.fromEpochMilliseconds(
                    at.toEpochMilliseconds() + 600_000,
                ),
            )

            val slots = shadowAlarms.scheduledAlarms.map { shadowOf(it.operation).savedIntent.slot() }
            assertThat(slots).containsExactlyInAnyOrder("PLANNED", "SNOOZE")
        }

    @Test
    fun schedule_twoBabiesSameSlot_keepsBothWithDistinctRequestCodes() =
        runTest {
            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)
            scheduler.schedule(leo, "Leo", AlarmSlot.PLANNED, at)

            val operations = shadowAlarms.scheduledAlarms.map { shadowOf(it.operation) }
            assertThat(operations.map { it.savedIntent.baby() }).containsExactlyInAnyOrder(mila.value, leo.value)
            assertThat(operations[0].requestCode).isNotEqualTo(operations[1].requestCode)
        }

    @Test
    fun cancel_oneBaby_leavesOtherBabysAlarm() =
        runTest {
            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)
            scheduler.schedule(leo, "Leo", AlarmSlot.PLANNED, at)

            scheduler.cancel(leo, AlarmSlot.PLANNED)

            val intent = shadowOf(shadowAlarms.scheduledAlarms.single().operation).savedIntent
            assertThat(intent.baby()).isEqualTo(mila.value)
        }

    @Test
    fun cancel_oneSlot_leavesOtherSlotScheduled() =
        runTest {
            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)
            scheduler.schedule(mila, "Mila", AlarmSlot.SNOOZE, at)

            scheduler.cancel(mila, AlarmSlot.SNOOZE)

            val alarm = shadowAlarms.scheduledAlarms.single()
            val intent = shadowOf(alarm.operation).savedIntent
            assertThat(intent.slot()).isEqualTo("PLANNED")
            assertThat(intent.component?.className).isEqualTo(ReminderAlarmReceiver::class.java.name)
            assertThat(intent.action).isEqualTo(AndroidAlarmScheduler.ACTION_ALARM_FIRED)
        }

    @Test
    fun schedule_pendingIntent_isImmutableBroadcastWithStableCode() =
        runTest {
            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)

            val operation = shadowOf(shadowAlarms.scheduledAlarms.single().operation)
            assertThat(operation.isBroadcast).isTrue()
            assertThat(operation.isImmutable).isTrue()
            assertThat(operation.requestCode).isEqualTo(ReminderRequestCodes(context).alarm(mila, AlarmSlot.PLANNED))
        }

    @Test
    fun requestCodes_areStableAcrossInstancesAndNeverShared() {
        val first = ReminderRequestCodes(context)
        val milaPlanned = first.alarm(mila, AlarmSlot.PLANNED)
        val leoPlanned = first.alarm(leo, AlarmSlot.PLANNED)

        // A new process reads the persisted numbers back.
        val again = ReminderRequestCodes(context)

        assertThat(again.alarm(mila, AlarmSlot.PLANNED)).isEqualTo(milaPlanned)
        assertThat(again.alarm(leo, AlarmSlot.PLANNED)).isEqualTo(leoPlanned)
        val all =
            listOf(mila, leo).flatMap { baby ->
                AlarmSlot.entries.map { again.alarm(baby, it) } +
                    ReminderRequestCodes.Action.entries.map { again.action(baby, it) } +
                    listOf(again.reminderNotificationId(baby), again.runningNotificationId(baby))
            }
        assertThat(all.toSet().size).isEqualTo(all.size)
    }

    @Test
    fun schedule_firstCall_cancelsSingleBabyVersionAlarms() =
        runTest {
            val legacy =
                PendingIntent.getBroadcast(
                    context,
                    ReminderRequestCodes.LEGACY_PLANNED,
                    Intent(context, ReminderAlarmReceiver::class.java)
                        .setAction(AndroidAlarmScheduler.ACTION_ALARM_FIRED)
                        .putExtra(AndroidAlarmScheduler.EXTRA_SLOT, "PLANNED"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), legacy)

            scheduler.schedule(mila, "Mila", AlarmSlot.PLANNED, at)

            assertThat(shadowAlarms.scheduledAlarms.single().operation).isNotEqualTo(legacy)
        }
}
