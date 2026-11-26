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
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aSecondBaby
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
    private val actions = FakeReminderActions(names = mapOf(FixtureBabyId to "Mila", SecondBabyId to "Leo"))
    private val notifier = AndroidReminderNotifier(context)

    @Before
    fun setUp() {
        startKoin {
            modules(
                module {
                    single<ReminderActions> { actions }
                    single<ReminderNotifier> { notifier }
                    single {
                        ActiveBabyProvider(
                            FakeBabyRepository(listOf(aBaby(), aSecondBaby())),
                            FakeSettingsRepository(),
                        )
                    }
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
            ReminderAlarmReceiver().handle(SecondBabyId, AlarmSlot.PLANNED)

            assertThat(actions.firedSlots).containsExactly(AlarmSlot.PLANNED)
            assertThat(actions.firedBabies).containsExactly(SecondBabyId)
            assertThat(postedReminder(SecondBabyId)).isNotNull()
            assertThat(postedReminder(FixtureBabyId)).isNull()
        }

    @Test
    fun alarmReceiver_alarmIsStale_postsNothing() =
        runTest {
            actions.alarmIsCurrent = false

            ReminderAlarmReceiver().handle(FixtureBabyId, AlarmSlot.SNOOZE)

            assertThat(actions.firedSlots).containsExactly(AlarmSlot.SNOOZE)
            assertThat(postedReminder(FixtureBabyId)).isNull()
        }

    @Test
    fun actionReceiver_startLeft_startsLeftAndClearsAlert() =
        runTest {
            notifier.showReminder(FixtureBabyId, "Mila", null)
            notifier.showReminder(SecondBabyId, "Leo", null)

            ReminderActionReceiver().handle(
                ReminderActionReceiver.startFeedingIntent(context, SecondBabyId, BreastSide.LEFT),
            )

            assertThat(actions.startedSides).containsExactly(BreastSide.LEFT)
            assertThat(actions.startedBabies).containsExactly(SecondBabyId)
            assertThat(postedReminder(SecondBabyId)).isNull()
            assertThat(postedReminder(FixtureBabyId)).isNotNull()
        }

    @Test
    fun actionReceiver_startWithoutSide_letsAppChooseSuggestedSide() =
        runTest {
            ReminderActionReceiver().handle(ReminderActionReceiver.startFeedingIntent(context, FixtureBabyId, null))

            assertThat(actions.startedSides).containsExactly(null)
        }

    @Test
    fun actionReceiver_snoozeWithoutMinutesOrBaby_snoozesActiveBabyTenMinutes() =
        runTest {
            // An alert posted by the single-baby version has no baby id: it is the active baby's.
            ReminderActionReceiver().handle(Intent(ReminderActionReceiver.ACTION_SNOOZE))

            assertThat(actions.snoozes).containsExactly(10.minutes)
            assertThat(actions.snoozedBabies).containsExactly(FixtureBabyId)
        }

    @Test
    fun actionReceiver_snoozeWithMinutes_snoozesGivenDuration() =
        runTest {
            ReminderActionReceiver().handle(ReminderActionReceiver.snoozeIntent(context, SecondBabyId, 15))

            assertThat(actions.snoozes).containsExactly(15.minutes)
            assertThat(actions.snoozedBabies).containsExactly(SecondBabyId)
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

    private fun postedReminder(babyId: RecordId) =
        shadowOf(notificationManager).getNotification(notifier.reminderNotificationId(babyId))
}
