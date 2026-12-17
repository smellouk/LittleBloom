package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ReminderPlannerTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun berlin(iso: String): Instant = LocalDateTime.parse(iso).toInstant(berlin)

    private fun t(
        hour: Int,
        minute: Int = 0,
    ) = LocalTime(hour, minute)

    private fun plan(
        interval: Duration? = null,
        anchor: IntervalAnchor = IntervalAnchor.START,
        fixed: List<LocalTime> = emptyList(),
        pausedUntil: Instant? = null,
        enabled: Boolean = true,
    ) = ReminderPlan(enabled, interval, anchor, fixed, pausedUntil)

    @Test
    fun quietHoursSkipNightlyFixedTimesAndResumeIntervalsAtTheEnd() {
        val quiet = QuietHours(t(22), t(7))
        val now = berlin("2026-03-28T22:00")
        val end = berlin("2026-03-29T07:00")
        val fixed = plan(fixed = listOf(t(22), t(2), t(7))).copy(quietHours = quiet)
        assertEquals(end, ReminderPlanner.nextReminder(fixed, null, false, now, berlin, null))
        assertEquals(end, ReminderPlanner.upcomingFixedTimes(fixed, now, berlin).first())
        assertNull(ReminderPlanner.due(fixed, null, false, now, berlin, null))
        val interval = plan(interval = 1.hours).copy(quietHours = quiet)
        val feed = feeding("2026-03-28T21:15")
        assertEquals(end, ReminderPlanner.nextReminder(interval, feed, false, now, berlin, null))
        assertEquals(ReminderSource.INTERVAL, ReminderPlanner.due(interval, feed, false, end, berlin, null)?.source)
    }

    private fun feeding(
        start: String,
        minutes: Int = 30,
    ): Feeding = aFeeding(startedAt = berlin(start), leftDuration = minutes.minutes)

    private fun outlook(
        plan: ReminderPlan,
        now: Instant,
        lastFeeding: Feeding? = null,
        ongoing: Boolean = false,
        lastFired: Instant? = null,
        zone: TimeZone = berlin,
    ) = ReminderPlanner.outlook(plan, lastFeeding, ongoing, now, zone, lastFired)

    private fun next(
        plan: ReminderPlan,
        now: Instant,
        lastFeeding: Feeding? = null,
        ongoing: Boolean = false,
        lastFired: Instant? = null,
        zone: TimeZone = berlin,
    ) = ReminderPlanner.nextReminder(plan, lastFeeding, ongoing, now, zone, lastFired)

    // --- disabled / not configured ---

    @Test
    fun nextReminder_disabled_returnsNull() {
        val p = plan(interval = 3.hours, fixed = listOf(t(14)), enabled = false)
        val now = berlin("2026-05-10T09:00")
        assertNull(next(p, now, feeding("2026-05-10T08:00")))
        assertEquals(ReminderOutlook.Disabled, outlook(p, now, feeding("2026-05-10T08:00")))
    }

    @Test
    fun outlook_enabledWithoutIntervalOrTimes_notConfigured() {
        val result = outlook(plan(), berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00"))
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.NOT_CONFIGURED), result)
    }

    // --- interval only ---

    @Test
    fun nextReminder_intervalOnlyAnchorStart_isStartPlusInterval() {
        val result = outlook(plan(interval = 3.hours), berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00"))
        assertEquals(ReminderOutlook.Scheduled(berlin("2026-05-10T11:00"), ReminderSource.INTERVAL), result)
    }

    @Test
    fun nextReminder_intervalOnlyAnchorEnd_isEndPlusInterval() {
        val p = plan(interval = 3.hours, anchor = IntervalAnchor.END)
        assertEquals(
            berlin("2026-05-10T11:30"),
            next(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00", minutes = 30)),
        )
    }

    @Test
    fun outlook_intervalWithoutFeeding_noFeedingYet() {
        val result = outlook(plan(interval = 3.hours), berlin("2026-05-10T09:00"))
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.NO_FEEDING_YET), result)
    }

    @Test
    fun outlook_feedingRunning_suppressesInterval() {
        val running = aRunningFeeding(startedAt = berlin("2026-05-10T08:50"))
        val result = outlook(plan(interval = 3.hours), berlin("2026-05-10T09:00"), running, ongoing = true)
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.FEEDING_RUNNING), result)
    }

    @Test
    fun outlook_feedingRunningAnchorStart_stillSuppressesInterval() {
        // Previous finished feeding would give a candidate, but a running feeding suppresses it.
        val result =
            outlook(plan(interval = 3.hours), berlin("2026-05-10T09:00"), feeding("2026-05-10T07:00"), ongoing = true)
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.FEEDING_RUNNING), result)
    }

    @Test
    fun outlook_endAnchorWithRunningLatestFeeding_feedingRunning() {
        val running = aRunningFeeding(startedAt = berlin("2026-05-10T08:50"))
        val result = outlook(plan(interval = 3.hours, anchor = IntervalAnchor.END), berlin("2026-05-10T09:00"), running)
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.FEEDING_RUNNING), result)
    }

    @Test
    fun nextReminder_feedingRunningWithFixedTimes_fixedTimeStillApplies() {
        val p = plan(interval = 3.hours, fixed = listOf(t(14)))
        val running = aRunningFeeding(startedAt = berlin("2026-05-10T08:50"))
        val result = outlook(p, berlin("2026-05-10T09:00"), running, ongoing = true)
        assertEquals(ReminderOutlook.Scheduled(berlin("2026-05-10T14:00"), ReminderSource.FIXED_TIME), result)
    }

    @Test
    fun nextReminder_overdueNotFired_firesNow() {
        val now = berlin("2026-05-10T12:00")
        assertEquals(now, next(plan(interval = 3.hours), now, feeding("2026-05-10T08:00")))
    }

    @Test
    fun nextReminder_overdueFiredForOtherCandidate_firesNow() {
        val now = berlin("2026-05-10T12:00")
        assertEquals(
            now,
            next(plan(interval = 3.hours), now, feeding("2026-05-10T08:00"), lastFired = berlin("2026-05-10T08:00")),
        )
    }

    @Test
    fun nextReminder_overdueAlreadyFired_noIntervalCandidate() {
        val now = berlin("2026-05-10T12:00")
        val result =
            outlook(plan(interval = 3.hours), now, feeding("2026-05-10T08:00"), lastFired = berlin("2026-05-10T11:00"))
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.ALREADY_FIRED), result)
    }

    @Test
    fun nextReminder_alreadyFiredThenNewFeeding_newCandidate() {
        val now = berlin("2026-05-10T12:00")
        val result =
            next(plan(interval = 3.hours), now, feeding("2026-05-10T11:30"), lastFired = berlin("2026-05-10T11:00"))
        assertEquals(berlin("2026-05-10T14:30"), result)
    }

    @Test
    fun nextReminder_alreadyFiredWithFixedTimes_fixedTimeNext() {
        val now = berlin("2026-05-10T12:00")
        val p = plan(interval = 3.hours, fixed = listOf(t(18)))
        assertEquals(
            berlin("2026-05-10T18:00"),
            next(p, now, feeding("2026-05-10T08:00"), lastFired = berlin("2026-05-10T11:00")),
        )
    }

    @Test
    fun nextReminder_candidateExactlyNow_firesNow() {
        val now = berlin("2026-05-10T11:00")
        assertEquals(now, next(plan(interval = 3.hours), now, feeding("2026-05-10T08:00")))
    }

    @Test
    fun nextReminder_editedLastFeeding_recomputedFromNewStart() {
        val now = berlin("2026-05-10T09:00")
        val p = plan(interval = 3.hours)
        assertEquals(berlin("2026-05-10T11:00"), next(p, now, feeding("2026-05-10T08:00")))
        assertEquals(berlin("2026-05-10T11:30"), next(p, now, feeding("2026-05-10T08:30")))
    }

    @Test
    fun nextReminder_deletedLastFeeding_usesPreviousFeeding() {
        val now = berlin("2026-05-10T09:00")
        // After the latest is deleted the caller passes the previous one; its candidate is overdue → now.
        assertEquals(now, next(plan(interval = 3.hours), now, feeding("2026-05-10T05:00")))
        assertEquals(
            ReminderOutlook.NotScheduled(NoReminderReason.NO_FEEDING_YET),
            outlook(plan(interval = 3.hours), now, lastFeeding = null),
        )
    }

    // --- fixed times ---

    @Test
    fun nextReminder_fixedOnly_nextTimeToday() {
        val p = plan(fixed = listOf(t(6), t(14), t(22)))
        assertEquals(berlin("2026-05-10T14:00"), next(p, berlin("2026-05-10T10:00")))
    }

    @Test
    fun nextReminder_fixedOnlyUnsortedTimes_earliestUpcoming() {
        val p = plan(fixed = listOf(t(22), t(6), t(14)))
        assertEquals(berlin("2026-05-10T14:00"), next(p, berlin("2026-05-10T10:00")))
    }

    @Test
    fun nextReminder_fixedTimeExactlyNow_isStrictlyAfter() {
        val p = plan(fixed = listOf(t(14), t(22)))
        assertEquals(berlin("2026-05-10T22:00"), next(p, berlin("2026-05-10T14:00")))
    }

    @Test
    fun nextReminder_fixedMidnightWrap_nextDay() {
        val p = plan(fixed = listOf(t(6), t(14), t(22)))
        assertEquals(berlin("2026-05-11T06:00"), next(p, berlin("2026-05-10T23:00")))
    }

    @Test
    fun nextReminder_fixedAtMidnight_wrapsToMidnight() {
        val p = plan(fixed = listOf(t(0)))
        assertEquals(berlin("2026-05-11T00:00"), next(p, berlin("2026-05-10T23:59")))
    }

    @Test
    fun nextReminder_fixedAcrossMonthAndYearEnd_wraps() {
        val p = plan(fixed = listOf(t(6)))
        assertEquals(berlin("2027-01-01T06:00"), next(p, berlin("2026-12-31T22:00")))
    }

    @Test
    fun nextReminder_fixedNoFeedingNeeded_scheduled() {
        val result = outlook(plan(interval = 3.hours, fixed = listOf(t(14))), berlin("2026-05-10T10:00"))
        assertEquals(ReminderOutlook.Scheduled(berlin("2026-05-10T14:00"), ReminderSource.FIXED_TIME), result)
    }

    // --- both ---

    @Test
    fun nextReminder_bothIntervalEarlier_intervalWins() {
        val p = plan(interval = 3.hours, fixed = listOf(t(14)))
        val result = outlook(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00"))
        assertEquals(ReminderOutlook.Scheduled(berlin("2026-05-10T11:00"), ReminderSource.INTERVAL), result)
    }

    @Test
    fun nextReminder_bothFixedEarlier_fixedWins() {
        val p = plan(interval = 3.hours, fixed = listOf(t(10)))
        val result = outlook(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00"))
        assertEquals(ReminderOutlook.Scheduled(berlin("2026-05-10T10:00"), ReminderSource.FIXED_TIME), result)
    }

    @Test
    fun nextReminder_bothSameInstant_reportsInterval() {
        val p = plan(interval = 3.hours, fixed = listOf(t(11)))
        val result = outlook(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00"))
        assertEquals(ReminderOutlook.Scheduled(berlin("2026-05-10T11:00"), ReminderSource.INTERVAL), result)
    }

    // --- pause ---

    @Test
    fun nextReminder_pauseActive_skipsFixedTimesBeforePauseEnd() {
        val pause = berlin("2026-05-10T15:00")
        val p = plan(fixed = listOf(t(14), t(22)), pausedUntil = pause)
        assertEquals(
            ReminderOutlook.Scheduled(berlin("2026-05-10T22:00"), ReminderSource.FIXED_TIME, pausedUntil = pause),
            outlook(p, berlin("2026-05-10T10:00")),
        )
    }

    @Test
    fun nextReminder_pauseEndsExactlyAtFixedTime_keepsThatTime() {
        val p = plan(fixed = listOf(t(14)), pausedUntil = berlin("2026-05-10T14:00"))
        assertEquals(berlin("2026-05-10T14:00"), next(p, berlin("2026-05-10T10:00")))
    }

    @Test
    fun nextReminder_pauseOverSeveralDays_takesFirstFixedTimeAfterPause() {
        val p = plan(fixed = listOf(t(8)), pausedUntil = berlin("2026-05-13T09:00"))
        assertEquals(berlin("2026-05-14T08:00"), next(p, berlin("2026-05-10T10:00")))
    }

    @Test
    fun nextReminder_pauseActive_clampsIntervalToPauseEnd() {
        val pause = berlin("2026-05-10T12:00")
        val p = plan(interval = 3.hours, pausedUntil = pause)
        assertEquals(
            ReminderOutlook.Scheduled(pause, ReminderSource.INTERVAL, pausedUntil = pause),
            outlook(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00")),
        )
    }

    @Test
    fun nextReminder_pauseActiveAndOverdue_clampsToPauseEnd() {
        val pause = berlin("2026-05-10T13:00")
        val p = plan(interval = 3.hours, pausedUntil = pause)
        assertEquals(pause, next(p, berlin("2026-05-10T12:00"), feeding("2026-05-10T08:00")))
    }

    @Test
    fun nextReminder_pauseEndsBeforeCandidate_candidateUnchanged() {
        val p = plan(interval = 3.hours, pausedUntil = berlin("2026-05-10T10:00"))
        assertEquals(berlin("2026-05-10T11:00"), next(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00")))
    }

    @Test
    fun nextReminder_pauseExpired_ignored() {
        val p = plan(interval = 3.hours, fixed = listOf(t(14)), pausedUntil = berlin("2026-05-10T08:30"))
        val result = outlook(p, berlin("2026-05-10T09:00"), feeding("2026-05-10T08:00"))
        assertEquals(
            ReminderOutlook.Scheduled(berlin("2026-05-10T11:00"), ReminderSource.INTERVAL, pausedUntil = null),
            result,
        )
    }

    @Test
    fun outlook_pauseActiveNothingScheduled_reportsPause() {
        val pause = berlin("2026-05-10T12:00")
        val result = outlook(plan(interval = 3.hours, pausedUntil = pause), berlin("2026-05-10T09:00"))
        assertEquals(ReminderOutlook.NotScheduled(NoReminderReason.NO_FEEDING_YET, pausedUntil = pause), result)
    }

    // --- DST (Europe/Berlin: 2026-03-29 02:00 → 03:00, 2026-10-25 03:00 → 02:00) ---

    @Test
    fun nextReminder_dstSpringForward_nonExistentTimeShiftedForward() {
        val p = plan(fixed = listOf(t(2, 30)))
        // 02:30 doesn't exist on 2026-03-29; it becomes 03:30 CEST = 01:30Z.
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), next(p, berlin("2026-03-28T22:00")))
    }

    @Test
    fun nextReminder_dstSpringForward_regularTimeUsesNewOffset() {
        val p = plan(fixed = listOf(t(8)))
        assertEquals(Instant.parse("2026-03-29T06:00:00Z"), next(p, berlin("2026-03-28T22:00")))
        assertEquals(Instant.parse("2026-03-28T07:00:00Z"), next(p, berlin("2026-03-27T22:00")))
    }

    @Test
    fun nextReminder_dstSpringForward_dayAfterBackToNormal() {
        val p = plan(fixed = listOf(t(2, 30)))
        assertEquals(Instant.parse("2026-03-30T00:30:00Z"), next(p, Instant.parse("2026-03-29T01:30:00Z")))
    }

    @Test
    fun nextReminder_dstFallBack_ambiguousTimeUsesFirstOccurrence() {
        val p = plan(fixed = listOf(t(2, 30)))
        // 02:30 happens twice on 2026-10-25: 00:30Z (CEST) and 01:30Z (CET). The first is used.
        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), next(p, berlin("2026-10-24T23:00")))
    }

    @Test
    fun nextReminder_dstFallBackBetweenOccurrences_doesNotFireTwice() {
        val p = plan(fixed = listOf(t(2, 30)))
        // Now = 02:45 CEST (00:45Z): the second 02:30 (CET) is not a new reminder.
        assertEquals(Instant.parse("2026-10-26T01:30:00Z"), next(p, Instant.parse("2026-10-25T00:45:00Z")))
    }

    @Test
    fun nextReminder_dstFallBack_regularTimeUsesNewOffset() {
        val p = plan(fixed = listOf(t(8)))
        assertEquals(Instant.parse("2026-10-25T07:00:00Z"), next(p, berlin("2026-10-24T22:00")))
    }

    @Test
    fun nextReminder_intervalAcrossSpringForward_usesElapsedTime() {
        // Feeding at 01:00 CET (00:00Z) + 3 h = 03:00Z = 05:00 CEST (not 04:00 wall clock).
        val start = Instant.parse("2026-03-29T00:00:00Z")
        val result = next(plan(interval = 3.hours), start + 10.minutes, aFeeding(startedAt = start))
        assertEquals(Instant.parse("2026-03-29T03:00:00Z"), result)
    }

    @Test
    fun nextReminder_intervalAcrossFallBack_usesElapsedTime() {
        val start = Instant.parse("2026-10-24T23:30:00Z")
        val result = next(plan(interval = 3.hours), start + 10.minutes, aFeeding(startedAt = start))
        assertEquals(Instant.parse("2026-10-25T02:30:00Z"), result)
    }

    // --- time-zone change ---

    @Test
    fun nextReminder_timeZoneChange_fixedTimesFollowLocalWallClock() {
        val p = plan(fixed = listOf(t(8)))
        val now = Instant.parse("2026-05-10T04:00:00Z")
        assertEquals(Instant.parse("2026-05-10T06:00:00Z"), next(p, now, zone = berlin))
        assertEquals(Instant.parse("2026-05-10T12:00:00Z"), next(p, now, zone = TimeZone.of("America/New_York")))
    }

    @Test
    fun nextReminder_timeZoneChange_intervalIsAbsolute() {
        val p = plan(interval = 3.hours)
        val f = aFeeding(startedAt = Instant.parse("2026-05-10T04:00:00Z"))
        val now = Instant.parse("2026-05-10T05:00:00Z")
        assertEquals(next(p, now, f, zone = berlin), next(p, now, f, zone = TimeZone.of("Asia/Tokyo")))
    }

    // --- nextFixedTime / intervalCandidate ---

    @Test
    fun nextFixedTime_empty_null() {
        assertNull(ReminderPlanner.nextFixedTime(emptyList(), berlin("2026-05-10T10:00"), null, berlin))
    }

    @Test
    fun intervalCandidate_noInterval_null() {
        assertNull(ReminderPlanner.intervalCandidate(plan(), feeding("2026-05-10T08:00")))
    }

    // --- due (alarm firing) ---

    private fun due(
        plan: ReminderPlan,
        now: Instant,
        lastFeeding: Feeding? = null,
        ongoing: Boolean = false,
        lastFired: Instant? = null,
        lastFixedFired: Instant? = null,
    ) = ReminderPlanner.due(plan, lastFeeding, ongoing, now, berlin, lastFired, lastFixedFired)

    @Test
    fun due_intervalReached_returnsRawCandidate() {
        val result = due(plan(interval = 3.hours), berlin("2026-05-10T11:00"), feeding("2026-05-10T08:00"))
        assertEquals(DueReminder(ReminderSource.INTERVAL, berlin("2026-05-10T11:00")), result)
    }

    @Test
    fun due_intervalNotReached_null() {
        assertNull(due(plan(interval = 3.hours), berlin("2026-05-10T10:59"), feeding("2026-05-10T08:00")))
    }

    @Test
    fun due_intervalAlreadyFired_null() {
        val p = plan(interval = 3.hours)
        assertNull(
            due(p, berlin("2026-05-10T11:05"), feeding("2026-05-10T08:00"), lastFired = berlin("2026-05-10T11:00")),
        )
    }

    @Test
    fun due_feedingRunning_intervalNotDue() {
        assertNull(
            due(plan(interval = 3.hours), berlin("2026-05-10T11:00"), feeding("2026-05-10T08:00"), ongoing = true),
        )
    }

    @Test
    fun due_fixedTimeJustPassed_fixedDue() {
        val result = due(plan(fixed = listOf(t(14))), berlin("2026-05-10T14:00"))
        assertEquals(DueReminder(ReminderSource.FIXED_TIME, null, berlin("2026-05-10T14:00")), result)
    }

    @Test
    fun due_fixedOccurrenceAlreadyDelivered_null() {
        val p = plan(fixed = listOf(t(14)))

        assertNull(due(p, berlin("2026-05-10T14:05"), lastFixedFired = berlin("2026-05-10T14:00")))
    }

    @Test
    fun due_newerFixedOccurrenceAfterDelivered_due() {
        val p = plan(fixed = listOf(t(14), t(15)))

        val result = due(p, berlin("2026-05-10T15:00"), lastFixedFired = berlin("2026-05-10T14:00"))

        assertEquals(berlin("2026-05-10T15:00"), result?.fixedOccurrence)
    }

    @Test
    fun due_intervalAndFixedTogether_reportsBothToRecord() {
        val p = plan(interval = 3.hours, fixed = listOf(t(11)))

        val result = due(p, berlin("2026-05-10T11:00"), feeding("2026-05-10T08:00"))

        assertEquals(
            DueReminder(ReminderSource.INTERVAL, berlin("2026-05-10T11:00"), berlin("2026-05-10T11:00")),
            result,
        )
    }

    @Test
    fun due_fixedTimeDeliveredLateWithinGrace_fixedDue() {
        assertEquals(
            ReminderSource.FIXED_TIME,
            due(plan(fixed = listOf(t(23, 30))), berlin("2026-05-11T00:30"))?.source,
        )
    }

    @Test
    fun due_fixedTimeLongAgo_null() {
        assertNull(due(plan(fixed = listOf(t(14))), berlin("2026-05-10T17:00")))
    }

    @Test
    fun due_pauseActive_null() {
        val p = plan(interval = 3.hours, fixed = listOf(t(14)), pausedUntil = berlin("2026-05-10T15:00"))
        assertNull(due(p, berlin("2026-05-10T14:00"), feeding("2026-05-10T08:00")))
    }

    @Test
    fun due_fixedTimeInsideEndedPause_null() {
        val p = plan(fixed = listOf(t(14)), pausedUntil = berlin("2026-05-10T14:30"))
        assertNull(due(p, berlin("2026-05-10T14:40")))
    }

    @Test
    fun due_disabled_null() {
        assertNull(
            due(plan(interval = 3.hours, enabled = false), berlin("2026-05-10T11:00"), feeding("2026-05-10T08:00")),
        )
    }

    @Test
    fun due_firedEarly_null() {
        assertNull(due(plan(fixed = listOf(t(14))), berlin("2026-05-10T13:59")))
    }

    @Test
    fun due_bothDue_prefersIntervalSoItIsRecorded() {
        val p = plan(interval = 3.hours, fixed = listOf(t(11)))
        assertEquals(ReminderSource.INTERVAL, due(p, berlin("2026-05-10T11:00"), feeding("2026-05-10T08:00"))?.source)
    }

    // --- upcoming fixed times (iOS pre-scheduling) ---

    @Test
    fun upcomingFixedTimes_twoTimes_listsBothDaysInOrderAfterNow() {
        val p = plan(fixed = listOf(t(12), t(8)))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-05-10T09:00"), berlin, horizon = 2.days)
        assertEquals(
            listOf(
                berlin("2026-05-10T12:00"),
                berlin("2026-05-11T08:00"),
                berlin("2026-05-11T12:00"),
                berlin("2026-05-12T08:00"),
            ),
            upcoming,
        )
    }

    @Test
    fun upcomingFixedTimes_manyTimes_cappedAtDefaultLimit() {
        val p = plan(fixed = listOf(t(6), t(9), t(12), t(15), t(18), t(21)))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-05-10T09:00"), berlin)
        assertEquals(ReminderPlanner.UPCOMING_LIMIT, upcoming.size)
        assertEquals(berlin("2026-05-10T12:00"), upcoming.first())
        assertEquals(upcoming.sorted().distinct(), upcoming)
    }

    @Test
    fun upcomingFixedTimes_defaultHorizon_endsAfterSevenDays() {
        val p = plan(fixed = listOf(t(8)))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-05-10T09:00"), berlin)
        assertEquals(7, upcoming.size)
        assertEquals(berlin("2026-05-17T08:00"), upcoming.last())
    }

    @Test
    fun upcomingFixedTimes_disabledOrNoFixedTimes_isEmpty() {
        val now = berlin("2026-05-10T09:00")
        val disabled = plan(fixed = listOf(t(8)), enabled = false)
        assertEquals(emptyList(), ReminderPlanner.upcomingFixedTimes(disabled, now, berlin))
        assertEquals(emptyList(), ReminderPlanner.upcomingFixedTimes(plan(interval = 3.hours), now, berlin))
    }

    @Test
    fun upcomingFixedTimes_activePause_skipsOccurrencesInsidePause() {
        val p = plan(fixed = listOf(t(8), t(12)), pausedUntil = berlin("2026-05-11T10:00"))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-05-10T09:00"), berlin, horizon = 1.days)
        assertEquals(listOf(berlin("2026-05-11T12:00"), berlin("2026-05-12T08:00")), upcoming)
    }

    @Test
    fun upcomingFixedTimes_springForward_shiftsMissingTimeForward() {
        val p = plan(fixed = listOf(t(2, 30)))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-03-28T12:00"), berlin, horizon = 2.days)
        // 02:30 doesn't exist on 2026-03-29; it becomes 03:30 CEST = 01:30Z.
        assertEquals(listOf(Instant.parse("2026-03-29T01:30:00Z"), Instant.parse("2026-03-30T00:30:00Z")), upcoming)
    }

    @Test
    fun upcomingFixedTimes_fallBack_usesFirstOccurrenceOnce() {
        val p = plan(fixed = listOf(t(2, 30)))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-10-24T12:00"), berlin, horizon = 2.days)
        assertEquals(listOf(Instant.parse("2026-10-25T00:30:00Z"), Instant.parse("2026-10-26T01:30:00Z")), upcoming)
    }

    @Test
    fun upcomingFixedTimes_limit_capsCount() {
        val p = plan(fixed = listOf(t(8), t(12)))
        val upcoming = ReminderPlanner.upcomingFixedTimes(p, berlin("2026-05-10T09:00"), berlin, limit = 3)
        assertEquals(
            listOf(berlin("2026-05-10T12:00"), berlin("2026-05-11T08:00"), berlin("2026-05-11T12:00")),
            upcoming,
        )
    }
}
