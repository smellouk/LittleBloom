package io.github.smellouk.littlebloom.core.domain.time

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** A half-open time range `[start, endExclusive)`. */
public data class InstantRange(
    val start: Instant,
    val endExclusive: Instant,
) {
    init {
        require(endExclusive >= start) { "endExclusive must not be before start" }
    }

    public val duration: Duration get() = endExclusive - start

    public operator fun contains(instant: Instant): Boolean = instant >= start && instant < endExclusive

    /** Length of the overlap between this range and `[from, to)`; zero if they don't overlap. */
    public fun overlap(
        from: Instant,
        to: Instant,
    ): Duration {
        val lower = maxOf(start, from)
        val upper = minOf(endExclusive, to)
        return (upper - lower).coerceAtLeast(Duration.ZERO)
    }
}

/**
 * The local day [this] in [timeZone] as `[start of day, start of next day)`. DST-safe: the range is
 * 23 h or 25 h long on transition days and starts at the first valid instant of the day.
 */
public fun LocalDate.dayRange(timeZone: TimeZone): InstantRange =
    InstantRange(
        start = atStartOfDayIn(timeZone),
        endExclusive = plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone),
    )

/**
 * `[start of from, start of the day after to)` for the inclusive local date range [from]..[to].
 */
public fun dateRange(
    from: LocalDate,
    to: LocalDate,
    timeZone: TimeZone,
): InstantRange {
    require(to >= from) { "to must not be before from" }
    return InstantRange(from.dayRange(timeZone).start, to.dayRange(timeZone).endExclusive)
}

/**
 * The instant at which the wall clock in [timeZone] shows [time] on [this] date. A non-existent local
 * time (DST gap) is shifted forward by the length of the gap; an ambiguous one (DST overlap)
 * resolves to the first occurrence.
 */
public fun LocalDate.atTimeIn(
    time: LocalTime,
    timeZone: TimeZone,
): Instant = atTime(time).toInstant(timeZone)

/** The local date of this instant in [timeZone]. */
public fun Instant.localDate(timeZone: TimeZone): LocalDate = toLocalDateTime(timeZone).date

/** "Today" in [timeZone] according to this clock. */
public fun Clock.today(timeZone: TimeZone): LocalDate = now().localDate(timeZone)

/** "Today" in the provider's current time zone according to this clock. */
public fun Clock.today(timeZoneProvider: TimeZoneProvider): LocalDate = today(timeZoneProvider.current())

/** The part of a session that falls on one local day. */
public data class DaySlice(
    val date: LocalDate,
    val duration: Duration,
)

/**
 * Splits `[start, end)` into the local days of [timeZone] it overlaps, oldest first. A session from
 * 23:10 to 02:00 yields 50 min on the first day and 2 h on the second. Durations are real elapsed
 * time, so 23 h / 25 h DST days are handled naturally. Returns an empty list when `end <= start`.
 */
public fun splitByLocalDay(
    start: Instant,
    end: Instant,
    timeZone: TimeZone,
): List<DaySlice> {
    if (end <= start) return emptyList()
    val result = mutableListOf<DaySlice>()
    var date = start.localDate(timeZone)
    while (true) {
        val range = date.dayRange(timeZone)
        if (range.start >= end) break
        val overlap = range.overlap(start, end)
        if (overlap > Duration.ZERO) result += DaySlice(date, overlap)
        date = date.plus(1, DateTimeUnit.DAY)
    }
    return result
}
