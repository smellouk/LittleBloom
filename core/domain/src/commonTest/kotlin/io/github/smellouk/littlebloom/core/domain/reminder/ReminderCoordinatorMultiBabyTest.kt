package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import io.github.smellouk.littlebloom.core.testing.FakeAlarmScheduler
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeReminderRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FakeUpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.core.testing.aSecondBaby
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Reminders per baby (PRD FR-25, docs/REMINDERS.md §3): twins have independent plans and alarms. */
class ReminderCoordinatorMultiBabyTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun berlin(iso: String): Instant = LocalDateTime.parse(iso).toInstant(berlin)

    private val clock = TestClock(berlin("2026-05-10T09:00"))
    private val zone = TestTimeZoneProvider(berlin)
    private val babies = FakeBabyRepository(listOf(aBaby(), aSecondBaby()))
    private val feedings = FakeFeedingRepository()
    private val reminders = FakeReminderRepository()
    private val alarms = FakeAlarmScheduler()
    private val settings = FakeSettingsRepository()
    private val upcoming = FakeUpcomingAlarmScheduler()

    private fun TestScope.subject() =
        ReminderCoordinator(
            babies,
            feedings,
            FakeSleepRepository(),
            reminders,
            alarms,
            clock,
            zone,
            backgroundScope,
            settings,
            upcoming,
        )

    private val mila = FixtureBabyId
    private val leo = SecondBabyId

    private fun interval(hours: Int) = ReminderPlan(enabled = true, interval = hours.hours)

    @Test
    fun privacyChanged_reschedulesPlannedSnoozeAndUpcomingWithoutChangingBabyRouting() =
        runTest {
            val subject = subject()
            reminders.planOf(mila).value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(12, 0)))
            reminders.planOf(leo).value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(13, 0)))
            subject.start()
            runCurrent()
            assertEquals("Mila", alarms.names[mila])
            assertEquals("Leo", alarms.names[leo])
            val originalTimes = alarms.scheduledByBaby.toMap()
            settings.update { it.copy(showBabyNameOnLockScreen = false) }
            runCurrent()
            assertEquals("", alarms.names[mila])
            assertEquals("", alarms.names[leo])
            assertEquals("", upcoming.names[mila])
            assertEquals("", upcoming.names[leo])
            assertEquals(originalTimes, alarms.scheduledByBaby)
            subject.snooze(leo, 10.minutes)
            assertEquals("", alarms.names[leo])
            assertNotNull(alarms.scheduledAt(leo, AlarmSlot.SNOOZE))
            settings.update { it.copy(showBabyNameOnLockScreen = true) }
            runCurrent()
            assertEquals("Mila", alarms.names[mila])
            assertEquals("Leo", upcoming.names[leo])
        }

    @Test
    fun reconcile_twoBabies_schedulesEachFromOwnPlanAndFeedings() =
        runTest {
            reminders.planOf(mila).value = interval(3)
            reminders.planOf(leo).value = interval(2)
            feedings.upsert(aFeeding(babyId = mila, startedAt = berlin("2026-05-10T08:00")))
            feedings.upsert(aFeeding(babyId = leo, startedAt = berlin("2026-05-10T08:30")))

            subject().reconcile()

            assertEquals(berlin("2026-05-10T11:00"), alarms.scheduledAt(mila, AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-10T10:30"), alarms.scheduledAt(leo, AlarmSlot.PLANNED))
            assertEquals("Mila", alarms.names[mila])
            assertEquals("Leo", alarms.names[leo])
        }

    @Test
    fun reconcile_otherBabysFeeding_doesNotMoveThisBabysReminder() =
        runTest {
            reminders.planOf(mila).value = interval(3)
            feedings.upsert(aFeeding(babyId = mila, startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()

            feedings.upsert(aFeeding(babyId = leo, startedAt = berlin("2026-05-10T08:50")))
            c.reconcile()

            assertEquals(berlin("2026-05-10T11:00"), alarms.scheduledAt(mila, AlarmSlot.PLANNED))
            assertNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_oneBaby_recordsOnlyThatBabysState() =
        runTest {
            reminders.planOf(mila).value = interval(3)
            reminders.planOf(leo).value = interval(3)
            feedings.upsert(aFeeding(babyId = mila, startedAt = berlin("2026-05-10T08:00")))
            feedings.upsert(aFeeding(babyId = leo, startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            clock.current = berlin("2026-05-10T11:00")

            assertTrue(c.onAlarmFired(leo, AlarmSlot.PLANNED))

            assertEquals(berlin("2026-05-10T11:00"), reminders.stateOf(leo).value.lastFiredAt)
            assertNull(reminders.stateOf(mila).value.lastFiredAt)
            assertNotNull(alarms.scheduledAt(mila, AlarmSlot.PLANNED))
            assertNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))
        }

    @Test
    fun snooze_oneBaby_leavesOtherBabysAlarmsAlone() =
        runTest {
            reminders.planOf(mila).value = interval(3)
            reminders.planOf(leo).value = interval(3)
            val c = subject()

            c.snooze(leo, 10.minutes)

            assertEquals(clock.now() + 10.minutes, alarms.scheduledAt(leo, AlarmSlot.SNOOZE))
            assertNull(alarms.scheduledAt(mila, AlarmSlot.SNOOZE))
            assertNull(reminders.stateOf(mila).value.snoozeUntil)
        }

    @Test
    fun startFeedingFromReminder_whileOtherBabyFeeds_startsTandemFeed() =
        runTest {
            reminders.planOf(leo).value = interval(3)
            val milaFeed = aRunningFeeding(babyId = mila, startedAt = clock.now() - 5.minutes)
            feedings.upsert(milaFeed)

            subject().startFeedingFromReminder(leo, BreastSide.RIGHT)

            val running = feedings.observeRunningAllBabies().first()
            assertEquals(setOf(mila, leo), running.map { it.babyId }.toSet())
            assertEquals(milaFeed, feedings.observeRunning(mila).first())
            assertEquals(BreastSide.RIGHT, feedings.observeRunning(leo).first()?.activeSide)
        }

    @Test
    fun reconcile_archivedBaby_cancelsAllItsAlarms() =
        runTest {
            reminders.planOf(leo).value = interval(3)
            reminders.stateOf(leo).value = ReminderState(snoozeUntil = berlin("2026-05-10T09:10"))
            feedings.upsert(aFeeding(babyId = leo, startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            assertNotNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))

            babies.save(aSecondBaby().copy(archivedAt = clock.now()))
            c.reconcile()

            assertNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))
            assertNull(alarms.scheduledAt(leo, AlarmSlot.SNOOZE))
            assertNull(upcoming.scheduledByBaby[leo])
        }

    @Test
    fun reconcile_deletedBaby_cancelsAlarmsItScheduledBefore() =
        runTest {
            reminders.planOf(leo).value = interval(3)
            feedings.upsert(aFeeding(babyId = leo, startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            assertNotNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))

            babies.deleteWithRecords(leo)
            c.reconcile()

            assertNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))
        }

    @Test
    fun start_babyDeleted_cancelsItsAlarmsWithoutExplicitReconcile() =
        runTest {
            reminders.planOf(leo).value = interval(3)
            feedings.upsert(aFeeding(babyId = leo, startedAt = berlin("2026-05-10T08:00")))
            subject().start()
            runCurrent()
            assertNotNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))

            babies.deleteWithRecords(leo)
            runCurrent()

            assertNull(alarms.scheduledAt(leo, AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_unknownBaby_isStaleAndCancelled() =
        runTest {
            val c = subject()
            val ghost =
                io.github.smellouk.littlebloom.core.model
                    .RecordId("deleted-baby")

            assertFalse(c.onAlarmFired(ghost, AlarmSlot.PLANNED))

            assertTrue(alarms.calls.contains(FakeAlarmScheduler.Call.Cancel(AlarmSlot.PLANNED, ghost)))
            assertEquals(null, c.babyName(ghost))
        }

    @Test
    fun reconcile_upcomingFixedTimes_splitLimitBetweenBabies() =
        runTest {
            val fixed = ReminderPlan(enabled = true, fixedTimes = (0..23).map { LocalTime(it, 15) })
            reminders.planOf(mila).value = fixed
            reminders.planOf(leo).value = fixed

            subject().reconcile()

            val limit = ReminderCoordinator.upcomingLimitFor(2)
            assertEquals(ReminderPlanner.UPCOMING_LIMIT / 2, limit)
            assertTrue(upcoming.scheduledByBaby.getValue(mila).size <= limit)
            assertTrue(upcoming.scheduledByBaby.getValue(leo).size <= limit)
            // Per baby: PLANNED + SNOOZE + upcoming stays well within iOS's 64 pending requests.
            assertTrue(2 * (limit + 2) <= 64)
        }

    @Test
    fun observeOutlook_isPerBaby() =
        runTest {
            reminders.planOf(mila).value = interval(3)
            feedings.upsert(aFeeding(babyId = mila, startedAt = berlin("2026-05-10T08:00")))

            val c = subject()

            assertEquals(
                ReminderOutlook.Scheduled(berlin("2026-05-10T11:00"), ReminderSource.INTERVAL),
                c.observeOutlook(mila).first(),
            )
            assertEquals(ReminderOutlook.Disabled, c.observeOutlook(leo).first())
        }
}
