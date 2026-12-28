package io.github.smellouk.littlebloom.feature.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.domain.validation.MeasurementValidator
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.UsMeasure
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
import kotlin.time.Instant

enum class WeightUnit { KG, G }

enum class MeasurementField { WEIGHT, LENGTH, HEAD }

/** Input problems shown inline; plausibility only, never a judgement about the value. */
enum class MeasurementError { NOT_A_NUMBER, OUT_OF_RANGE }

data class MeasurementEditUiState(
    val isNew: Boolean = true,
    val loading: Boolean = true,
    val date: LocalDate = LocalDate(1970, 1, 1),
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** Raw input, as typed. */
    val weight: String = "",
    val length: String = "",
    val head: String = "",
    val note: String = "",
    val fieldErrors: Map<MeasurementField, MeasurementError> = emptyMap(),
    val noValue: Boolean = false,
    val dateInFuture: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
)

sealed interface MeasurementEditAction {
    data class SetDate(val date: LocalDate) : MeasurementEditAction

    data class SetWeightUnit(val unit: WeightUnit) : MeasurementEditAction

    data class SetWeight(val text: String) : MeasurementEditAction

    data class SetLength(val text: String) : MeasurementEditAction

    data class SetHead(val text: String) : MeasurementEditAction

    data class SetNote(val text: String) : MeasurementEditAction

    /** The locale's decimal separator; prefilled values are shown with it. */
    data class UseDecimalSeparator(val separator: Char) : MeasurementEditAction

    data object Save : MeasurementEditAction

    data object Delete : MeasurementEditAction

    data object ConfirmDelete : MeasurementEditAction

    data object CancelDelete : MeasurementEditAction
}

sealed interface MeasurementEditEvent {
    data object Close : MeasurementEditEvent
}

/**
 * Add/edit one measurement. Inputs accept `,` and `.`; weight in kg (up to 3 decimals) or g,
 * lengths in cm (1 decimal). Stored as grams / millimetres.
 */
