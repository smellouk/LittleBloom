package io.github.smellouk.littlebloom.core.platform.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

/**
 * Everything on an Android device that can stop a reminder from ringing (docs/REMINDERS.md §5).
 * Issues are reported in [ReminderIssue] declaration order, most important first.
 */
public class AndroidReminderHealthProvider(
    private val context: Context,
    private val notifier: AndroidReminderNotifier,
) : ReminderHealthProvider {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val issues = MutableStateFlow<List<ReminderIssue>>(emptyList())

    override fun observeIssues(): Flow<List<ReminderIssue>> = issues.onStart { refresh() }

    override fun refresh() {
        issues.value = currentIssues()
    }

    internal fun currentIssues(): List<ReminderIssue> {
        // The channel must exist before its importance means anything.
        if (notificationManager.getNotificationChannel(AndroidReminderNotifier.REMINDER_CHANNEL_ID) == null) {
            notifier.ensureChannels()
        }
        val found =
            buildSet {
                if (!notificationsAllowed()) add(ReminderIssue.NOTIFICATIONS_DISABLED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    add(ReminderIssue.EXACT_ALARMS_DENIED)
                }
                if (reminderChannelMuted()) add(ReminderIssue.CHANNEL_MUTED)
                if (!notifier.canUseFullScreenIntent()) add(ReminderIssue.FULL_SCREEN_DENIED)
                if (!powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                    add(ReminderIssue.BATTERY_OPTIMIZED)
                }
            }
        return ReminderIssue.entries.filter { it in found }
    }

    override fun openSettingsFor(issue: ReminderIssue) {
        val packageUri = Uri.fromParts("package", context.packageName, null)
        val intent =
            when (issue) {
                ReminderIssue.NOTIFICATIONS_DISABLED -> appNotificationSettings()
                ReminderIssue.EXACT_ALARMS_DENIED ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
                    } else {
                        appNotificationSettings()
                    }
                ReminderIssue.CHANNEL_MUTED ->
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, AndroidReminderNotifier.REMINDER_CHANNEL_ID)
                ReminderIssue.FULL_SCREEN_DENIED ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
                    } else {
                        appNotificationSettings()
                    }
                // The list screen, never ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS (REMINDERS.md §4).
                ReminderIssue.BATTERY_OPTIMIZED -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }
        start(intent) || start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
    }

    private fun notificationsAllowed(): Boolean {
        val permissionGranted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        return permissionGranted && notificationManager.areNotificationsEnabled()
    }

    private fun reminderChannelMuted(): Boolean {
        val channel =
            notificationManager.getNotificationChannel(AndroidReminderNotifier.REMINDER_CHANNEL_ID) ?: return false
        // Below DEFAULT the channel makes no sound and doesn't peek; with sound set to "None" it
        // stays silent at any importance. Either way a reminder would go unnoticed.
        return channel.importance < NotificationManager.IMPORTANCE_DEFAULT || channel.sound == null
    }

    private fun appNotificationSettings(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    private fun start(intent: Intent): Boolean =
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
}
