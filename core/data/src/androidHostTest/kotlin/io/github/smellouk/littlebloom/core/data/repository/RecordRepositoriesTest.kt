package io.github.smellouk.littlebloom.core.data.repository

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.maintenance.SqlDataPurger
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RecordRepositoriesTest {
    private val temp = TempDirs()
    private val db = inMemoryDatabase()
    private val clock = TestClock()
    private val t0 = Instant.parse("2026-01-15T08:00:00Z")

    @AfterTest
    fun tearDown() = temp.close()

    private fun TestScope.dispatchers() = TestDispatchers(UnconfinedTestDispatcher(testScheduler))

    private fun feeding(
        id: String,
        start: Instant,
        end: Instant? = start + 20.minutes,
    ) = Feeding(
        id = RecordId(id),
        babyId = FixtureBabyId,
        startedAt = start,
        endedAt = end,
        leftDuration = 10.minutes,
        rightDuration = 5.minutes + 30.seconds,
        note = "note $id",
    )

    @Test
    fun feedingObserveAll_emitsImmediatelyNewestFirstAndHidesDeleted() =
        runTest {
            val repo = SqlFeedingRepository(db, clock, dispatchers())
            repo.observeAll(FixtureBabyId).test {
                assertEquals(emptyList(), awaitItem())
                repo.upsert(feeding("a", t0))
                assertEquals(listOf("a"), awaitItem().map { it.id.value })
                repo.upsert(feeding("b", t0 + 3.hours))
                assertEquals(listOf("b", "a"), awaitItem().map { it.id.value })
                repo.delete(RecordId("b"))
                assertEquals(listOf("a"), awaitItem().map { it.id.value })
            }
            assertNull(repo.get(RecordId("b")))
            assertEquals(feeding("a", t0), repo.get(RecordId("a")))
        }

    @Test
    fun feedingObserveBetween_halfOpenRange_includesFromExcludesTo() =
        runTest {
            val repo = SqlFeedingRepository(db, clock, dispatchers())
            repo.upsert(feeding("before", t0 - 1.seconds))
            repo.upsert(feeding("atFrom", t0))
            repo.upsert(feeding("inside", t0 + 1.hours))
            repo.upsert(feeding("atTo", t0 + 2.hours))
            repo.observeBetween(FixtureBabyId, t0, t0 + 2.hours).test {
                assertEquals(listOf("inside", "atFrom"), awaitItem().map { it.id.value })
            }
        }

    @Test
    fun feedingObserveRunningAndLatest_trackRunningSession() =
        runTest {
            val repo = SqlFeedingRepository(db, clock, dispatchers())
            repo.upsert(feeding("done", t0))
            val running =
                Feeding(
                    id = RecordId("run"),
                    babyId = FixtureBabyId,
                    startedAt = t0 + 2.hours,
                    activeSide = BreastSide.LEFT,
                    activeSideStartedAt = t0 + 2.hours,
                )
            repo.observeRunning(FixtureBabyId).test {
                assertNull(awaitItem())
                repo.upsert(running)
                assertEquals(running, awaitItem())
                repo.upsert(running.copy(endedAt = t0 + 3.hours, activeSide = null, activeSideStartedAt = null))
                assertNull(awaitItem())
            }
            repo.observeLatest(FixtureBabyId).test { assertEquals("run", awaitItem()?.id?.value) }
        }

    @Test
    fun feedingUpsert_existingId_updatesFieldsAndUpdatedAtButKeepsCreatedAt() =
        runTest {
            val repo = SqlFeedingRepository(db, clock, dispatchers())
            repo.upsert(feeding("a", t0))
            val created = db.feedingQueries.selectById("a").executeAsOne()
            clock.advanceBy(5.minutes)
            repo.upsert(feeding("a", t0).copy(note = "changed"))
            val updated = db.feedingQueries.selectById("a").executeAsOne()
            assertEquals("changed", updated.note)
            assertEquals(created.created_at, updated.created_at)
            assertEquals(created.updated_at + 5.minutes.inWholeMilliseconds, updated.updated_at)
        }

    @Test
    fun feedingDelete_isSoftAndSetsDeletedAt() =
        runTest {
            val repo = SqlFeedingRepository(db, clock, dispatchers())
            repo.upsert(feeding("a", t0))
            repo.delete(RecordId("a"))
            val row = db.feedingQueries.selectAllBabies().executeAsList()
            assertEquals(emptyList(), row)
            val raw = db.feedingQueries.purgeDeletedBefore(Long.MAX_VALUE).value
            assertEquals(1L, raw)
        }

    @Test
    fun sleepObserveBetween_returnsSessionsOverlappingRange() =
        runTest {
            val repo = SqlSleepRepository(db, clock, dispatchers())
            val from = t0
            val to = t0 + 6.hours
            repo.upsert(Sleep(RecordId("endsAtFrom"), FixtureBabyId, from - 2.hours, from))
            repo.upsert(Sleep(RecordId("crossesFrom"), FixtureBabyId, from - 1.hours, from + 1.hours))
            repo.upsert(Sleep(RecordId("inside"), FixtureBabyId, from + 2.hours, from + 3.hours))
            repo.upsert(Sleep(RecordId("crossesTo"), FixtureBabyId, to - 1.hours, to + 1.hours))
            repo.upsert(Sleep(RecordId("startsAtTo"), FixtureBabyId, to, to + 1.hours))
            repo.upsert(Sleep(RecordId("running"), FixtureBabyId, from - 5.hours, null))
            repo.observeBetween(FixtureBabyId, from, to).test {
                assertEquals(
                    listOf("crossesTo", "inside", "crossesFrom", "running"),
                    awaitItem().map { it.id.value },
                )
            }
            repo.observeRunning(FixtureBabyId).test { assertEquals("running", awaitItem()?.id?.value) }
        }

    @Test
    fun diaperObserveBetween_halfOpenAndNewestFirst() =
        runTest {
            val repo = SqlDiaperRepository(db, clock, dispatchers())
            repo.upsert(Diaper(RecordId("a"), FixtureBabyId, t0, DiaperKind.WET))
            repo.upsert(Diaper(RecordId("b"), FixtureBabyId, t0 + 1.hours, DiaperKind.BOTH, "n"))
            repo.upsert(Diaper(RecordId("c"), FixtureBabyId, t0 + 2.hours, DiaperKind.DIRTY))
            repo.observeBetween(FixtureBabyId, t0, t0 + 2.hours).test {
                assertEquals(listOf("b", "a"), awaitItem().map { it.id.value })
                repo.delete(RecordId("a"))
                assertEquals(listOf("b"), awaitItem().map { it.id.value })
            }
            assertEquals(
                Diaper(RecordId("b"), FixtureBabyId, t0 + 1.hours, DiaperKind.BOTH, "n"),
                repo.get(RecordId("b")),
            )
        }

    @Test
    fun measurementObserveLatestWeight_skipsEntriesWithoutWeight() =
        runTest {
            val repo = SqlMeasurementRepository(db, clock, dispatchers())
            repo.observeLatestWeight(FixtureBabyId).test {
                assertNull(awaitItem())
                repo.upsert(Measurement(RecordId("w"), FixtureBabyId, t0, weightGrams = 3500))
                assertEquals(3500, awaitItem()?.weightGrams)
                repo.upsert(Measurement(RecordId("len"), FixtureBabyId, t0 + 1.days, lengthMm = 520))
                assertEquals("w", awaitItem()?.id?.value)
                repo.delete(RecordId("w"))
                assertNull(awaitItem())
            }
            repo.observeAll(FixtureBabyId).test { assertEquals(listOf("len"), awaitItem().map { it.id.value }) }
        }

    @Test
    fun babySave_upsertsAndObserves() =
        runTest {
            val repo = SqlBabyRepository(db, AttachmentFiles(temp.dirs), clock, dispatchers())
            val baby = Baby(FixtureBabyId, "Mila", LocalDate(2026, 1, 1), 3400, 510)
            repo.observeBabies().test {
                assertEquals(emptyList(), awaitItem())
                repo.save(baby)
                assertEquals(listOf(baby), awaitItem())
                repo.save(baby.copy(name = "Mila Sophie"))
                assertEquals("Mila Sophie", awaitItem().single().name)
            }
        }

    @Test
    fun babySave_colorArchiveAndPosition_roundTripInDisplayOrder() =
        runTest {
            val repo = SqlBabyRepository(db, AttachmentFiles(temp.dirs), clock, dispatchers())
            val mila = Baby(FixtureBabyId, "Mila", LocalDate(2026, 1, 1), color = BabyColor.SKY, position = 1)
            val leo = Baby(SecondBabyId, "Leo", LocalDate(2026, 1, 1), color = BabyColor.PEACH, archivedAt = t0)
            repo.save(mila)
            repo.save(leo)

            assertEquals(listOf(leo, mila), repo.observeBabies().first())

            repo.reorder(listOf(FixtureBabyId, SecondBabyId))
            assertEquals(listOf("Mila", "Leo"), repo.observeBabies().first().map { it.name })
            assertEquals(leo.copy(position = 1), repo.get(SecondBabyId))
        }

    @Test
    fun recordQueries_twoBabies_neverReturnTheOtherBabysRecords() =
        runTest {
            val d = dispatchers()
            val feedings = SqlFeedingRepository(db, clock, d)
            val diapers = SqlDiaperRepository(db, clock, d)
            val sleeps = SqlSleepRepository(db, clock, d)
            val measurements = SqlMeasurementRepository(db, clock, d)
            val observations = SqlObservationRepository(db, AttachmentFiles(temp.dirs), clock, d)
            feedings.upsert(feeding("mila", t0))
            feedings.upsert(feeding("leo", t0 + 1.minutes).copy(babyId = SecondBabyId))
            feedings.upsert(Feeding(RecordId("leo-run"), SecondBabyId, t0 + 2.hours))
            diapers.upsert(Diaper(RecordId("d-leo"), SecondBabyId, t0, DiaperKind.WET))
            sleeps.upsert(Sleep(RecordId("s-leo"), SecondBabyId, t0, null))
            measurements.upsert(Measurement(RecordId("m-leo"), SecondBabyId, t0, weightGrams = 3000))
            observations.upsert(
                io.github.smellouk.littlebloom.core.model.Observation(
                    RecordId("o-leo"),
                    SecondBabyId,
                    t0,
                    io.github.smellouk.littlebloom.core.model.ObservationCategory.CHOKING,
                    "x",
                ),
            )

            assertEquals(listOf("mila"), feedings.observeAll(FixtureBabyId).first().map { it.id.value })
            assertEquals(
                listOf(
                    "mila",
                ),
                feedings.observeBetween(FixtureBabyId, t0 - 1.hours, t0 + 3.hours).first().map {
                    it.id.value
                },
            )
            assertEquals(
                "mila",
                feedings
                    .observeLatest(FixtureBabyId)
                    .first()
                    ?.id
                    ?.value,
            )
            assertNull(feedings.observeRunning(FixtureBabyId).first())
            assertEquals(
                "leo-run",
                feedings
                    .observeRunning(SecondBabyId)
                    .first()
                    ?.id
                    ?.value,
            )
            assertEquals(listOf("leo-run"), feedings.observeRunningAllBabies().first().map { it.id.value })
            assertEquals(emptyList(), diapers.observeAll(FixtureBabyId).first())
            assertEquals(emptyList(), diapers.observeBetween(FixtureBabyId, t0 - 1.hours, t0 + 1.hours).first())
            assertNull(sleeps.observeRunning(FixtureBabyId).first())
            assertEquals(emptyList(), sleeps.observeBetween(FixtureBabyId, t0 - 1.hours, t0 + 1.hours).first())
            assertNull(measurements.observeLatestWeight(FixtureBabyId).first())
            assertEquals(emptyList(), observations.observeRecent(FixtureBabyId, 5).first())
            assertEquals(1, observations.observeAll(SecondBabyId).first().size)
        }

    @Test
    fun upsert_existingRecordWithOtherBabyId_keepsOriginalBaby() =
        runTest {
            val repo = SqlFeedingRepository(db, clock, dispatchers())
            repo.upsert(feeding("a", t0))

            repo.upsert(feeding("a", t0).copy(babyId = SecondBabyId, note = "edited"))

            assertEquals(FixtureBabyId, repo.get(RecordId("a"))?.babyId)
            assertEquals("edited", repo.get(RecordId("a"))?.note)
        }

    @Test
    fun deleteWithRecords_removesOnlyThatBabysRowsAndPlan() =
        runTest {
            val d = dispatchers()
            val babies = SqlBabyRepository(db, AttachmentFiles(temp.dirs), clock, d)
            val feedings = SqlFeedingRepository(db, clock, d)
            val reminders = SqlReminderRepository(db, clock, d)
            babies.save(Baby(FixtureBabyId, "Mila", LocalDate(2026, 1, 1)))
            babies.save(Baby(SecondBabyId, "Leo", LocalDate(2026, 1, 1), position = 1))
            feedings.upsert(feeding("mila", t0))
            feedings.upsert(feeding("leo", t0).copy(babyId = SecondBabyId))
            reminders.savePlan(FixtureBabyId, ReminderPlan(enabled = true, interval = 3.hours))
            reminders.savePlan(SecondBabyId, ReminderPlan(enabled = true, interval = 2.hours))

            babies.deleteWithRecords(SecondBabyId)

            assertEquals(listOf(FixtureBabyId), babies.observeBabies().first().map { it.id })
            assertEquals(
                listOf("mila"),
                db.feedingQueries
                    .selectAllBabies()
                    .executeAsList()
                    .map { it.id },
            )
            assertEquals(ReminderPlan.Initial, reminders.observePlan(SecondBabyId).first())
            assertEquals(3.hours, reminders.observePlan(FixtureBabyId).first().interval)
        }

    @Test
    fun reminderRepository_plansArePerBaby() =
        runTest {
            val repo = SqlReminderRepository(db, clock, dispatchers())
            repo.savePlan(FixtureBabyId, ReminderPlan(enabled = true, interval = 3.hours))
            repo.saveState(SecondBabyId, ReminderState(snoozeUntil = t0))

            assertEquals(ReminderPlan.Initial, repo.observePlan(SecondBabyId).first())
            assertEquals(ReminderState(), repo.observeState(FixtureBabyId).first())
            assertEquals(t0, repo.observeState(SecondBabyId).first().snoozeUntil)
        }

    @Test
    fun reminderRepository_defaultsAndRoundTrips() =
        runTest {
            val repo = SqlReminderRepository(db, clock, dispatchers())
            val plan =
                ReminderPlan(
                    enabled = true,
                    interval = 150.minutes,
                    intervalAnchor = IntervalAnchor.END,
                    fixedTimes = listOf(LocalTime(6, 30), LocalTime(22, 0)),
                    pausedUntil = t0,
                    quietHours = QuietHours(LocalTime(22, 30), LocalTime(7, 0)),
                )
            repo.observePlan(FixtureBabyId).test {
                assertEquals(ReminderPlan.Initial, awaitItem())
                repo.savePlan(FixtureBabyId, plan)
                assertEquals(plan, awaitItem())
            }
            val state = ReminderState(lastFiredAt = t0, snoozeUntil = t0 + 10.minutes, lastFixedFiredAt = t0 + 1.hours)
            repo.observeState(FixtureBabyId).test {
                assertEquals(ReminderState(), awaitItem())
                repo.saveState(FixtureBabyId, state)
                assertEquals(state, awaitItem())
            }
        }

    @Test
    fun legalConsentAccept_sameVersionTwice_keepsOneEntryNewestFirst() =
        runTest {
            val repo = SqlLegalConsentRepository(db, clock, dispatchers())
            repo.accept(LegalConsent(LegalDocument.DISCLAIMER, 1, t0))
            repo.accept(LegalConsent(LegalDocument.TERMS, 1, t0 + 1.minutes))
            repo.accept(LegalConsent(LegalDocument.DISCLAIMER, 1, t0 + 2.minutes))
            repo.observeConsents().test {
                assertEquals(
                    listOf(
                        LegalConsent(LegalDocument.DISCLAIMER, 1, t0 + 2.minutes),
                        LegalConsent(LegalDocument.TERMS, 1, t0 + 1.minutes),
                    ),
                    awaitItem(),
                )
            }
        }

    @Test
    fun purgeDeleted_removesOnlyRowsDeletedBeforeRetention() =
        runTest {
            val d = dispatchers()
            val repo = SqlFeedingRepository(db, clock, d)
            repo.upsert(feeding("old", t0))
            repo.upsert(feeding("recent", t0 + 1.hours))
            repo.upsert(feeding("live", t0 + 2.hours))
            repo.delete(RecordId("old"))
            clock.advanceBy(20.days)
            repo.delete(RecordId("recent"))
            clock.advanceBy(11.days)

            val purged = SqlDataPurger(db, AttachmentFiles(temp.dirs), clock, d).purgeDeleted()

            assertEquals(1L, purged)
            // "recent" is still there (soft-deleted), "old" is gone for good.
            assertEquals(1L, db.feedingQueries.purgeDeletedBefore(Long.MAX_VALUE).value)
            assertEquals(
                listOf("live"),
                db.feedingQueries
                    .selectAllBabies()
                    .executeAsList()
                    .map { it.id },
            )
        }
}
