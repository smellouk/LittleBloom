package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.UpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Keeps the two OS alarm slots in sync with the reminder plan, feedings and reminder state
 * (docs/REMINDERS.md §3). All operations are serialized and [reconcile] is idempotent.
 *
 * When [upcomingAlarmScheduler] is bound (iOS), every reconcile also hands it the upcoming fixed-time
 * occurrences beyond the PLANNED one, so fixed times keep firing while the app doesn't run.
 */
public class ReminderCoordinator(
    private val feedingRepository: FeedingRepository,
    private val reminderRepository: ReminderRepository,
    private val alarmScheduler: AlarmScheduler,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val scope: CoroutineScope,
    private val upcomingAlarmScheduler: UpcomingAlarmScheduler? = null,
) : ReminderActions {
    private val mutex = Mutex()
    private val feedingSession = FeedingSessionUseCases(feedingRepository, clock)
    private var observeJob: Job? = null
    private val reconcileCount = MutableStateFlow(0L)

    /**
     * Starts observing plan and feedings; every change triggers [reconcile]. Calling it again while
     * already observing does nothing.
     */
    public fun start(): Job {
        observeJob?.takeIf { it.isActive }?.let { return it }
        val job =
            scope.launch {
                combine(
                    reminderRepository.observePlan(),
                    feedingRepository.observeLatest(),
                    feedingRepository.observeRunning(),
                ) { plan, latest, running -> Triple(plan, latest, running) }
                    .distinctUntilChanged()
                    .collect { reconcile() }
            }
        observeJob = job
        return job
    }

    /**
     * The next-reminder state for the UI, recomputed whenever plan, feedings or reminder state change,
     * and after every reconcile (so a time or time-zone change shows the same instant as the alarm).
     */
    public fun observeOutlook(): Flow<ReminderOutlook> =
        combine(
            reminderRepository.observePlan(),
            feedingRepository.observeLatest(),
            feedingRepository.observeRunning(),
            reminderRepository.observeState(),
            reconcileCount,
        ) { plan, latest, running, state, _ ->
            ReminderPlanner.outlook(
                plan = plan,
                lastFeeding = latest,
                ongoingFeeding = running != null,
                now = clock.now(),
                timeZone = timeZoneProvider.current(),
                lastFiredAnchor = state.lastFiredAt,
            )
        }.distinctUntilChanged()

    override suspend fun reconcile() {
        mutex.withLock { reconcileLocked() }
    }

    override suspend fun onAlarmFired(slot: AlarmSlot): Boolean =
        mutex.withLock {
            val snapshot = snapshot()
            val fired =
                when (slot) {
                    AlarmSlot.PLANNED -> {
                        val due =
                            ReminderPlanner.due(
                                plan = snapshot.plan,
                                lastFeeding = snapshot.latest,
                                ongoingFeeding = snapshot.running != null,
                                now = snapshot.now,
                                timeZone = timeZoneProvider.current(),
                                lastFiredAnchor = snapshot.state.lastFiredAt,
                                lastFixedFired = snapshot.state.lastFixedFiredAt,
                            )
                        if (due != null) {
                            reminderRepository.saveState(
                                snapshot.state.copy(
                                    lastFiredAt = due.intervalCandidate ?: snapshot.state.lastFiredAt,
                                    lastFixedFiredAt = due.fixedOccurrence ?: snapshot.state.lastFixedFiredAt,
                                ),
                            )
                        }
                        due != null
                    }
                    AlarmSlot.SNOOZE -> {
                        val snoozeUntil = snapshot.state.snoozeUntil
                        val valid = snapshot.plan.enabled && snoozeUntil != null && snoozeUntil <= snapshot.now
                        if (valid) reminderRepository.saveState(snapshot.state.copy(snoozeUntil = null))
                        valid
                    }
                }
            reconcileLocked()
            fired
        }

    override suspend fun snooze(duration: Duration) {
        require(duration > Duration.ZERO) { "Snooze duration must be positive" }
        mutex.withLock {
            val until = clock.now() + duration
            val state = reminderRepository.observeState().first()
            reminderRepository.saveState(state.copy(snoozeUntil = until))
            alarmScheduler.schedule(AlarmSlot.SNOOZE, until)
        }
    }

    override suspend fun startFeedingFromReminder(side: BreastSide?) {
        mutex.withLock {
            if (feedingRepository.observeRunning().first() == null) {
                feedingSession.start(side ?: feedingSession.suggestedNextSide())
            }
            val state = reminderRepository.observeState().first()
            if (state.snoozeUntil != null) reminderRepository.saveState(state.copy(snoozeUntil = null))
            alarmScheduler.cancel(AlarmSlot.SNOOZE)
            reconcileLocked()
        }
    }

    private suspend fun reconcileLocked() {
        val snapshot = snapshot()
        val next =
            ReminderPlanner.nextReminder(
                plan = snapshot.plan,
                lastFeeding = snapshot.latest,
                ongoingFeeding = snapshot.running != null,
                now = snapshot.now,
                timeZone = timeZoneProvider.current(),
                lastFiredAnchor = snapshot.state.lastFiredAt,
            )
        if (next != null) alarmScheduler.schedule(AlarmSlot.PLANNED, next) else alarmScheduler.cancel(AlarmSlot.PLANNED)
        upcomingAlarmScheduler?.let { scheduleUpcoming(it, snapshot, next) }

        val snoozeUntil = snapshot.state.snoozeUntil
        when {
            !snapshot.plan.enabled -> {
                if (snoozeUntil != null) reminderRepository.saveState(snapshot.state.copy(snoozeUntil = null))
                alarmScheduler.cancel(AlarmSlot.SNOOZE)
            }
            // A snooze missed while the device was off fires as soon as possible, like an overdue interval.
            snoozeUntil != null -> alarmScheduler.schedule(AlarmSlot.SNOOZE, maxOf(snoozeUntil, snapshot.now))
            else -> alarmScheduler.cancel(AlarmSlot.SNOOZE)
        }
        reconcileCount.update { it + 1 }
    }

    /** Every fixed occurrence after now except the one already in the PLANNED slot. */
    private suspend fun scheduleUpcoming(
        scheduler: UpcomingAlarmScheduler,
        snapshot: Snapshot,
        planned: Instant?,
    ) {
        val upcoming =
            ReminderPlanner
                .upcomingFixedTimes(snapshot.plan, snapshot.now, timeZoneProvider.current())
                .filter { it != planned }
        if (upcoming.isEmpty()) scheduler.cancelUpcoming() else scheduler.scheduleUpcoming(upcoming)
    }

    private suspend fun snapshot(): Snapshot =
        Snapshot(
            plan = reminderRepository.observePlan().first(),
            state = reminderRepository.observeState().first(),
            latest = feedingRepository.observeLatest().first(),
            running = feedingRepository.observeRunning().first(),
            now = clock.now(),
        )

    private class Snapshot(
        val plan: ReminderPlan,
        val state: ReminderState,
        val latest: Feeding?,
        val running: Feeding?,
        val now: Instant,
    )
}
