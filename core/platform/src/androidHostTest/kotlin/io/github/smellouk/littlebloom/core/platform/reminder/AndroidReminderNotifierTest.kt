package io.github.smellouk.littlebloom.core.platform.reminder

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.AudioAttributes
import android.widget.RemoteViews
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.core.platform.AppIntents
import io.github.smellouk.littlebloom.core.platform.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Duration.Companion.minutes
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
        changingNotifier.showRunningFeeding(timer(leo, BreastSide.RIGHT), "Leo")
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
    fun showReminder_usesCurrentDesignOnEachPost() {
        var design = VisualDesign.FELT_COVE
        val styled = AndroidReminderNotifier(context, currentDesign = { BabyTheme(design) })
        for (choice in VisualDesign.entries) {
            design = choice
            styled.showReminder(mila, "Mila", suggestedSide = null)
            assertThat(reminder().color).isEqualTo(choice.accentRgb or android.graphics.Color.BLACK)
            assertThat(reminder().getLargeIcon()).isNotNull()
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun notificationArtwork_usesTheReceivingBabysThemeForAlertsAndTimers() {
        val themes = mapOf(mila to BabyTheme(VisualDesign.FELT_COVE, ThemeMode.NIGHT), leo to BabyTheme())
        val styled = AndroidReminderNotifier(context, currentDesign = themes::getValue)
        for ((baby, drawable) in listOf(mila to R.drawable.alert_felt_cove_night, leo to R.drawable.alert_otter_tide)) {
            styled.showReminder(baby, baby.value, null)
            styled.showRunningFeeding(timer(baby), baby.value)
            val timer = shadowOf(notificationManager).getNotification(styled.runningNotificationId(baby))
            val expected = BitmapFactory.decodeResource(context.resources, drawable)
            for (notification in listOf(reminder(baby), timer)) {
                val icon = notification.getLargeIcon().loadDrawable(context) as BitmapDrawable
                val scaled = Bitmap.createScaledBitmap(expected, icon.bitmap.width, icon.bitmap.height, true)
                assertThat(icon.bitmap.sameAs(scaled)).isTrue()
                assertThat(
                    notification.color,
                ).isEqualTo(themes.getValue(baby).accentRgb or android.graphics.Color.BLACK)
            }
        }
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

        notifier.showRunningFeeding(timer(mila, BreastSide.LEFT, startedAt), null)

        val notification = shadowOf(notificationManager).getNotification(notifier.runningNotificationId(mila))
        assertThat(notification.channelId).isEqualTo(AndroidReminderNotifier.RUNNING_CHANNEL_ID)
        assertThat(notification.flags and Notification.FLAG_ONGOING_EVENT).isEqualTo(Notification.FLAG_ONGOING_EVENT)
        assertThat(notification.`when`).isEqualTo(startedAt.toEpochMilliseconds())
        assertThat(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)).isTrue()
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding · Left")
    }

    @Test
    fun hideRunningFeeding_afterShow_removesNotification() {
        notifier.showRunningFeeding(timer(mila), null)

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
        notifier.showRunningFeeding(timer(leo, BreastSide.RIGHT), "Leo")
        notifier.showRunningFeeding(timer(mila), "Mila")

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

    @Test
    fun pausedAndResumedTimer_keepsElapsedTimeAndOpensTheSameSession() {
        val paused = timer(leo, BreastSide.RIGHT).copy(pausedDuration = 7.minutes)
        notifier.showRunningFeeding(paused, "Leo")
        val id = notifier.runningNotificationId(leo)
        val notification = shadowOf(notificationManager).getNotification(id)
        assertThat(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)).isFalse()
        assertThat(notification.extras.getString(Notification.EXTRA_TEXT)).isEqualTo("Paused · 07:00")
        assertThat(shadowOf(notification.contentIntent).savedIntent.getStringExtra(AppIntents.EXTRA_FEEDING_SESSION_ID))
            .isEqualTo(paused.sessionId.value)

        val resumed = paused.copy(timerStart = paused.startedAt + 3.minutes, pausedDuration = null)
        notifier.showRunningFeeding(resumed, "Leo")
        val updated = shadowOf(notificationManager).getNotification(id)
        assertThat(updated.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)).isTrue()
        assertThat(updated.`when`).isEqualTo(resumed.timerStart.toEpochMilliseconds())
    }

    @Test
    fun showRunningFeeding_feed_offersOtherSidePauseAndStop() {
        notifier.showRunningFeeding(timer(mila, BreastSide.LEFT), null)

        val actions = running(mila).actions
        assertThat(actions.map { it.title.toString() }).containsExactly("Right", "Pause", "Stop")
        assertThat(actions.map { shadowOf(it.actionIntent).savedIntent.data.toString() }).containsExactly(
            "littlebloom://timer/mila/feed-mila/right",
            "littlebloom://timer/mila/feed-mila/pause",
            "littlebloom://timer/mila/feed-mila/stop",
        )
    }

    @Test
    fun showRunningFeeding_card_replacesTheSystemButtonsButKeepsThemWithoutNames() {
        val views = RemoteViews(context.packageName, android.R.layout.simple_list_item_1)
        val card =
            object : RunningTimerCard {
                override fun draw(timer: RunningFeedingTimer, babyName: String?, control: (String) -> PendingIntent) =
                    RunningTimerCard.Views(closed = views, opened = views)
            }
        val styled = AndroidReminderNotifier(context, card = card) { false }
        styled.showRunningFeeding(timer(mila, BreastSide.RIGHT).copy(pausedDuration = 7.minutes), "Mila")

        val notification = running(mila)
        assertThat(notification.bigContentView).isNotNull()
        assertThat(notification.contentView).isNotNull()
        assertThat(notification.actions).isNull()
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Feeding · Mila · Right")
        assertThat(notification.publicVersion.bigContentView).isNull()
        assertThat(notification.publicVersion.actions.map { it.title.toString() })
            .containsExactly("Left", "Resume", "Stop")
    }

    private fun running(babyId: RecordId): Notification =
        shadowOf(notificationManager).getNotification(notifier.runningNotificationId(babyId))

    private fun timer(
        babyId: RecordId,
        side: BreastSide? = null,
        start: Instant = Instant.fromEpochMilliseconds(0),
    ) = RunningFeedingTimer(RecordId("feed-${babyId.value}"), babyId, side, start, start, null)

    private fun reminder(babyId: RecordId = mila): Notification =
        shadowOf(notificationManager).getNotification(notifier.reminderNotificationId(babyId))
}
