package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.core.app.NotificationCompat
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.core.platform.AppIntents
import io.github.smellouk.littlebloom.core.platform.R
import java.util.Date

/**
 * Posts the feeding reminder alert and the ongoing "feeding in progress" notification
 * (docs/REMINDERS.md §4, SCREENS.md §3 and §6).
 *
 * Copy is neutral ("Feeding reminder · Mila") and never suggests delaying a feed. Posting silently
 * does nothing if notifications are not allowed; the health banner reports that case.
 *
 * Every baby has its own reminder and running notification, with ids and PendingIntent request
 * codes from [ReminderRequestCodes], so twins' alerts never replace each other.
 */
public class AndroidReminderNotifier internal constructor(
    private val context: Context,
    private val codes: ReminderRequestCodes,
    private val currentDesign: (RecordId) -> BabyTheme = { BabyTheme() },
    private val showNamesOnLockScreen: () -> Boolean = { true },
) : ReminderNotifier {
    public constructor(
        context: Context,
        currentDesign: (RecordId) -> BabyTheme = { BabyTheme() },
        showNamesOnLockScreen: () -> Boolean = { true },
    ) : this(context, ReminderRequestCodes(context), currentDesign, showNamesOnLockScreen)

    private val notificationManager: NotificationManager = context.getSystemService(NotificationManager::class.java)

    private fun NotificationCompat.Builder.withArtwork(babyId: RecordId): NotificationCompat.Builder {
        val theme = currentDesign(babyId)
        val image =
            when (theme.design) {
                VisualDesign.OTTER_TIDE ->
                    if (theme.mode ==
                        ThemeMode.NIGHT
                    ) {
                        R.drawable.alert_otter_tide_night
                    } else {
                        R.drawable.alert_otter_tide
                    }
                VisualDesign.FELT_COVE ->
                    if (theme.mode ==
                        ThemeMode.NIGHT
                    ) {
                        R.drawable.alert_felt_cove_night
                    } else {
                        R.drawable.alert_felt_cove
                    }
                VisualDesign.BIRCH_BAY ->
                    if (theme.mode ==
                        ThemeMode.NIGHT
                    ) {
                        R.drawable.alert_birch_bay_night
                    } else {
                        R.drawable.alert_birch_bay
                    }
                VisualDesign.PEARL_POOL ->
                    if (theme.mode ==
                        ThemeMode.NIGHT
                    ) {
                        R.drawable.alert_pearl_pool_night
                    } else {
                        R.drawable.alert_pearl_pool
                    }
            }
        return setSmallIcon(R.drawable.lb_ic_notification_reminder)
            .setColor(theme.accentRgb or android.graphics.Color.BLACK)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, image))
    }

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

    override fun showReminder(
        babyId: RecordId,
        babyName: String,
        suggestedSide: BreastSide?,
    ) {
        ensureChannels()
        // An alert of the single-baby version can't be handled per baby anymore.
        notificationManager.cancel(ReminderRequestCodes.LEGACY_REMINDER_NOTIFICATION)
        val openAlarm =
            activityPendingIntent(
                codes.action(babyId, ReminderRequestCodes.Action.OPEN_ALARM),
                AppIntents.openAlarm(context, babyId.value),
            )
        val builder =
            NotificationCompat
                .Builder(context, REMINDER_CHANNEL_ID)
                .withArtwork(babyId)
                .setContentTitle(context.getString(R.string.lb_reminder_title_baby, babyName))
                .setContentText(context.getString(R.string.lb_reminder_text))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openAlarm)
        if (canUseFullScreenIntent()) {
            builder.setFullScreenIntent(
                activityPendingIntent(
                    codes.action(babyId, ReminderRequestCodes.Action.FULL_SCREEN),
                    AppIntents.openAlarm(context, babyId.value),
                ),
                true,
            )
        }
        if (suggestedSide != null) {
            builder.addAction(
                0,
                context.getString(suggestedStartLabel(suggestedSide)),
                startFeedingIntent(babyId, suggestedSide),
            )
        } else {
            builder.addAction(
                0,
                context.getString(R.string.lb_reminder_action_start_left),
                startFeedingIntent(babyId, BreastSide.LEFT),
            )
            builder.addAction(
                0,
                context.getString(R.string.lb_reminder_action_start_right),
                startFeedingIntent(babyId, BreastSide.RIGHT),
            )
        }
        builder.addAction(
            0,
            context.getString(R.string.lb_reminder_action_snooze, ReminderActionReceiver.DEFAULT_SNOOZE_MINUTES),
            snoozeIntent(babyId),
        )
        val notification = builder.build()
        applyPrivacy(notification, running = false)
        notifySafely(codes.reminderNotificationId(babyId), notification)
    }

    override fun cancelReminder(babyId: RecordId) {
        notificationManager.cancel(codes.reminderNotificationId(babyId))
        notificationManager.cancel(ReminderRequestCodes.LEGACY_REMINDER_NOTIFICATION)
    }

    override fun showRunningFeeding(timer: RunningFeedingTimer, babyName: String?) {
        ensureChannels()
        notificationManager.cancel(ReminderRequestCodes.LEGACY_RUNNING_NOTIFICATION)
        val babyId = timer.babyId
        val side = timer.side
        val title =
            when {
                timer.sleeping ->
                    listOfNotNull(
                        context.getString(R.string.lb_sleep_timer),
                        babyName,
                    ).joinToString(" · ")
                babyName == null && side == null -> context.getString(R.string.lb_running_title)
                babyName == null ->
                    context.getString(R.string.lb_running_title_side, context.getString(sideLabel(side!!)))
                side == null -> context.getString(R.string.lb_running_title_baby, babyName)
                else ->
                    context.getString(R.string.lb_running_title_baby_side, babyName, context.getString(sideLabel(side)))
            }
        val paused = timer.pausedDuration
        val status =
            if (paused != null) {
                context.getString(R.string.lb_running_paused, DateUtils.formatElapsedTime(paused.inWholeSeconds))
            } else {
                val started = DateFormat.getTimeFormat(context).format(Date(timer.startedAt.toEpochMilliseconds()))
                context.getString(R.string.lb_running_text, started)
            }
        val openAction =
            if (timer.sleeping) ReminderRequestCodes.Action.OPEN_SLEEP else ReminderRequestCodes.Action.OPEN_APP
        val notification =
            NotificationCompat
                .Builder(context, RUNNING_CHANNEL_ID)
                .withArtwork(babyId)
                .setContentTitle(title)
                .setContentText(status)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(paused == null)
                .setWhen(timer.timerStart.toEpochMilliseconds())
                .setUsesChronometer(paused == null)
                .setContentIntent(
                    activityPendingIntent(
                        codes.action(babyId, openAction),
                        AppIntents.openFeedingTimer(context, timer.sessionId.value),
                    ),
                ).apply {
                    if (timer.sleeping || side != null) {
                        val action = if (paused == null) "pause" else "resume"
                        val kind = if (timer.sleeping) "sleep" else "feed"
                        val uri =
                            android.net.Uri
                                .Builder()
                                .scheme("littlebloom")
                                .authority("timer")
                                .appendPath(
                                    babyId.value,
                                ).appendPath(timer.sessionId.value)
                                .appendPath(kind)
                                .appendPath(action)
                                .build()
                        val intent =
                            Intent(
                                context,
                                ReminderActionReceiver::class.java,
                            ).setAction(ReminderActionReceiver.ACTION_TIMER).setData(uri)
                        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
                        addAction(
                            0,
                            context.getString(
                                if (paused ==
                                    null
                                ) {
                                    R.string.lb_timer_pause
                                } else {
                                    R.string.lb_timer_resume
                                },
                            ),
                            pending,
                        )
                    }
                }.build()
        notification.extras.putBoolean("lb_sleep", timer.sleeping)
        applyPrivacy(notification, running = true)
        notifySafely(
            if (timer.sleeping) codes.sleepNotificationId(babyId) else codes.runningNotificationId(babyId),
            notification,
        )
    }

    override fun hideRunningSleep(babyId: RecordId) {
        notificationManager.cancel(codes.sleepNotificationId(babyId))
    }

    override fun hideRunningFeeding(babyId: RecordId) {
        notificationManager.cancel(codes.runningNotificationId(babyId))
        notificationManager.cancel(ReminderRequestCodes.LEGACY_RUNNING_NOTIFICATION)
    }

    /** Notification id of [babyId]'s reminder alert (tests, receivers). */
    internal fun reminderNotificationId(babyId: RecordId): Int = codes.reminderNotificationId(babyId)

    internal fun runningNotificationId(babyId: RecordId): Int = codes.runningNotificationId(babyId)

    override fun refreshLockScreenPrivacy() {
        notificationManager.activeNotifications.forEach { posted ->
            val running = posted.notification.channelId == RUNNING_CHANNEL_ID
            if (running || posted.notification.channelId == REMINDER_CHANNEL_ID) {
                val notification = posted.notification
                applyPrivacy(notification, running)
                // Reposting a privacy change must not ring again.
                notification.flags = notification.flags or Notification.FLAG_ONLY_ALERT_ONCE
                notifySafely(posted.id, notification)
            }
        }
    }

    private fun applyPrivacy(notification: Notification, running: Boolean) {
        if (showNamesOnLockScreen()) {
            notification.visibility = Notification.VISIBILITY_PUBLIC
            notification.publicVersion = null
        } else {
            notification.visibility = Notification.VISIBILITY_PRIVATE
            notification.publicVersion =
                NotificationCompat
                    .Builder(context, notification.channelId)
                    .setSmallIcon(R.drawable.lb_ic_notification_reminder)
                    .setContentTitle(
                        context.getString(
                            if (running &&
                                notification.extras.getBoolean("lb_sleep")
                            ) {
                                R.string.lb_sleep_timer
                            } else if (running) {
                                R.string.lb_running_title
                            } else {
                                R.string.lb_reminder_title
                            },
                        ),
                    ).setContentIntent(notification.contentIntent)
                    .setCategory(notification.category)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOngoing(running)
                    .build()
                    .apply {
                        // Actions contain no names and retain each baby's original routing.
                        actions = notification.actions
                    }
        }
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

    private fun startFeedingIntent(
        babyId: RecordId,
        side: BreastSide,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            codes.action(
                babyId,
                when (side) {
                    BreastSide.LEFT -> ReminderRequestCodes.Action.START_LEFT
                    BreastSide.RIGHT -> ReminderRequestCodes.Action.START_RIGHT
                },
            ),
            ReminderActionReceiver.startFeedingIntent(context, babyId, side),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun snoozeIntent(babyId: RecordId): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            codes.action(babyId, ReminderRequestCodes.Action.SNOOZE),
            ReminderActionReceiver.snoozeIntent(context, babyId, ReminderActionReceiver.DEFAULT_SNOOZE_MINUTES),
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

        internal val REMINDER_VIBRATION = longArrayOf(0, 600, 400, 600, 400, 600)
    }
}
