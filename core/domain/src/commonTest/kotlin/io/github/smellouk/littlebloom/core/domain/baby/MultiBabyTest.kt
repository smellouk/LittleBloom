package io.github.smellouk.littlebloom.core.domain.baby

import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.ObserveDailySummary
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeDiaperRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aDiaper
import io.github.smellouk.littlebloom.core.testing.aSecondBaby
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

/** PRD FR-25: active baby, baby management and per-baby sessions/summaries. */
class MultiBabyTest {
    private val clock = TestClock()
    private val babies = FakeBabyRepository(listOf(aBaby(), aSecondBaby()))
    private val settings = FakeSettingsRepository()
    private val active = ActiveBabyProvider(babies, settings)
    private val manager = BabyManager(babies, active, clock)

    // --- ActiveBabyProvider ---

    @Test
    fun activeBaby_noSelection_isFirstInDisplayOrder() =
        runTest {
            assertEquals(FixtureBabyId, active.activeBabyId())
        }

    @Test
    fun activeBaby_selected_isTheSelectedOne() =
        runTest {
            active.select(SecondBabyId)

            assertEquals(SecondBabyId, active.activeBabyId())
            assertEquals(SecondBabyId, settings.settings.value.activeBabyId)
        }

    @Test
    fun activeBaby_selectedBabyArchived_fallsBackToFirstShown() =
        runTest {
            active.select(SecondBabyId)

            manager.archive(SecondBabyId)

            assertEquals(FixtureBabyId, active.activeBabyId())
            assertEquals(listOf(FixtureBabyId), active.observeBabies().first().map { it.id })
        }

    @Test
    fun activeBaby_unknownStoredId_fallsBackToFirst() =
        runTest {
            settings.settings.value = AppSettings(activeBabyId = RecordId("gone"))

            assertEquals(FixtureBabyId, active.activeBabyId())
        }

    @Test
    fun activeBaby_noBabies_isNull() =
        runTest {
            val empty = ActiveBabyProvider(FakeBabyRepository(), settings)

            assertNull(empty.activeBabyId())
        }

    // --- BabyManager ---

    @Test
    fun save_newBaby_goesToEndAndCanBecomeActive() =
        runTest {
            val third = aBaby(id = RecordId("baby-3"), name = "Ida", color = BabyColor.MINT)

            val saved = manager.save(third, makeActive = true)

            assertEquals(2, saved.position)
            assertEquals(listOf("Mila", "Leo", "Ida"), babies.babies.value.map { it.name })
            assertEquals(third.id, active.activeBabyId())
        }

    @Test
    fun save_existingBaby_keepsPositionAndArchiveState() =
        runTest {
            manager.archive(SecondBabyId)
            val archivedAt = babies.get(SecondBabyId)?.archivedAt

            manager.save(aSecondBaby(name = "Leon", position = 0))

            val leo = babies.get(SecondBabyId)!!
            assertEquals("Leon", leo.name)
            assertEquals(1, leo.position)
            assertEquals(archivedAt, leo.archivedAt)
        }

    @Test
    fun suggestedColor_prefersUnusedColor() =
        runTest {
            assertEquals(BabyColor.MINT, manager.suggestedColor())
        }

    @Test
    fun archive_lastShownBaby_isRefused() =
        runTest {
            assertEquals(BabyChangeResult.DONE, manager.archive(SecondBabyId))

            assertEquals(BabyChangeResult.LAST_ACTIVE_BABY, manager.archive(FixtureBabyId))
            assertNull(babies.get(FixtureBabyId)?.archivedAt)
        }

    @Test
    fun unarchive_showsBabyAgain() =
        runTest {
            manager.archive(SecondBabyId)

            manager.unarchive(SecondBabyId)

            assertEquals(2, active.observeBabies().first().size)
        }

    @Test
    fun move_reordersAndPersistsPositions() =
        runTest {
            manager.move(SecondBabyId, -1)

            assertEquals(listOf(SecondBabyId, FixtureBabyId), babies.babies.value.map { it.id })
            assertEquals(SecondBabyId, active.activeBabyId())
        }

    @Test
    fun move_skipsArchivedBabiesSoEveryStepIsVisible() =
        runTest {
            val third = aBaby(id = RecordId("baby-3"), name = "Ida", position = 2)
            babies.save(third)
            manager.archive(SecondBabyId)

            manager.move(third.id, -1)

            assertEquals(listOf("Ida", "Mila"), active.observeBabies().first().map { it.name })
        }

    @Test
    fun delete_onlyShownBaby_isRefused() =
        runTest {
            val single = FakeBabyRepository(listOf(aBaby()))
            val singleManager = BabyManager(single, ActiveBabyProvider(single, settings), clock)

            assertEquals(BabyChangeResult.LAST_ACTIVE_BABY, singleManager.delete(FixtureBabyId))
            assertEquals(emptyList(), single.deletedWithRecords)
        }

