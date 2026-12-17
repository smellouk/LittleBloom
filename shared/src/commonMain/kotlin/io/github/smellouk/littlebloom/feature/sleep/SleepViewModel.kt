package io.github.smellouk.littlebloom.feature.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.ObserveWeeklyOverview
import io.github.smellouk.littlebloom.core.domain.time.dayRange
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.feature.growth.common.ticker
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
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration

data class SleepDayTotal(
    val date: LocalDate,
    val duration: Duration,
)

data class SleepRow(
    val id: RecordId,
    val start: LocalDateTime,
    /** Null while running. */
    val end: LocalDateTime?,
    val duration: Duration,
    val note: String?,
)

data class SleepUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate(1970, 1, 1),
    val paused: Boolean = false,
    val runningSince: LocalDateTime? = null,
    val feedingRunning: Boolean = false,
    val runningElapsed: Duration = Duration.ZERO,
    /** Last 7 days ending today, oldest first; overlapping sessions are split by local day. */
    val week: List<SleepDayTotal> = emptyList(),
    val selectedDay: LocalDate = LocalDate(1970, 1, 1),
    /** Sessions overlapping [selectedDay], newest first. */
    val sessions: List<SleepRow> = emptyList(),
    val undoAvailable: Boolean = false,
) {
    val todayTotal: Duration get() = week.lastOrNull()?.duration ?: Duration.ZERO
    val weekTotal: Duration get() = week.fold(Duration.ZERO) { acc, d -> acc + d.duration }
    val selectedTotal: Duration get() = week.firstOrNull { it.date == selectedDay }?.duration ?: Duration.ZERO
}

sealed interface SleepAction {
    data object Start : SleepAction

    data class SetPaused(val paused: Boolean) : SleepAction

    data object Stop : SleepAction

    data class SelectDay(val date: LocalDate) : SleepAction

    data class Delete(val id: RecordId) : SleepAction

    data object UndoDelete : SleepAction

    data object UndoExpired : SleepAction
}

/**
 * Sleep section of the Growth tab. The running timer is derived from the stored start time on
 * every tick, so it survives process death.
 */
class SleepViewModel(
    private val activeBaby: ActiveBabyProvider,
    private val sessions: SleepSessionUseCases,
    private val repository: SleepRepository,
    observeWeeklyOverview: ObserveWeeklyOverview,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val selected = MutableStateFlow<LocalDate?>(null)
    private val lastDeleted = MutableStateFlow<Sleep?>(null)
    private var deletedAt: kotlin.time.Instant? = null

    private val seconds = ticker(TICK_MILLIS).shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)
    private val minutes = ticker(MINUTE_MILLIS)

    private val todayFlow: Flow<LocalDate> = minutes.map { clock.today(timeZoneProvider) }.distinctUntilChanged()

    private val week: Flow<List<SleepDayTotal>> =
        combine(activeBaby.observeActiveBabyId(), todayFlow) { babyId, today -> babyId to today }
            .flatMapLatest { (babyId, today) ->
                if (babyId == null) {
                    flowOf(emptyList())
                } else {
                    observeWeeklyOverview(babyId, today, minutes).map { overview ->
                        overview.days.map { SleepDayTotal(it.date, it.sleepDuration) }
                    }
                }
            }

    private val daySessions: Flow<Pair<LocalDate, List<Sleep>>> =
        combine(
            activeBaby.observeActiveBabyId(),
            todayFlow,
            selected,
        ) { babyId, today, day -> babyId to (day ?: today) }
            .distinctUntilChanged()
            .flatMapLatest { (babyId, day) ->
                val range = day.dayRange(timeZoneProvider.current())
                if (babyId == null) {
                    flowOf(day to emptyList())
                } else {
                    repository.observeBetween(babyId, range.start, range.endExclusive).map { day to it }
                }
            }

    val state: StateFlow<SleepUiState> =
        combine(
            activeBaby.flatMapActive(null to false) { id ->
                combine(sessions.observeRunning(id), sessions.observeFeeding(id)) { sleep, feeding ->
                    sleep to
                        feeding
                }
            },
            week,
            daySessions,
            lastDeleted,
            seconds,
        ) { (running, feeding), week, (day, list), deleted, _ ->
            val zone = timeZoneProvider.current()
            val now = clock.now()
            SleepUiState(
                loading = false,
                today = week.lastOrNull()?.date ?: clock.today(zone),
                feedingRunning = feeding,
                paused = running?.isPaused == true,
                runningSince = running?.startedAt?.toLocalDateTime(zone),
                runningElapsed = running?.duration(now) ?: Duration.ZERO,
                week = week,
                selectedDay = day,
                sessions = list.map { it.toRow(zone, now) },
                undoAvailable = deleted != null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SleepUiState())

    fun onAction(action: SleepAction) {
        when (action) {
            SleepAction.Start -> viewModelScope.launch { activeBaby.activeBabyId()?.let { sessions.start(it) } }
            is SleepAction.SetPaused ->
                viewModelScope.launch {
                    val id = activeBaby.activeBabyId() ?: return@launch
                    val sleep = sessions.observeRunning(id).first() ?: return@launch
                    sessions.setPaused(id, sleep.id, action.paused)
                }
            SleepAction.Stop -> viewModelScope.launch { activeBaby.activeBabyId()?.let { sessions.stop(it) } }
            is SleepAction.SelectDay -> selected.value = action.date
            is SleepAction.Delete ->
                viewModelScope.launch {
                    val sleep = repository.get(action.id) ?: return@launch
                    sessions.delete(action.id)
                    deletedAt = clock.now()
                    lastDeleted.value = sleep
                }
            SleepAction.UndoDelete ->
                viewModelScope.launch {
                    val deleted = lastDeleted.value ?: return@launch
                    lastDeleted.value = null
                    val anotherRunning = sessions.observeRunning(deleted.babyId).first()
                    // Only one session per baby may run: if a new one was started meanwhile, the
                    // restored one ends when it was deleted.
                    val restored =
                        if (deleted.isRunning && anotherRunning != null) {
                            deleted.copy(endedAt = maxOf(deletedAt ?: clock.now(), deleted.startedAt))
                        } else {
                            deleted
                        }
                    repository.upsert(restored)
                }
            SleepAction.UndoExpired -> lastDeleted.value = null
        }
    }

    private companion object {
        const val TICK_MILLIS = 1_000L
        const val MINUTE_MILLIS = 60_000L
        const val STOP_TIMEOUT = 5_000L
    }
}

internal fun Sleep.toRow(
    zone: TimeZone,
    now: kotlin.time.Instant,
): SleepRow =
    SleepRow(
        id = id,
        start = startedAt.toLocalDateTime(zone),
        end = endedAt?.toLocalDateTime(zone),
        duration = duration(now),
        note = note,
    )
