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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Instant

/*
 * Summary observers. Running sessions are evaluated at the time of each emission; pass `ticks`
 * (e.g. a once-per-minute flow) to keep them current. Ticks also re-check the time zone: when it
 * changes, the day ranges and repository queries are rebuilt.
 */

private class Records(
    val feedings: List<Feeding>,
    val diapers: List<Diaper>,
    val sleeps: List<Sleep>,
    val measurements: List<Measurement>,
    val now: Instant,
)

/** Seeds [ticks] so the first value doesn't wait for a tick (ticks may be non-replaying). */
private fun Flow<Any?>.seeded(): Flow<Any?> = onStart { emit(Unit) }

private fun <T> observeRecords(
    ticks: Flow<Any?>,
    timeZoneProvider: TimeZoneProvider,
    rangeIn: (TimeZone) -> InstantRange,
    feedings: FeedingRepository,
    diapers: DiaperRepository,
    sleeps: SleepRepository,
    measurements: MeasurementRepository,
    clock: Clock,
    compute: (TimeZone, Records) -> T,
): Flow<T> =
    ticks
        .seeded()
        .map { timeZoneProvider.current() }
        .distinctUntilChanged()
        .flatMapLatest { timeZone ->
            val range = rangeIn(timeZone)
            combine(
                feedings.observeBetween(range.start, range.endExclusive),
                diapers.observeBetween(range.start, range.endExclusive),
                sleeps.observeBetween(range.start, range.endExclusive),
                measurements.observeAll(),
                ticks.seeded(),
            ) { f, d, s, m, _ -> compute(timeZone, Records(f, d, s, m, clock.now())) }
        }.distinctUntilChanged()

/** Observes [DailySummary] values by combining the repositories. */
public class ObserveDailySummary(
    private val feedings: FeedingRepository,
    private val diapers: DiaperRepository,
    private val sleeps: SleepRepository,
    private val measurements: MeasurementRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    public operator fun invoke(
        date: LocalDate,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<DailySummary> =
        observeRecords(
            ticks = ticks,
            timeZoneProvider = timeZoneProvider,
            rangeIn = { dateRange(date, date, it) },
            feedings = feedings,
            diapers = diapers,
            sleeps = sleeps,
            measurements = measurements,
            clock = clock,
        ) { timeZone, r ->
            DailySummary.compute(
                date,
                timeZone,
                r.now,
                r.feedings,
                r.diapers,
                r.sleeps,
                r.measurements,
            )
        }

    /** Today's summary; switches to the new day on the first tick after midnight. */
    public fun today(ticks: Flow<Any?> = emptyFlow()): Flow<DailySummary> =
        ticks
            .seeded()
            .map { clock.today(timeZoneProvider) }
            .distinctUntilChanged()
            .flatMapLatest { invoke(it, ticks) }
}

/** Observes the 7 days ending with a given date. */
public class ObserveWeeklyOverview(
    private val feedings: FeedingRepository,
    private val diapers: DiaperRepository,
    private val sleeps: SleepRepository,
    private val measurements: MeasurementRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    public operator fun invoke(
        endDate: LocalDate,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<WeeklyOverview> {
        val startDate = endDate.minus(DAYS - 1, DateTimeUnit.DAY)
        return observeRecords(
            ticks = ticks,
            timeZoneProvider = timeZoneProvider,
            rangeIn = { dateRange(startDate, endDate, it) },
            feedings = feedings,
            diapers = diapers,
            sleeps = sleeps,
            measurements = measurements,
            clock = clock,
        ) { timeZone, r ->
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

    private companion object {
        const val DAYS = 7
    }
}
