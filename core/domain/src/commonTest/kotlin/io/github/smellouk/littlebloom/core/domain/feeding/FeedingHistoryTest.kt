package io.github.smellouk.littlebloom.core.domain.feeding

import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aFeeding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FeedingHistoryTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun berlin(iso: String): Instant = LocalDateTime.parse(iso).toInstant(berlin)

    private val now = berlin("2026-05-11T09:00")
    private val f1 = aFeeding(startedAt = berlin("2026-05-09T21:00"), leftDuration = 10.minutes)
    private val f2 = aFeeding(startedAt = berlin("2026-05-10T00:30"), leftDuration = 15.minutes)
    private val f3 =
        aFeeding(startedAt = berlin("2026-05-10T23:30"), leftDuration = 20.minutes, activeSide = BreastSide.LEFT)
    private val f4 =
        aFeeding(startedAt = berlin("2026-05-11T02:00"), rightDuration = 5.minutes, activeSide = BreastSide.RIGHT)
    private val all = listOf(f3, f1, f4, f2)

    @Test
    fun build_groupsByStartDayNewestFirst() {
        val history = FeedingHistory.build(all, berlin, now)

        assertEquals(
            listOf(LocalDate(2026, 5, 11), LocalDate(2026, 5, 10), LocalDate(2026, 5, 9)),
            history.days.map {
                it.date
            },
        )
        assertEquals(listOf(f3, f2), history.days[1].entries.map { it.feeding })
        assertEquals(2, history.days[1].count)
        assertEquals(35.minutes, history.days[1].totalDuration)
    }

    @Test
    fun build_sinceStartToStartAcrossMidnight() {
        val history = FeedingHistory.build(all, berlin, now)
        val entries = history.days.flatMap { it.entries }.associate { it.feeding.id to it.sincePrevious }

        assertNull(entries[f1.id])
        assertEquals(3.hours + 30.minutes, entries[f2.id])
        assertEquals(23.hours, entries[f3.id])
        assertEquals(2.hours + 30.minutes, entries[f4.id])
    }

    @Test
    fun build_dateRangeFilter_keepsIntervalToSessionOutsideRange() {
        val history = FeedingHistory.build(all, berlin, now, from = LocalDate(2026, 5, 10), to = LocalDate(2026, 5, 10))

        assertEquals(listOf(LocalDate(2026, 5, 10)), history.days.map { it.date })
        assertEquals(
            3.hours + 30.minutes,
            history.days
                .single()
                .entries
                .last()
                .sincePrevious,
        )
        assertEquals(2, history.stats.count)
        assertEquals(35.minutes, history.stats.totalDuration)
        assertEquals(f3.startedAt, history.stats.lastFeedingAt)
    }

    @Test
    fun build_openEndedRange_filtersOneSide() {
        val history = FeedingHistory.build(all, berlin, now, from = LocalDate(2026, 5, 11))

        assertEquals(listOf(f4), history.days.flatMap { day -> day.entries.map { it.feeding } })
    }

    @Test
    fun build_suggestedSide_fromLatestFinishedRegardlessOfFilter() {
        val history = FeedingHistory.build(all, berlin, now, to = LocalDate(2026, 5, 9))

        assertEquals(BreastSide.LEFT, history.suggestedNextSide)
    }

    @Test
    fun build_bottleAfterBreastfeed_keepsSuggestedSide() {
        val bottle =
            Feeding(RecordId("bottle"), FixtureBabyId, now, endedAt = now, bottle = Bottle(90.0, BottleUnit.ML))
        val history = FeedingHistory.build(all + bottle, berlin, now)
        assertEquals(BreastSide.LEFT, history.suggestedNextSide)
        assertEquals(
            bottle,
            history.days
                .first()
                .entries
                .first()
                .feeding,
        )
        assertEquals(now, history.stats.lastFeedingAt)
    }

    @Test
    fun build_empty_noDays() {
        val history = FeedingHistory.build(emptyList(), berlin, now)

        assertTrue(history.days.isEmpty())
        assertEquals(0, history.stats.count)
        assertNull(history.suggestedNextSide)
    }

    @Test
    fun observeFeedingHistory_emitsOnChange() =
        runTest {
            val repo = FakeFeedingRepository(all)
            val observe = ObserveFeedingHistory(repo, TestClock(now), TestTimeZoneProvider(berlin))

            assertEquals(4, observe(FixtureBabyId).first().stats.count)
            repo.delete(f4.id)
            assertEquals(3, observe(FixtureBabyId).first().stats.count)
        }
}