class MeasurementEditViewModel(
    private val measurementId: RecordId?,
    private val activeBaby: ActiveBabyProvider,
    private val repository: MeasurementRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
) : ViewModel() {
    private val _state = MutableStateFlow(MeasurementEditUiState(isNew = measurementId == null))
    val state: StateFlow<MeasurementEditUiState> = _state.asStateFlow()

    private val _events = Channel<MeasurementEditEvent>(Channel.BUFFERED)
    val events: Flow<MeasurementEditEvent> = _events.receiveAsFlow()

    /** Time of day kept from an edited record (so editing the date doesn't move it to noon). */
    private var existing: Measurement? = null
    private var separator: Char = '.'

    private fun String.localized(): String = replace('.', separator).replace(',', separator)

    init {
        viewModelScope.launch {
            fun input(value: Int, measure: UsMeasure, scale: Int): String =
                if (measurementSystem == MeasurementSystem.US) {
                    formatInput(measure.thousandths(value), 3).localized()
                } else {
                    formatInput(value, scale).localized()
                }
            val zone = timeZoneProvider.current()
            val m = measurementId?.let { repository.get(it) }
            existing = m
            _state.value =
                if (m != null) {
                    MeasurementEditUiState(
                        isNew = false,
                        measurementSystem = measurementSystem,
                        loading = false,
                        date = m.at.toLocalDateTime(zone).date,
                        weight = m.weightGrams?.let { input(it, UsMeasure.POUND, 3) }.orEmpty(),
                        length = m.lengthMm?.let { input(it, UsMeasure.INCH, 1) }.orEmpty(),
                        head = m.headCircumferenceMm?.let { input(it, UsMeasure.INCH, 1) }.orEmpty(),
                        note = m.note.orEmpty(),
                    )
                } else {
                    MeasurementEditUiState(
                        isNew = true,
                        loading = false,
                        measurementSystem = measurementSystem,
                        date = clock.today(zone),
                    )
                }
        }
    }

    fun onAction(action: MeasurementEditAction) {
        when (action) {
            is MeasurementEditAction.SetDate -> _state.update { it.copy(date = action.date, dateInFuture = false) }
            is MeasurementEditAction.SetWeightUnit -> _state.update { convertWeightUnit(it, action.unit) }
            is MeasurementEditAction.SetWeight ->
                _state.update {
                    it
                        .cleared(
                            MeasurementField.WEIGHT,
                        ).copy(weight = action.text)
                }
            is MeasurementEditAction.SetLength ->
                _state.update {
                    it
                        .cleared(
                            MeasurementField.LENGTH,
                        ).copy(length = action.text)
                }
            is MeasurementEditAction.SetHead ->
                _state.update {
                    it
                        .cleared(
                            MeasurementField.HEAD,
                        ).copy(head = action.text)
                }
            is MeasurementEditAction.SetNote -> _state.update { it.copy(note = action.text) }
            is MeasurementEditAction.UseDecimalSeparator -> {
                separator = action.separator
                _state.update {
                    it.copy(
                        weight = it.weight.localized(),
                        length = it.length.localized(),
                        head = it.head.localized(),
                    )
                }
            }
            MeasurementEditAction.Save -> save()
            MeasurementEditAction.Delete -> _state.update { it.copy(showDeleteDialog = true) }
            MeasurementEditAction.CancelDelete -> _state.update { it.copy(showDeleteDialog = false) }
            MeasurementEditAction.ConfirmDelete -> {
                _state.update { it.copy(showDeleteDialog = false) }
                val id = measurementId ?: return
                viewModelScope.launch {
                    repository.delete(id)
                    _events.send(MeasurementEditEvent.Close)
                }
            }
        }
    }

    private fun save() {
        val s = _state.value
        if (s.loading) return
        val fieldErrors = mutableMapOf<MeasurementField, MeasurementError>()

        fun parse(
            field: MeasurementField,
            text: String,
            scale: Int,
        ): Int? {
            if (text.isBlank()) return null
            val parsed =
                if (measurementSystem == MeasurementSystem.US) {
                    val measure = if (field == MeasurementField.WEIGHT) UsMeasure.POUND else UsMeasure.INCH
                    parseScaled(text, 3)?.let(measure::toBase)
                } else {
                    parseScaled(text, scale)
                }
            return parsed.also { if (it == null) fieldErrors[field] = MeasurementError.NOT_A_NUMBER }
        }
        val weight = parse(MeasurementField.WEIGHT, s.weight, if (s.weightUnit == WeightUnit.KG) 3 else 0)
        val length = parse(MeasurementField.LENGTH, s.length, 1)
        val head = parse(MeasurementField.HEAD, s.head, 1)
        val at = timestampFor(s.date)
        val errors = MeasurementValidator.validate(weight, length, head, at, clock.now())
        if (ValidationError.WEIGHT_OUT_OF_RANGE in
            errors
        ) {
            fieldErrors[MeasurementField.WEIGHT] = MeasurementError.OUT_OF_RANGE
        }
        if (ValidationError.LENGTH_OUT_OF_RANGE in
            errors
        ) {
            fieldErrors[MeasurementField.LENGTH] = MeasurementError.OUT_OF_RANGE
        }
        if (ValidationError.HEAD_CIRCUMFERENCE_OUT_OF_RANGE in errors) {
            fieldErrors[MeasurementField.HEAD] = MeasurementError.OUT_OF_RANGE
        }
        val noValue = ValidationError.NO_MEASUREMENT_VALUE in errors && fieldErrors.isEmpty()
        val future = ValidationError.TIME_IN_FUTURE in errors
        if (fieldErrors.isNotEmpty() || noValue || future) {
            _state.update { it.copy(fieldErrors = fieldErrors, noValue = noValue, dateInFuture = future) }
            return
        }
        viewModelScope.launch {
            // An edit keeps its baby; a new measurement goes to the active baby.
            val babyId = existing?.babyId ?: activeBaby.activeBabyId() ?: return@launch
            repository.upsert(
                Measurement(
                    id = measurementId ?: RecordId.random(),
                    babyId = babyId,
                    at = at,
                    weightGrams = weight,
                    lengthMm = length,
                    headCircumferenceMm = head,
                    note = s.note.trim().ifEmpty { null },
                ),
            )
            _events.send(MeasurementEditEvent.Close)
        }
    }

    /** Today → now; another day → the edited record's time of day, else noon. */
    private fun timestampFor(date: LocalDate): Instant {
        val zone = timeZoneProvider.current()
        val now = clock.now()
        val previous = existing
        return when {
            previous != null && previous.at.toLocalDateTime(zone).date == date -> previous.at
            date == clock.today(zone) -> now
            else -> date.atTimeIn(LocalTime(NOON, 0), zone)
        }
    }

    private fun convertWeightUnit(
        s: MeasurementEditUiState,
        unit: WeightUnit,
    ): MeasurementEditUiState {
        if (unit == s.weightUnit) return s
        val grams = parseScaled(s.weight, if (s.weightUnit == WeightUnit.KG) 3 else 0)
        val text =
            when {
                grams == null -> s.weight
                unit == WeightUnit.G -> grams.toString()
                else -> formatInput(grams, 3).localized()
            }
        return s.cleared(MeasurementField.WEIGHT).copy(weightUnit = unit, weight = text)
    }

    private fun MeasurementEditUiState.cleared(field: MeasurementField) =
        copy(
            fieldErrors = fieldErrors - field,
            noValue = false,
        )

    private companion object {
        const val NOON = 12
    }
}

/**
 * Formats a stored integer for an input field without trailing zeros, using `.`; the screen shows
 * it with the locale separator. E.g. (4210, 3) → "4.21".
 */
internal fun formatInput(
    value: Int,
    scaleDigits: Int,
): String {
    var divisor = 1
    repeat(scaleDigits) { divisor *= 10 }
    val whole = value / divisor
    val fraction = (value % divisor).toString().padStart(scaleDigits, '0').trimEnd('0')
    return if (fraction.isEmpty()) whole.toString() else "$whole.$fraction"
}
