package io.github.smellouk.littlebloom.feature.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.DailySummary
import io.github.smellouk.littlebloom.core.domain.summary.ObserveDailySummary
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.feature.reminders.ReminderCardAction
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatus
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatusProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Today's feeding numbers for the idle Feeding tab. */
data class TodayFeedingSummary(
    val count: Int = 0,
    val total: Duration = Duration.ZERO,
    val average: Duration? = null,
    val lastAt: LocalTime? = null,
    val bottleMl: Double = 0.0,
)

data class FeedingUiState(
    val today: LocalDate,
    val running: RunningFeedingUi? = null,
    /** Note of the running session (draft, saved shortly after typing and on stop). */
    val note: String = "",
    val suggestedSide: BreastSide? = null,
    val summary: TodayFeedingSummary = TodayFeedingSummary(),
    val reminder: ReminderStatus = ReminderStatus.Initial,
    /** The most recent bottle, offered as a one-tap repeat. */
    val lastBottle: Bottle? = null,
)

sealed interface FeedingAction {
    data class Start(
        val side: BreastSide,
    ) : FeedingAction

    /** Tap on the inactive side button. */
    data class SelectSide(
        val side: BreastSide,
    ) : FeedingAction

    data object SwitchSide : FeedingAction

    data object PauseResume : FeedingAction

    data object Stop : FeedingAction

    data class NoteChanged(
        val text: String,
    ) : FeedingAction

    data class Reminder(
        val action: ReminderCardAction,
    ) : FeedingAction

    data class OpenIssueSettings(
        val issue: ReminderIssue,
    ) : FeedingAction

    data object Resumed : FeedingAction

    /** Logs [bottle] (the one the button shows) as drunk now. */
    data class RepeatBottle(
        val bottle: Bottle,
    ) : FeedingAction

    // Navigation, handled by the route.
    data object OpenLearn : FeedingAction

    data object SleepLog : FeedingAction

    data object DiaperLog : FeedingAction

    data object AddWeight : FeedingAction

    data object AddObservation : FeedingAction

    data object OpenHistory : FeedingAction

    data object OpenOverview : FeedingAction

    data object LogBottle : FeedingAction

    data object AddPastFeeding : FeedingAction

    data object OpenReminderSettings : FeedingAction

    data object OpenEmergency : FeedingAction
}

