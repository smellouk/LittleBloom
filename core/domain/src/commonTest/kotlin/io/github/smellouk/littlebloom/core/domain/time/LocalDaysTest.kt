package io.github.smellouk.littlebloom.core.domain.time

import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class LocalDaysTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun berlin(iso: String): Instant = LocalDateTime.parse(iso).toInstant(berlin)

    @Test
    fun dayRange_regularDay_twentyFourHoursFromMidnight() {
        val range = LocalDate(2026, 5, 10).dayRange(berlin)

        assertEquals(Instant.parse("2026-05-09T22:00:00Z"), range.start)
        assertEquals(24.hours, range.duration)
    }

    @Test
    fun dayRange_springForward_twentyThreeHours() {
        assertEquals(23.hours, LocalDate(2026, 3, 29).dayRange(berlin).duration)
    }

    @Test
    fun dayRange_fallBack_twentyFiveHours() {
        assertEquals(25.hours, LocalDate(2026, 10, 25).dayRange(berlin).duration)
    }

    @Test
    fun dayRange_isHalfOpen() {
        val range = LocalDate(2026, 5, 10).dayRange(berlin)

        assertTrue(range.start in range)
        assertFalse(range.endExclusive in range)
    }

    @Test
    fun dateRange_inclusiveDates_coversAllDays() {
        val range = dateRange(LocalDate(2026, 5, 1), LocalDate(2026, 5, 7), berlin)

        assertEquals((7 * 24).hours, range.duration)
    }

    @Test
    fun today_followsTimeZone() {
        val clock = TestClock(Instant.parse("2026-05-10T23:30:00Z"))

        assertEquals(LocalDate(2026, 5, 11), clock.today(berlin))
        assertEquals(LocalDate(2026, 5, 10), clock.today(TestTimeZoneProvider(TimeZone.UTC)))
    }

    @Test
    fun atTimeIn_gap_shiftedForward() {
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), LocalDate(2026, 3, 29).atTimeIn(LocalTime(2, 30), berlin))
    }

    @Test
    fun atTimeIn_overlap_firstOccurrence() {
        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), LocalDate(2026, 10, 25).atTimeIn(LocalTime(2, 30), berlin))
    }

    @Test
    fun splitByLocalDay_acrossMidnight_splitsByOverlap() {
        val slices = splitByLocalDay(berlin("2026-05-10T23:10"), berlin("2026-05-11T02:00"), berlin)

        assertEquals(
            listOf(DaySlice(LocalDate(2026, 5, 10), 50.minutes), DaySlice(LocalDate(2026, 5, 11), 2.hours)),
            slices,
        )
    }

    @Test
    fun splitByLocalDay_endsExactlyAtMidnight_singleDay() {
        val slices = splitByLocalDay(berlin("2026-05-10T22:00"), berlin("2026-05-11T00:00"), berlin)

        assertEquals(listOf(DaySlice(LocalDate(2026, 5, 10), 2.hours)), slices)
    }

    @Test
    fun splitByLocalDay_multipleDaysWithDst_realElapsedTime() {
        val slices = splitByLocalDay(berlin("2026-03-28T12:00"), berlin("2026-03-30T12:00"), berlin)

        assertEquals(listOf(12.hours, 23.hours, 12.hours), slices.map { it.duration })
    }

    @Test
    fun splitByLocalDay_emptyOrNegative_empty() {
        val at = berlin("2026-05-10T10:00")

        assertEquals(emptyList(), splitByLocalDay(at, at, berlin))
        assertEquals(emptyList(), splitByLocalDay(at, at - 1.hours, berlin))
    }

    @Test
    fun overlap_disjoint_zero() {
        val range = LocalDate(2026, 5, 10).dayRange(berlin)

        assertEquals(Duration.ZERO, range.overlap(berlin("2026-05-11T01:00"), berlin("2026-05-11T02:00")))
    }
}
