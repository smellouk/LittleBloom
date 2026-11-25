package io.github.smellouk.littlebloom.feature.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

enum class GrowthMetric { WEIGHT, LENGTH, HEAD }

/** Neutral difference to the previous weight ("+160 g since 16 Nov"). */
data class WeightChange(
    val grams: Int,
    val since: LocalDate,
)

data class MeasurementRow(
    val id: RecordId,
    val date: LocalDate,
    val weightGrams: Int?,
    val lengthMm: Int?,
    val headCircumferenceMm: Int?,
    val weightChange: WeightChange?,
)

/** One chart point in base units (g or mm). */
data class GrowthPoint(
    val date: LocalDate,
    val value: Int,
    val isBirth: Boolean = false,
)

data class GrowthUiState(
    val loading: Boolean = true,
    val metric: GrowthMetric = GrowthMetric.WEIGHT,
    val points: List<GrowthPoint> = emptyList(),
    val rows: List<MeasurementRow> = emptyList(),
    /** A deleted measurement that can still be restored. */
    val undoAvailable: Boolean = false,
)

sealed interface GrowthAction {
    data class SelectMetric(val metric: GrowthMetric) : GrowthAction

    data class Delete(val id: RecordId) : GrowthAction

    data object UndoDelete : GrowthAction

    data object UndoExpired : GrowthAction
}

/** Measurement list and the chart of the baby's own values. No reference curves, no judgement. */
class GrowthViewModel(
    private val measurements: MeasurementRepository,
    activeBaby: ActiveBabyProvider,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val metric = MutableStateFlow(GrowthMetric.WEIGHT)
    private val lastDeleted = MutableStateFlow<Measurement?>(null)

    val state: StateFlow<GrowthUiState> =
        combine(
            activeBaby.flatMapActive(emptyList()) { measurements.observeAll(it) },
            activeBaby.observeActiveBaby(),
            metric,
            lastDeleted,
        ) { all, baby, m, deleted ->
            val zone = timeZoneProvider.current()
            val dated = all.map { it to it.at.toLocalDateTime(zone).date }
            val ascending = dated.sortedBy { it.first.at }
            val birthValue =
                when (m) {
                    GrowthMetric.WEIGHT -> baby?.birthWeightGrams
                    GrowthMetric.LENGTH -> baby?.birthLengthMm
                    GrowthMetric.HEAD -> null
                }
            val birthPoint =
                if (baby != null &&
                    birthValue != null
                ) {
                    GrowthPoint(baby.birthDate, birthValue, isBirth = true)
                } else {
                    null
                }
            val points =
                listOfNotNull(birthPoint) +
                    ascending.mapNotNull { (measurement, date) ->
                        measurement.valueFor(m)?.let { GrowthPoint(date, it) }
                    }
            GrowthUiState(
                loading = false,
                metric = m,
                points = points,
                rows = rowsWithChanges(ascending).reversed(),
                undoAvailable = deleted != null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), GrowthUiState())

    fun onAction(action: GrowthAction) {
        when (action) {
            is GrowthAction.SelectMetric -> metric.value = action.metric
            is GrowthAction.Delete ->
                viewModelScope.launch {
                    val measurement = measurements.get(action.id) ?: return@launch
                    measurements.delete(action.id)
                    lastDeleted.value = measurement
                }
            GrowthAction.UndoDelete ->
                viewModelScope.launch {
                    lastDeleted.value?.let { measurements.upsert(it) }
                    lastDeleted.value = null
                }
            GrowthAction.UndoExpired -> lastDeleted.update { null }
        }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}

internal fun Measurement.valueFor(metric: GrowthMetric): Int? =
    when (metric) {
        GrowthMetric.WEIGHT -> weightGrams
        GrowthMetric.LENGTH -> lengthMm
        GrowthMetric.HEAD -> headCircumferenceMm
    }

private fun rowsWithChanges(ascending: List<Pair<Measurement, LocalDate>>): List<MeasurementRow> {
    var previousWeight: Pair<Int, LocalDate>? = null
    return ascending.map { (m, date) ->
        val change =
            m.weightGrams?.let { w -> previousWeight?.let { (pw, pd) -> WeightChange(w - pw, pd) } }
        m.weightGrams?.let { previousWeight = it to date }
        MeasurementRow(m.id, date, m.weightGrams, m.lengthMm, m.headCircumferenceMm, change)
    }
}
