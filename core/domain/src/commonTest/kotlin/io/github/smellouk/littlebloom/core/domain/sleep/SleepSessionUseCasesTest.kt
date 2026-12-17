package io.github.smellouk.littlebloom.core.domain.sleep

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.core.testing.aSleep
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class SleepSessionUseCasesTest {
    private val clock = TestClock()
    private val repo = FakeSleepRepository()
    private val feedings = FakeFeedingRepository()
    private val useCases = SleepSessionUseCases(repo, clock, feedings)

    @Test
    fun feedingBlocksOnlyThatBabysSleepUntilSaved() =
        runTest {
            val feed = aRunningFeeding()
            feedings.upsert(feed)
            assertNull(useCases.start(FixtureBabyId))
            assertTrue(useCases.start(SecondBabyId) != null)
            feedings.upsert(feed.copy(activeSideStartedAt = null))
            assertNull(useCases.start(FixtureBabyId))
            feedings.upsert(feed.copy(endedAt = clock.now(), activeSideStartedAt = null))
            assertTrue(useCases.start(FixtureBabyId) != null)
        }

    @Test
    fun sleepPauseResumeIsIdempotentAndExcludesTheBreak() =
        runTest {
            val sleep = requireNotNull(useCases.start(FixtureBabyId))
            clock.advanceBy(10.minutes)
            useCases.setPaused(FixtureBabyId, sleep.id, true)
            clock.advanceBy(15.minutes)
            useCases.setPaused(FixtureBabyId, sleep.id, true)
            assertEquals(10.minutes, repo.get(sleep.id)!!.duration(clock.now()))
            useCases.setPaused(FixtureBabyId, sleep.id, false)
            clock.advanceBy(5.minutes)
            assertEquals(15.minutes, useCases.stop(FixtureBabyId)!!.duration(clock.now()))
        }

    @Test
    fun start_noneRunning_createsRunningSession() =
        runTest {
            val sleep = requireNotNull(useCases.start(FixtureBabyId))

            assertTrue(sleep.isRunning)
            assertEquals(clock.now(), sleep.startedAt)
            assertEquals(sleep, useCases.observeRunning(FixtureBabyId).first())
        }

    @Test
    fun start_alreadyRunning_returnsExisting() =
        runTest {
            val first = useCases.start(FixtureBabyId)
            clock.advanceBy(5.minutes)

            assertEquals(first, useCases.start(FixtureBabyId))
            assertEquals(1, repo.current.size)
        }

    @Test
    fun start_concurrentFromTwoInstances_createsOnlyOne() =
        runTest {
            val slowRepo =
                object : SleepRepository by repo {
                    override suspend fun upsert(sleep: Sleep) {
                        delay(100)
                        repo.upsert(sleep)
                    }
                }

            val a = async { SleepSessionUseCases(slowRepo, clock, FakeFeedingRepository()).start(FixtureBabyId) }
            val b = async { SleepSessionUseCases(slowRepo, clock, FakeFeedingRepository()).start(FixtureBabyId) }

            assertEquals(a.await(), b.await())
            assertEquals(1, repo.current.size)
        }

    @Test
    fun stop_running_setsEnd() =
        runTest {
            useCases.start(FixtureBabyId)
            clock.advanceBy(42.minutes)

            val stopped = useCases.stop(FixtureBabyId)!!

            assertEquals(42.minutes, stopped.duration(clock.now()))
            assertNull(repo.observeRunning(FixtureBabyId).first())
        }

    @Test
    fun stop_noneRunning_null() =
        runTest {
            assertNull(useCases.stop(FixtureBabyId))
        }

    @Test
    fun addManual_valid_saved() =
        runTest {
            val result = useCases.addManual(FixtureBabyId, clock.now() - 3.hours, clock.now() - 1.hours, "nap")

            val saved = (result as SaveResult.Saved).value
            assertEquals(2.hours, saved.duration(clock.now()))
            assertEquals(listOf(saved), repo.current)
        }

    @Test
    fun addManual_endNotAfterStart_invalid() =
        runTest {
            val start = clock.now() - 1.hours

            assertEquals(
                SaveResult.Invalid(setOf(ValidationError.END_NOT_AFTER_START)),
                useCases.addManual(FixtureBabyId, start, start),
            )
        }

    @Test
    fun addManual_inFuture_invalid() =
        runTest {
            val result = useCases.addManual(FixtureBabyId, clock.now() + 1.hours, clock.now() + 2.hours)

            assertEquals(
                SaveResult.Invalid(setOf(ValidationError.START_IN_FUTURE, ValidationError.END_IN_FUTURE)),
                result,
            )
        }

    @Test
    fun edit_valid_saved() =
        runTest {
            val sleep = aSleep(startedAt = clock.now() - 3.hours, endedAt = clock.now() - 2.hours)
            repo.upsert(sleep)
            val edited = sleep.copy(endedAt = clock.now() - 1.hours)

            assertEquals(SaveResult.Saved(edited), useCases.edit(edited))
        }

    @Test
    fun edit_reopenWhileAnotherRuns_invalid() =
        runTest {
            useCases.start(FixtureBabyId)
            val sleep = aSleep(startedAt = clock.now() - 3.hours, endedAt = clock.now() - 2.hours)
            repo.upsert(sleep)

            val result = useCases.edit(sleep.copy(endedAt = null))

            assertEquals(SaveResult.Invalid(setOf(ValidationError.ANOTHER_SESSION_RUNNING)), result)
        }

    @Test
    fun edit_unknown_notFound() =
        runTest {
            val result = useCases.edit(aSleep(startedAt = clock.now() - 3.hours))

            assertEquals(SaveResult.Invalid(setOf(ValidationError.NOT_FOUND)), result)
        }

    @Test
    fun delete_hidesSession() =
        runTest {
            val sleep = aSleep(startedAt = clock.now() - 3.hours)
            repo.upsert(sleep)

            useCases.delete(sleep.id)

            assertTrue(repo.current.isEmpty())
            assertEquals(setOf(sleep.id), repo.deletedIds)
        }
}
