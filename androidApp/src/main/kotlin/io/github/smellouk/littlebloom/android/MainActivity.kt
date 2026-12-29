package io.github.smellouk.littlebloom.android

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import io.github.smellouk.littlebloom.App
import io.github.smellouk.littlebloom.core.platform.AndroidNotificationPermissionRequester
import io.github.smellouk.littlebloom.core.platform.AndroidScreenSecurity
import io.github.smellouk.littlebloom.core.platform.AppIntents
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Single activity. Besides hosting the shared UI it:
 * - turns a reminder alert intent ([AppIntents.EXTRA_OPEN_ALARM]) into
 *   [PendingAppIntent.requestAlarmScreen], which the shared UI observes;
 * - shows itself over the lock screen only while the alarm screen is open and only when started
 *   through the non-exported `ReminderAlarmEntry` alias (i.e. by this app's own full-screen intent);
 * - hosts the POST_NOTIFICATIONS prompt for [AndroidNotificationPermissionRequester];
 * - applies FLAG_SECURE from [AndroidScreenSecurity].
 */
class MainActivity : ComponentActivity() {
    private val keyguard: KeyguardManager get() = getSystemService(KeyguardManager::class.java)
    private val lockStateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                PendingAppIntent.updateDeviceLocked(
                    intent.action == Intent.ACTION_SCREEN_OFF || keyguard.isKeyguardLocked,
                )
            }
        }

    private val permissionRequester: AndroidNotificationPermissionRequester by inject()
    private val feedingNotifications: RunningFeedingNotificationSync by inject()
    private val screenSecurity: AndroidScreenSecurity by inject()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionRequester.onPermissionResult(granted)
        }
    private val launchNotificationPermission: (String) -> Unit = { notificationPermission.launch(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PendingAppIntent.updateDeviceLocked(keyguard.isKeyguardLocked)
        ContextCompat.registerReceiver(
            this,
            lockStateReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        permissionRequester.attach(launchNotificationPermission)
        if (savedInstanceState == null) {
            handleIntent(intent)
        } else if (savedInstanceState.getBoolean(STATE_ALARM_SCREEN_OPEN)) {
            // The same intent comes back on recreation, so don't handle it again; but after process
            // death PendingAppIntent starts over at false, so restore the open alarm screen.
            PendingAppIntent.requestAlarmScreen(savedInstanceState.getString(STATE_ALARM_BABY_ID))
        }

        lifecycleScope.launch {
            PendingAppIntent.openAlarmScreen.collect { open ->
                showOverLockScreen(open && intent.isTrustedAlarmIntent())
            }
        }
        lifecycleScope.launch {
            screenSecurity.secure.collect { secure ->
                if (secure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        setContent {
            App { dark, darkCover ->
                val systemDark =
                    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                        Configuration.UI_MODE_NIGHT_YES
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
                    !(darkCover || (dark ?: systemDark))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        PendingAppIntent.updateDeviceLocked(keyguard.isKeyguardLocked)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) PendingAppIntent.updateDeviceLocked(keyguard.isKeyguardLocked)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
        showOverLockScreen(PendingAppIntent.openAlarmScreen.value && intent.isTrustedAlarmIntent())
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_ALARM_SCREEN_OPEN, PendingAppIntent.openAlarmScreen.value)
        outState.putString(STATE_ALARM_BABY_ID, PendingAppIntent.alarmBabyId.value)
    }

    override fun onDestroy() {
        unregisterReceiver(lockStateReceiver)
        permissionRequester.detach(launchNotificationPermission)
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent) {
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (fromRecents) return
        val sessionId = intent.getStringExtra(AppIntents.EXTRA_FEEDING_SESSION_ID)
        if (sessionId != null) {
            lifecycleScope.launch { feedingNotifications.openTimer(sessionId) }
        } else if (intent.getBooleanExtra(AppIntents.EXTRA_OPEN_ALARM, false)) {
            PendingAppIntent.requestAlarmScreen(intent.getStringExtra(AppIntents.EXTRA_ALARM_BABY_ID))
        }
    }

    /** Only our own PendingIntents can start the non-exported alias; the exported launcher entry can't. */
    private fun Intent.isTrustedAlarmIntent(): Boolean =
        component?.className == AppIntents.ALARM_ENTRY_ACTIVITY &&
            getBooleanExtra(AppIntents.EXTRA_OPEN_ALARM, false) &&
            flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0

    private fun showOverLockScreen(show: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(show)
            setTurnScreenOn(show)
        } else {
            @Suppress("DEPRECATION")
            val flags =
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            if (show) window.addFlags(flags) else window.clearFlags(flags)
        }
    }

    private companion object {
        const val STATE_ALARM_SCREEN_OPEN = "alarm_screen_open"
        const val STATE_ALARM_BABY_ID = "alarm_baby_id"
    }
}
