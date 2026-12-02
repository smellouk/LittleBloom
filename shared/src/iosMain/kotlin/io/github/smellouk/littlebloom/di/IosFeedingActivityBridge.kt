package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Stable timer anchors let ActivityKit keep time while the app is suspended. */
data class IosFeedingActivityState(
    val sessionId: String,
    val babyName: String?,
    val side: String?,
    val paused: Boolean,
    val timerStartMillis: Long,
    val accumulatedMillis: Long,
    val artwork: String,
    val accentRgb: Int,
)

object IosFeedingActivityBridge {
    private val scope = MainScope()
    private var observer: Job? = null

    fun observe(onChange: (List<IosFeedingActivityState>) -> Unit) {
        observer?.cancel()
        observer =
            scope.launch {
                KoinPlatform
                    .getKoin()
                    .get<RunningFeedingNotificationSync>()
                    .observeSessions(forLockScreen = true)
                    .map { sessions ->
                        sessions.map { (timer, name, theme) ->
                            val suffix = if (theme.mode == ThemeMode.NIGHT) "_night" else ""
                            IosFeedingActivityState(
                                timer.sessionId.value,
                                name,
                                timer.side?.name,
                                timer.pausedDuration != null,
                                timer.timerStart.toEpochMilliseconds(),
                                timer.pausedDuration?.inWholeMilliseconds ?: 0,
                                "alert_" + theme.design.name.lowercase() + suffix,
                                theme.design.nightAccentRgb,
                            )
                        }
                    }.distinctUntilChanged()
                    .collect(onChange)
            }
    }

    fun openTimer(sessionId: String) {
        scope.launch {
            KoinPlatform.getKoin().get<RunningFeedingNotificationSync>().openTimer(sessionId)
        }
    }
}
