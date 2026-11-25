package io.github.smellouk.littlebloom.feature.reminders

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.domain.reminder.NoReminderReason
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderCoordinator
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderOutlook
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** What the reminder card says (DESIGN_SYSTEM.md §8.7). Times are local wall-clock values. */
sealed interface ReminderLine {
    /** Nothing configured yet → "Set up". */
    data object NotSetUp : ReminderLine

    /** Configured but switched off → "Turn on". */
    data object Off : ReminderLine

    data class Scheduled(
        val at: LocalDateTime,
    ) : ReminderLine

    data class Paused(
        val until: LocalDateTime,
    ) : ReminderLine

    /** On, but no future alert exists; [reason] explains why. */
    data class NoneScheduled(
        val reason: NoReminderReason,
        val fixedTimesMode: Boolean,
    ) : ReminderLine
}

/** Schedule state + delivery capability, shown together on Home, Feeding and Reminder settings. */
data class ReminderStatus(
    val line: ReminderLine,
    val snoozedUntil: LocalDateTime? = null,
    val issues: List<ReminderIssue> = emptyList(),
    val enabled: Boolean = false,
) {
    /** The delivery banner is shown only while reminders are on (or paused). */
    val showDeliveryProblems: Boolean get() = enabled && issues.isNotEmpty()

    companion object {
        val Initial: ReminderStatus = ReminderStatus(ReminderLine.NotSetUp)

        fun of(
            outlook: ReminderOutlook,
            plan: ReminderPlan,
            state: ReminderState,
            issues: List<ReminderIssue>,
            now: Instant,
            timeZone: TimeZone,
        ): ReminderStatus {
            val configured = plan.interval != null || plan.fixedTimes.isNotEmpty()
            val activePause = plan.pausedUntil?.takeIf { it > now }
            val line =
                when {
                    outlook is ReminderOutlook.Disabled -> if (configured) ReminderLine.Off else ReminderLine.NotSetUp
                    !configured -> ReminderLine.NotSetUp
                    activePause != null -> ReminderLine.Paused(activePause.toLocalDateTime(timeZone))
                    outlook is ReminderOutlook.Scheduled -> ReminderLine.Scheduled(outlook.at.toLocalDateTime(timeZone))
                    outlook is ReminderOutlook.NotScheduled ->
                        if (outlook.reason == NoReminderReason.NOT_CONFIGURED) {
                            ReminderLine.NotSetUp
                        } else {
                            ReminderLine.NoneScheduled(outlook.reason, fixedTimesMode = plan.interval == null)
                        }
                    else -> ReminderLine.NotSetUp
                }
            return ReminderStatus(
                line = line,
                snoozedUntil =
                    state.snoozeUntil
                        ?.takeIf { plan.enabled && it > now }
                        ?.toLocalDateTime(timeZone),
                issues = issues,
                enabled = plan.enabled,
            )
        }
    }
}

/**
 * Combines the coordinator's outlook with the plan, the reminder state and the device health checks
 * for the active baby (reminders are per baby). Only depends on core:domain, so view models can
 * use it.
 */
class ReminderStatusProvider(
    private val activeBaby: ActiveBabyProvider,
    private val coordinator: ReminderCoordinator,
    private val repository: ReminderRepository,
    private val health: ReminderHealthProvider,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    /** [ticks] re-evaluates pause/snooze expiry and the time zone. */
    fun observe(ticks: Flow<Unit>): Flow<ReminderStatus> =
        activeBaby
            .flatMapActive(ReminderStatus.Initial) { babyId ->
                combine(
                    coordinator.observeOutlook(babyId),
                    repository.observePlan(babyId),
                    repository.observeState(babyId),
                    health.observeIssues(),
                    ticks.onStart { emit(Unit) },
                ) { outlook, plan, state, issues, _ ->
                    ReminderStatus.of(outlook, plan, state, issues, clock.now(), timeZoneProvider.current())
                }
            }.distinctUntilChanged()

    fun observePlan(): Flow<ReminderPlan> =
        activeBaby.flatMapActive(
            ReminderPlan.Initial,
        ) { repository.observePlan(it) }

    fun refreshHealth() {
        health.refresh()
    }

    fun openSettingsFor(issue: ReminderIssue) {
        health.openSettingsFor(issue)
    }

    /** "Turn on" from the card: only if something is configured (no default interval exists). */
    suspend fun turnOn() {
        val babyId = activeBaby.activeBabyId() ?: return
        val plan = repository.observePlan(babyId).first()
        if (plan.interval != null || plan.fixedTimes.isNotEmpty()) {
            repository.savePlan(babyId, plan.copy(enabled = true))
        }
    }

    /** "Resume" from the card: ends the active baby's pause now. */
    suspend fun resume() {
        val babyId = activeBaby.activeBabyId() ?: return
        val plan = repository.observePlan(babyId).first()
        if (plan.pausedUntil != null) repository.savePlan(babyId, plan.copy(pausedUntil = null))
    }
}
