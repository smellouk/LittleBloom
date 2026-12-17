package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.domain.time.localDate
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.offsetAt
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Why the next reminder fires. */
public enum class ReminderSource { INTERVAL, FIXED_TIME }

/** Why reminders are enabled but no reminder is scheduled (SCREENS.md §5 "No reminder scheduled"). */
public enum class NoReminderReason {
    /** Neither an interval nor any fixed time is configured. */
    NOT_CONFIGURED,

    /** Interval mode, but no feeding has been recorded yet. */
    NO_FEEDING_YET,

    /** Interval mode and a feeding is running: the next one is planned after this feeding. */
    FEEDING_RUNNING,

    /** The interval reminder for the latest feeding already fired; next one after the next feeding. */
    ALREADY_FIRED,
}

/** What the UI shows about the next reminder. */
public sealed interface ReminderOutlook {
    public data object Disabled : ReminderOutlook

    public data class Scheduled(
        val at: Instant,
        val source: ReminderSource,
        /** Set while a pause is active (`pausedUntil > now`). */
        val pausedUntil: Instant? = null,
    ) : ReminderOutlook

    public data class NotScheduled(
        val reason: NoReminderReason,
        val pausedUntil: Instant? = null,
    ) : ReminderOutlook
}

/** A reminder that is due at the moment an alarm fires. */
public data class DueReminder(
    val source: ReminderSource,
    /** The raw interval candidate (`anchor + interval`) to store as `lastFiredAt`, if interval-driven. */
    val intervalCandidate: Instant?,
    /** The fixed-time occurrence that is due (to store as `lastFixedFiredAt`), if any. */
    val fixedOccurrence: Instant? = null,
)

/** Pure implementation of docs/REMINDERS.md §2. */
public object ReminderPlanner {
    /** How late a fixed-time alarm may be delivered and still count as that fixed time firing. */
    public val FixedTimeGrace: Duration = 2.hours

    internal fun afterQuietHours(at: Instant, quiet: QuietHours?, zone: TimeZone): Instant {
        val local = at.toLocalDateTime(zone)
        if (quiet == null || local.time !in quiet) return at
        val endDate = if (local.time >= quiet.end) local.date.plus(1, DateTimeUnit.DAY) else local.date
        val end = endDate.atTimeIn(quiet.end, zone)
        // During the second occurrence of a repeated hour, resolve the end using the current offset.
        return if (end > at) end else kotlinx.datetime.LocalDateTime(endDate, quiet.end).toInstant(zone.offsetAt(at))
    }

    /** The exact §2 signature: next reminder instant, or null. */
    public fun nextReminder(
        plan: ReminderPlan,
        lastFeeding: Feeding?,
        ongoingFeeding: Boolean,
        now: Instant,
        timeZone: TimeZone,
        lastFiredAnchor: Instant?,
    ): Instant? =
        (outlook(plan, lastFeeding, ongoingFeeding, now, timeZone, lastFiredAnchor) as? ReminderOutlook.Scheduled)?.at

    public fun outlook(
        plan: ReminderPlan,
        lastFeeding: Feeding?,
        ongoingFeeding: Boolean,
        now: Instant,
        timeZone: TimeZone,
        lastFiredAnchor: Instant?,
    ): ReminderOutlook {
        if (!plan.enabled) return ReminderOutlook.Disabled
        val activePause = plan.pausedUntil?.takeIf { it > now }

        var intervalAt: Instant? = null
        var intervalReason: NoReminderReason? = null
        if (plan.interval != null) {
            val raw = intervalCandidate(plan, lastFeeding)
            when {
                ongoingFeeding || (raw == null && lastFeeding?.isRunning == true) ->
                    intervalReason = NoReminderReason.FEEDING_RUNNING
                raw == null -> intervalReason = NoReminderReason.NO_FEEDING_YET
                raw == lastFiredAnchor -> intervalReason = NoReminderReason.ALREADY_FIRED
                else -> {
                    // Overdue and not fired yet → fire now.
                    val effective = maxOf(raw, now)
                    intervalAt = afterQuietHours(maxOf(effective, activePause ?: effective), plan.quietHours, timeZone)
                }
            }
        }

        val fixedAt =
            nextFixedTime(
                plan.fixedTimes,
                after = now,
                notBefore = activePause,
                timeZone = timeZone,
                quiet = plan.quietHours,
            )

        return when {
            intervalAt != null && (fixedAt == null || intervalAt <= fixedAt) ->
                ReminderOutlook.Scheduled(intervalAt, ReminderSource.INTERVAL, activePause)
            fixedAt != null -> ReminderOutlook.Scheduled(fixedAt, ReminderSource.FIXED_TIME, activePause)
            else -> ReminderOutlook.NotScheduled(intervalReason ?: NoReminderReason.NOT_CONFIGURED, activePause)
        }
    }

    /** `anchor(lastFeeding) + interval`, or null if interval mode is off or there is no anchor. */
    public fun intervalCandidate(
        plan: ReminderPlan,
        lastFeeding: Feeding?,
    ): Instant? {
        val interval = plan.interval ?: return null
        val feeding = lastFeeding ?: return null
        val anchor =
            when (plan.intervalAnchor) {
                IntervalAnchor.START -> feeding.startedAt
                IntervalAnchor.END -> feeding.endedAt ?: return null
            }
        return anchor + interval
    }

