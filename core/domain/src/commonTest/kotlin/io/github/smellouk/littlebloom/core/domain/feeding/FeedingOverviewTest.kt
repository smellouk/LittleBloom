package io.github.smellouk.littlebloom.core.domain.feeding

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.MilkType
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FeedingOverviewTest {
    private val berlin = TimeZone.of("Europe/Berlin")
    private val today = LocalDate(2026, 1, 15)

    private fun at(
        day: Int,
        hour: Int,
        minute: Int = 0,
        month: Int = 1,
    ): Instant = LocalDateTime(2026, month, day, hour, minute).toInstant(berlin)

    private fun breast(
        start: Instant,
        duration: Duration = 20.minutes,
    ): Feeding =
        aFeeding(
            id = RecordId("f$start"),
            startedAt = start,
            leftDuration = duration,
            rightDuration = Duration.ZERO,
            endedAt = start + duration,
        )

    private fun bottle(
        start: Instant,
        amount: Double = 90.0,
        milk: MilkType? = MilkType.FORMULA,
        unit: BottleUnit = BottleUnit.ML,
    ): Feeding = breast(start, Duration.ZERO).copy(bottle = Bottle(amount, unit, milk))

    private fun compute(
        vararg feedings: Feeding,
        now: Instant = at(15, 11),
    ) = FeedingOverview.compute(today, berlin, now, feedings.toList())

    @Test
    fun compute_noFeeds_hasSevenEmptyDaysAndNoGaps() {
        val overview = compute()

        assertThat(overview.days.map { it.date.day }).containsExactly(9, 10, 11, 12, 13, 14, 15)
        assertThat(overview.count).isEqualTo(0)
        assertThat(overview.typicalGap).isNull()
        assertThat(overview.longestGap).isNull()
        assertThat(overview.averageBreastDuration).isNull()
        assertThat(overview.previousCount).isNull()
    }

    @Test
    fun compute_mixedFeeds_keepsBreastTimeAndBottleVolumeApart() {
        val overview =
            compute(
                breast(at(15, 6), 20.minutes),
                breast(at(15, 9), 10.minutes),
                bottle(at(15, 8), 90.0),
                bottle(at(14, 23, 59), 60.0),
            )

        assertThat(overview.days.last())
            .isEqualTo(FeedingOverviewDay(today, 2, 30.minutes, 1, 90.0))
        assertThat(overview.days[5]).isEqualTo(FeedingOverviewDay(LocalDate(2026, 1, 14), 0, Duration.ZERO, 1, 60.0))
        assertThat(overview.averageBreastDuration).isEqualTo(15.minutes)
        assertThat(overview.bottleMl).isEqualTo(150.0)
    }

    @Test
    fun compute_gaps_useMedianAndCountTheFeedBeforeTheWeek() {
        val overview =
            compute(
                breast(at(8, 23)),
                breast(at(9, 1)),
                bottle(at(9, 4)),
                breast(at(9, 14)),
            )

        // 2 h, 3 h and 10 h: one long gap doesn't move the median.
        assertThat(overview.typicalGap).isEqualTo(3.hours)
        assertThat(overview.longestGap).isEqualTo(10.hours)
        assertThat(overview.count).isEqualTo(3)
    }

    @Test
    fun compute_evenNumberOfGaps_medianIsTheMiddleOfTheTwo() {
        assertThat(compute(breast(at(15, 1)), breast(at(15, 3)), breast(at(15, 7))).typicalGap).isEqualTo(3.hours)
    }

    @Test
    fun compute_dayAndNight_splitAtSixAndTwentyTwo() {
        val overview =
            compute(breast(at(14, 5, 59)), breast(at(14, 6)), breast(at(14, 21, 59)), breast(at(14, 22)))

        assertThat(overview.daytimeCount).isEqualTo(2)
        assertThat(overview.nighttimeCount).isEqualTo(2)
    }

    @Test
    fun compute_milk_isGroupedByTypeWithUnrecordedLast() {
        val overview =
            compute(
                bottle(at(14, 8), 60.0, milk = null),
                bottle(at(14, 10), 90.0),
                bottle(at(14, 12), 80.0),
            )

        assertThat(overview.milk)
            .containsExactly(MilkTotal(MilkType.FORMULA, 2, 170.0), MilkTotal(null, 1, 60.0))
    }

    @Test
    fun compute_previousWeek_stopsAtTheSameTimeOfDay() {
        val overview = compute(breast(at(2, 8)), breast(at(8, 10)), breast(at(8, 12)), breast(at(15, 10)))

        assertThat(overview.previousCount).isEqualTo(2)
    }

    @Test
    fun compute_previousWeekStartedPartWay_isNotCompared() {
        assertThat(compute(breast(at(5, 8)), breast(at(15, 10))).previousCount).isNull()
    }

    @Test
    fun compute_clockChange_keepsLocalDays() {
        // Clocks go forward on 29 March 2026 in Berlin.
        val now = at(30, 12, month = 3)
        val overview =
            FeedingOverview.compute(
                LocalDate(2026, 3, 30),
                berlin,
                now,
                listOf(
                    breast(at(29, 0, 30, month = 3)),
                    breast(at(29, 23, 30, month = 3)),
                    breast(at(30, 0, month = 3)),
                ),
            )

        assertThat(overview.days.takeLast(2).map { it.count }).containsExactly(2, 1)
        assertThat(overview.longestGap).isEqualTo(22.hours)
    }

    @Test
    fun observe_midnightTick_movesTheWeek() =
        runTest {
            val repository = FakeFeedingRepository()
            repository.setAll(listOf(breast(at(9, 8))))
            val clock = TestClock(at(15, 23, 59))
            val observe = ObserveFeedingOverview(repository, clock, TestTimeZoneProvider(berlin))

            assertThat(observe(FixtureBabyId).first().count).isEqualTo(1)
            clock.advanceBy(2.minutes)
            assertThat(observe(FixtureBabyId).first().count).isEqualTo(0)
        }
}
