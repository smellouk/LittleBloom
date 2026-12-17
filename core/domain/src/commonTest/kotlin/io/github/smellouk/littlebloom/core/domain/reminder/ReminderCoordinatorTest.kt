package io.github.smellouk.littlebloom.core.domain.reminder

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import io.github.smellouk.littlebloom.core.testing.FakeAlarmScheduler
import io.github.smellouk.littlebloom.core.testing.FakeAlarmScheduler.Call
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeReminderRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FakeUpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import kotlinx.coroutines.CoroutineScope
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

class ReminderCoordinatorTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun berlin(iso: String): Instant = LocalDateTime.parse(iso).toInstant(berlin)

    private val clock = TestClock(berlin("2026-05-10T09:00"))
    private val zone = TestTimeZoneProvider(berlin)
    private val babies = FakeBabyRepository(aBaby())
    private val feedings = FakeFeedingRepository()
    private val reminders = FakeReminderRepository()
    private val alarms = FakeAlarmScheduler()

    private fun coordinator(scope: CoroutineScope) =
        ReminderCoordinator(
            babies,
            feedings,
            FakeSleepRepository(),
            reminders,
            alarms,
            clock,
            zone,
            scope,
            FakeSettingsRepository(),
        )

    private fun intervalPlan(
        interval: kotlin.time.Duration = 3.hours,
        fixed: List<LocalTime> = emptyList(),
        anchor: IntervalAnchor = IntervalAnchor.START,
    ) = ReminderPlan(enabled = true, interval = interval, intervalAnchor = anchor, fixedTimes = fixed)

    private fun TestScope.subject() = coordinator(backgroundScope)

    // --- reconcile ---

    @Test
    fun reconcile_intervalPlan_schedulesPlanned() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))

            subject().reconcile()

            assertEquals(berlin("2026-05-10T11:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertNull(alarms.scheduledAt(AlarmSlot.SNOOZE))
        }

    @Test
    fun reconcile_nothingScheduled_cancelsPlanned() =
        runTest {
            reminders.plan.value = intervalPlan()
            alarms.schedule(AlarmSlot.PLANNED, berlin("2026-05-10T10:00"))

            subject().reconcile()

            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(
                Call.Cancel(AlarmSlot.PLANNED),
                alarms.calls.first {
                    it.slot == AlarmSlot.PLANNED &&
                        it is Call.Cancel
                },
            )
        }

    @Test
    fun reconcile_calledTwice_isIdempotent() =
        runTest {
            reminders.plan.value = intervalPlan(fixed = listOf(LocalTime(14, 0)))
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()

            c.reconcile()
            val first = alarms.scheduled
            val stateAfterFirst = reminders.state.value
            c.reconcile()

            assertEquals(first, alarms.scheduled)
            assertEquals(stateAfterFirst, reminders.state.value)
            assertEquals(alarms.calls.take(2), alarms.calls.drop(2))
        }

    @Test
    fun reconcile_disabled_cancelsBothSlotsAndClearsSnooze() =
        runTest {
            reminders.plan.value = ReminderPlan(enabled = false, interval = 3.hours)
            reminders.state.value = ReminderState(snoozeUntil = berlin("2026-05-10T09:10"))
            alarms.schedule(AlarmSlot.PLANNED, berlin("2026-05-10T10:00"))
            alarms.schedule(AlarmSlot.SNOOZE, berlin("2026-05-10T09:10"))

            subject().reconcile()

            assertTrue(alarms.scheduled.isEmpty())
            assertNull(reminders.state.value.snoozeUntil)
        }

    @Test
    fun reconcile_pendingSnooze_reschedulesSnooze() =
        runTest {
            reminders.plan.value = intervalPlan()
            reminders.state.value = ReminderState(snoozeUntil = berlin("2026-05-10T09:10"))

            subject().reconcile()

            assertEquals(berlin("2026-05-10T09:10"), alarms.scheduledAt(AlarmSlot.SNOOZE))
        }

    @Test
    fun reconcile_missedSnoozeAfterReboot_firesNow() =
        runTest {
            reminders.plan.value = intervalPlan()
            reminders.state.value = ReminderState(snoozeUntil = berlin("2026-05-10T08:50"))

            subject().reconcile()

            assertEquals(clock.now(), alarms.scheduledAt(AlarmSlot.SNOOZE))
        }

    @Test
    fun reconcile_timeZoneChange_movesFixedTime() =
        runTest {
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(14, 0)))
            val c = subject()
            c.reconcile()
            assertEquals(Instant.parse("2026-05-10T12:00:00Z"), alarms.scheduledAt(AlarmSlot.PLANNED))

            zone.zone = TimeZone.of("Europe/London")
            c.reconcile()

            assertEquals(Instant.parse("2026-05-10T13:00:00Z"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun reconcile_overdueNotFired_schedulesNow() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T05:00")))

            subject().reconcile()

            assertEquals(clock.now(), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    // --- onAlarmFired ---

    @Test
    fun onAlarmFired_intervalDue_recordsCandidateAndCancelsPlanned() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            clock.current = berlin("2026-05-10T11:00")

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))

            assertEquals(berlin("2026-05-10T11:00"), reminders.state.value.lastFiredAt)
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_overdueDeliveredLate_recordsRawCandidate() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T05:00")))
            val c = subject()
            c.reconcile()

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))

            assertEquals(berlin("2026-05-10T08:00"), reminders.state.value.lastFiredAt)
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_intervalDueWithFixedTimes_schedulesNextFixedTime() =
        runTest {
            reminders.plan.value = intervalPlan(fixed = listOf(LocalTime(18, 0)))
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            clock.current = berlin("2026-05-10T11:00")

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))

            assertEquals(berlin("2026-05-10T18:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_fixedTime_schedulesNextOccurrenceAndKeepsLastFired() =
        runTest {
            val previouslyFired = berlin("2026-05-10T07:00")
            reminders.plan.value = intervalPlan(fixed = listOf(LocalTime(14, 0)))
            reminders.state.value = ReminderState(lastFiredAt = previouslyFired)
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T04:00")))
            val c = subject()
            clock.current = berlin("2026-05-10T14:00")

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))

            // The interval candidate (07:00) already fired, so only the next fixed time remains.
            assertEquals(previouslyFired, reminders.state.value.lastFiredAt)
            assertEquals(berlin("2026-05-10T14:00"), reminders.state.value.lastFixedFiredAt)
            assertEquals(berlin("2026-05-11T14:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_fixedTimeDeliveredTwice_secondIsStale() =
        runTest {
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(14, 0)))
            val c = subject()
            clock.current = berlin("2026-05-10T14:00")

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
            clock.advanceBy(1.minutes)
            assertFalse(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_staleIntervalAfterFixedTimeFired_rejected() =
        runTest {
            reminders.plan.value = intervalPlan(fixed = listOf(LocalTime(10, 0)))
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            clock.current = berlin("2026-05-10T10:00")
            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
            // A feeding at 10:40 moves the interval reminder from 11:00 to 13:40 …
            clock.current = berlin("2026-05-10T10:40")
            feedings.upsert(aFeeding(startedAt = clock.now(), leftDuration = 0.minutes))
            c.reconcile()
            // … but the old 11:00 alarm is still delivered: it must not be taken for the 10:00 fixed time.
            clock.current = berlin("2026-05-10T11:00")

            assertFalse(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-10T13:40"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_feedingLoggedMeanwhile_staleAndRescheduled() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            clock.current = berlin("2026-05-10T11:00")
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T10:40")))

            assertFalse(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))

            assertNull(reminders.state.value.lastFiredAt)
            assertEquals(berlin("2026-05-10T13:40"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_feedingRunning_stale() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            feedings.upsert(aRunningFeeding(startedAt = berlin("2026-05-10T10:55")))
            val c = subject()
            clock.current = berlin("2026-05-10T11:00")

            assertFalse(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_disabled_stale() =
        runTest {
            reminders.plan.value = ReminderPlan(enabled = false, interval = 3.hours)
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T05:00")))

            assertFalse(subject().onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_alreadyFired_staleNoDoubleAlert() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            clock.current = berlin("2026-05-10T11:00")

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
            assertFalse(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))
        }

    @Test
    fun onAlarmFired_snoozeDue_clearsSnoozeAndCancelsSlot() =
        runTest {
            reminders.plan.value = intervalPlan()
            val c = subject()
            c.snooze(FixtureBabyId, 10.minutes)
            clock.advanceBy(10.minutes)

            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.SNOOZE))

            assertNull(reminders.state.value.snoozeUntil)
            assertNull(alarms.scheduledAt(AlarmSlot.SNOOZE))
        }

    @Test
    fun onAlarmFired_snoozeWithoutPendingSnooze_stale() =
        runTest {
            reminders.plan.value = intervalPlan()

            assertFalse(subject().onAlarmFired(FixtureBabyId, AlarmSlot.SNOOZE))
        }

    @Test
    fun onAlarmFired_snoozeBeforeItsTime_staleAndKept() =
        runTest {
            reminders.plan.value = intervalPlan()
            val c = subject()
            c.snooze(FixtureBabyId, 10.minutes)
            clock.advanceBy(5.minutes)

            assertFalse(c.onAlarmFired(FixtureBabyId, AlarmSlot.SNOOZE))

            assertEquals(berlin("2026-05-10T09:10"), reminders.state.value.snoozeUntil)
            assertEquals(berlin("2026-05-10T09:10"), alarms.scheduledAt(AlarmSlot.SNOOZE))
        }

    // --- snooze ---

    @Test
    fun snooze_schedulesSnoozeOnly_plannedUntouched() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            val planned = alarms.scheduledAt(AlarmSlot.PLANNED)
            alarms.clearCalls()

            c.snooze(FixtureBabyId, 10.minutes)

            assertEquals(listOf<Call>(Call.Schedule(AlarmSlot.SNOOZE, berlin("2026-05-10T09:10"))), alarms.calls)
            assertEquals(planned, alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-10T09:10"), reminders.state.value.snoozeUntil)
        }

    @Test
    fun snooze_thenReconcile_plannedUnchanged() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            c.reconcile()
            c.snooze(FixtureBabyId, 15.minutes)
            c.reconcile()

            assertEquals(berlin("2026-05-10T11:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-10T09:15"), alarms.scheduledAt(AlarmSlot.SNOOZE))
        }

    // --- startFeedingFromReminder ---

    @Test
    fun startFeedingFromReminder_nullSide_usesSuggestedSide() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T05:00"), activeSide = BreastSide.LEFT))

            subject().startFeedingFromReminder(FixtureBabyId, null)

            val running = feedings.observeRunning(FixtureBabyId).first()
            assertNotNull(running)
            assertEquals(BreastSide.RIGHT, running.activeSide)
            assertEquals(clock.now(), running.startedAt)
        }

    @Test
    fun startFeedingFromReminder_explicitSide_usesIt() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T05:00"), activeSide = BreastSide.LEFT))

            subject().startFeedingFromReminder(FixtureBabyId, BreastSide.LEFT)

            assertEquals(BreastSide.LEFT, feedings.observeRunning(FixtureBabyId).first()?.activeSide)
        }

    @Test
    fun startFeedingFromReminder_noSuggestion_startsWithoutSide() =
        runTest {
            reminders.plan.value = intervalPlan()

            subject().startFeedingFromReminder(FixtureBabyId, null)

            val running = feedings.observeRunning(FixtureBabyId).first()
            assertNotNull(running)
            assertNull(running.activeSide)
        }

    @Test
    fun startFeedingFromReminder_cancelsSnoozeAndSuppressesInterval() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T05:00")))
            val c = subject()
            c.reconcile()
            c.snooze(FixtureBabyId, 10.minutes)

            c.startFeedingFromReminder(FixtureBabyId, BreastSide.RIGHT)

            assertNull(reminders.state.value.snoozeUntil)
            assertNull(alarms.scheduledAt(AlarmSlot.SNOOZE))
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun startFeedingFromReminder_feedingAlreadyRunning_doesNotStartSecond() =
        runTest {
            reminders.plan.value = intervalPlan()
            val running = aRunningFeeding(startedAt = berlin("2026-05-10T08:55"))
            feedings.upsert(running)

            subject().startFeedingFromReminder(FixtureBabyId, BreastSide.RIGHT)

            assertEquals(listOf(running), feedings.current)
        }

    // --- start(): observing ---

    @Test
    fun start_feedingLogged_reschedulesPlanned() =
        runTest {
            reminders.plan.value = intervalPlan()
            subject().start()
            runCurrent()
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))

            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:30")))
            runCurrent()

            assertEquals(berlin("2026-05-10T11:30"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun start_feedingStartedAndStopped_suppressesThenReschedulesFromEnd() =
        runTest {
            reminders.plan.value = intervalPlan(anchor = IntervalAnchor.END)
            subject().start()
            val running = aRunningFeeding(startedAt = berlin("2026-05-10T09:00"))
            feedings.upsert(running)
            runCurrent()
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))

            clock.current = berlin("2026-05-10T09:20")
            feedings.upsert(running.copy(endedAt = clock.now(), leftDuration = 20.minutes, activeSideStartedAt = null))
            runCurrent()

            assertEquals(berlin("2026-05-10T12:20"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun start_lastFeedingEdited_recomputes() =
        runTest {
            reminders.plan.value = intervalPlan()
            val latest = aFeeding(startedAt = berlin("2026-05-10T08:00"))
            feedings.upsert(latest)
            subject().start()
            runCurrent()
            assertEquals(berlin("2026-05-10T11:00"), alarms.scheduledAt(AlarmSlot.PLANNED))

            feedings.upsert(latest.copy(startedAt = berlin("2026-05-10T08:45"), endedAt = berlin("2026-05-10T08:55")))
            runCurrent()

            assertEquals(berlin("2026-05-10T11:45"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun start_lastFeedingDeleted_recomputesFromPrevious() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T07:30")))
            val latest = aFeeding(startedAt = berlin("2026-05-10T08:30"))
            feedings.upsert(latest)
            subject().start()
            runCurrent()
            assertEquals(berlin("2026-05-10T11:30"), alarms.scheduledAt(AlarmSlot.PLANNED))

            feedings.delete(latest.id)
            runCurrent()

            assertEquals(berlin("2026-05-10T10:30"), alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun start_planChanged_recomputes() =
        runTest {
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            subject().start()
            runCurrent()
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))

            reminders.savePlan(FixtureBabyId, intervalPlan(interval = 2.hours))
            runCurrent()
            assertEquals(berlin("2026-05-10T10:00"), alarms.scheduledAt(AlarmSlot.PLANNED))

            reminders.savePlan(FixtureBabyId, intervalPlan(interval = 2.hours).copy(enabled = false))
            runCurrent()
            assertNull(alarms.scheduledAt(AlarmSlot.PLANNED))
        }

    @Test
    fun start_calledTwice_returnsSameJob() =
        runTest {
            val c = subject()
            assertEquals(c.start(), c.start())
        }

    // --- outlook ---

    @Test
    fun observeOutlook_reflectsPlanAndFeedings() =
        runTest {
            reminders.plan.value = intervalPlan()
            val c = subject()
            assertEquals(
                ReminderOutlook.NotScheduled(NoReminderReason.NO_FEEDING_YET),
                c.observeOutlook(FixtureBabyId).first(),
            )

            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))

            assertEquals(
                ReminderOutlook.Scheduled(berlin("2026-05-10T11:00"), ReminderSource.INTERVAL),
                c.observeOutlook(FixtureBabyId).first(),
            )
        }

    @Test
    fun observeOutlook_timeZoneChangeThenReconcile_matchesScheduledAlarm() =
        runTest {
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(14, 0)))
            val c = subject()

            c.observeOutlook(FixtureBabyId).test {
                assertEquals(Instant.parse("2026-05-10T12:00:00Z"), (awaitItem() as ReminderOutlook.Scheduled).at)
                zone.zone = TimeZone.of("Europe/London")
                c.reconcile()

                val updated = awaitItem() as ReminderOutlook.Scheduled
                assertEquals(alarms.scheduledAt(AlarmSlot.PLANNED), updated.at)
                assertEquals(Instant.parse("2026-05-10T13:00:00Z"), updated.at)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun observeOutlook_afterIntervalFired_alreadyFired() =
        runTest {
            reminders.plan.value = intervalPlan()
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:00")))
            val c = subject()
            clock.current = berlin("2026-05-10T11:00")
            c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED)

            assertEquals(
                ReminderOutlook.NotScheduled(NoReminderReason.ALREADY_FIRED),
                c.observeOutlook(FixtureBabyId).first(),
            )
        }

    // --- upcoming fixed times (iOS) ---

    private fun TestScope.subjectWithUpcoming(upcoming: FakeUpcomingAlarmScheduler) =
        ReminderCoordinator(
            babies,
            feedings,
            FakeSleepRepository(),
            reminders,
            alarms,
            clock,
            zone,
            backgroundScope,
            FakeSettingsRepository(),
            upcoming,
        )

    @Test
    fun reconcile_fixedTimesWithUpcomingScheduler_schedulesAllButPlanned() =
        runTest {
            val upcoming = FakeUpcomingAlarmScheduler()
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(8, 0), LocalTime(12, 0)))

            subjectWithUpcoming(upcoming).reconcile()

            assertEquals(berlin("2026-05-10T12:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertFalse(berlin("2026-05-10T12:00") in upcoming.scheduled)
            assertEquals(berlin("2026-05-11T08:00"), upcoming.scheduled.first())
            assertEquals(berlin("2026-05-11T12:00"), upcoming.scheduled[1])
            assertEquals(13, upcoming.scheduled.size)
        }

    @Test
    fun reconcile_intervalBeforeFixedWithUpcomingScheduler_keepsFirstFixedInUpcoming() =
        runTest {
            val upcoming = FakeUpcomingAlarmScheduler()
            reminders.plan.value = intervalPlan(interval = 2.hours, fixed = listOf(LocalTime(12, 0)))
            feedings.upsert(aFeeding(startedAt = berlin("2026-05-10T08:30")))

            subjectWithUpcoming(upcoming).reconcile()

            assertEquals(berlin("2026-05-10T10:30"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-10T12:00"), upcoming.scheduled.first())
        }

    @Test
    fun reconcile_disabledWithUpcomingScheduler_cancelsUpcoming() =
        runTest {
            val upcoming = FakeUpcomingAlarmScheduler()
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(12, 0)))
            val c = subjectWithUpcoming(upcoming)
            c.reconcile()
            assertTrue(upcoming.scheduled.isNotEmpty())

            reminders.plan.value = reminders.plan.value.copy(enabled = false)
            c.reconcile()

            assertTrue(upcoming.scheduled.isEmpty())
            assertEquals(1, upcoming.cancelCount)
        }

    @Test
    fun reconcile_pausedWithUpcomingScheduler_skipsOccurrencesInsidePause() =
        runTest {
            val upcoming = FakeUpcomingAlarmScheduler()
            reminders.plan.value =
                ReminderPlan(
                    enabled = true,
                    fixedTimes = listOf(LocalTime(8, 0), LocalTime(12, 0)),
                    pausedUntil = berlin("2026-05-11T10:00"),
                )

            subjectWithUpcoming(upcoming).reconcile()

            assertEquals(berlin("2026-05-11T12:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-12T08:00"), upcoming.scheduled.first())
        }

    @Test
    fun onAlarmFired_upcomingOccurrenceWhileAppWasAway_recordsItAndMovesOn() =
        runTest {
            val upcoming = FakeUpcomingAlarmScheduler()
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(8, 0), LocalTime(12, 0)))
            val c = subjectWithUpcoming(upcoming)
            c.reconcile()

            // 12:00 fired (and 08:00 next day) without the app running; the parent acts at 08:05.
            clock.current = berlin("2026-05-11T08:05")
            assertTrue(c.onAlarmFired(FixtureBabyId, AlarmSlot.PLANNED))

            assertEquals(berlin("2026-05-11T08:00"), reminders.state.value.lastFixedFiredAt)
            assertEquals(berlin("2026-05-11T12:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(berlin("2026-05-12T08:00"), upcoming.scheduled.first())
        }

    @Test
    fun reconcile_withoutUpcomingScheduler_onlyUsesSlots() =
        runTest {
            reminders.plan.value = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(8, 0), LocalTime(12, 0)))

            subject().reconcile()

            assertEquals(berlin("2026-05-10T12:00"), alarms.scheduledAt(AlarmSlot.PLANNED))
            assertEquals(setOf(AlarmSlot.PLANNED, AlarmSlot.SNOOZE), alarms.calls.map { it.slot }.toSet())
        }
}
