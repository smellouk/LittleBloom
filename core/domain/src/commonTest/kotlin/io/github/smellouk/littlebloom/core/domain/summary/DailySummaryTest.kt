package io.github.smellouk.littlebloom.core.domain.summary

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.testing.FakeDiaperRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aDiaper
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aMeasurement
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.core.testing.aSleep
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DailySummaryTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun berlin(iso: String): Instant = LocalDateTime.parse(iso).toInstant(berlin)

    private val day = LocalDate(2026, 5, 10)
    private val now = berlin("2026-05-11T09:00")

    private val feedings =
        listOf(
            aFeeding(startedAt = berlin("2026-05-09T23:50"), leftDuration = 20.minutes),
            aFeeding(startedAt = berlin("2026-05-10T02:00"), leftDuration = 10.minutes),
            aFeeding(startedAt = berlin("2026-05-10T05:00"), leftDuration = 10.minutes, rightDuration = 5.minutes),
            aFeeding(startedAt = berlin("2026-05-10T08:30"), leftDuration = Duration.ZERO, rightDuration = 15.minutes),
            aFeeding(startedAt = berlin("2026-05-11T00:00"), leftDuration = 10.minutes),
        )
    private val diapers =
        listOf(
            aDiaper(at = berlin("2026-05-10T01:00"), kind = DiaperKind.WET),
            aDiaper(at = berlin("2026-05-10T03:00"), kind = DiaperKind.DIRTY),
            aDiaper(at = berlin("2026-05-10T23:59"), kind = DiaperKind.BOTH),
            aDiaper(at = berlin("2026-05-11T00:00"), kind = DiaperKind.WET),
        )
    private val sleeps =
        listOf(
            aSleep(startedAt = berlin("2026-05-09T23:10"), endedAt = berlin("2026-05-10T02:00")),
            aSleep(startedAt = berlin("2026-05-10T13:00"), endedAt = berlin("2026-05-10T14:30")),
            aSleep(startedAt = berlin("2026-05-10T23:00"), endedAt = berlin("2026-05-11T01:00")),
        )
    private val measurements =
        listOf(
            aMeasurement(at = berlin("2026-05-09T10:00"), weightGrams = 4_100),
            aMeasurement(at = berlin("2026-05-10T10:00"), weightGrams = null, lengthMm = 540),
            aMeasurement(at = berlin("2026-05-11T08:00"), weightGrams = 4_300),
        )

    @Test
    fun mixedFeedings_combineVolume_andAverageTimedFeedsOnly() {
        val breast = feedings[1]
        val bottle =
            aFeeding(startedAt = now).copy(
                endedAt = now,
                leftDuration = Duration.ZERO,
                rightDuration = Duration.ZERO,
                bottle = Bottle(2.0, BottleUnit.US_FL_OZ),
            )
        val stats = FeedingStats.of(listOf(breast, bottle), now)
        assertEquals(2, stats.count)
        assertEquals(59.147059125, stats.bottleMl, 0.000001)
        assertEquals(breast.leftDuration + breast.rightDuration, stats.averageDuration)
        assertNull(FeedingStats.of(listOf(bottle), now).averageDuration)
    }

    @Test
    fun compute_fullDay_countsOnlyThatDay() {
        val summary = DailySummary.compute(day, berlin, now, feedings, diapers, sleeps, measurements)

        assertEquals(3, summary.feedingCount)
        assertEquals(40.minutes, summary.totalFeedingDuration)
        assertEquals(40.minutes / 3, summary.averageFeedingDuration)
        assertEquals(berlin("2026-05-10T08:30"), summary.lastFeedingAt)
        assertEquals(listOf(3.hours, 3.hours + 30.minutes), summary.feedingIntervals)
    }

    @Test
    fun compute_diapers_bothCountsAsWetAndDirty() {
        val summary = DailySummary.compute(day, berlin, now, feedings, diapers, sleeps, measurements)

        assertEquals(3, summary.diaperCount)
        assertEquals(2, summary.wetCount)
        assertEquals(2, summary.dirtyCount)
    }

    @Test
    fun compute_sleepAcrossMidnight_clippedToDay() {
        val summary = DailySummary.compute(day, berlin, now, feedings, diapers, sleeps, measurements)

        // 2 h (00:00–02:00) + 1 h 30 + 1 h (23:00–24:00)
        assertEquals(4.hours + 30.minutes, summary.sleepDuration)
        val nextDay = DailySummary.compute(LocalDate(2026, 5, 11), berlin, now, feedings, diapers, sleeps, measurements)
        assertEquals(1.hours, nextDay.sleepDuration)
        val previousDay =
            DailySummary.compute(
                LocalDate(2026, 5, 9),
                berlin,
                now,
                feedings,
                diapers,
                sleeps,
                measurements,
            )
        assertEquals(50.minutes, previousDay.sleepDuration)
    }

    @Test
    fun compute_latestWeight_notAfterDayEnd() {
        val summary = DailySummary.compute(day, berlin, now, feedings, diapers, sleeps, measurements)

        assertEquals(4_100, summary.latestWeight?.weightGrams)
    }

    @Test
    fun compute_runningSleepAndFeeding_countUntilNow() {
        val running = aSleep(startedAt = berlin("2026-05-10T22:00"), endedAt = null)
        val runningFeeding = aRunningFeeding(startedAt = berlin("2026-05-10T23:40"))
        val at = berlin("2026-05-10T23:50")

        val summary =
            DailySummary.compute(
                day,
                berlin,
                at,
                listOf(runningFeeding),
                emptyList(),
                listOf(running),
                emptyList(),
            )

        assertEquals(1.hours + 50.minutes, summary.sleepDuration)
        assertEquals(1, summary.feedingCount)
        assertEquals(10.minutes, summary.totalFeedingDuration)
    }

    @Test
    fun compute_empty_zeroesAndNulls() {
        val summary = DailySummary.compute(day, berlin, now, emptyList(), emptyList(), emptyList(), emptyList())

        assertEquals(0, summary.feedingCount)
        assertEquals(Duration.ZERO, summary.totalFeedingDuration)
        assertNull(summary.averageFeedingDuration)
        assertNull(summary.lastFeedingAt)
        assertEquals(emptyList(), summary.feedingIntervals)
        assertEquals(Duration.ZERO, summary.sleepDuration)
        assertNull(summary.latestWeight)
    }

    @Test
    fun compute_dstSpringForwardDay_isTwentyThreeHours() {
        val sleep = aSleep(startedAt = berlin("2026-03-28T20:00"), endedAt = berlin("2026-03-30T08:00"))

        val summary =
            DailySummary.compute(
                LocalDate(2026, 3, 29),
                berlin,
                now,
                emptyList(),
                emptyList(),
                listOf(sleep),
                emptyList(),
            )

        assertEquals(23.hours, summary.sleepDuration)
    }

    @Test
    fun compute_dstFallBackDay_isTwentyFiveHours() {
        val sleep = aSleep(startedAt = berlin("2026-10-24T20:00"), endedAt = berlin("2026-10-26T08:00"))

        val summary =
            DailySummary.compute(
                LocalDate(2026, 10, 25),
                berlin,
                now,
                emptyList(),
                emptyList(),
                listOf(sleep),
                emptyList(),
            )

        assertEquals(25.hours, summary.sleepDuration)
    }

    // --- observers ---

    private val clock = TestClock(now)
    private val zone = TestTimeZoneProvider(berlin)
    private val feedingRepo = FakeFeedingRepository(feedings)
    private val diaperRepo = FakeDiaperRepository(diapers)
    private val sleepRepo = FakeSleepRepository(sleeps)
    private val measurementRepo = FakeMeasurementRepository(measurements)

    @Test
    fun observeDailySummary_combinesRepositories_andUpdatesOnChange() =
        runTest {
            val observe = ObserveDailySummary(feedingRepo, diaperRepo, sleepRepo, measurementRepo, clock, zone)

            observe(FixtureBabyId, day).test {
                assertEquals(
                    DailySummary.compute(day, berlin, now, feedings, diapers, sleeps, measurements),
                    awaitItem(),
                )

                diaperRepo.upsert(aDiaper(at = berlin("2026-05-10T12:00"), kind = DiaperKind.WET))
                assertEquals(3, awaitItem().wetCount)

                feedingRepo.delete(feedings[1].id)
                assertEquals(2, awaitItem().feedingCount)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun observeDailySummary_today_switchesAfterMidnightOnTick() =
        runTest {
            clock.current = berlin("2026-05-10T23:59")
            // Non-replaying ticks: the midnight tick alone must produce the new day's summary.
            val ticks = MutableSharedFlow<Unit>()
            val observe = ObserveDailySummary(feedingRepo, diaperRepo, sleepRepo, measurementRepo, clock, zone)

            observe.today(FixtureBabyId, ticks).test {
                assertEquals(day, awaitItem().date)
                clock.current = berlin("2026-05-11T00:01")
                ticks.emit(Unit)
                assertEquals(LocalDate(2026, 5, 11), awaitItem().date)
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun observeDailySummary_singleUseTickChannel_everyTickRefreshesRunningSleep() =
        runTest {
            clock.current = berlin("2026-05-10T21:00")
            sleepRepo.setAll(listOf(aSleep(startedAt = berlin("2026-05-10T20:00"), endedAt = null)))
            val channel = Channel<Unit>(Channel.UNLIMITED)
            val observe = ObserveDailySummary(feedingRepo, diaperRepo, sleepRepo, measurementRepo, clock, zone)

            observe.today(FixtureBabyId, channel.consumeAsFlow()).test {
                assertEquals(1.hours, awaitItem().sleepDuration)
                clock.advanceBy(30.minutes)
                channel.send(Unit)
                assertEquals(1.hours + 30.minutes, awaitItem().sleepDuration)
                clock.advanceBy(30.minutes)
                channel.send(Unit)
                assertEquals(2.hours, awaitItem().sleepDuration)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun observeDailySummary_timeZoneChangesWhileObserving_rebuildsDayRange() =
        runTest {
            val ticks = MutableSharedFlow<Unit>()
            // 00:30 on May 11 in Berlin is 23:30 on May 10 in London.
            val observe = ObserveDailySummary(feedingRepo, diaperRepo, sleepRepo, measurementRepo, clock, zone)
            feedingRepo.setAll(listOf(aFeeding(startedAt = berlin("2026-05-11T00:30"))))

            observe(FixtureBabyId, day, ticks).test {
                assertEquals(0, awaitItem().feedingCount)
                zone.zone = TimeZone.of("Europe/London")
                ticks.emit(Unit)
                assertEquals(1, awaitItem().feedingCount)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun observeWeeklyOverview_sevenDaysEndingAtDate() =
        runTest {
            val observe = ObserveWeeklyOverview(feedingRepo, diaperRepo, sleepRepo, measurementRepo, clock, zone)

            val week = observe(FixtureBabyId, LocalDate(2026, 5, 11)).first()

            assertEquals(7, week.days.size)
            assertEquals(LocalDate(2026, 5, 5), week.days.first().date)
            assertEquals(LocalDate(2026, 5, 11), week.days.last().date)
            assertEquals(listOf(0, 0, 0, 0, 1, 3, 1), week.days.map { it.feedingCount })
            assertEquals(5, week.totalFeedings)
            assertEquals(50.minutes + 4.hours + 30.minutes + 1.hours, week.totalSleep)
            assertEquals(Duration.ZERO, week.days.first().sleepDuration)
        }
}
