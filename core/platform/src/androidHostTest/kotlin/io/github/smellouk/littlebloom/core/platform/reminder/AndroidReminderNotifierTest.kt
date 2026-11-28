package io.github.smellouk.littlebloom.core.platform.reminder

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.media.AudioAttributes
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.platform.AppIntents
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidReminderNotifierTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val notifier = AndroidReminderNotifier(context)
    private val mila = RecordId("mila")
    private val leo = RecordId("leo")

    @Test
    fun showReminder_namesHidden_publicVersionOmitsNameAndKeepsActions() {
        val privateNotifier = AndroidReminderNotifier(context) { false }
        privateNotifier.showReminder(mila, "Mila", null)
        val full = reminder()
        assertThat(full.visibility).isEqualTo(Notification.VISIBILITY_PRIVATE)
        assertThat(full.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding reminder · Mila")
        assertThat(full.publicVersion.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding reminder")
        assertThat(full.publicVersion.actions.map { it.title.toString() })
            .containsExactly("Start left", "Start right", "Snooze 10 min")
    }

    @Test
    fun refreshPrivacy_existingAlertAndRunningNotification_areRedactedWithoutRinging() {
        var showNames = true
        val changingNotifier = AndroidReminderNotifier(context) { showNames }
        changingNotifier.showReminder(mila, "Mila", null)
        changingNotifier.showRunningFeeding(leo, "Leo", Instant.fromEpochMilliseconds(0), BreastSide.RIGHT)
        showNames = false
        changingNotifier.refreshLockScreenPrivacy()
        notificationManager.activeNotifications.forEach { posted ->
            assertThat(posted.notification.visibility).isEqualTo(Notification.VISIBILITY_PRIVATE)
            val title =
                posted.notification.publicVersion.extras
                    .getString(Notification.EXTRA_TITLE)
            assertThat(title == "Feeding" || title == "Feeding reminder").isTrue()
            assertThat(posted.notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0).isTrue()
        }
        showNames = true
        changingNotifier.refreshLockScreenPrivacy()
        assertThat(reminder().visibility).isEqualTo(Notification.VISIBILITY_PUBLIC)
        assertThat(reminder().publicVersion).isNull()
    }

    @Test
    fun ensureChannels_reminderChannel_isHighImportanceAlarmAudioWithVibration() {
        notifier.ensureChannels()

        val channel = notificationManager.getNotificationChannel("feeding_reminders")
        assertThat(channel).isNotNull()
        assertThat(channel.importance).isEqualTo(NotificationManager.IMPORTANCE_HIGH)
        assertThat(channel.audioAttributes.usage).isEqualTo(AudioAttributes.USAGE_ALARM)
        assertThat(channel.sound).isNotNull()
        assertThat(channel.shouldVibrate()).isTrue()
        assertThat(channel.lockscreenVisibility).isEqualTo(Notification.VISIBILITY_PUBLIC)
    }

    @Test
    fun ensureChannels_runningChannel_isLowImportanceAndSilent() {
        notifier.ensureChannels()

        val channel = notificationManager.getNotificationChannel(AndroidReminderNotifier.RUNNING_CHANNEL_ID)
        assertThat(channel.importance).isEqualTo(NotificationManager.IMPORTANCE_LOW)
        assertThat(channel.sound).isNull()
        assertThat(channel.shouldVibrate()).isFalse()
    }

    @Test
    fun showReminder_noSuggestedSide_offersLeftRightAndSnoozeWithNeutralTitleNamingBaby() {
        notifier.showReminder(mila, "Mila", suggestedSide = null)

        val notification = reminder()
        assertThat(notification.channelId).isEqualTo("feeding_reminders")
        assertThat(notification.category).isEqualTo(Notification.CATEGORY_ALARM)
        assertThat(notification.visibility).isEqualTo(Notification.VISIBILITY_PUBLIC)
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding reminder · Mila")
        assertThat(notification.actions.map { it.title.toString() })
            .containsExactly("Start left", "Start right", "Snooze 10 min")
    }

    @Test
    fun showReminder_suggestedSide_offersSingleStartWithSideAndSnooze() {
        notifier.showReminder(mila, "Mila", suggestedSide = BreastSide.RIGHT)

        assertThat(reminder().actions.map { it.title.toString() })
            .containsExactly("Start feeding · Right", "Snooze 10 min")
    }

    @Test
    @Config(sdk = [33]) // Robolectric can't grant full-screen intents on 34+; below 34 they're always allowed.
    fun showReminder_fullScreenAllowed_attachesFullScreenIntentToAlarmScreen() {
        notifier.showReminder(mila, "Mila", suggestedSide = null)

        val fullScreen = reminder().fullScreenIntent
        assertThat(fullScreen).isNotNull()
        assertThat(shadowOf(fullScreen).savedIntent.getBooleanExtra(AppIntents.EXTRA_OPEN_ALARM, false)).isTrue()
    }

    @Test
    fun showReminder_fullScreenDenied_isHeadsUpOnly() {
        shadowOf(context).denyPermissions(Manifest.permission.USE_FULL_SCREEN_INTENT)

        notifier.showReminder(mila, "Mila", suggestedSide = null)

        assertThat(reminder().fullScreenIntent).isNull()
    }

    @Test
    fun showRunningFeeding_side_isOngoingChronometerFromStart() {
        val startedAt = Instant.fromEpochMilliseconds(1_764_072_000_000)

        notifier.showRunningFeeding(mila, null, startedAt, BreastSide.LEFT)

        val notification = shadowOf(notificationManager).getNotification(notifier.runningNotificationId(mila))
        assertThat(notification.channelId).isEqualTo(AndroidReminderNotifier.RUNNING_CHANNEL_ID)
        assertThat(notification.flags and Notification.FLAG_ONGOING_EVENT).isEqualTo(Notification.FLAG_ONGOING_EVENT)
        assertThat(notification.`when`).isEqualTo(startedAt.toEpochMilliseconds())
        assertThat(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)).isTrue()
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding · Left")
    }

    @Test
    fun hideRunningFeeding_afterShow_removesNotification() {
        notifier.showRunningFeeding(mila, null, Instant.fromEpochMilliseconds(0), null)

        notifier.hideRunningFeeding(mila)

        assertThat(shadowOf(notificationManager).getNotification(notifier.runningNotificationId(mila))).isNull()
    }

    @Test
    fun showReminder_twoBabies_postsOneAlertEachAndCancelsOnlyOne() {
        notifier.showReminder(mila, "Mila", suggestedSide = null)
        notifier.showReminder(leo, "Leo", suggestedSide = null)

        assertThat(reminder(leo).extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding reminder · Leo")
        notifier.cancelReminder(leo)

        assertThat(shadowOf(notificationManager).getNotification(notifier.reminderNotificationId(leo))).isNull()
        assertThat(reminder(mila).extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding reminder · Mila")
    }

    @Test
    fun showReminder_actionsAndAlarmScreen_carryTheBabyId() {
        notifier.showReminder(leo, "Leo", suggestedSide = null)

        val notification = reminder(leo)
        notification.actions.forEach { action ->
            val intent = shadowOf(action.actionIntent).savedIntent
            assertThat(intent.getStringExtra(AndroidAlarmScheduler.EXTRA_BABY_ID)).isEqualTo("leo")
        }
        val open = shadowOf(notification.contentIntent).savedIntent
        assertThat(open.getStringExtra(AppIntents.EXTRA_ALARM_BABY_ID)).isEqualTo("leo")
    }

    @Test
    fun showRunningFeeding_withName_namesTheBaby() {
        notifier.showRunningFeeding(leo, "Leo", Instant.fromEpochMilliseconds(0), BreastSide.RIGHT)
        notifier.showRunningFeeding(mila, "Mila", Instant.fromEpochMilliseconds(0), null)

        val leoTitle =
            shadowOf(notificationManager)
                .getNotification(notifier.runningNotificationId(leo))
                .extras
                .getString(Notification.EXTRA_TITLE)
        assertThat(leoTitle).isEqualTo("Feeding · Leo · Right")
        val milaTitle =
            shadowOf(notificationManager)
                .getNotification(notifier.runningNotificationId(mila))
                .extras
                .getString(Notification.EXTRA_TITLE)
        assertThat(milaTitle).isEqualTo("Feeding · Mila")
    }

    private fun reminder(babyId: RecordId = mila): Notification =
        shadowOf(notificationManager).getNotification(notifier.reminderNotificationId(babyId))
}
