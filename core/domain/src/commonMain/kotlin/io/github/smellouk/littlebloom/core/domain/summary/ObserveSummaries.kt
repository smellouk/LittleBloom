package io.github.smellouk.littlebloom.core.domain.summary

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.domain.time.dateRange
import io.github.smellouk.littlebloom.core.domain.time.today
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Clock

/**
 * Observes [DailySummary] values by combining the repositories. Running sessions are evaluated at the
 * time of each emission; pass [ticks] (e.g. a once-per-minute flow) to keep them current.
 */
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
        ticks: Flow<Any?> = flowOf(Unit),
    ): Flow<DailySummary> {
        val timeZone = timeZoneProvider.current()
        val range = dateRange(date, date, timeZone)
        return combine(
            feedings.observeBetween(range.start, range.endExclusive),
            diapers.observeBetween(range.start, range.endExclusive),
            sleeps.observeBetween(range.start, range.endExclusive),
            measurements.observeAll(),
            ticks,
        ) { f, d, s, m, _ ->
            DailySummary.compute(date, timeZone, clock.now(), f, d, s, m)
        }
    }

    /** Today's summary; switches to the new day after midnight on the next tick. */
    public fun today(ticks: Flow<Any?> = flowOf(Unit)): Flow<DailySummary> =
        ticks
            .map { clock.today(timeZoneProvider) }
            .onStart { emit(clock.today(timeZoneProvider)) }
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
        ticks: Flow<Any?> = flowOf(Unit),
    ): Flow<WeeklyOverview> {
        val timeZone = timeZoneProvider.current()
        val startDate = endDate.minus(DAYS - 1, DateTimeUnit.DAY)
        val range = dateRange(startDate, endDate, timeZone)
        return combine(
            feedings.observeBetween(range.start, range.endExclusive),
            diapers.observeBetween(range.start, range.endExclusive),
            sleeps.observeBetween(range.start, range.endExclusive),
            measurements.observeAll(),
            ticks,
        ) { f, d, s, m, _ ->
            val now = clock.now()
            WeeklyOverview(
                endDate = endDate,
                days =
                    (0 until DAYS).map { offset ->
                        DailySummary.compute(startDate.plus(offset, DateTimeUnit.DAY), timeZone, now, f, d, s, m)
                    },
            )
        }
    }

    private companion object {
        const val DAYS = 7
    }
}
