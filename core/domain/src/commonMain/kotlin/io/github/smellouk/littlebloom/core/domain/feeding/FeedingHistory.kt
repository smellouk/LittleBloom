package io.github.smellouk.littlebloom.core.domain.feeding

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.summary.FeedingStats
import io.github.smellouk.littlebloom.core.domain.time.localDate
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

public data class FeedingHistoryEntry(
    val feeding: Feeding,
    /** Start-to-start interval to the previous (older) session, null for the very first one. */
    val sincePrevious: Duration?,
)

public data class FeedingHistoryDay(
    val date: LocalDate,
    /** Newest first. */
    val entries: List<FeedingHistoryEntry>,
    val count: Int,
    val totalDuration: Duration,
)

public data class FeedingHistory(
    /** Newest day first. */
    val days: List<FeedingHistoryDay>,
    /** Statistics over all sessions in [days]. */
    val stats: FeedingStats,
    /** Suggested next side based on all feedings (not only the filtered ones). */
    val suggestedNextSide: BreastSide?,
) {
    public companion object {
        /**
         * Groups [feedings] by the local day they started on. [from]..[to] (inclusive, either may be
         * null) filters the days; intervals still use the previous session outside the range.
         */
        public fun build(
            feedings: List<Feeding>,
            timeZone: TimeZone,
            now: Instant,
            from: LocalDate? = null,
            to: LocalDate? = null,
        ): FeedingHistory {
            val chronological = feedings.sortedBy { it.startedAt }
            val entries =
                chronological.mapIndexed { index, feeding ->
                    val previous = chronological.getOrNull(index - 1)
                    FeedingHistoryEntry(feeding, previous?.let { feeding.startedAt - it.startedAt })
                }
            val days =
                entries
                    .groupBy { it.feeding.startedAt.localDate(timeZone) }
                    .filterKeys { date -> (from == null || date >= from) && (to == null || date <= to) }
                    .map { (date, dayEntries) ->
                        FeedingHistoryDay(
                            date = date,
                            entries = dayEntries.reversed(),
                            count = dayEntries.size,
                            totalDuration = FeedingStats.of(dayEntries.map { it.feeding }, now).totalDuration,
                        )
                    }.sortedByDescending { it.date }
            return FeedingHistory(
                days = days,
                stats = FeedingStats.of(days.flatMap { day -> day.entries.map { it.feeding } }, now),
                suggestedNextSide = suggestedNextSide(feedings.latestBreastfeed()),
            )
        }
    }
}

/** Observes one baby's feeding history, optionally filtered to [from]..[to] (inclusive local dates). */
public class ObserveFeedingHistory(
    private val repository: FeedingRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    /**
     * [ticks] re-evaluates running sessions and the time zone (e.g. a once-per-minute flow); defaults
     * to no ticking.
     */
    public operator fun invoke(
        babyId: RecordId,
        from: LocalDate? = null,
        to: LocalDate? = null,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<FeedingHistory> =
        combine(repository.observeAll(babyId), ticks.onStart { emit(Unit) }) { feedings, _ ->
            FeedingHistory.build(feedings, timeZoneProvider.current(), clock.now(), from, to)
        }
}
