package io.github.smellouk.littlebloom.feature.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.feature.feeding.everySecond
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

enum class ReminderMode { INTERVAL, FIXED }

enum class PausePreset { ONE_HOUR, UNTIL_SIX, UNTIL_TOMORROW }

data class ReminderSettingsUiState(
    val today: LocalDate,
    val loading: Boolean = true,
    val enabled: Boolean = false,
    val mode: ReminderMode = ReminderMode.INTERVAL,
    val intervalHours: String = "",
    val intervalMinutes: String = "",
    /** The interval that is saved in the plan (shown in words). */
    val interval: Duration? = null,
    val intervalInvalid: Boolean = false,
    val anchor: IntervalAnchor = IntervalAnchor.START,
    val fixedTimes: List<LocalTime> = emptyList(),
    val quietHours: QuietHours? = null,
    val pausedUntil: LocalDateTime? = null,
    val status: ReminderStatus = ReminderStatus.Initial,
    /** Shown after trying to turn reminders on without an interval or time. */
    val enableError: Boolean = false,
    val notificationsGranted: Boolean = true,
    /** Where each pause preset would end, so buttons can name it ("Until tomorrow 06:00"). */
    val pauseEnds: Map<PausePreset, LocalDateTime> = emptyMap(),
) {
    /**
     * Issues for the banner. "Notifications off" keeps its settings link even when the Allow row is
     * shown, because the system prompt may not be shown again after a denial.
     */
    val bannerIssues: List<ReminderIssue> get() = status.issues
}

sealed interface ReminderSettingsAction {
    data class SetEnabled(
        val enabled: Boolean,
    ) : ReminderSettingsAction

    data class SelectMode(
        val mode: ReminderMode,
    ) : ReminderSettingsAction

    data class IntervalHoursChanged(
        val text: String,
    ) : ReminderSettingsAction

    data class IntervalMinutesChanged(
        val text: String,
    ) : ReminderSettingsAction

    data class AnchorChanged(
        val anchor: IntervalAnchor,
    ) : ReminderSettingsAction

    data class AddFixedTime(
        val time: LocalTime,
    ) : ReminderSettingsAction

    data class RemoveFixedTime(
        val time: LocalTime,
    ) : ReminderSettingsAction

    data class Pause(
        val preset: PausePreset,
    ) : ReminderSettingsAction

    data class PauseUntil(
        val time: LocalTime,
    ) : ReminderSettingsAction

    data class SetQuietHours(val hours: QuietHours?) : ReminderSettingsAction

    data object Resume : ReminderSettingsAction

    data class OpenIssueSettings(
        val issue: ReminderIssue,
    ) : ReminderSettingsAction

    data object RequestNotifications : ReminderSettingsAction

    data object Resumed : ReminderSettingsAction

    data object Back : ReminderSettingsAction

    data object OpenEmergency : ReminderSettingsAction
}

/**
 * Reminder settings (SCREENS.md §5). There is no default interval: the parent enters the one from
 * their healthcare professional. One mode at a time; switching mode clears the other one in the plan.
 * Every valid change is saved immediately. Reminders are per baby: this edits the active baby's
 * plan (the header names the baby with two or more).
 */
