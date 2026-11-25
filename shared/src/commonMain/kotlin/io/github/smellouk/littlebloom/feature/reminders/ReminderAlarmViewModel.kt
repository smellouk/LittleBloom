package io.github.smellouk.littlebloom.feature.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.latestFinished
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.feature.feeding.everySecond
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * "Open the alarm screen" signal from the platform (Android: the reminder's full-screen intent or a
 * tap on the reminder notification). Implemented in DI by an adapter over core:platform, which view
 * models can't import.
 */
interface AlarmScreenRequests {
    val openAlarmScreen: StateFlow<Boolean>

    /** The alarm screen was left (start, snooze, dismiss, back). */
    fun alarmScreenClosed()
}

data class ReminderAlarmUiState(
    val open: Boolean = false,
    val now: LocalTime = LocalTime(0, 0),
    val suggestedSide: BreastSide? = null,
    /** Time since the start of the last finished feeding; null when there is none. */
    val lastFeedingAgo: Duration? = null,
    val lastFeedingSide: BreastSide? = null,
    /** An action is being handled; buttons ignore further taps. */
    val busy: Boolean = false,
)

sealed interface ReminderAlarmAction {
    /** [side] null = the suggested side. */
    data class StartFeeding(
        val side: BreastSide?,
    ) : ReminderAlarmAction

    data object Snooze : ReminderAlarmAction

    data object Dismiss : ReminderAlarmAction
}

sealed interface ReminderAlarmEvent {
    data object FeedingStarted : ReminderAlarmEvent

    data object Snoozed : ReminderAlarmEvent
}

/** Full-screen reminder alert (SCREENS.md §6). */
class ReminderAlarmViewModel(
    private val requests: AlarmScreenRequests,
    private val reminderActions: ReminderActions,
    private val notifier: ReminderNotifier,
    feedingSession: FeedingSessionUseCases,
    feedingRepository: FeedingRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val busy = MutableStateFlow(false)
    private val _events = Channel<ReminderAlarmEvent>(Channel.BUFFERED)
    val events: Flow<ReminderAlarmEvent> = _events.receiveAsFlow()

    val state: StateFlow<ReminderAlarmUiState> =
        combine(
            requests.openAlarmScreen,
            feedingSession.observeSuggestedNextSide(),
            feedingRepository.observeAll().map { it.latestFinished() },
            busy,
            ticks.onStart { emit(Unit) },
        ) { open, suggested, last, busy, _ ->
            val now = clock.now()
            ReminderAlarmUiState(
                open = open,
                now = now.toLocalDateTime(timeZoneProvider.current()).time,
                suggestedSide = suggested,
                lastFeedingAgo = last?.let { now - it.startedAt },
                lastFeedingSide = last?.finishingSide,
                busy = busy,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ReminderAlarmUiState())

    fun onAction(action: ReminderAlarmAction) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                when (action) {
                    is ReminderAlarmAction.StartFeeding -> {
                        reminderActions.startFeedingFromReminder(action.side)
                        _events.send(ReminderAlarmEvent.FeedingStarted)
                    }
                    ReminderAlarmAction.Snooze -> {
                        reminderActions.snooze(SNOOZE)
                        _events.send(ReminderAlarmEvent.Snoozed)
                    }
                    ReminderAlarmAction.Dismiss -> Unit
                }
            } finally {
                notifier.cancelReminder()
                requests.alarmScreenClosed()
                busy.value = false
            }
        }
    }

    companion object {
        /** Snooze length; one-off, never changes the planned reminder. */
        val SNOOZE: Duration = 10.minutes
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
