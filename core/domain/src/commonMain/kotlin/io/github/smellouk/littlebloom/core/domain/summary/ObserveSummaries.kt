package io.github.smellouk.littlebloom.core.domain.summary

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.domain.time.InstantRange
import io.github.smellouk.littlebloom.core.domain.time.dateRange
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Instant

/*
 * Summary observers. Running sessions are evaluated at the time of each emission; pass `ticks`
 * (e.g. a once-per-minute flow, replaying or not) to keep them current. `ticks` is collected exactly
 * once: every tick re-resolves the time zone (and "today"), re-subscribes the range queries and
 * recomputes, so time-zone changes and midnight are picked up on the next tick.
 *
 * Summaries are per baby: every observer takes the baby id and only reads that baby's records.
 */

private class Records(
    val feedings: List<Feeding>,
    val diapers: List<Diaper>,
    val sleeps: List<Sleep>,
    val measurements: List<Measurement>,
    val now: Instant,
)

/** A range to load plus how to turn the loaded records into a result. */
private class Query<T>(
    val range: InstantRange,
    val compute: (Records) -> T,
)

private class RecordSources(
    private val feedings: FeedingRepository,
    private val diapers: DiaperRepository,
    private val sleeps: SleepRepository,
    private val measurements: MeasurementRepository,
    private val clock: Clock,
) {
    fun <T> observe(
        babyId: RecordId,
        ticks: Flow<Any?>,
        query: () -> Query<T>,
    ): Flow<T> =
        ticks
            .onStart { emit(Unit) }
            .map { query() }
            .flatMapLatest { q ->
                combine(
                    feedings.observeBetween(babyId, q.range.start, q.range.endExclusive),
                    diapers.observeBetween(babyId, q.range.start, q.range.endExclusive),
                    sleeps.observeBetween(babyId, q.range.start, q.range.endExclusive),
                    measurements.observeAll(babyId),
                ) { f, d, s, m -> q.compute(Records(f, d, s, m, clock.now())) }
            }.distinctUntilChanged()
}

/** Observes [DailySummary] values by combining the repositories. */
public class ObserveDailySummary(
    feedings: FeedingRepository,
    diapers: DiaperRepository,
    sleeps: SleepRepository,
    measurements: MeasurementRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    private val sources = RecordSources(feedings, diapers, sleeps, measurements, clock)

    public operator fun invoke(
        babyId: RecordId,
        date: LocalDate,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<DailySummary> = sources.observe(babyId, ticks) { dailyQuery(date) }

    /** [babyId]'s summary of today; switches to the new day on the first tick after midnight. */
    public fun today(
        babyId: RecordId,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<DailySummary> = sources.observe(babyId, ticks) { dailyQuery(clock.today(timeZoneProvider)) }

    private fun dailyQuery(date: LocalDate): Query<DailySummary> {
        val timeZone = timeZoneProvider.current()
        return Query(dateRange(date, date, timeZone)) { r ->
            DailySummary.compute(date, timeZone, r.now, r.feedings, r.diapers, r.sleeps, r.measurements)
        }
    }
}

/** Observes the 7 days ending with a given date. */
public class ObserveWeeklyOverview(
    feedings: FeedingRepository,
    diapers: DiaperRepository,
    sleeps: SleepRepository,
    measurements: MeasurementRepository,
    clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    private val sources = RecordSources(feedings, diapers, sleeps, measurements, clock)

    public operator fun invoke(
        babyId: RecordId,
        endDate: LocalDate,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<WeeklyOverview> {
        val startDate = endDate.minus(DAYS - 1, DateTimeUnit.DAY)
        return sources.observe(babyId, ticks) {
            val timeZone = timeZoneProvider.current()
            Query(dateRange(startDate, endDate, timeZone)) { r ->
                WeeklyOverview(
                    endDate = endDate,
                    days =
                        (0 until DAYS).map { offset ->
                            val date = startDate.plus(offset, DateTimeUnit.DAY)
                            DailySummary.compute(date, timeZone, r.now, r.feedings, r.diapers, r.sleeps, r.measurements)
                        },
                )
            }
        }
    }

    private companion object {
        const val DAYS = 7
    }
}
