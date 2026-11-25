package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.platform.AppIntents
import io.github.smellouk.littlebloom.core.platform.R
import java.util.Date
import kotlin.time.Instant

/**
 * Posts the feeding reminder alert and the ongoing "feeding in progress" notification
 * (docs/REMINDERS.md §4, SCREENS.md §3 and §6).
 *
 * Copy is neutral ("Feeding reminder") and never suggests delaying a feed. Posting silently does
 * nothing if notifications are not allowed; the health banner reports that case.
 */
public class AndroidReminderNotifier(
    private val context: Context,
) : ReminderNotifier {
    private val notificationManager: NotificationManager = context.getSystemService(NotificationManager::class.java)

    /** Creates both channels. Idempotent; the user's later changes to a channel are kept by the OS. */
    public fun ensureChannels() {
        val alarmSound =
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: Settings.System.DEFAULT_ALARM_ALERT_URI
        val reminders =
            NotificationChannel(
                REMINDER_CHANNEL_ID,
                context.getString(R.string.lb_reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.lb_reminder_channel_description)
                setSound(
                    alarmSound,
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                enableVibration(true)
                vibrationPattern = REMINDER_VIBRATION
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        val running =
            NotificationChannel(
                RUNNING_CHANNEL_ID,
                context.getString(R.string.lb_running_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.lb_running_channel_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
        notificationManager.createNotificationChannels(listOf(reminders, running))
    }

    /** Whether the OS lets this app show a full-screen alert (always true before Android 14). */
    public fun canUseFullScreenIntent(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || notificationManager.canUseFullScreenIntent()

    override fun showReminder(suggestedSide: BreastSide?) {
        ensureChannels()
        val openAlarm = activityPendingIntent(RC_OPEN_ALARM, AppIntents.openAlarm(context))
        val builder =
            NotificationCompat
                .Builder(context, REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.lb_ic_notification_reminder)
                .setContentTitle(context.getString(R.string.lb_reminder_title))
                .setContentText(context.getString(R.string.lb_reminder_text))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openAlarm)
        if (canUseFullScreenIntent()) {
            builder.setFullScreenIntent(activityPendingIntent(RC_FULL_SCREEN, AppIntents.openAlarm(context)), true)
        }
        if (suggestedSide != null) {
            builder.addAction(
                0,
                context.getString(suggestedStartLabel(suggestedSide)),
                startFeedingIntent(suggestedSide),
            )
        } else {
            builder.addAction(
                0,
                context.getString(R.string.lb_reminder_action_start_left),
                startFeedingIntent(BreastSide.LEFT),
            )
            builder.addAction(
                0,
                context.getString(R.string.lb_reminder_action_start_right),
                startFeedingIntent(BreastSide.RIGHT),
            )
        }
        builder.addAction(
            0,
            context.getString(R.string.lb_reminder_action_snooze, ReminderActionReceiver.DEFAULT_SNOOZE_MINUTES),
            snoozeIntent(),
        )
        notifySafely(REMINDER_NOTIFICATION_ID, builder.build())
    }

    override fun cancelReminder() {
        notificationManager.cancel(REMINDER_NOTIFICATION_ID)
    }

    override fun showRunningFeeding(startedAt: Instant, side: BreastSide?) {
        ensureChannels()
        val startedAtMillis = startedAt.toEpochMilliseconds()
        val title =
            when (side) {
                null -> context.getString(R.string.lb_running_title)
                else -> context.getString(R.string.lb_running_title_side, context.getString(sideLabel(side)))
            }
        val startedText = DateFormat.getTimeFormat(context).format(Date(startedAtMillis))
        val notification =
            NotificationCompat
                .Builder(context, RUNNING_CHANNEL_ID)
                .setSmallIcon(R.drawable.lb_ic_notification_reminder)
                .setContentTitle(title)
                .setContentText(context.getString(R.string.lb_running_text, startedText))
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(true)
                .setWhen(startedAtMillis)
                .setUsesChronometer(true)
                .setContentIntent(activityPendingIntent(RC_OPEN_APP, AppIntents.openApp(context)))
                .build()
        notifySafely(RUNNING_NOTIFICATION_ID, notification)
    }

    override fun hideRunningFeeding() {
        notificationManager.cancel(RUNNING_NOTIFICATION_ID)
    }

    private fun notifySafely(id: Int, notification: Notification) {
        try {
            notificationManager.notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; ReminderHealthProvider surfaces this to the parent.
        }
    }

    private fun activityPendingIntent(requestCode: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun startFeedingIntent(side: BreastSide): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            when (side) {
                BreastSide.LEFT -> RC_START_LEFT
                BreastSide.RIGHT -> RC_START_RIGHT
            },
            ReminderActionReceiver.startFeedingIntent(context, side),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun snoozeIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            RC_SNOOZE,
            ReminderActionReceiver.snoozeIntent(context, ReminderActionReceiver.DEFAULT_SNOOZE_MINUTES),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun suggestedStartLabel(side: BreastSide): Int =
        when (side) {
            BreastSide.LEFT -> R.string.lb_reminder_action_start_suggested_left
            BreastSide.RIGHT -> R.string.lb_reminder_action_start_suggested_right
        }

    private fun sideLabel(side: BreastSide): Int =
        when (side) {
            BreastSide.LEFT -> R.string.lb_side_left
            BreastSide.RIGHT -> R.string.lb_side_right
        }

    public companion object {
        public const val REMINDER_CHANNEL_ID: String = "feeding_reminders"
        public const val RUNNING_CHANNEL_ID: String = "feeding_running"
        public const val REMINDER_NOTIFICATION_ID: Int = 1
        public const val RUNNING_NOTIFICATION_ID: Int = 2

        internal val REMINDER_VIBRATION = longArrayOf(0, 600, 400, 600, 400, 600)

        private const val RC_OPEN_ALARM = 2001
        private const val RC_FULL_SCREEN = 2002
        private const val RC_OPEN_APP = 2003
        private const val RC_START_LEFT = 2010
        private const val RC_START_RIGHT = 2011
        private const val RC_SNOOZE = 2012
    }
}
