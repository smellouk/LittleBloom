package io.github.smellouk.littlebloom.core.data.repository

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.maintenance.SqlDataPurger
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.testing.TestClock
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
            repo.observeAll().test {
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
            repo.observeBetween(t0, t0 + 2.hours).test {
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
                    startedAt = t0 + 2.hours,
                    activeSide = BreastSide.LEFT,
                    activeSideStartedAt = t0 + 2.hours,
                )
            repo.observeRunning().test {
                assertNull(awaitItem())
                repo.upsert(running)
                assertEquals(running, awaitItem())
                repo.upsert(running.copy(endedAt = t0 + 3.hours, activeSide = null, activeSideStartedAt = null))
                assertNull(awaitItem())
            }
            repo.observeLatest().test { assertEquals("run", awaitItem()?.id?.value) }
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
            val row = db.feedingQueries.selectAll().executeAsList()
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
            repo.upsert(Sleep(RecordId("endsAtFrom"), from - 2.hours, from))
            repo.upsert(Sleep(RecordId("crossesFrom"), from - 1.hours, from + 1.hours))
            repo.upsert(Sleep(RecordId("inside"), from + 2.hours, from + 3.hours))
            repo.upsert(Sleep(RecordId("crossesTo"), to - 1.hours, to + 1.hours))
            repo.upsert(Sleep(RecordId("startsAtTo"), to, to + 1.hours))
            repo.upsert(Sleep(RecordId("running"), from - 5.hours, null))
            repo.observeBetween(from, to).test {
                assertEquals(
                    listOf("crossesTo", "inside", "crossesFrom", "running"),
                    awaitItem().map { it.id.value },
                )
            }
            repo.observeRunning().test { assertEquals("running", awaitItem()?.id?.value) }
        }

    @Test
    fun diaperObserveBetween_halfOpenAndNewestFirst() =
        runTest {
            val repo = SqlDiaperRepository(db, clock, dispatchers())
            repo.upsert(Diaper(RecordId("a"), t0, DiaperKind.WET))
            repo.upsert(Diaper(RecordId("b"), t0 + 1.hours, DiaperKind.BOTH, "n"))
            repo.upsert(Diaper(RecordId("c"), t0 + 2.hours, DiaperKind.DIRTY))
            repo.observeBetween(t0, t0 + 2.hours).test {
                assertEquals(listOf("b", "a"), awaitItem().map { it.id.value })
                repo.delete(RecordId("a"))
                assertEquals(listOf("b"), awaitItem().map { it.id.value })
            }
            assertEquals(Diaper(RecordId("b"), t0 + 1.hours, DiaperKind.BOTH, "n"), repo.get(RecordId("b")))
        }

    @Test
    fun measurementObserveLatestWeight_skipsEntriesWithoutWeight() =
        runTest {
            val repo = SqlMeasurementRepository(db, clock, dispatchers())
            repo.observeLatestWeight().test {
                assertNull(awaitItem())
                repo.upsert(Measurement(RecordId("w"), t0, weightGrams = 3500))
                assertEquals(3500, awaitItem()?.weightGrams)
                repo.upsert(Measurement(RecordId("len"), t0 + 1.days, lengthMm = 520))
                assertEquals("w", awaitItem()?.id?.value)
                repo.delete(RecordId("w"))
                assertNull(awaitItem())
            }
            repo.observeAll().test { assertEquals(listOf("len"), awaitItem().map { it.id.value }) }
        }

    @Test
    fun babySave_upsertsAndObserves() =
        runTest {
            val repo = SqlBabyRepository(db, clock, dispatchers())
            val baby = Baby(RecordId("baby"), "Mila", LocalDate(2026, 1, 1), 3400, 510)
            repo.observeBaby().test {
                assertNull(awaitItem())
                repo.save(baby)
                assertEquals(baby, awaitItem())
                repo.save(baby.copy(name = "Mila Sophie"))
                assertEquals("Mila Sophie", awaitItem()?.name)
            }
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
                )
            repo.observePlan().test {
                assertEquals(ReminderPlan.Initial, awaitItem())
                repo.savePlan(plan)
                assertEquals(plan, awaitItem())
            }
            val state = ReminderState(lastFiredAt = t0, snoozeUntil = t0 + 10.minutes, lastFixedFiredAt = t0 + 1.hours)
            repo.observeState().test {
                assertEquals(ReminderState(), awaitItem())
                repo.saveState(state)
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
                    .selectAll()
                    .executeAsList()
                    .map { it.id },
            )
        }
}
