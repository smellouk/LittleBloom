package io.github.smellouk.littlebloom.core.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hand-over point between the platform entry point (Android `MainActivity`, iOS app delegate) and
 * the shared UI for "why was the app opened".
 *
 * Contract:
 * - The entry point calls [requestAlarmScreen] with the baby the reminder is for when the app is
 *   opened from a reminder alert (Android: full-screen intent or a tap on the reminder
 *   notification).
 * - The shared UI collects [openAlarmScreen]; while it is `true` it shows the alarm screen of
 *   [alarmBabyId] (SCREENS.md §6). A null baby (an alert of the single-baby version) means the
 *   active baby.
 * - When the alarm screen is left (Start feeding, Snooze, Dismiss, back), the shared UI calls
 *   [alarmScreenClosed]. On Android this also stops showing the app over the lock screen.
 */
public object PendingAppIntent {
    private val sleepRequested = MutableStateFlow(false)
    public val openSleepTimer: StateFlow<Boolean> = sleepRequested.asStateFlow()

    public fun requestSleepTimer() {
        sleepRequested.value = true
    }

    public fun sleepTimerOpened() {
        sleepRequested.value = false
    }

    private val openTimer = MutableStateFlow(false)
    public val openFeedingTimer: StateFlow<Boolean> = openTimer.asStateFlow()

    public fun requestFeedingTimer() {
        openTimer.value = true
    }

    public fun feedingTimerOpened() {
        openTimer.value = false
    }

    private val locked = MutableStateFlow(true)

    public val deviceLocked: StateFlow<Boolean> = locked.asStateFlow()

    public fun updateDeviceLocked(value: Boolean) {
        locked.value = value
    }

    private val openAlarm = MutableStateFlow(false)
    private val babyId = MutableStateFlow<String?>(null)

    public val openAlarmScreen: StateFlow<Boolean> = openAlarm.asStateFlow()

    /** The baby of the requested alarm screen. Set before [openAlarmScreen] turns true. */
    public val alarmBabyId: StateFlow<String?> = babyId.asStateFlow()

    public fun requestAlarmScreen(babyId: String?) {
        this.babyId.value = babyId
        openAlarm.value = true
    }

    public fun alarmScreenClosed() {
        openAlarm.value = false
    }
}