    /**
     * The next occurrence of any of [fixedTimes] in [timeZone] strictly after [after] and not before
     * [notBefore]. Non-existent local times are shifted forward; ambiguous ones use the first occurrence.
     */
    public fun nextFixedTime(
        fixedTimes: List<LocalTime>,
        after: Instant,
        notBefore: Instant?,
        timeZone: TimeZone,
        quiet: QuietHours? = null,
    ): Instant? {
        if (fixedTimes.isEmpty()) return null
        val reference = maxOf(after, notBefore ?: after)
        val firstDate = reference.localDate(timeZone).minus(1, DateTimeUnit.DAY)
        return (0..3)
            .asSequence()
            .map { firstDate.plus(it, DateTimeUnit.DAY) }
            .flatMap { date -> fixedTimes.asSequence().map { date.atTimeIn(it, timeZone) } }
            .filter { afterQuietHours(it, quiet, timeZone) == it }
            .filter { it > after && (notBefore == null || it >= notBefore) }
            .minOrNull()
    }

    /**
     * The next fixed-time occurrences of [plan] strictly after [now], at most [limit] of them and
     * none later than [horizon] after the reminders resume (`max(now, pausedUntil)`). Same rules as
     * [nextFixedTime]: DST-safe, occurrences inside an active pause are skipped. Empty when the plan
     * is disabled or has no fixed times. Sorted and distinct.
     */
    public fun upcomingFixedTimes(
        plan: ReminderPlan,
        now: Instant,
        timeZone: TimeZone,
        horizon: Duration = UpcomingHorizon,
        limit: Int = UPCOMING_LIMIT,
    ): List<Instant> {
        if (!plan.enabled || plan.fixedTimes.isEmpty() || limit <= 0) return emptyList()
        val activePause = plan.pausedUntil?.takeIf { it > now }
        val start = activePause ?: now
        val end = start + horizon
        val firstDate = start.localDate(timeZone).minus(1, DateTimeUnit.DAY)
        val lastDate = end.localDate(timeZone).plus(1, DateTimeUnit.DAY)
        return generateSequence(firstDate) { it.plus(1, DateTimeUnit.DAY) }
            .takeWhile { it <= lastDate }
            .flatMap { date -> plan.fixedTimes.asSequence().map { date.atTimeIn(it, timeZone) } }
            .filter { afterQuietHours(it, plan.quietHours, timeZone) == it }
            .filter { it > now && (activePause == null || it >= activePause) && it <= end }
            .distinct()
            .sorted()
            .take(limit)
            .toList()
    }

    /** How far ahead [upcomingFixedTimes] looks by default. */
    public val UpcomingHorizon: Duration = 7.days

    /**
     * Default cap for [upcomingFixedTimes]. With PLANNED and SNOOZE this stays well below iOS's
     * limit of 64 pending local notifications.
     */
    public const val UPCOMING_LIMIT: Int = 30

    /**
     * What is due when an alarm fires at [now], or null if the alarm is stale (nothing is due).
     * An interval reminder is due when its candidate is at or before [now], hasn't fired yet and no
     * pause is active. A fixed-time reminder is due when one of the fixed times passed within
     * [fixedTimeGrace], was not inside a pause and is later than [lastFixedFired] (the occurrence
     * already delivered), so duplicate or stale deliveries are rejected.
     */
    public fun due(
        plan: ReminderPlan,
        lastFeeding: Feeding?,
        ongoingFeeding: Boolean,
        now: Instant,
        timeZone: TimeZone,
        lastFiredAnchor: Instant?,
        lastFixedFired: Instant? = null,
        fixedTimeGrace: Duration = FixedTimeGrace,
    ): DueReminder? {
        if (!plan.enabled || afterQuietHours(now, plan.quietHours, timeZone) != now) return null
        val pausedUntil = plan.pausedUntil
        if (pausedUntil != null && pausedUntil > now) return null

        val interval =
            intervalCandidate(plan, lastFeeding)
                ?.takeIf { !ongoingFeeding && it != lastFiredAnchor && it <= now }
        val fixed = dueFixedOccurrence(plan, now, timeZone, lastFixedFired, fixedTimeGrace)
        return when {
            interval != null -> DueReminder(ReminderSource.INTERVAL, interval, fixed)
            fixed != null -> DueReminder(ReminderSource.FIXED_TIME, null, fixed)
            else -> null
        }
    }

    private fun dueFixedOccurrence(
        plan: ReminderPlan,
        now: Instant,
        timeZone: TimeZone,
        lastFixedFired: Instant?,
        grace: Duration,
    ): Instant? {
        if (plan.fixedTimes.isEmpty()) return null
        val windowStart = now - grace
        val pausedUntil = plan.pausedUntil
        val firstDate = windowStart.localDate(timeZone).minus(1, DateTimeUnit.DAY)
        return (0..3)
            .asSequence()
            .map { firstDate.plus(it, DateTimeUnit.DAY) }
            .flatMap { date -> plan.fixedTimes.asSequence().map { date.atTimeIn(it, timeZone) } }
            .filter { at ->
                afterQuietHours(at, plan.quietHours, timeZone) == at &&
                    at > windowStart &&
                    at <= now &&
                    (pausedUntil == null || at >= pausedUntil) &&
                    (lastFixedFired == null || at > lastFixedFired)
            }.maxOrNull()
    }
}