    @Test
    fun delete_secondBaby_deletesWithRecords() =
        runTest {
            assertEquals(BabyChangeResult.DONE, manager.delete(SecondBabyId))

            assertEquals(listOf(SecondBabyId), babies.deletedWithRecords)
            assertEquals(listOf(FixtureBabyId), babies.babies.value.map { it.id })
        }

    // --- Sessions and summaries are per baby ---

    @Test
    fun feedingStart_secondBaby_doesNotStopFirstBabysFeed() =
        runTest {
            val repository = FakeFeedingRepository()
            val sessions = FeedingSessionUseCases(repository, clock, FakeSleepRepository())
            val milaFeed = sessions.start(FixtureBabyId, BreastSide.LEFT)
            clock.advanceBy(2.minutes)

            val leoFeed = sessions.start(SecondBabyId, BreastSide.RIGHT)

            assertEquals(2, repository.observeRunningAllBabies().first().size)
            assertEquals(milaFeed, repository.observeRunning(FixtureBabyId).first())
            assertEquals(leoFeed, repository.observeRunning(SecondBabyId).first())
        }

    @Test
    fun feedingStop_oneBaby_leavesOtherRunning() =
        runTest {
            val repository = FakeFeedingRepository()
            val sessions = FeedingSessionUseCases(repository, clock, FakeSleepRepository())
            sessions.start(FixtureBabyId, BreastSide.LEFT)
            sessions.start(SecondBabyId, BreastSide.LEFT)
            clock.advanceBy(5.minutes)

            sessions.stop(SecondBabyId)

            assertNotNull(repository.observeRunning(FixtureBabyId).first())
            assertNull(repository.observeRunning(SecondBabyId).first())
        }

    @Test
    fun feedingStopAllBabies_stopsEveryRunningFeed() =
        runTest {
            val repository = FakeFeedingRepository()
            val sessions = FeedingSessionUseCases(repository, clock, FakeSleepRepository())
            sessions.start(FixtureBabyId, BreastSide.LEFT)
            sessions.start(SecondBabyId, BreastSide.LEFT)

            assertEquals(2, sessions.stopAllBabies().size)
            assertEquals(emptyList(), repository.observeRunningAllBabies().first())
        }

    @Test
    fun feedingEdit_runningForOtherBaby_isNotAnotherSessionConflict() =
        runTest {
            val repository = FakeFeedingRepository()
            val sessions = FeedingSessionUseCases(repository, clock, FakeSleepRepository())
            sessions.start(FixtureBabyId, BreastSide.LEFT)
            val leo = sessions.start(SecondBabyId, BreastSide.LEFT)

            val result = sessions.edit(leo.copy(note = "hiccups"))

            assertEquals(
                io.github.smellouk.littlebloom.core.domain.common.SaveResult
                    .Saved(leo.copy(note = "hiccups")),
                result,
            )
        }

    @Test
    fun feedingEdit_cannotMoveRecordToAnotherBaby() =
        runTest {
            val repository = FakeFeedingRepository()
            val sessions = FeedingSessionUseCases(repository, clock, FakeSleepRepository())
            val feed = sessions.start(FixtureBabyId, BreastSide.LEFT)

            val result = sessions.edit(feed.copy(babyId = SecondBabyId))

            assertEquals(
                io.github.smellouk.littlebloom.core.domain.common.SaveResult.Invalid(
                    setOf(io.github.smellouk.littlebloom.core.domain.common.ValidationError.NOT_FOUND),
                ),
                result,
            )
        }

    @Test
    fun sleepStart_perBaby_runsIndependently() =
        runTest {
            val repository = FakeSleepRepository()
            val sessions = SleepSessionUseCases(repository, clock, FakeFeedingRepository())

            sessions.start(FixtureBabyId)
            sessions.start(SecondBabyId)
            sessions.stop(FixtureBabyId)

            assertNull(repository.observeRunning(FixtureBabyId).first())
            assertNotNull(repository.observeRunning(SecondBabyId).first())
        }

    @Test
    fun dailySummary_countsOnlyThatBabysRecords() =
        runTest {
            val diapers =
                FakeDiaperRepository(listOf(aDiaper(), aDiaper(babyId = SecondBabyId), aDiaper(babyId = SecondBabyId)))
            val observe =
                ObserveDailySummary(
                    FakeFeedingRepository(),
                    diapers,
                    FakeSleepRepository(),
                    FakeMeasurementRepository(),
                    clock,
                    TestTimeZoneProvider(TimeZone.UTC),
                )

            assertEquals(1, observe.today(FixtureBabyId).first().diaperCount)
            assertEquals(2, observe.today(SecondBabyId).first().diaperCount)
        }
}
