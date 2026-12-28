package io.github.smellouk.littlebloom.core.domain.summary

import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
import io.github.smellouk.littlebloom.core.domain.time.dayRange
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Duration
import kotlin.time.Instant

/** Feeding statistics over a set of sessions (running sessions count with their elapsed time). */
public data class FeedingStats(
    val count: Int,
    val totalDuration: Duration,
    /** Null when there are no sessions. */
    val averageDuration: Duration?,
    /** Start of the most recent session. */
    val lastFeedingAt: Instant?,
    val bottleMl: Double = 0.0,
) {
    public companion object {
        public val Empty: FeedingStats = FeedingStats(0, Duration.ZERO, null, null)

        public fun of(
            feedings: List<Feeding>,
            now: Instant,
        ): FeedingStats {
            if (feedings.isEmpty()) return Empty
            val total = feedings.fold(Duration.ZERO) { acc, f -> acc + f.recordedDuration(now) }
            return FeedingStats(
                count = feedings.size,
                totalDuration = total,
                averageDuration = feedings.count { it.bottle == null }.takeIf { it > 0 }?.let { total / it },
                bottleMl = feedings.sumOf { it.bottle?.milliliters ?: 0.0 },
                lastFeedingAt = feedings.maxOf { it.startedAt },
            )
        }
    }
}

/** Everything recorded on one local day. Counts only; no judgement about the values. */
public data class DailySummary(
    val date: LocalDate,
    val feedingCount: Int,
    val totalFeedingDuration: Duration,
    val averageFeedingDuration: Duration?,
    val lastFeedingAt: Instant?,
    /** Start-to-start intervals between consecutive sessions of the day, oldest first. */
    val feedingIntervals: List<Duration>,
    val diaperCount: Int,
    /** WET and BOTH. */
    val wetCount: Int,
    /** DIRTY and BOTH. */
    val dirtyCount: Int,
    /** Sleep overlapping the day, clipped to the day; a running session counts until now. */
    val sleepDuration: Duration,
    /** Latest measurement with a weight taken before the end of the day. */
    val latestWeight: Measurement?,
    val bottleMl: Double = 0.0,
) {
    public companion object {
        /**
         * Computes the summary for [date] in [timeZone]. Inputs may contain records outside the day;
         * feedings belong to the day they started on, diapers to the day they happened on.
         */
        public fun compute(
            date: LocalDate,
            timeZone: TimeZone,
            now: Instant,
            feedings: List<Feeding>,
            diapers: List<Diaper>,
            sleeps: List<Sleep>,
            measurements: List<Measurement>,
        ): DailySummary {
            val day = date.dayRange(timeZone)
            val dayFeedings = feedings.filter { it.startedAt in day }.sortedBy { it.startedAt }
            val stats = FeedingStats.of(dayFeedings, now)
            val dayDiapers = diapers.filter { it.at in day }
            val sleep =
                sleeps.fold(Duration.ZERO) { acc, s ->
                    s.recordedIntervals(now).fold(acc) { total, (start, end) -> total + day.overlap(start, end) }
                }
            return DailySummary(
                date = date,
                feedingCount = stats.count,
                bottleMl = stats.bottleMl,
                totalFeedingDuration = stats.totalDuration,
                averageFeedingDuration = stats.averageDuration,
                lastFeedingAt = stats.lastFeedingAt,
                feedingIntervals = dayFeedings.zipWithNext { a, b -> b.startedAt - a.startedAt },
                diaperCount = dayDiapers.size,
                wetCount = dayDiapers.count { it.kind.isWet },
                dirtyCount = dayDiapers.count { it.kind.isDirty },
                sleepDuration = sleep,
                latestWeight =
                    measurements
                        .filter { it.weightGrams != null && it.at < day.endExclusive }
                        .maxByOrNull { it.at },
            )
        }
    }
}

/** Seven consecutive days ending with [endDate], oldest first. */
public data class WeeklyOverview(
    val endDate: LocalDate,
    val days: List<DailySummary>,
) {
    public val totalSleep: Duration get() = days.fold(Duration.ZERO) { acc, d -> acc + d.sleepDuration }
    public val totalFeedings: Int get() = days.sumOf { it.feedingCount }
}