/** Feeding tab: idle overview or the running timer (SCREENS.md §3). */
class FeedingViewModel(
    private val activeBaby: ActiveBabyProvider,
    private val feedingSession: FeedingSessionUseCases,
    observeDailySummary: ObserveDailySummary,
    private val reminderStatus: ReminderStatusProvider,
    notificationSync: RunningFeedingNotificationSync,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val noteDraft = MutableStateFlow<NoteDraft?>(null)
    private val mutex = Mutex()
    private var noteJob: Job? = null
    private var lastRepeatAt: Instant? = null
    private val _events = Channel<FeedingEvent>(Channel.BUFFERED)
    val events: Flow<FeedingEvent> = _events.receiveAsFlow()

    private val minuteTicks = ticks.map { clock.now().epochSeconds / SECONDS_PER_MINUTE }.distinctUntilChanged().map { }

    /** On its own for Home's feeding sheet, which must not redraw with every timer tick. */
    val lastBottle: Flow<Bottle?> = activeBaby.flatMapActive(null) { feedingSession.observeLatestBottle(it) }

    private val idle =
        combine(
            activeBaby.flatMapActive(null) { observeDailySummary.today(it, minuteTicks) },
            activeBaby.flatMapActive(null) { feedingSession.observeSuggestedNextSide(it) },
            reminderStatus.observe(minuteTicks),
            lastBottle,
            ::Idle,
        )

    val state: StateFlow<FeedingUiState> =
        combine(
            activeBaby.flatMapActive(null) { feedingSession.observeRunning(it) },
            idle,
            noteDraft,
            ticks.onStart { emit(Unit) },
        ) { running, idle, draft, _ ->
            val now = clock.now()
            val timeZone = timeZoneProvider.current()
            FeedingUiState(
                today = clock.today(timeZone),
                running = running?.let { RunningFeedingUi.of(it, now, timeZone) },
                note =
                    if (running != null &&
                        draft?.feedingId == running.id.value
                    ) {
                        draft.text
                    } else {
                        running?.note.orEmpty()
                    },
                suggestedSide = idle.suggestedSide,
                summary = idle.summary?.toUi(timeZone) ?: TodayFeedingSummary(),
                reminder = idle.reminder,
                lastBottle = idle.lastBottle,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialState())

    init {
        notificationSync.start()
    }

    fun onAction(action: FeedingAction) {
        when (action) {
            is FeedingAction.Start -> launchForBaby { feedingSession.start(it, action.side) }
            is FeedingAction.SelectSide -> launchForBaby { feedingSession.selectSide(it, action.side) }
            FeedingAction.SwitchSide -> launchForBaby { feedingSession.switchOrSelect(it) }
            FeedingAction.PauseResume -> launchForBaby { pauseOrResume(it) }
            FeedingAction.Stop -> stop()
            is FeedingAction.RepeatBottle -> repeatBottle(action.bottle)
            is FeedingAction.NoteChanged -> onNoteChanged(action.text)
            is FeedingAction.Reminder ->
                when (action.action) {
                    ReminderCardAction.TurnOn -> viewModelScope.launch { reminderStatus.turnOn() }
                    ReminderCardAction.Resume -> viewModelScope.launch { reminderStatus.resume() }
                    ReminderCardAction.SetUp, ReminderCardAction.AddTime -> Unit
                }
            is FeedingAction.OpenIssueSettings -> reminderStatus.openSettingsFor(action.issue)
            FeedingAction.Resumed -> reminderStatus.refreshHealth()
            FeedingAction.OpenLearn,
            FeedingAction.SleepLog,
            FeedingAction.DiaperLog,
            FeedingAction.AddWeight,
            FeedingAction.AddObservation,
            FeedingAction.OpenHistory,
            FeedingAction.OpenOverview,
            FeedingAction.LogBottle,
            FeedingAction.AddPastFeeding,
            FeedingAction.OpenReminderSettings,
            FeedingAction.OpenEmergency,
            -> Unit
        }
    }

    fun undo(event: FeedingEvent) {
        launchLocked {
            when (event) {
                is FeedingSaved -> feedingSession.undoStop(event)
                is BottleSaved -> feedingSession.delete(event.feeding.id)
            }
        }
    }

    private fun repeatBottle(bottle: Bottle) {
        val now = clock.now()
        // A double tap in the dark must not record two bottles.
        if (lastRepeatAt?.let { (now - it).absoluteValue < REPEAT_GUARD } == true) return
        lastRepeatAt = now
        launchForBaby { babyId ->
            val result = feedingSession.addBottle(babyId, now, bottle, note = null)
            if (result is SaveResult.Saved) _events.send(BottleSaved(result.value))
        }
    }

    private suspend fun pauseOrResume(babyId: RecordId) {
        val running = feedingSession.observeRunning(babyId).first() ?: return
        if (running.isPaused) feedingSession.resumeSide(babyId) else feedingSession.pauseSide(babyId)
    }

    private fun stop() {
        launchForBaby { babyId ->
            val running = feedingSession.observeRunning(babyId).first() ?: return@launchForBaby
            val draft = noteDraft.value?.takeIf { it.feedingId == running.id.value }?.text
            feedingSession.stopAndSave(babyId, note = draft)?.let { _events.send(it) }
            noteDraft.value = null
        }
    }

    private fun onNoteChanged(text: String) {
        val runningId = state.value.running?.id ?: return
        noteDraft.value = NoteDraft(runningId, text)
        noteJob?.cancel()
        noteJob =
            viewModelScope.launch {
                delay(NOTE_SAVE_DEBOUNCE)
                mutex.withLock {
                    // By id, not via the active baby: the parent may have switched babies meanwhile.
                    val running = feedingSession.get(RecordId(runningId))?.takeIf { it.isRunning } ?: return@withLock
                    if (running.note != text) feedingSession.edit(running.copy(note = text))
                }
            }
    }

    private fun launchLocked(block: suspend () -> Unit) {
        viewModelScope.launch { mutex.withLock { block() } }
    }

    /** Runs [block] for the active baby (the one this screen shows). */
    private fun launchForBaby(block: suspend (RecordId) -> Unit) {
        launchLocked { activeBaby.activeBabyId()?.let { block(it) } }
    }

    private fun initialState(): FeedingUiState = FeedingUiState(today = clock.today(timeZoneProvider.current()))

    private data class Idle(
        val summary: DailySummary?,
        val suggestedSide: BreastSide?,
        val reminder: ReminderStatus,
        val lastBottle: Bottle?,
    )

    private data class NoteDraft(
        val feedingId: String,
        val text: String,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SECONDS_PER_MINUTE = 60
        val NOTE_SAVE_DEBOUNCE = 800.milliseconds
        val REPEAT_GUARD = 2.seconds
    }
}

internal fun DailySummary.toUi(timeZone: kotlinx.datetime.TimeZone): TodayFeedingSummary =
    TodayFeedingSummary(
        count = feedingCount,
        bottleMl = bottleMl,
        total = totalFeedingDuration,
        average = averageFeedingDuration,
        lastAt = lastFeedingAt?.toLocalDateTime(timeZone)?.time,
    )
