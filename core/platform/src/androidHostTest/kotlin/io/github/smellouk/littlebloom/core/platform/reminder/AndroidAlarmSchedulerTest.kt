package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.AlarmManager
import android.app.Application
import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.single
import io.github.smellouk.littlebloom.core.model.AlarmSlot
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

    private val at = Instant.fromEpochMilliseconds(1_764_072_000_000)

    @After
    fun tearDown() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun schedule_exactAlarmsAllowed_usesSetAlarmClockAtRequestedTime() =
        runTest {
            ShadowAlarmManager.setCanScheduleExactAlarms(true)

            scheduler.schedule(AlarmSlot.PLANNED, at)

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

            scheduler.schedule(AlarmSlot.PLANNED, at)

            val alarm = shadowAlarms.scheduledAlarms.single()
            assertThat(alarm.alarmClockInfo).isNull()
            assertThat(alarm.isAllowWhileIdle).isTrue()
            assertThat(alarm.triggerAtMs).isEqualTo(at.toEpochMilliseconds())
            assertThat(alarm.type).isEqualTo(AlarmManager.RTC_WAKEUP)
        }

    @Test
    fun schedule_sameSlotTwice_replacesPreviousAlarm() =
        runTest {
            scheduler.schedule(AlarmSlot.PLANNED, at)
            scheduler.schedule(AlarmSlot.PLANNED, Instant.fromEpochMilliseconds(at.toEpochMilliseconds() + 60_000))

            assertThat(shadowAlarms.scheduledAlarms)
                .single()
                .transform { it.triggerAtMs }
                .isEqualTo(at.toEpochMilliseconds() + 60_000)
        }

    @Test
    fun schedule_bothSlots_keepsOneAlarmPerSlot() =
        runTest {
            scheduler.schedule(AlarmSlot.PLANNED, at)
            scheduler.schedule(AlarmSlot.SNOOZE, Instant.fromEpochMilliseconds(at.toEpochMilliseconds() + 600_000))

            val slots =
                shadowAlarms.scheduledAlarms.map { alarm ->
                    shadowOf(alarm.operation).savedIntent.getStringExtra(AndroidAlarmScheduler.EXTRA_SLOT)
                }
            assertThat(slots).containsExactlyInAnyOrder("PLANNED", "SNOOZE")
        }

    @Test
    fun cancel_oneSlot_leavesOtherSlotScheduled() =
        runTest {
            scheduler.schedule(AlarmSlot.PLANNED, at)
            scheduler.schedule(AlarmSlot.SNOOZE, at)

            scheduler.cancel(AlarmSlot.SNOOZE)

            val alarm = shadowAlarms.scheduledAlarms.single()
            val intent = shadowOf(alarm.operation).savedIntent
            assertThat(intent.getStringExtra(AndroidAlarmScheduler.EXTRA_SLOT)).isEqualTo("PLANNED")
            assertThat(intent.component?.className).isEqualTo(ReminderAlarmReceiver::class.java.name)
            assertThat(intent.action).isEqualTo(AndroidAlarmScheduler.ACTION_ALARM_FIRED)
        }

    @Test
    fun schedule_pendingIntent_isImmutableBroadcast() =
        runTest {
            scheduler.schedule(AlarmSlot.PLANNED, at)

            val operation = shadowOf(shadowAlarms.scheduledAlarms.single().operation)
            assertThat(operation.isBroadcast).isTrue()
            assertThat(operation.isImmutable).isTrue()
            assertThat(operation.requestCode).isEqualTo(AndroidAlarmScheduler.requestCode(AlarmSlot.PLANNED))
        }
}
