package io.github.smellouk.littlebloom.feature.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.parseScaled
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

enum class FeedingEditError { AMOUNT, FUTURE, DURATION, RUNNING, NOT_FOUND }

data class FeedingEditUiState(
    val isNew: Boolean,
    val today: LocalDate,
    val date: LocalDate,
    val time: LocalTime,
    val isBottle: Boolean = false,
    val amount: String = "",
    val unit: BottleUnit = BottleUnit.ML,
    val milk: MilkType? = null,
    val leftMinutes: String = "0",
    val rightMinutes: String = "0",
    /** Explicit choice; null with [finishingSideChosen] = "Not sure". */
    val finishingSide: BreastSide? = null,
    val finishingSideChosen: Boolean = false,
    val note: String = "",
    /** A running session: only the note can be changed here. */
    val running: Boolean = false,
    val loading: Boolean = false,
    /** A save is in flight (or done); further taps are ignored. */
    val saving: Boolean = false,
    val errors: Set<FeedingEditError> = emptySet(),
) {
    /** What the finishing-side selector shows: the explicit choice, else the only side with time. */
    val shownFinishingSide: BreastSide?
        get() =
            if (finishingSideChosen) {
                finishingSide
            } else {
                val left = leftMinutes.toIntOrNull() ?: 0
                val right = rightMinutes.toIntOrNull() ?: 0
                when {
                    left > 0 && right == 0 -> BreastSide.LEFT
                    right > 0 && left == 0 -> BreastSide.RIGHT
                    else -> null
                }
            }
}

sealed interface FeedingEditAction {
    data class AmountChanged(val text: String) : FeedingEditAction

    data class UnitChanged(val unit: BottleUnit) : FeedingEditAction

    data class MilkChanged(val milk: MilkType) : FeedingEditAction

    data class DateChanged(
        val date: LocalDate,
    ) : FeedingEditAction

    data class TimeChanged(
        val time: LocalTime,
    ) : FeedingEditAction

    data class LeftChanged(
        val text: String,
    ) : FeedingEditAction

    data class RightChanged(
        val text: String,
    ) : FeedingEditAction

    data class Step(
        val side: BreastSide,
        val delta: Int,
    ) : FeedingEditAction

    data class FinishingSideChanged(
        val side: BreastSide?,
    ) : FeedingEditAction

    data class NoteChanged(
        val text: String,
    ) : FeedingEditAction

    data object Save : FeedingEditAction

    // Handled by the route: delete happens on the history screen so it can offer Undo.
    data object Delete : FeedingEditAction

    data object Back : FeedingEditAction

    data object OpenEmergency : FeedingEditAction
}

sealed interface FeedingEditEvent {
    data object Saved : FeedingEditEvent
}

