package io.github.smellouk.littlebloom.core.domain

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.testing.FakeAttachmentStore
import io.github.smellouk.littlebloom.core.testing.FakeDiaperRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FakeObservationRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.aDiaper
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aMeasurement
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.core.testing.aSleep
import io.github.smellouk.littlebloom.core.testing.anObservation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** The fakes must honour the port contract in Repositories.kt, since every other test relies on them. */
class FakesContractTest {
    @Test
    fun feedingRepository_newestFirstAndSoftDeleteHidden() =
        runTest {
            val old = aFeeding(startedAt = FixtureNow - 5.hours)
            val new = aFeeding(startedAt = FixtureNow - 1.hours)
            val repo = FakeFeedingRepository(listOf(old, new))

            repo.observeAll(FixtureBabyId).test {
                assertEquals(listOf(new, old), awaitItem())
                repo.delete(new.id)
                assertEquals(listOf(old), awaitItem())
            }
            assertEquals(old, repo.observeLatest(FixtureBabyId).first())
            assertNull(repo.get(new.id))
        }

    @Test
    fun feedingRepository_upsertDeleted_restores() =
        runTest {
            val feeding = aFeeding()
            val repo = FakeFeedingRepository(listOf(feeding))
            repo.delete(feeding.id)

            repo.upsert(feeding)

            assertEquals(listOf(feeding), repo.current)
        }

    @Test
    fun feedingRepository_betweenIsHalfOpen() =
        runTest {
            val atFrom = aFeeding(startedAt = FixtureNow - 2.hours)
            val atTo = aFeeding(startedAt = FixtureNow)
            val repo = FakeFeedingRepository(listOf(atFrom, atTo))

            assertEquals(listOf(atFrom), repo.observeBetween(FixtureBabyId, FixtureNow - 2.hours, FixtureNow).first())
        }

    @Test
    fun feedingRepository_observeRunning() =
        runTest {
            val running = aRunningFeeding()
            val repo = FakeFeedingRepository(listOf(aFeeding(startedAt = FixtureNow - 3.hours), running))

            assertEquals(running, repo.observeRunning(FixtureBabyId).first())
        }

    @Test
    fun diaperRepository_betweenIsHalfOpen() =
        runTest {
            val inside = aDiaper(at = FixtureNow - 1.hours)
            val atEnd = aDiaper(at = FixtureNow)
            val repo = FakeDiaperRepository(listOf(inside, atEnd))

            assertEquals(listOf(inside), repo.observeBetween(FixtureBabyId, FixtureNow - 2.hours, FixtureNow).first())
        }

    @Test
    fun sleepRepository_betweenReturnsOverlappingAndRunning() =
        runTest {
            val overlapsStart = aSleep(startedAt = FixtureNow - 5.hours, endedAt = FixtureNow - 3.hours)
            val endsAtFrom = aSleep(startedAt = FixtureNow - 6.hours, endedAt = FixtureNow - 4.hours)
            val running = aSleep(startedAt = FixtureNow - 1.hours, endedAt = null)
            val repo = FakeSleepRepository(listOf(overlapsStart, endsAtFrom, running))

            assertEquals(
                listOf(running, overlapsStart),
                repo.observeBetween(FixtureBabyId, FixtureNow - 4.hours, FixtureNow).first(),
            )
        }

    @Test
    fun measurementRepository_latestWeightSkipsEntriesWithoutWeight() =
        runTest {
            val withWeight = aMeasurement(at = FixtureNow - 5.hours, weightGrams = 4_000)
            val repo =
                FakeMeasurementRepository(
                    listOf(withWeight, aMeasurement(at = FixtureNow - 1.hours, weightGrams = null)),
                )

            assertEquals(withWeight, repo.observeLatestWeight(FixtureBabyId).first())
        }

    @Test
    fun observationRepository_attachmentsJoinedAndRemovedOnDelete() =
        runTest {
            val store = FakeAttachmentStore()
            val repo = FakeObservationRepository(attachmentStore = store)
            val observation = anObservation()
            repo.upsert(observation)
            val attachment = store.add(observation.id, AttachmentKind.PHOTO, "image/jpeg", "tmp/photo.jpg")

            assertEquals(listOf(attachment), repo.get(observation.id)?.attachments)
            assertEquals(1, repo.observeRecent(FixtureBabyId, 5).first().size)

            repo.delete(observation.id)

            assertTrue(repo.observeAll(FixtureBabyId).first().isEmpty())
            assertTrue(store.attachments.value.isEmpty())
        }
}
