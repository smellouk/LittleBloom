package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.designsystem.theme.widgetCover
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Stable timer anchors let ActivityKit keep time while the app is suspended. */
data class IosFeedingActivityState(
    val sessionId: String,
    val babyId: String,
    val sleeping: Boolean,
    val babyName: String?,
    val side: String?,
    val paused: Boolean,
    val timerStartMillis: Long,
    val accumulatedMillis: Long,
    val artwork: String,
    val accentRgb: Int,
    val light: IosWidgetCover,
    val dark: IosWidgetCover,
    val animations: Boolean,
)

data class IosWidgetDay(
    val baby: String,
    val babyName: String?,
    val date: String,
    val feeds: Int,
    val diapers: Int,
    val minutes: Long,
    val lastFeedMillis: Long?,
    val lastFeedSide: String?,
    val timer: IosWidgetTimer?,
    val light: IosWidgetCover,
    val dark: IosWidgetCover,
    val animations: Boolean,
)

data class IosWidgetCover(val art: String, val rgb: Int)

data class IosWidgetTimer(
    val session: String,
    val sleeping: Boolean,
    val side: String?,
    val paused: Boolean,
    val startMillis: Long,
    val accumulatedMillis: Long,
)

object IosFeedingActivityBridge {
    private val scope = MainScope()
    private var observer: Job? = null

    fun observeDay(callback: (IosWidgetDay?) -> Unit) {
        scope.launch {
            KoinPlatform.getKoin().get<DayWidget>().observe().collect { day ->
                callback(day?.toIos())
            }
        }
    }

    suspend fun currentDay(): IosWidgetDay? =
        KoinPlatform
            .getKoin()
            .get<DayWidget>()
            .observe()
            .first()
            ?.toIos()

    private fun WidgetDay.toIos() =
        IosWidgetDay(
            babyId,
            babyName,
            date,
            feeds,
            diapers,
            sleepMinutes,
            lastFeed?.startedAt?.toEpochMilliseconds(),
            lastFeed?.side?.name,
            timer?.let {
                IosWidgetTimer(
                    it.sessionId.value,
                    it.sleeping,
                    it.side?.name,
                    it.pausedDuration != null,
                    it.timerStart.toEpochMilliseconds(),
                    it.pausedDuration?.inWholeMilliseconds ?: 0,
                )
            },
            // The widget redraws itself when the system turns dark, so it needs both.
            light = theme.cover(sleeping, systemDark = false),
            dark = theme.cover(sleeping, systemDark = true),
            animations = animations,
        )

    private fun BabyTheme.cover(sleeping: Boolean, systemDark: Boolean) =
        widgetCover(sleeping, systemDark).let { IosWidgetCover(it.art, it.color and 0xFFFFFF) }

    /** Without a [session] the action starts a timer. */
    suspend fun perform(baby: String, session: String, action: String) {
        val widget = KoinPlatform.getKoin().get<DayWidget>()
        if (session.isEmpty()) widget.start(baby, action) else widget.control(baby, session, action)
    }

    fun observe(onChange: (List<IosFeedingActivityState>) -> Unit) {
        observer?.cancel()
        observer =
            scope.launch {
                sessions()
                    .collect(onChange)
            }
    }

    private fun sessions() =
        KoinPlatform
            .getKoin()
            .get<RunningFeedingNotificationSync>()
            .observeSessions(forLockScreen = true)
            .combine(
                KoinPlatform
                    .getKoin()
                    .get<SettingsRepository>()
                    .observeSettings()
                    .map { it.animationsEnabled },
            ) { sessions, animations ->
                sessions.map { (timer, name, theme) ->
                    val suffix = if (theme.mode == ThemeMode.NIGHT) "_night" else ""
                    IosFeedingActivityState(
                        timer.sessionId.value,
                        timer.babyId.value,
                        timer.sleeping,
                        name,
                        timer.side?.name,
                        timer.pausedDuration != null,
                        timer.timerStart.toEpochMilliseconds(),
                        timer.pausedDuration?.inWholeMilliseconds ?: 0,
                        "alert_" + theme.design.name.lowercase() + suffix,
                        theme.design.nightAccentRgb,
                        light = theme.cover(timer.sleeping, systemDark = false),
                        dark = theme.cover(timer.sleeping, systemDark = true),
                        animations = animations,
                    )
                }
            }.distinctUntilChanged()

    suspend fun currentSessions(): List<IosFeedingActivityState> = sessions().first()

    fun openTimer(sessionId: String) {
        scope.launch {
            KoinPlatform.getKoin().get<RunningFeedingNotificationSync>().openTimer(sessionId)
        }
    }
}
