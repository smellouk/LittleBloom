package io.github.smellouk.littlebloom.core.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hand-over point between the platform entry point (Android `MainActivity`, iOS app delegate) and
 * the shared UI for "why was the app opened".
 *
 * Contract:
 * - The entry point calls [requestAlarmScreen] when the app is opened from a reminder alert
 *   (Android: full-screen intent or a tap on the reminder notification).
 * - The shared UI collects [openAlarmScreen]; while it is `true` it shows the alarm screen
 *   (SCREENS.md §6).
 * - When the alarm screen is left (Start feeding, Snooze, Dismiss, back), the shared UI calls
 *   [alarmScreenClosed]. On Android this also stops showing the app over the lock screen.
 */
public object PendingAppIntent {
    private val openAlarm = MutableStateFlow(false)

    public val openAlarmScreen: StateFlow<Boolean> = openAlarm.asStateFlow()

    public fun requestAlarmScreen() {
        openAlarm.value = true
    }

    public fun alarmScreenClosed() {
        openAlarm.value = false
    }
}