class ReminderSettingsViewModel(
    private val activeBaby: ActiveBabyProvider,
    private val repository: ReminderRepository,
    private val reminderStatus: ReminderStatusProvider,
    private val notificationPermission: NotificationPermissionRequester,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val draft = MutableStateFlow<Draft?>(null)
    private val notificationsGranted = MutableStateFlow(true)
    private val mutex = Mutex()

    private val minuteTicks = ticks.map { clock.now().epochSeconds / SECONDS_PER_MINUTE }.distinctUntilChanged().map { }

    val state: StateFlow<ReminderSettingsUiState> =
        combine(
            activeBaby.flatMapActive(ReminderPlan.Initial) { repository.observePlan(it) },
            reminderStatus.observe(minuteTicks),
            draft,
            notificationsGranted,
        ) { plan, status, draft, granted ->
            val timeZone = timeZoneProvider.current()
            val now = clock.now()
            val d = draft ?: Draft.from(plan)
            ReminderSettingsUiState(
                today = clock.today(timeZone),
                loading = false,
                enabled = plan.enabled,
                mode = d.mode,
                intervalHours = d.hours,
                intervalMinutes = d.minutes,
                interval = plan.interval,
                intervalInvalid = d.intervalInvalid,
                anchor = plan.intervalAnchor,
                fixedTimes = plan.fixedTimes.sorted(),
                quietHours = plan.quietHours,
                pausedUntil = plan.pausedUntil?.takeIf { it > now }?.toLocalDateTime(timeZone),
                status = status,
                enableError = d.enableError,
                notificationsGranted = granted,
                pauseEnds = PausePreset.entries.associateWith { pauseEnd(it).toLocalDateTime(timeZone) },
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            ReminderSettingsUiState(today = clock.today(timeZoneProvider.current())),
        )

    init {
        viewModelScope.launch {
            val babyId = activeBaby.activeBabyId() ?: return@launch
            val plan = repository.observePlan(babyId).first()
            draft.compareAndSet(null, Draft.from(plan))
        }
        refreshPermission()
    }

    fun onAction(action: ReminderSettingsAction) {
        when (action) {
            is ReminderSettingsAction.SetEnabled -> setEnabled(action.enabled)
            is ReminderSettingsAction.SelectMode -> selectMode(action.mode)
            is ReminderSettingsAction.IntervalHoursChanged -> intervalChanged(hours = action.text.digits(2))
            is ReminderSettingsAction.IntervalMinutesChanged -> intervalChanged(minutes = action.text.digits(2))
            is ReminderSettingsAction.AnchorChanged -> updatePlan { it.copy(intervalAnchor = action.anchor) }
            is ReminderSettingsAction.AddFixedTime ->
                updatePlan { it.copy(fixedTimes = (it.fixedTimes + action.time).distinct().sorted(), interval = null) }
                    .also { clearEnableError() }
            is ReminderSettingsAction.RemoveFixedTime ->
                updatePlan {
                    it.copy(
                        fixedTimes = it.fixedTimes - action.time,
                    )
                }
            is ReminderSettingsAction.Pause -> updatePlan { it.copy(pausedUntil = pauseEnd(action.preset)) }
            is ReminderSettingsAction.PauseUntil -> updatePlan { it.copy(pausedUntil = nextOccurrence(action.time)) }
            is ReminderSettingsAction.SetQuietHours -> updatePlan { it.copy(quietHours = action.hours) }
            ReminderSettingsAction.Resume -> updatePlan { it.copy(pausedUntil = null) }
            is ReminderSettingsAction.OpenIssueSettings -> reminderStatus.openSettingsFor(action.issue)
            ReminderSettingsAction.RequestNotifications ->
                viewModelScope.launch { notificationsGranted.value = notificationPermission.request() }
            ReminderSettingsAction.Resumed -> {
                reminderStatus.refreshHealth()
                refreshPermission()
            }
            ReminderSettingsAction.Back, ReminderSettingsAction.OpenEmergency -> Unit
        }
    }

    private fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            mutex.withLock {
                val babyId = activeBaby.activeBabyId() ?: return@withLock
                val plan = repository.observePlan(babyId).first()
                if (!enabled) {
                    repository.savePlan(babyId, plan.copy(enabled = false))
                    return@withLock
                }
                val configured = plan.interval != null || plan.fixedTimes.isNotEmpty()
                if (!configured) {
                    draft.update { (it ?: Draft.from(plan)).copy(enableError = true) }
                    return@withLock
                }
                repository.savePlan(babyId, plan.copy(enabled = true))
                if (!notificationPermission.isGranted()) {
                    notificationsGranted.value = notificationPermission.request()
                }
            }
        }
    }

    private fun selectMode(mode: ReminderMode) {
        viewModelScope.launch {
            mutex.withLock {
                val babyId = activeBaby.activeBabyId() ?: return@withLock
                val plan = repository.observePlan(babyId).first()
                val current = draft.value ?: Draft.from(plan)
                // Re-selecting the active mode must not touch the saved plan.
                if (current.mode == mode) return@withLock
                draft.value = current.copy(mode = mode, enableError = false)
                val updated =
                    when (mode) {
                        // Switching mode cancels the other mode's schedule (SCREENS.md §5 state table).
                        ReminderMode.FIXED -> plan.copy(interval = null, fixedTimes = current.fixedTimesBackup)
                        ReminderMode.INTERVAL ->
                            plan.copy(
                                interval = parseInterval(current.hours, current.minutes),
                                fixedTimes = emptyList(),
                            )
                    }
                val backup = if (mode == ReminderMode.INTERVAL) plan.fixedTimes else current.fixedTimesBackup
                draft.update { it?.copy(fixedTimesBackup = backup) }
                repository.savePlan(babyId, updated)
            }
        }
    }

    private fun intervalChanged(
        hours: String? = null,
        minutes: String? = null,
    ) {
        val plan0 = state.value
        val current = draft.value ?: Draft(ReminderMode.INTERVAL, plan0.intervalHours, plan0.intervalMinutes)
        val next = current.copy(hours = hours ?: current.hours, minutes = minutes ?: current.minutes)
        val parsed = parseInterval(next.hours, next.minutes)
        val blank = next.hours.isBlank() && next.minutes.isBlank()
        draft.value = next.copy(intervalInvalid = parsed == null && !blank, enableError = false)
        if (parsed != null || blank) {
            updatePlan { it.copy(interval = parsed, fixedTimes = emptyList()) }
        }
    }

    private fun clearEnableError() {
        draft.update { it?.copy(enableError = false) }
    }

    private fun updatePlan(transform: (ReminderPlan) -> ReminderPlan) {
        viewModelScope.launch {
            mutex.withLock {
                val babyId = activeBaby.activeBabyId() ?: return@withLock
                val plan = repository.observePlan(babyId).first()
                val updated = transform(plan)
                if (updated != plan) repository.savePlan(babyId, updated)
            }
        }
    }

    private fun refreshPermission() {
        viewModelScope.launch { notificationsGranted.value = notificationPermission.isGranted() }
    }

    private fun pauseEnd(preset: PausePreset): Instant {
        val now = clock.now()
        val timeZone = timeZoneProvider.current()
        return when (preset) {
            PausePreset.ONE_HOUR -> now + 1.hours
            PausePreset.UNTIL_SIX -> nextOccurrence(LocalTime(PAUSE_MORNING_HOUR, 0))
            PausePreset.UNTIL_TOMORROW ->
                clock
                    .today(
                        timeZone,
                    ).plus(DatePeriod(days = 1))
                    .atTimeIn(LocalTime(0, 0), timeZone)
        }
    }

    /** The next time the wall clock shows [time], strictly after now. */
    private fun nextOccurrence(time: LocalTime): Instant {
        val timeZone = timeZoneProvider.current()
        val now = clock.now()
        val today = clock.today(timeZone)
        val candidate = today.atTimeIn(time, timeZone)
        return if (candidate > now) candidate else today.plus(DatePeriod(days = 1)).atTimeIn(time, timeZone)
    }

    private data class Draft(
        val mode: ReminderMode,
        val hours: String = "",
        val minutes: String = "",
        val intervalInvalid: Boolean = false,
        val enableError: Boolean = false,
        /** Fixed times to restore when switching back to fixed mode. */
        val fixedTimesBackup: List<LocalTime> = emptyList(),
    ) {
        companion object {
            fun from(plan: ReminderPlan): Draft {
                val interval = plan.interval
                return Draft(
                    mode =
                        if (interval == null &&
                            plan.fixedTimes.isNotEmpty()
                        ) {
                            ReminderMode.FIXED
                        } else {
                            ReminderMode.INTERVAL
                        },
                    hours = interval?.inWholeHours?.toString().orEmpty(),
                    minutes = interval?.let { (it.inWholeMinutes % 60).toString() }.orEmpty(),
                    fixedTimesBackup = plan.fixedTimes,
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val SECONDS_PER_MINUTE = 60
        private const val PAUSE_MORNING_HOUR = 6
        private const val MAX_HOURS = 24
        private const val MAX_MINUTES = 59

        /**
         * Parses the interval inputs: hours 0–24, minutes 0–59, more than zero and at most 24 h in total.
         * Blank fields count as 0. Returns null when invalid or zero.
         */
        fun parseInterval(
            hours: String,
            minutes: String,
        ): Duration? {
            val h = if (hours.isBlank()) 0 else hours.toIntOrNull() ?: return null
            val m = if (minutes.isBlank()) 0 else minutes.toIntOrNull() ?: return null
            if (h !in 0..MAX_HOURS || m !in 0..MAX_MINUTES) return null
            val total = h.hours + m.minutes
            return total.takeIf { it > Duration.ZERO && it <= MAX_HOURS.hours }
        }
    }
}

private fun String.digits(max: Int): String = filter { it.isDigit() }.take(max)
