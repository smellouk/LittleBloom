package io.github.smellouk.littlebloom.core.domain.reminder

import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.UpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Keeps every baby's two OS alarm slots in sync with that baby's reminder plan, feedings and
 * reminder state (docs/REMINDERS.md §3). Each non-archived baby has its own plan and alarms; an
 * archived or deleted baby has none. All operations are serialized and [reconcile] is idempotent.
 *
 * When [upcomingAlarmScheduler] is bound (iOS), every reconcile also hands it each baby's upcoming
 * fixed-time occurrences beyond the PLANNED one, so fixed times keep firing while the app doesn't
 * run. The total stays within iOS's pending-notification limit however many babies there are.
 */
public class ReminderCoordinator(
    private val babyRepository: BabyRepository,
    private val feedingRepository: FeedingRepository,
    sleepRepository: SleepRepository,
    private val reminderRepository: ReminderRepository,
    private val alarmScheduler: AlarmScheduler,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository,
    private val upcomingAlarmScheduler: UpcomingAlarmScheduler? = null,
) : ReminderActions {
    private fun alertName(baby: Baby): String =
        baby.name.takeIf { settingsRepository.currentSettings.showBabyNameOnLockScreen }.orEmpty()

    private val mutex = Mutex()
    private val feedingSession = FeedingSessionUseCases(feedingRepository, clock, sleepRepository)
    private var observeJob: Job? = null
    private val reconcileCount = MutableStateFlow(0L)

    /** Babies this process scheduled alarms for; a baby that disappears gets its alarms cancelled. */
    private val knownBabies = mutableSetOf<RecordId>()

    /**
     * Starts observing babies, plans and feedings; every change triggers [reconcile]. Calling it
     * again while already observing does nothing.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    public fun start(): Job {
        observeJob?.takeIf { it.isActive }?.let { return it }
        val job =
            scope.launch {
                babyRepository
                    .observeBabies()
                    .flatMapLatest { babies ->
                        if (babies.isEmpty()) {
                            flowOf(emptyList())
                        } else {
                            combine(babies.map(::observeInputs)) { it.toList() }
                        }
                    }.combine(settingsRepository.observeSettings()) { inputs, settings ->
                        inputs to settings.showBabyNameOnLockScreen
                    }.distinctUntilChanged()
                    .collect { reconcile() }
            }
        observeJob = job
        return job
    }

    private fun observeInputs(baby: Baby): Flow<Any> =
        if (baby.isArchived) {
            flowOf(baby)
        } else {
            combine(
                reminderRepository.observePlan(baby.id),
                feedingRepository.observeLatest(baby.id),
                feedingRepository.observeRunning(baby.id),
            ) { plan, latest, running -> listOf(baby, plan, latest, running) }
        }

    /**
     * The next-reminder state of [babyId] for the UI, recomputed whenever its plan, feedings or
     * reminder state change, and after every reconcile (so a time or time-zone change shows the
     * same instant as the alarm).
     */
    public fun observeOutlook(babyId: RecordId): Flow<ReminderOutlook> =
        combine(
            reminderRepository.observePlan(babyId),
            feedingRepository.observeLatest(babyId),
            feedingRepository.observeRunning(babyId),
            reminderRepository.observeState(babyId),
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
        mutex.withLock { reconcileAllLocked() }
    }

    override suspend fun onAlarmFired(
        babyId: RecordId,
        slot: AlarmSlot,
    ): Boolean =
        mutex.withLock {
            val baby = liveBaby(babyId)
            if (baby == null) {
                // Deleted or archived since the alarm was set: nothing to remind about.
                cancelAllLocked(babyId)
                return@withLock false
            }
            val snapshot = snapshot(babyId)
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
                                babyId,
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
                        val valid =
                            snapshot.plan.enabled &&
                                snoozeUntil != null &&
                                snoozeUntil <= snapshot.now &&
                                ReminderPlanner.afterQuietHours(
                                    snapshot.now,
                                    snapshot.plan.quietHours,
                                    timeZoneProvider.current(),
                                ) ==
                                snapshot.now
                        if (valid) reminderRepository.saveState(babyId, snapshot.state.copy(snoozeUntil = null))
                        valid
                    }
                }
            reconcileBabyLocked(baby, upcomingLimit())
            reconcileCount.update { it + 1 }
            fired
        }

    override suspend fun snooze(
        babyId: RecordId,
        duration: Duration,
    ) {
        require(duration > Duration.ZERO) { "Snooze duration must be positive" }
        mutex.withLock {
            val baby = liveBaby(babyId) ?: return@withLock
            val quiet = reminderRepository.observePlan(babyId).first().quietHours
            val until = ReminderPlanner.afterQuietHours(clock.now() + duration, quiet, timeZoneProvider.current())
            val state = reminderRepository.observeState(babyId).first()
            reminderRepository.saveState(babyId, state.copy(snoozeUntil = until))
            alarmScheduler.schedule(babyId, alertName(baby), AlarmSlot.SNOOZE, until)
            knownBabies += babyId
        }
    }

    override suspend fun startFeedingFromReminder(
        babyId: RecordId,
        side: BreastSide?,
    ) {
        mutex.withLock {
            val baby = liveBaby(babyId) ?: return@withLock
            if (feedingRepository.observeRunning(babyId).first() == null) {
                feedingSession.start(babyId, side ?: feedingSession.suggestedNextSide(babyId))
            }
            val state = reminderRepository.observeState(babyId).first()
            if (state.snoozeUntil != null) reminderRepository.saveState(babyId, state.copy(snoozeUntil = null))
            alarmScheduler.cancel(babyId, AlarmSlot.SNOOZE)
            reconcileBabyLocked(baby, upcomingLimit())
            reconcileCount.update { it + 1 }
        }
    }

    override suspend fun babyName(babyId: RecordId): String? = liveBaby(babyId)?.name

    private suspend fun liveBaby(babyId: RecordId): Baby? = babyRepository.get(babyId)?.takeUnless { it.isArchived }

    private suspend fun reconcileAllLocked() {
        val babies = babyRepository.observeBabies().first()
        val limit = upcomingLimit(babies)
        babies.forEach { baby -> if (baby.isArchived) cancelAllLocked(baby.id) else reconcileBabyLocked(baby, limit) }
        val present = babies.map { it.id }.toSet()
        (knownBabies - present).forEach { cancelAllLocked(it) }
        reconcileCount.update { it + 1 }
    }

    private suspend fun reconcileBabyLocked(
        baby: Baby,
        upcomingLimit: Int,
    ) {
        knownBabies += baby.id
        val snapshot = snapshot(baby.id)
        val next =
            ReminderPlanner.nextReminder(
                plan = snapshot.plan,
                lastFeeding = snapshot.latest,
                ongoingFeeding = snapshot.running != null,
                now = snapshot.now,
                timeZone = timeZoneProvider.current(),
                lastFiredAnchor = snapshot.state.lastFiredAt,
            )
        if (next != null) {
            alarmScheduler.schedule(baby.id, alertName(baby), AlarmSlot.PLANNED, next)
        } else {
            alarmScheduler.cancel(baby.id, AlarmSlot.PLANNED)
        }
        upcomingAlarmScheduler?.let { scheduleUpcoming(it, baby, snapshot, next, upcomingLimit) }

        val snoozeUntil = snapshot.state.snoozeUntil
        when {
            !snapshot.plan.enabled -> {
                if (snoozeUntil != null) reminderRepository.saveState(baby.id, snapshot.state.copy(snoozeUntil = null))
                alarmScheduler.cancel(baby.id, AlarmSlot.SNOOZE)
            }
            // A snooze missed while the device was off fires as soon as possible, like an overdue interval.
            snoozeUntil != null ->
                alarmScheduler.schedule(
                    baby.id,
                    alertName(baby),
                    AlarmSlot.SNOOZE,
                    ReminderPlanner.afterQuietHours(
                        maxOf(snoozeUntil, snapshot.now),
                        snapshot.plan.quietHours,
                        timeZoneProvider.current(),
                    ),
                )
            else -> alarmScheduler.cancel(baby.id, AlarmSlot.SNOOZE)
        }
    }

    private suspend fun cancelAllLocked(babyId: RecordId) {
        alarmScheduler.cancel(babyId, AlarmSlot.PLANNED)
        alarmScheduler.cancel(babyId, AlarmSlot.SNOOZE)
        upcomingAlarmScheduler?.cancelUpcoming(babyId)
        knownBabies -= babyId
    }

    /** Every fixed occurrence after now except the one already in the PLANNED slot. */
    private suspend fun scheduleUpcoming(
        scheduler: UpcomingAlarmScheduler,
        baby: Baby,
        snapshot: Snapshot,
        planned: Instant?,
        limit: Int,
    ) {
        val upcoming =
            ReminderPlanner
                .upcomingFixedTimes(snapshot.plan, snapshot.now, timeZoneProvider.current(), limit = limit)
                .filter { it != planned }
        if (upcoming.isEmpty()) {
            scheduler.cancelUpcoming(
                baby.id,
            )
        } else {
            scheduler.scheduleUpcoming(baby.id, alertName(baby), upcoming)
        }
    }

    private suspend fun upcomingLimit(babies: List<Baby>? = null): Int {
        val active = (babies ?: babyRepository.observeBabies().first()).count { !it.isArchived }
        return upcomingLimitFor(active)
    }

    private suspend fun snapshot(babyId: RecordId): Snapshot =
        Snapshot(
            plan = reminderRepository.observePlan(babyId).first(),
            state = reminderRepository.observeState(babyId).first(),
            latest = feedingRepository.observeLatest(babyId).first(),
            running = feedingRepository.observeRunning(babyId).first(),
            now = clock.now(),
        )

    private class Snapshot(
        val plan: ReminderPlan,
        val state: ReminderState,
        val latest: Feeding?,
        val running: Feeding?,
        val now: Instant,
    )

    public companion object {
        /**
         * Upcoming fixed-time alarms per baby: [ReminderPlanner.UPCOMING_LIMIT] shared by all
         * non-archived babies, so PLANNED + SNOOZE + upcoming of every baby stay below iOS's limit
         * of 64 pending local notifications.
         */
        public fun upcomingLimitFor(activeBabies: Int): Int =
            (ReminderPlanner.UPCOMING_LIMIT / activeBabies.coerceAtLeast(1)).coerceAtLeast(MIN_UPCOMING)

        private const val MIN_UPCOMING = 4
    }
}
