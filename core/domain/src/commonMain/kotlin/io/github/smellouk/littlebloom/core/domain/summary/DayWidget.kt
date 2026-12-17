package io.github.smellouk.littlebloom.core.domain.summary

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.model.BreastSide
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/** What the home-screen widgets show. [babyName] is set only when there are several babies to tell apart. */
public data class WidgetDay(
    val babyId: String,
    val babyName: String?,
    val date: String,
    val feeds: Int,
    val diapers: Int,
    val sleepMinutes: Long,
    val feeding: Boolean,
    val sleeping: Boolean,
)

/** Today's summary of the active baby, and the widget buttons that start a timer directly. */
public class DayWidget(
    private val active: ActiveBabyProvider,
    private val summary: ObserveDailySummary,
    private val feeds: FeedingSessionUseCases,
    private val sleeps: SleepSessionUseCases,
    private val settings: SettingsRepository,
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
                    combine(settings.observeSettings(), active.observeBabies(), ::Pair),
                ) { day, feed, sleep, (prefs, babies) ->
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
                            feed != null,
                            sleep != null,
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
}
