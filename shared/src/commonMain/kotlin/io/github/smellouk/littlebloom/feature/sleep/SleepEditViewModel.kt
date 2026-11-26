package io.github.smellouk.littlebloom.feature.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.feature.growth.common.keptOrEntered
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

data class SleepEditUiState(
    val isNew: Boolean = true,
    val loading: Boolean = true,
    val notFound: Boolean = false,
    /** Editing the session that is still running: no end time. */
    val running: Boolean = false,
    val startDate: LocalDate = LocalDate(1970, 1, 1),
    val startTime: LocalTime = LocalTime(0, 0),
    val endDate: LocalDate = LocalDate(1970, 1, 1),
    val endTime: LocalTime = LocalTime(0, 0),
    val note: String = "",
    val errors: Set<ValidationError> = emptySet(),
    val showDeleteDialog: Boolean = false,
)

sealed interface SleepEditAction {
    data class SetStartDate(val date: LocalDate) : SleepEditAction

    data class SetStartTime(val time: LocalTime) : SleepEditAction

    data class SetEndDate(val date: LocalDate) : SleepEditAction

    data class SetEndTime(val time: LocalTime) : SleepEditAction

    data class SetNote(val text: String) : SleepEditAction

    data object Save : SleepEditAction

    data object Delete : SleepEditAction

    data object ConfirmDelete : SleepEditAction

    data object CancelDelete : SleepEditAction
}

sealed interface SleepEditEvent {
    data object Close : SleepEditEvent
}

/** Add a past sleep or edit one; validation comes from [SleepSessionUseCases]. */
class SleepEditViewModel(
    private val sleepId: RecordId?,
    private val activeBaby: ActiveBabyProvider,
    private val sessions: SleepSessionUseCases,
    private val repository: SleepRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(SleepEditUiState(isNew = sleepId == null))
    val state: StateFlow<SleepEditUiState> = _state.asStateFlow()

    private val _events = Channel<SleepEditEvent>(Channel.BUFFERED)
    val events: Flow<SleepEditEvent> = _events.receiveAsFlow()

    private var original: Sleep? = null

    init {
        viewModelScope.launch {
            val zone = timeZoneProvider.current()
            val sleep = sleepId?.let { repository.get(it) }
            original = sleep
            _state.value =
                if (sleep != null) {
                    val start = sleep.startedAt.toLocalDateTime(zone)
                    val end = (sleep.endedAt ?: clock.now()).toLocalDateTime(zone)
                    SleepEditUiState(
                        isNew = false,
                        loading = false,
                        running = sleep.isRunning,
                        startDate = start.date,
                        startTime = start.time.minutes(),
                        endDate = end.date,
                        endTime = end.time.minutes(),
                        note = sleep.note.orEmpty(),
                    )
                } else {
                    // A sensible default: one hour ending now.
                    val now = clock.now()
                    val end = now.toLocalDateTime(zone)
                    val start = (now - 1.hours).toLocalDateTime(zone)
                    SleepEditUiState(
                        isNew = true,
                        loading = false,
                        notFound = sleepId != null,
                        startDate = start.date,
                        startTime = start.time.minutes(),
                        endDate = end.date,
                        endTime = end.time.minutes(),
                    )
                }
        }
    }

    fun onAction(action: SleepEditAction) {
        when (action) {
            is SleepEditAction.SetStartDate -> _state.update { it.copy(startDate = action.date, errors = emptySet()) }
            is SleepEditAction.SetStartTime -> _state.update { it.copy(startTime = action.time, errors = emptySet()) }
            is SleepEditAction.SetEndDate -> _state.update { it.copy(endDate = action.date, errors = emptySet()) }
            is SleepEditAction.SetEndTime -> _state.update { it.copy(endTime = action.time, errors = emptySet()) }
            is SleepEditAction.SetNote -> _state.update { it.copy(note = action.text) }
            SleepEditAction.Save -> save()
            SleepEditAction.Delete -> _state.update { it.copy(showDeleteDialog = true) }
            SleepEditAction.CancelDelete -> _state.update { it.copy(showDeleteDialog = false) }
            SleepEditAction.ConfirmDelete -> {
                _state.update { it.copy(showDeleteDialog = false) }
                val id = sleepId ?: return
                viewModelScope.launch {
                    sessions.delete(id)
                    _events.send(SleepEditEvent.Close)
                }
            }
        }
    }

    private fun save() {
        val s = _state.value
        if (s.loading) return
        val zone = timeZoneProvider.current()
        val previous = original
        val start = keptOrEntered(previous?.startedAt, s.startDate, s.startTime, zone)
        val end = if (s.running) null else keptOrEntered(previous?.endedAt, s.endDate, s.endTime, zone)
        viewModelScope.launch {
            val result =
                if (previous == null) {
                    val babyId = activeBaby.activeBabyId() ?: return@launch
                    sessions.addManual(babyId, start, end ?: clock.now(), s.note)
                } else {
                    sessions.edit(previous.copy(startedAt = start, endedAt = end, note = s.note))
                }
            when (result) {
                is SaveResult.Saved -> _events.send(SleepEditEvent.Close)
                is SaveResult.Invalid -> _state.update { it.copy(errors = result.errors) }
            }
        }
    }
}

private fun LocalTime.minutes(): LocalTime = LocalTime(hour, minute)
