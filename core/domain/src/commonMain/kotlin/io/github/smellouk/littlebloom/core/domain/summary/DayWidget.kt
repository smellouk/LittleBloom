package io.github.smellouk.littlebloom.core.domain.summary

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.domain.platform.runningTimer
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * What the home-screen widgets show. [babyName] is set only when there are several babies to tell
 * apart. [timer] is the running or paused feed or sleep. [lastFeed] is the newest finished feed of the
 * last 24 hours, so it doesn't disappear at midnight.
 */
public data class WidgetDay(
    val babyId: String,
    val babyName: String?,
    val date: String,
    val feeds: Int,
    val diapers: Int,
    val sleepMinutes: Long,
    val lastFeed: LastFeed?,
    val timer: RunningFeedingTimer?,
    val theme: BabyTheme,
    val animations: Boolean,
) {
    public val feeding: Boolean get() = timer?.sleeping == false
    public val sleeping: Boolean get() = timer?.sleeping == true
}

/** When the last feed started, and the side it ended on. */
public data class LastFeed(val startedAt: Instant, val side: BreastSide?)

/** Today's summary of the active baby, and the widget buttons that work on a timer directly. */
public class DayWidget(
    private val active: ActiveBabyProvider,
    private val summary: ObserveDailySummary,
    private val feeds: FeedingSessionUseCases,
    private val sleeps: SleepSessionUseCases,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    public fun observe(): Flow<WidgetDay?> =
        active
            .flatMapActive(null) { id ->
                val minutes =
                    flow {
                        while (true) {
                            emit(Unit)
                            delay(60_000L)
                        }
                    }
                combine(
                    summary.today(id, minutes),
                    feeds.observeRunning(id),
                    sleeps.observeRunning(id),
                    feeds.observeLatest(id),
                    combine(settings.observeSettings(), active.observeBabies(), ::Pair),
                ) { day, feed, sleep, last, (prefs, babies) ->
                    if (!prefs.onboardingCompleted) {
                        null
                    } else {
                        WidgetDay(
                            id.value,
                            babies.takeIf { it.size > 1 }?.firstOrNull { it.id == id }?.name,
                            day.date.toString(),
                            day.feedingCount,
                            day.diaperCount,
                            day.sleepDuration.inWholeMinutes,
                            last
                                ?.takeIf { clock.now() - it.startedAt < 1.days }
                                ?.let { LastFeed(it.startedAt, it.activeSide) },
                            feed?.runningTimer() ?: sleep?.runningTimer(),
                            prefs.themeFor(id),
                            prefs.animationsEnabled,
                        )
                    }
                }
            }.distinctUntilChanged()

    /** [babyId] is the baby the widget displayed; a stale widget never starts a timer for another baby. */
    public suspend fun start(babyId: String, action: String) {
        val id = active.activeBabyId() ?: return
        if (id.value != babyId || !settings.observeSettings().first().onboardingCompleted) return
        when (action) {
            "left" -> feeds.start(id, BreastSide.LEFT)
            "right" -> feeds.start(id, BreastSide.RIGHT)
            "sleep" -> sleeps.start(id)
        }
    }

    /**
     * `left` and `right` switch the side of a feed; `pause`, `resume` and `stop` (which saves)
     * work for feeds and sleeps. Only touches the session the widget displayed; a stale widget changes nothing.
     */
    public suspend fun control(babyId: String, sessionId: String, action: String) {
        val baby = RecordId(babyId)
        val session = RecordId(sessionId)
        when (action) {
            "left" -> feeds.resumeSide(baby, BreastSide.LEFT, session)
            "right" -> feeds.resumeSide(baby, BreastSide.RIGHT, session)
            "pause" -> {
                feeds.pauseSide(baby, session)
                sleeps.setPaused(baby, session, paused = true)
            }
            "resume" -> {
                feeds.resumeSide(baby, sessionId = session)
                sleeps.setPaused(baby, session, paused = false)
            }
            "stop" -> {
                feeds.stop(baby, session)
                sleeps.stop(baby, session)
            }
        }
    }
}
