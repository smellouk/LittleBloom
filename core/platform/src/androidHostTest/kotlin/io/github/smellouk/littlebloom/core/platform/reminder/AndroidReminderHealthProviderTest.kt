package io.github.smellouk.littlebloom.core.platform.reminder

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.PowerManager
import android.provider.Settings
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
// Robolectric can't grant full-screen intents on API 34+ (they always read as denied), so tests that
// need "everything else allowed" run on 33, where full-screen intents are always allowed.
@Config(sdk = [33])
class AndroidReminderHealthProviderTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val provider = AndroidReminderHealthProvider(context, AndroidReminderNotifier(context))

    @Before
    fun setUp() {
        allHealthy()
    }

    @After
    fun tearDown() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun currentIssues_everythingAllowed_isEmpty() {
        assertThat(provider.currentIssues()).isEmpty()
    }

    @Test
    @Config(sdk = [35])
    fun currentIssues_everythingBlocked_reportsAllMostImportantFirst() {
        // Set up in reverse order so the result order can't come from insertion order.
        shadowOf(powerManager).setIgnoringBatteryOptimizations(context.packageName, false)
        shadowOf(context).denyPermissions(Manifest.permission.USE_FULL_SCREEN_INTENT)
        muteReminderChannel()
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        shadowOf(notificationManager).setNotificationsEnabled(false)

        assertThat(provider.currentIssues()).containsExactly(
            ReminderIssue.NOTIFICATIONS_DISABLED,
            ReminderIssue.EXACT_ALARMS_DENIED,
            ReminderIssue.CHANNEL_MUTED,
            ReminderIssue.FULL_SCREEN_DENIED,
            ReminderIssue.BATTERY_OPTIMIZED,
        )
    }

    @Test
    fun currentIssues_highImportanceChannelWithoutSound_reportsChannelMuted() {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                AndroidReminderNotifier.REMINDER_CHANNEL_ID,
                "Feeding reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { setSound(null, null) },
        )

        assertThat(provider.currentIssues()).containsExactly(ReminderIssue.CHANNEL_MUTED)
    }

    @Test
    fun currentIssues_postNotificationsNotGranted_reportsNotificationsDisabled() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertThat(provider.currentIssues()).containsExactly(ReminderIssue.NOTIFICATIONS_DISABLED)
    }

    @Test
    fun currentIssues_exactDeniedAndBatteryOptimized_keepsPriorityOrder() {
        shadowOf(powerManager).setIgnoringBatteryOptimizations(context.packageName, false)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        assertThat(provider.currentIssues()).containsExactly(
            ReminderIssue.EXACT_ALARMS_DENIED,
            ReminderIssue.BATTERY_OPTIMIZED,
        )
    }

    @Test
    fun observeIssues_refresh_emitsNewState() =
        runTest {
            provider.observeIssues().test {
                assertThat(awaitItem()).isEmpty()

                ShadowAlarmManager.setCanScheduleExactAlarms(false)
                provider.refresh()

                assertThat(awaitItem()).containsExactly(ReminderIssue.EXACT_ALARMS_DENIED)
            }
        }

    @Test
    @Config(sdk = [35])
    fun openSettingsFor_eachIssue_opensMatchingSettingsScreen() {
        val expected =
            mapOf(
                ReminderIssue.NOTIFICATIONS_DISABLED to Settings.ACTION_APP_NOTIFICATION_SETTINGS,
                ReminderIssue.EXACT_ALARMS_DENIED to Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                ReminderIssue.CHANNEL_MUTED to Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS,
                ReminderIssue.FULL_SCREEN_DENIED to Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                ReminderIssue.BATTERY_OPTIMIZED to Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
            )
        expected.forEach { (issue, action) ->
            provider.openSettingsFor(issue)

            val started = shadowOf(context).nextStartedActivity
            assertThat(started.action, name = issue.name).isEqualTo(action)
        }
    }

    @Test
    fun openSettingsFor_channelMuted_targetsReminderChannel() {
        provider.openSettingsFor(ReminderIssue.CHANNEL_MUTED)

        val started = shadowOf(context).nextStartedActivity
        assertThat(started.getStringExtra(Settings.EXTRA_CHANNEL_ID)).isEqualTo("feeding_reminders")
        assertThat(started.getStringExtra(Settings.EXTRA_APP_PACKAGE)).isEqualTo(context.packageName)
    }

    private fun allHealthy() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notificationManager).setNotificationsEnabled(true)
        shadowOf(context).grantPermissions(Manifest.permission.USE_FULL_SCREEN_INTENT)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(powerManager).setIgnoringBatteryOptimizations(context.packageName, true)
    }

    private fun muteReminderChannel() {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                AndroidReminderNotifier.REMINDER_CHANNEL_ID,
                "Feeding reminders",
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }
}
