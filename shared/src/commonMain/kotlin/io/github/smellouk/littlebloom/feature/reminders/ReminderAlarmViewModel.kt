package io.github.smellouk.littlebloom.feature.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.latestFinished
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.feature.feeding.everySecond
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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

    /** Android keyguard state; iOS cannot show app windows over its lock screen. */
    val deviceLocked: StateFlow<Boolean>

    /** The baby the alarm is for; null = the active baby (alerts of the single-baby version). */
    val alarmBabyId: StateFlow<String?>

    /** The alarm screen was left (start, snooze, dismiss, back). */
    fun alarmScreenClosed()
}

data class ReminderAlarmUiState(
    val open: Boolean = false,
    val theme: BabyTheme = BabyTheme(),
    /** Whose reminder this is ("Feeding reminder · Mila"). */
    val babyName: String? = null,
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
    private val activeBaby: ActiveBabyProvider,
    feedingSession: FeedingSessionUseCases,
    feedingRepository: FeedingRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    settings: SettingsRepository,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val busy = MutableStateFlow(false)
    private val _events = Channel<ReminderAlarmEvent>(Channel.BUFFERED)
    val events: Flow<ReminderAlarmEvent> = _events.receiveAsFlow()

    /**
     * The alarm's baby. A reminder without a baby id (single-baby version) belongs to the active
     * baby; a baby that was archived or deleted since gives null — the alarm is stale and the
     * screen closes instead of acting on another baby.
     */
    private val baby: Flow<Baby?> =
        combine(
            requests.alarmBabyId,
            activeBaby.observeBabies(),
            activeBaby.observeActiveBaby(),
        ) { id, babies, active ->
            if (id == null) active else babies.firstOrNull { it.id.value == id }
        }.distinctUntilChanged()

    init {
        viewModelScope.launch {
            combine(requests.openAlarmScreen, baby) { open, baby -> open && baby == null }
                .distinctUntilChanged()
                .collect { stale -> if (stale) requests.alarmScreenClosed() }
        }
    }

    val state: StateFlow<ReminderAlarmUiState> =
        combine(
            combine(requests.openAlarmScreen, baby, requests.deviceLocked, settings.observeSettings()) {
                open,
                baby,
                locked,
                preferences,
                ->
                val name = baby?.name?.takeIf { !locked || preferences.showBabyNameOnLockScreen }
                Triple(open, name, preferences.themeFor(baby?.id))
            },
            baby.flatMapLatest { it?.let { b -> feedingSession.observeSuggestedNextSide(b.id) } ?: flowOf(null) },
            baby.flatMapLatest { b ->
                b?.let { feedingRepository.observeAll(it.id).map { list -> list.latestFinished() } } ?: flowOf(null)
            },
            busy,
            ticks.onStart { emit(Unit) },
        ) { (open, name, theme), suggested, last, busy, _ ->
            val now = clock.now()
            ReminderAlarmUiState(
                open = open,
                babyName = name,
                theme = theme,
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
                val babyId = baby.first()?.id
                when (action) {
                    is ReminderAlarmAction.StartFeeding -> {
                        if (babyId != null) {
                            reminderActions.startFeedingFromReminder(babyId, action.side)
                            // The Feeding tab then shows the feed that was just started.
                            activeBaby.select(babyId)
                        }
                        _events.send(ReminderAlarmEvent.FeedingStarted)
                    }
                    ReminderAlarmAction.Snooze -> {
                        babyId?.let { reminderActions.snooze(it, SNOOZE) }
                        _events.send(ReminderAlarmEvent.Snoozed)
                    }
                    ReminderAlarmAction.Dismiss -> Unit
                }
                babyId?.let { notifier.cancelReminder(it) }
            } finally {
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
