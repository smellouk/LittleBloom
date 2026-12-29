package io.github.smellouk.littlebloom.core.domain.feeding

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.domain.time.dateRange
import io.github.smellouk.littlebloom.core.domain.time.dayRange
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.flow.Flow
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
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** Feeds that started on one local day. Breastfeeding time and bottle volume are never combined. */
public data class FeedingOverviewDay(
    val date: LocalDate,
    val breastCount: Int = 0,
    val breastDuration: Duration = Duration.ZERO,
    val bottleCount: Int = 0,
    val bottleMl: Double = 0.0,
) {
    public val count: Int get() = breastCount + bottleCount
}

/** Bottles of one milk type; [milk] is null when the type wasn't recorded. */
public data class MilkTotal(
    val milk: MilkType?,
    val count: Int,
    val milliliters: Double,
)

/** Seven days of breastfeeds and bottles as plain facts; no judgement about the values. */
public data class FeedingOverview(
    /** Oldest first; the last one is today. */
    val days: List<FeedingOverviewDay>,
    val milk: List<MilkTotal>,
    /** Median start-to-start time between consecutive feeds, null with fewer than two feeds. */
    val typicalGap: Duration?,
    val longestGap: Duration?,
    /** Feeds that started from [DAY_START_HOUR] up to [NIGHT_START_HOUR]. */
    val daytimeCount: Int,
    val nighttimeCount: Int,
    /**
     * Feeds in the same period one week earlier, up to the same time of day, so an unfinished today
     * is compared fairly. Null unless that period was recorded from its first day.
     */
    val previousCount: Int?,
) {
    val breastCount: Int get() = days.sumOf { it.breastCount }
    val breastDuration: Duration get() = days.fold(Duration.ZERO) { acc, day -> acc + day.breastDuration }
    val averageBreastDuration: Duration? get() = breastCount.takeIf { it > 0 }?.let { breastDuration / it }
    val bottleCount: Int get() = days.sumOf { it.bottleCount }
    val bottleMl: Double get() = days.sumOf { it.bottleMl }
    val count: Int get() = breastCount + bottleCount

    public companion object {
        public const val DAYS: Int = 7
        public const val DAY_START_HOUR: Int = 6
        public const val NIGHT_START_HOUR: Int = 22

        /** [feedings] should cover the shown week and the one before it. */
        public fun compute(
            today: LocalDate,
            timeZone: TimeZone,
            now: Instant,
            feedings: List<Feeding>,
        ): FeedingOverview {
            val firstDay = today.minus(DAYS - 1, DateTimeUnit.DAY)
            val week = dateRange(firstDay, today, timeZone)
            val chronological = feedings.sortedBy { it.startedAt }
            val shown = chronological.filter { it.startedAt in week }
            // The feed before the week still counts as the start of the first gap.
            val gaps =
                chronological
                    .zipWithNext { a, b -> b.startedAt to b.startedAt - a.startedAt }
                    .filter { (startedAt, _) -> startedAt in week }
                    .map { (_, gap) -> gap }
                    .sorted()
            val daytime =
                shown.count {
                    it.startedAt.toLocalDateTime(timeZone).hour in DAY_START_HOUR until NIGHT_START_HOUR
                }
            return FeedingOverview(
                days = (0 until DAYS).map { day(firstDay.plus(it, DateTimeUnit.DAY), timeZone, now, shown) },
                milk = milkTotals(shown),
                typicalGap = gaps.median(),
                longestGap = gaps.lastOrNull(),
                daytimeCount = daytime,
                nighttimeCount = shown.size - daytime,
                previousCount = previousCount(firstDay, timeZone, now, chronological),
            )
        }

        private fun day(
            date: LocalDate,
            timeZone: TimeZone,
            now: Instant,
            feedings: List<Feeding>,
        ): FeedingOverviewDay {
            val range = date.dayRange(timeZone)
            val (bottles, breastfeeds) = feedings.filter { it.startedAt in range }.partition { it.bottle != null }
            return FeedingOverviewDay(
                date = date,
                breastCount = breastfeeds.size,
                breastDuration = breastfeeds.fold(Duration.ZERO) { acc, f -> acc + f.recordedDuration(now) },
                bottleCount = bottles.size,
                bottleMl = bottles.sumOf { it.bottle?.milliliters ?: 0.0 },
            )
        }

        private fun milkTotals(feedings: List<Feeding>): List<MilkTotal> {
            val byType = feedings.mapNotNull { it.bottle }.groupBy { it.milk }
            return (MilkType.entries + null).mapNotNull { milk ->
                byType[milk]?.let { bottles -> MilkTotal(milk, bottles.size, bottles.sumOf { it.milliliters }) }
            }
        }

        private fun previousCount(
            firstDay: LocalDate,
            timeZone: TimeZone,
            now: Instant,
            feedings: List<Feeding>,
        ): Int? {
            val start = firstDay.minus(DAYS, DateTimeUnit.DAY).dayRange(timeZone)
            if (feedings.none { it.startedAt in start }) return null
            val local = now.toLocalDateTime(timeZone)
            val end = local.date.minus(DAYS, DateTimeUnit.DAY).atTimeIn(local.time, timeZone)
            return feedings.count { it.startedAt >= start.start && it.startedAt <= end }
        }

        private fun List<Duration>.median(): Duration? =
            when {
                isEmpty() -> null
                size % 2 == 1 -> this[size / 2]
                else -> (this[size / 2 - 1] + this[size / 2]) / 2
            }
    }
}

/** Observes the [FeedingOverview] ending today; `ticks` picks up midnight and time-zone changes. */
public class ObserveFeedingOverview(
    private val repository: FeedingRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    public operator fun invoke(
        babyId: RecordId,
        ticks: Flow<Any?> = emptyFlow(),
    ): Flow<FeedingOverview> =
        ticks
            .onStart { emit(Unit) }
            .map { timeZoneProvider.current() }
            .flatMapLatest { timeZone ->
                val today = clock.today(timeZone)
                val from = today.minus(2 * FeedingOverview.DAYS - 1, DateTimeUnit.DAY)
                val range = dateRange(from, today, timeZone)
                repository.observeBetween(babyId, range.start, range.endExclusive).map {
                    FeedingOverview.compute(today, timeZone, clock.now(), it)
                }
            }.distinctUntilChanged()
}
