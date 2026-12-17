package io.github.smellouk.littlebloom.core.domain.feeding

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.FeedingStats
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.FeedingSides
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class FeedingSessionUseCasesTest {
    private val clock = TestClock()
    private val repo = FakeFeedingRepository()
    private val sleeps = FakeSleepRepository()
    private val useCases = FeedingSessionUseCases(repo, clock, sleeps)

    @Test
    fun start_noRunningFeeding_createsRunningSessionOnSide() =
        runTest {
            val feeding = useCases.start(FixtureBabyId, BreastSide.LEFT)

            assertTrue(feeding.isRunning)
            assertEquals(BreastSide.LEFT, feeding.activeSide)
            assertEquals(clock.now(), feeding.activeSideStartedAt)
            assertEquals(listOf(feeding), repo.current)
        }

    @Test
    fun start_concurrentFromTwoInstances_createsOnlyOne() =
        runTest {
            // Writes suspend, so without a shared lock both callers would see "nothing running".
            val slowRepo =
                object : FeedingRepository by repo {
                    override suspend fun upsert(feeding: Feeding) {
                        delay(100)
                        repo.upsert(feeding)
                    }
                }
            val fromUi = FeedingSessionUseCases(slowRepo, clock, sleeps)
            val fromReminder = FeedingSessionUseCases(slowRepo, clock, sleeps)

            val a = async { fromUi.start(FixtureBabyId, BreastSide.LEFT) }
            val b = async { fromReminder.start(FixtureBabyId, BreastSide.RIGHT) }

            assertEquals(a.await(), b.await())
            assertEquals(1, repo.current.size)
        }

    @Test
    fun start_babyAsleep_endsOnlyThatBabysSleep() =
        runTest {
            val sleepUseCases = SleepSessionUseCases(sleeps, clock, repo)
            val sleep = assertNotNull(sleepUseCases.start(FixtureBabyId))
            val other = assertNotNull(sleepUseCases.start(SecondBabyId))
            clock.advanceBy(20.minutes)

            val feeding = useCases.start(FixtureBabyId, BreastSide.LEFT)

            assertEquals(feeding.startedAt, sleeps.get(sleep.id)?.endedAt)
            assertEquals(20.minutes, sleeps.get(sleep.id)?.duration(clock.now()))
            assertEquals(listOf(other), sleeps.observeRunningAllBabies().first())
        }

    @Test
    fun start_concurrentWithSleepStart_neverLeavesBothRunning() =
        runTest {
            val slowSleeps =
                object : SleepRepository by sleeps {
                    override suspend fun upsert(sleep: Sleep) {
                        delay(100)
                        sleeps.upsert(sleep)
                    }
                }

            val sleep = async { SleepSessionUseCases(slowSleeps, clock, repo).start(FixtureBabyId) }
            val feed = async { FeedingSessionUseCases(repo, clock, slowSleeps).start(FixtureBabyId, BreastSide.LEFT) }
            sleep.await()
            feed.await()

            assertNotNull(repo.observeRunning(FixtureBabyId).first())
            assertNull(sleeps.observeRunning(FixtureBabyId).first())
        }

    @Test
    fun edit_reopenWhileBabyAsleep_invalid() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(5.minutes)
            val stopped = assertNotNull(useCases.stop(FixtureBabyId))
            SleepSessionUseCases(sleeps, clock, repo).start(FixtureBabyId)

            val result = useCases.edit(stopped.copy(endedAt = null))

            assertEquals(SaveResult.Invalid(setOf(ValidationError.ANOTHER_SESSION_RUNNING)), result)
        }

    @Test
    fun start_alreadyRunning_returnsExistingWithoutSecond() =
        runTest {
            val first = useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(1.minutes)

            val second = useCases.start(FixtureBabyId, BreastSide.RIGHT)

            assertEquals(first, second)
            assertEquals(1, repo.current.size)
        }

    @Test
    fun durations_whileRunning_derivedFromTimestamps() =
        runTest {
            val started = useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(7.minutes)

            val reloaded = repo.get(started.id)!!
            assertEquals(7.minutes, reloaded.durationOn(BreastSide.LEFT, clock.now()))
            assertEquals(Duration.ZERO, reloaded.leftDuration)
        }

    @Test
    fun switchSide_accumulatesActiveSideAndActivatesOther() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(9.minutes)

            val switched = useCases.switchSide(FixtureBabyId)!!

            assertEquals(9.minutes, switched.leftDuration)
            assertEquals(BreastSide.RIGHT, switched.activeSide)
            assertEquals(clock.now(), switched.activeSideStartedAt)
            clock.advanceBy(4.minutes)
            assertEquals(4.minutes, switched.durationOn(BreastSide.RIGHT, clock.now()))
            assertEquals(13.minutes, switched.totalDuration(clock.now()))
        }

    @Test
    fun switchSide_backAndForth_accumulatesBothSides() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(5.minutes)
            useCases.switchSide(FixtureBabyId)
            clock.advanceBy(3.minutes)
            useCases.switchSide(FixtureBabyId)
            clock.advanceBy(2.minutes)

            val stopped = useCases.stop(FixtureBabyId)!!

            assertEquals(7.minutes, stopped.leftDuration)
            assertEquals(3.minutes, stopped.rightDuration)
            assertEquals(BreastSide.LEFT, stopped.finishingSide)
        }

    @Test
    fun switchSide_noRunningFeeding_null() =
        runTest {
            assertNull(useCases.switchSide(FixtureBabyId))
        }

    @Test
    fun pauseSide_pausedTimeNotCounted() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(5.minutes)
            val paused = useCases.pauseSide(FixtureBabyId)!!
            assertTrue(paused.isPaused)
            clock.advanceBy(10.minutes)
            assertEquals(5.minutes, paused.totalDuration(clock.now()))

            val resumed = useCases.resumeSide(FixtureBabyId)!!
            clock.advanceBy(2.minutes)

            assertEquals(BreastSide.LEFT, resumed.activeSide)
            assertEquals(7.minutes, resumed.totalDuration(clock.now()))
        }

    @Test
    fun resumeSide_otherSide_resumesOnThatSide() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(5.minutes)
            useCases.pauseSide(FixtureBabyId)
            clock.advanceBy(5.minutes)

            val resumed = useCases.resumeSide(FixtureBabyId, BreastSide.RIGHT)!!
            clock.advanceBy(1.minutes)

            assertEquals(5.minutes, resumed.leftDuration)
            assertEquals(1.minutes, resumed.durationOn(BreastSide.RIGHT, clock.now()))
        }

    @Test
    fun resumeSide_notPausedSameSide_noChange() =
        runTest {
            val started = useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(1.minutes)

            assertEquals(started, useCases.resumeSide(FixtureBabyId, BreastSide.LEFT))
        }

    @Test
    fun stop_whilePaused_keepsFinishingSideAndExcludesPause() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.RIGHT)
            clock.advanceBy(6.minutes)
            useCases.pauseSide(FixtureBabyId)
            clock.advanceBy(10.minutes)

            val stopped = useCases.stop(FixtureBabyId)!!

            assertEquals(6.minutes, stopped.rightDuration)
            assertEquals(BreastSide.RIGHT, stopped.finishingSide)
            assertEquals(clock.now(), stopped.endedAt)
        }

    @Test
    fun stop_immediately_savesZeroLengthSession() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)

            val stopped = useCases.stop(FixtureBabyId)!!

            assertEquals(Duration.ZERO, stopped.totalDuration(clock.now()))
            assertEquals(listOf(stopped), repo.current)
            assertNull(repo.observeRunning(FixtureBabyId).first())
        }

    @Test
    fun stop_noRunningFeeding_null() =
        runTest {
            assertNull(useCases.stop(FixtureBabyId))
        }

    @Test
    fun startWithoutSide_firstSelectedSideCountsFromStart() =
        runTest {
            val started = useCases.start(FixtureBabyId, null)
            assertNull(started.activeSide)
            clock.advanceBy(2.minutes)

            val selected = useCases.selectSide(FixtureBabyId, BreastSide.RIGHT)!!
            clock.advanceBy(3.minutes)

            assertEquals(5.minutes, selected.durationOn(BreastSide.RIGHT, clock.now()))
        }

    @Test
    fun stop_withoutChosenSide_keepsElapsedTimeAsRecordedDuration() =
        runTest {
            useCases.start(FixtureBabyId, null)
            clock.advanceBy(6.minutes)

            val stopped = useCases.stop(FixtureBabyId)!!

            assertNull(stopped.finishingSide)
            assertEquals(Duration.ZERO, stopped.totalDuration(clock.now()))
            assertEquals(6.minutes, stopped.recordedDuration(clock.now()))
            assertEquals(6.minutes, FeedingStats.of(listOf(stopped), clock.now()).totalDuration)
        }

    @Test
    fun recordedDuration_sideChosen_isPerSideTotal() {
        val feeding =
            aFeeding(
                startedAt = clock.now() - 60.minutes,
                leftDuration = 10.minutes,
                endedAt =
                    clock.now() - 30.minutes,
            )

        assertEquals(10.minutes, feeding.recordedDuration(clock.now()))
    }

    @Test
    fun switchSide_withoutChosenSide_noOp() =
        runTest {
            val started = useCases.start(FixtureBabyId, null)

            assertEquals(started, useCases.switchSide(FixtureBabyId))
        }

    @Test
    fun durations_surviveProcessDeath_newInstanceSeesSameElapsed() =
        runTest {
            useCases.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(3.minutes)
            useCases.switchSide(FixtureBabyId)
            clock.advanceBy(30.seconds)

            val restored = FeedingSessionUseCases(repo, clock, sleeps).observeRunning(FixtureBabyId).first()!!

            assertEquals(3.minutes + 30.seconds, restored.totalDuration(clock.now()))
        }

    // --- manual ---

    @Test
    fun addManual_valid_savesFinishedFeedingEndingAfterDurations() =
        runTest {
            val start = clock.now() - 60.minutes
            val result = useCases.addManual(FixtureBabyId, start, 12.minutes, 8.minutes, note = "  ")

            val saved = assertIs<SaveResult.Saved<Feeding>>(result).value
            assertEquals(start + 20.minutes, saved.endedAt)
            assertNull(saved.finishingSide)
            assertNull(saved.note)
            assertEquals(FeedingSides.BOTH, saved.sides(clock.now()))
            assertEquals(listOf(saved), repo.current)
        }

    @Test
    fun addManual_singleSide_finishingSidePreselected() =
        runTest {
            val result =
                useCases.addManual(
                    FixtureBabyId,
                    clock.now() - 60.minutes,
                    Duration.ZERO,
                    10.minutes,
                ) as SaveResult.Saved

            assertEquals(BreastSide.RIGHT, result.value.finishingSide)
        }

    @Test
    fun addManual_explicitFinishingSide_used() =
        runTest {
            val result =
                useCases.addManual(
                    FixtureBabyId,
                    clock.now() - 60.minutes,
                    5.minutes,
                    10.minutes,
                    finishingSide = BreastSide.LEFT,
                ) as SaveResult.Saved

            assertEquals(BreastSide.LEFT, result.value.finishingSide)
        }

    @Test
    fun addManual_startInFuture_invalid() =
        runTest {
            val result = useCases.addManual(FixtureBabyId, clock.now() + 1.minutes, 5.minutes, Duration.ZERO)

            assertEquals(SaveResult.Invalid(setOf(ValidationError.START_IN_FUTURE)), result)
            assertTrue(repo.current.isEmpty())
        }

    @Test
    fun addManual_endsInFuture_invalid() =
        runTest {
            val result = useCases.addManual(FixtureBabyId, clock.now() - 5.minutes, 10.minutes, Duration.ZERO)

            assertEquals(SaveResult.Invalid(setOf(ValidationError.END_IN_FUTURE)), result)
        }

    @Test
    fun addManual_negativeDuration_invalid() =
        runTest {
            val result = useCases.addManual(FixtureBabyId, clock.now() - 60.minutes, (-1).minutes, Duration.ZERO)

            assertEquals(SaveResult.Invalid(setOf(ValidationError.NEGATIVE_DURATION)), result)
        }

    // --- edit / delete ---

    @Test
    fun edit_validChange_saved() =
        runTest {
            val feeding = aFeeding(startedAt = clock.now() - 60.minutes)
            repo.upsert(feeding)
            val edited =
                feeding.copy(
                    note = "sleepy",
                    leftDuration = 15.minutes,
                    endedAt =
                        feeding.startedAt + 15.minutes,
                )

            assertEquals(SaveResult.Saved(edited), useCases.edit(edited))
            assertEquals(edited, repo.get(feeding.id))
        }

    @Test
    fun edit_endBeforeStart_invalid() =
        runTest {
            val feeding = aFeeding(startedAt = clock.now() - 60.minutes)
            repo.upsert(feeding)

            val result = useCases.edit(feeding.copy(endedAt = feeding.startedAt - 1.minutes))

            assertEquals(SaveResult.Invalid(setOf(ValidationError.END_BEFORE_START)), result)
        }

    @Test
    fun edit_unknownId_notFound() =
        runTest {
            val result = useCases.edit(aFeeding(startedAt = clock.now() - 60.minutes))

            assertEquals(SaveResult.Invalid(setOf(ValidationError.NOT_FOUND)), result)
        }

    @Test
    fun edit_makeRunningWhileAnotherRuns_invalid() =
        runTest {
            repo.upsert(aRunningFeeding(startedAt = clock.now() - 2.minutes))
            val finished = aFeeding(startedAt = clock.now() - 60.minutes)
            repo.upsert(finished)

            val result = useCases.edit(finished.copy(endedAt = null))

            assertEquals(SaveResult.Invalid(setOf(ValidationError.ANOTHER_SESSION_RUNNING)), result)
        }

    @Test
    fun edit_runningFeedingStartCorrected_saved() =
        runTest {
            val running = useCases.start(FixtureBabyId, BreastSide.LEFT)
            val corrected =
                running.copy(
                    startedAt = running.startedAt - 5.minutes,
                    activeSideStartedAt =
                        running.startedAt - 5.minutes,
                )

            assertEquals(SaveResult.Saved(corrected), useCases.edit(corrected))
        }

    @Test
    fun delete_hidesFeeding() =
        runTest {
            val feeding = aFeeding()
            repo.upsert(feeding)

            useCases.delete(feeding.id)

            assertTrue(repo.current.isEmpty())
            assertNull(repo.get(feeding.id))
        }

    // --- suggested side ---

    @Test
    fun suggestedNextSide_lastUsedLeftOnly_right() {
        assertEquals(BreastSide.RIGHT, suggestedNextSide(aFeeding(leftDuration = 10.minutes, activeSide = null)))
    }

    @Test
    fun suggestedNextSide_lastUsedRightOnly_left() {
        assertEquals(
            BreastSide.LEFT,
            suggestedNextSide(aFeeding(leftDuration = Duration.ZERO, rightDuration = 10.minutes, activeSide = null)),
        )
    }

    @Test
    fun suggestedNextSide_bothSidesFinishedOnRight_left() {
        assertEquals(
            BreastSide.LEFT,
            suggestedNextSide(
                aFeeding(leftDuration = 10.minutes, rightDuration = 5.minutes, activeSide = BreastSide.RIGHT),
            ),
        )
    }

    @Test
    fun suggestedNextSide_bothSidesFinishedOnLeft_right() {
        assertEquals(
            BreastSide.RIGHT,
            suggestedNextSide(
                aFeeding(leftDuration = 10.minutes, rightDuration = 5.minutes, activeSide = BreastSide.LEFT),
            ),
        )
    }

    @Test
    fun suggestedNextSide_bothSidesUnknownFinishingSide_null() {
        assertNull(suggestedNextSide(aFeeding(leftDuration = 10.minutes, rightDuration = 5.minutes, activeSide = null)))
    }

    @Test
    fun suggestedNextSide_noFeeding_null() {
        assertNull(suggestedNextSide(null))
    }

    @Test
    fun suggestedNextSide_noDurationNoSide_null() {
        assertNull(suggestedNextSide(aFeeding(leftDuration = Duration.ZERO, activeSide = null)))
    }

    @Test
    fun observeSuggestedNextSide_ignoresRunningAndUsesNewestFinished() =
        runTest {
            repo.upsert(aFeeding(startedAt = clock.now() - 300.minutes, activeSide = BreastSide.RIGHT))
            repo.upsert(aFeeding(startedAt = clock.now() - 120.minutes, activeSide = BreastSide.LEFT))
            repo.upsert(aRunningFeeding(startedAt = clock.now() - 1.minutes, side = BreastSide.LEFT))

            assertEquals(BreastSide.RIGHT, useCases.observeSuggestedNextSide(FixtureBabyId).first())
            assertNotNull(useCases.suggestedNextSide(FixtureBabyId))
        }
}
