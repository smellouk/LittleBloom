package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReceiversTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val actions = FakeReminderActions()

    @Before
    fun setUp() {
        startKoin {
            modules(
                module {
                    single<ReminderActions> { actions }
                    single<ReminderNotifier> { AndroidReminderNotifier(context) }
                },
            )
        }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun alarmReceiver_alarmIsCurrent_recordsFiringAndPostsReminder() =
        runTest {
            ReminderAlarmReceiver().handle(AlarmSlot.PLANNED)

            assertThat(actions.firedSlots).containsExactly(AlarmSlot.PLANNED)
            assertThat(postedReminder()).isNotNull()
        }

    @Test
    fun alarmReceiver_alarmIsStale_postsNothing() =
        runTest {
            actions.alarmIsCurrent = false

            ReminderAlarmReceiver().handle(AlarmSlot.SNOOZE)

            assertThat(actions.firedSlots).containsExactly(AlarmSlot.SNOOZE)
            assertThat(postedReminder()).isNull()
        }

    @Test
    fun actionReceiver_startLeft_startsLeftAndClearsAlert() =
        runTest {
            AndroidReminderNotifier(context).showReminder(null)

            ReminderActionReceiver().handle(ReminderActionReceiver.startFeedingIntent(context, BreastSide.LEFT))

            assertThat(actions.startedSides).containsExactly(BreastSide.LEFT)
            assertThat(postedReminder()).isNull()
        }

    @Test
    fun actionReceiver_startWithoutSide_letsAppChooseSuggestedSide() =
        runTest {
            ReminderActionReceiver().handle(ReminderActionReceiver.startFeedingIntent(context, null))

            assertThat(actions.startedSides).containsExactly(null)
        }

    @Test
    fun actionReceiver_snoozeWithoutMinutes_snoozesTenMinutes() =
        runTest {
            ReminderActionReceiver().handle(Intent(ReminderActionReceiver.ACTION_SNOOZE))

            assertThat(actions.snoozes).containsExactly(10.minutes)
        }

    @Test
    fun actionReceiver_snoozeWithMinutes_snoozesGivenDuration() =
        runTest {
            ReminderActionReceiver().handle(ReminderActionReceiver.snoozeIntent(context, 15))

            assertThat(actions.snoozes).containsExactly(15.minutes)
            assertThat(actions.startedSides).isEmpty()
        }

    @Test
    fun rescheduleReceiver_handle_reconciles() =
        runTest {
            RescheduleReceiver().handle()

            assertThat(actions.calls).containsExactly("reconcile")
        }

    @Test
    fun rescheduleReceiver_bootCompletedBroadcast_reconcilesViaGoAsync() {
        RescheduleReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        shadowOf(Looper.getMainLooper()).idle()

        assertThat(actions.reconciled.await(5, TimeUnit.SECONDS)).isTrue()
    }

    @Test
    fun rescheduleReceiver_handledActions_coverRebootTimeZoneUpdateAndExactAlarmGrant() {
        assertThat(RescheduleReceiver.HANDLED_ACTIONS).isEqualTo(
            setOf(
                "android.intent.action.BOOT_COMPLETED",
                "android.intent.action.TIME_SET",
                "android.intent.action.TIMEZONE_CHANGED",
                "android.intent.action.MY_PACKAGE_REPLACED",
                "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            ),
        )
    }

    private fun postedReminder() =
        shadowOf(notificationManager).getNotification(AndroidReminderNotifier.REMINDER_NOTIFICATION_ID)
}