/** Add a past feeding or correct an existing one (SCREENS.md §3 manual entry, §4 edit sheet). */
class FeedingEditViewModel(
    private val id: String?,
    private val activeBaby: ActiveBabyProvider,
    private val feedingSession: FeedingSessionUseCases,
    private val feedingRepository: FeedingRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val newBottle: Boolean = false,
    private val defaultBottleUnit: BottleUnit = BottleUnit.ML,
) : ViewModel() {
    private var original: Feeding? = null
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<FeedingEditUiState> = _state.asStateFlow()
    private val _events = Channel<FeedingEditEvent>(Channel.BUFFERED)
    val events: Flow<FeedingEditEvent> = _events.receiveAsFlow()

    init {
        if (id != null) load(RecordId(id))
    }

    fun onAction(action: FeedingEditAction) {
        when (action) {
            is FeedingEditAction.AmountChanged -> edit { copy(amount = action.text) }
            is FeedingEditAction.UnitChanged -> edit { copy(unit = action.unit) }
            is FeedingEditAction.MilkChanged -> edit { copy(milk = action.milk.takeUnless { it == milk }) }
            is FeedingEditAction.DateChanged -> edit { copy(date = action.date) }
            is FeedingEditAction.TimeChanged -> edit { copy(time = action.time) }
            is FeedingEditAction.LeftChanged -> edit { copy(leftMinutes = action.text.digitsOnly()) }
            is FeedingEditAction.RightChanged -> edit { copy(rightMinutes = action.text.digitsOnly()) }
            is FeedingEditAction.Step -> edit { step(action.side, action.delta) }
            is FeedingEditAction.FinishingSideChanged ->
                edit { copy(finishingSide = action.side, finishingSideChosen = true) }
            is FeedingEditAction.NoteChanged -> edit { copy(note = action.text) }
            FeedingEditAction.Save -> save()
            FeedingEditAction.Delete, FeedingEditAction.Back, FeedingEditAction.OpenEmergency -> Unit
        }
    }

    private fun edit(transform: FeedingEditUiState.() -> FeedingEditUiState) {
        _state.update { it.transform().copy(errors = emptySet()) }
    }

    private fun FeedingEditUiState.step(
        side: BreastSide,
        delta: Int,
    ): FeedingEditUiState {
        fun String.stepped() = ((toIntOrNull() ?: 0) + delta).coerceIn(0, MAX_MINUTES).toString()
        return if (side ==
            BreastSide.LEFT
        ) {
            copy(leftMinutes = leftMinutes.stepped())
        } else {
            copy(rightMinutes = rightMinutes.stepped())
        }
    }

    private fun load(recordId: RecordId) {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val feeding = feedingRepository.get(recordId)
            if (feeding == null) {
                _state.update { it.copy(loading = false, errors = setOf(FeedingEditError.NOT_FOUND)) }
                return@launch
            }
            original = feeding
            val timeZone = timeZoneProvider.current()
            val start = feeding.startedAt.toLocalDateTime(timeZone)
            val now = clock.now()
            _state.value =
                FeedingEditUiState(
                    isNew = false,
                    isBottle = feeding.bottle != null,
                    amount =
                        feeding.bottle
                            ?.amount
                            ?.toString()
                            ?.removeSuffix(".0")
                            .orEmpty(),
                    unit = feeding.bottle?.unit ?: BottleUnit.ML,
                    milk = feeding.bottle?.milk,
                    today = clock.today(timeZone),
                    date = start.date,
                    time = start.time,
                    leftMinutes = feeding.durationOn(BreastSide.LEFT, now).roundedMinutes().toString(),
                    rightMinutes = feeding.durationOn(BreastSide.RIGHT, now).roundedMinutes().toString(),
                    finishingSide = feeding.finishingSide,
                    finishingSideChosen = !feeding.isRunning,
                    note = feeding.note.orEmpty(),
                    running = feeding.isRunning,
                )
        }
    }

    private fun save() {
        val current = _state.value
        if (current.saving || current.loading) return
        val left = current.leftMinutes.toIntOrNull()
        val right = current.rightMinutes.toIntOrNull()
        if (!current.running && (left == null || right == null || left > MAX_MINUTES || right > MAX_MINUTES)) {
            _state.update { it.copy(errors = setOf(FeedingEditError.DURATION)) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result =
                when {
                    current.isBottle -> saveBottle(current)
                    current.isNew -> addManual(current, left!!.minutes, right!!.minutes)
                    else -> saveExisting(current, left, right)
                }
            when (result) {
                is SaveResult.Saved -> _events.send(FeedingEditEvent.Saved)
                is SaveResult.Invalid -> _state.update { it.copy(errors = result.errors.toUi(), saving = false) }
                null -> _state.update { it.copy(errors = setOf(FeedingEditError.NOT_FOUND), saving = false) }
            }
        }
    }

    private suspend fun saveBottle(current: FeedingEditUiState): SaveResult<Feeding>? {
        val amount = parseScaled(current.amount, 2)?.div(100.0)
        if (amount == null || amount <= 0.0) {
            return SaveResult.Invalid(setOf(ValidationError.INVALID_BOTTLE_AMOUNT))
        }
        val bottle = Bottle(amount, current.unit, current.milk)
        val start = current.date.atTimeIn(current.time, timeZoneProvider.current())
        if (current.isNew) {
            return feedingSession.addBottle(activeBaby.activeBabyId() ?: return null, start, bottle, current.note)
        }
        val existing = original ?: return null
        return feedingSession.edit(
            existing.copy(startedAt = start, endedAt = start, bottle = bottle, note = current.note),
        )
    }

    private suspend fun addManual(
        current: FeedingEditUiState,
        left: Duration,
        right: Duration,
    ): SaveResult<Feeding>? {
        val babyId = activeBaby.activeBabyId() ?: return null
        val startedAt = current.date.atTimeIn(current.time, timeZoneProvider.current())
        val note = current.note.takeIf { it.isNotBlank() }
        return if (current.finishingSideChosen) {
            feedingSession.addManual(babyId, startedAt, left, right, note, current.finishingSide)
        } else {
            feedingSession.addManual(babyId, startedAt, left, right, note)
        }
    }

    private suspend fun saveExisting(
        current: FeedingEditUiState,
        leftMinutes: Int?,
        rightMinutes: Int?,
    ): SaveResult<Feeding>? {
        val feeding = feedingRepository.get(original?.id ?: return null) ?: return null
        if (feeding.isRunning) return feedingSession.edit(feeding.copy(note = current.note))
        val initial = original ?: feeding
        val now = clock.now()
        // Keep exact seconds unless the parent changed the minutes.
        val left =
            leftMinutes?.takeIf { it != initial.durationOn(BreastSide.LEFT, now).roundedMinutes() }?.minutes
                ?: feeding.leftDuration
        val right =
            rightMinutes?.takeIf { it != initial.durationOn(BreastSide.RIGHT, now).roundedMinutes() }?.minutes
                ?: feeding.rightDuration
        val timeZone = timeZoneProvider.current()
        val initialStart = initial.startedAt.toLocalDateTime(timeZone)
        val startUnchanged =
            initialStart.date == current.date &&
                initialStart.hour == current.time.hour &&
                initialStart.minute == current.time.minute
        val startedAt = if (startUnchanged) feeding.startedAt else current.date.atTimeIn(current.time, timeZone)
        val startShift = startedAt - feeding.startedAt
        val durationShift = (left + right) - (feeding.leftDuration + feeding.rightDuration)
        // Shift the end with the start and the durations, so pauses inside the session are kept.
        val endedAt = (feeding.endedAt ?: now) + startShift + durationShift
        return feedingSession.edit(
            feeding.copy(
                startedAt = startedAt,
                endedAt = maxOf(endedAt, startedAt),
                leftDuration = left,
                rightDuration = right,
                activeSide = current.shownFinishingSide,
                note = current.note,
            ),
        )
    }

    private fun initialState(): FeedingEditUiState {
        val timeZone = timeZoneProvider.current()
        val now = clock.now().toLocalDateTime(timeZone)
        return FeedingEditUiState(
            isNew = id == null,
            isBottle = newBottle,
            unit = defaultBottleUnit,
            today = now.date,
            date = now.date,
            time = LocalTime(now.hour, now.minute),
        )
    }

    private companion object {
        const val MAX_MINUTES = 600
    }
}

private fun String.digitsOnly(): String = filter { it.isDigit() }.take(3)

private fun Duration.roundedMinutes(): Int = ((inWholeSeconds + 30) / 60).toInt()

private fun Set<ValidationError>.toUi(): Set<FeedingEditError> =
    mapNotNull {
        when (it) {
            ValidationError.START_IN_FUTURE, ValidationError.END_IN_FUTURE, ValidationError.TIME_IN_FUTURE ->
                FeedingEditError.FUTURE
            ValidationError.NEGATIVE_DURATION, ValidationError.END_BEFORE_START, ValidationError.END_NOT_AFTER_START ->
                FeedingEditError.DURATION
            ValidationError.ANOTHER_SESSION_RUNNING -> FeedingEditError.RUNNING
            ValidationError.INVALID_BOTTLE_AMOUNT -> FeedingEditError.AMOUNT
            ValidationError.NOT_FOUND -> FeedingEditError.NOT_FOUND
            else -> null
        }
    }.toSet()
