package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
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
)

data class IosWidgetDay(
    val baby: String,
    val babyName: String?,
    val date: String,
    val feeds: Int,
    val diapers: Int,
    val minutes: Long,
    val feeding: Boolean,
    val sleeping: Boolean,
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
        IosWidgetDay(babyId, babyName, date, feeds, diapers, sleepMinutes, feeding, sleeping)

    suspend fun perform(baby: String, session: String, action: String) {
        val koin = KoinPlatform.getKoin()
        when (action) {
            "left", "right", "sleep" -> koin.get<DayWidget>().start(baby, action)
            "pauseFeed" -> koin.get<FeedingSessionUseCases>().pauseSide(RecordId(baby), RecordId(session))
            "resumeFeed" -> koin.get<FeedingSessionUseCases>().resumeSide(RecordId(baby), sessionId = RecordId(session))
            "pauseSleep", "resumeSleep" ->
                koin.get<SleepSessionUseCases>().setPaused(
                    RecordId(baby),
                    RecordId(session),
                    action == "pauseSleep",
                )
        }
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
            .map { sessions ->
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
