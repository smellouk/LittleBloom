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
    fun showReminder_noSuggestedSide_offersLeftRightAndSnoozeWithNeutralTitle() {
        notifier.showReminder(suggestedSide = null)

        val notification = reminder()
        assertThat(notification.channelId).isEqualTo("feeding_reminders")
        assertThat(notification.category).isEqualTo(Notification.CATEGORY_ALARM)
        assertThat(notification.visibility).isEqualTo(Notification.VISIBILITY_PUBLIC)
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding reminder")
        assertThat(notification.actions.map { it.title.toString() })
            .containsExactly("Start left", "Start right", "Snooze 10 min")
    }

    @Test
    fun showReminder_suggestedSide_offersSingleStartWithSideAndSnooze() {
        notifier.showReminder(suggestedSide = BreastSide.RIGHT)

        assertThat(reminder().actions.map { it.title.toString() })
            .containsExactly("Start feeding · Right", "Snooze 10 min")
    }

    @Test
    @Config(sdk = [33]) // Robolectric can't grant full-screen intents on 34+; below 34 they're always allowed.
    fun showReminder_fullScreenAllowed_attachesFullScreenIntentToAlarmScreen() {
        notifier.showReminder(suggestedSide = null)

        val fullScreen = reminder().fullScreenIntent
        assertThat(fullScreen).isNotNull()
        assertThat(shadowOf(fullScreen).savedIntent.getBooleanExtra(AppIntents.EXTRA_OPEN_ALARM, false)).isTrue()
    }

    @Test
    fun showReminder_fullScreenDenied_isHeadsUpOnly() {
        shadowOf(context).denyPermissions(Manifest.permission.USE_FULL_SCREEN_INTENT)

        notifier.showReminder(suggestedSide = null)

        assertThat(reminder().fullScreenIntent).isNull()
    }

    @Test
    fun showRunningFeeding_side_isOngoingChronometerFromStart() {
        val startedAt = Instant.fromEpochMilliseconds(1_764_072_000_000)

        notifier.showRunningFeeding(startedAt, BreastSide.LEFT)

        val notification =
            shadowOf(notificationManager).getNotification(AndroidReminderNotifier.RUNNING_NOTIFICATION_ID)
        assertThat(notification.channelId).isEqualTo(AndroidReminderNotifier.RUNNING_CHANNEL_ID)
        assertThat(notification.flags and Notification.FLAG_ONGOING_EVENT).isEqualTo(Notification.FLAG_ONGOING_EVENT)
        assertThat(notification.`when`).isEqualTo(startedAt.toEpochMilliseconds())
        assertThat(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)).isTrue()
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding · Left")
    }

    @Test
    fun hideRunningFeeding_afterShow_removesNotification() {
        notifier.showRunningFeeding(Instant.fromEpochMilliseconds(0), null)

        notifier.hideRunningFeeding()

        assertThat(
            shadowOf(notificationManager).getNotification(AndroidReminderNotifier.RUNNING_NOTIFICATION_ID),
        ).isNull()
    }

    private fun reminder(): Notification =
        shadowOf(notificationManager).getNotification(AndroidReminderNotifier.REMINDER_NOTIFICATION_ID)
}
