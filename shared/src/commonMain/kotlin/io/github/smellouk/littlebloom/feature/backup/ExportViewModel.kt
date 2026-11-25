package io.github.smellouk.littlebloom.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.backup.ExportService
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.time.today
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.time.Clock

enum class ExportProblem { NO_SECTION, RANGE_INVALID, FAILED }

data class ExportUiState(
    val from: LocalDate = LocalDate(1970, 1, 1),
    val to: LocalDate = LocalDate(1970, 1, 1),
    val sections: Set<ExportSection> = ExportSection.entries.toSet(),
    val format: ExportFormat = ExportFormat.PDF,
    val busy: Boolean = false,
    val problem: ExportProblem? = null,
    /** File name of the last export that was saved or shared. */
    val done: String? = null,
)

sealed interface ExportAction {
    data class SetFrom(val date: LocalDate) : ExportAction

    data class SetTo(val date: LocalDate) : ExportAction

    data class ToggleSection(val section: ExportSection) : ExportAction

    data class SetFormat(val format: ExportFormat) : ExportAction

    /** [share] = share sheet, else the save dialog. */
    data class Create(val share: Boolean) : ExportAction

    data class Handled(val fileName: String?) : ExportAction

    data object HandOffFailed : ExportAction

    data object DismissMessage : ExportAction
}

sealed interface ExportEvent {
    data class Deliver(
        val path: String,
        val fileName: String,
        val format: ExportFormat,
        val share: Boolean,
    ) : ExportEvent
}

/** PDF/CSV export for a date range. The file is unencrypted; the screen warns before creating it. */
class ExportViewModel(
    private val exportService: ExportService,
    clock: Clock,
    timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val _state: MutableStateFlow<ExportUiState>
    val state: StateFlow<ExportUiState>

    private val _events = Channel<ExportEvent>(Channel.BUFFERED)
    val events: Flow<ExportEvent> = _events.receiveAsFlow()

    init {
        val today = clock.today(timeZoneProvider)
        _state = MutableStateFlow(ExportUiState(from = today.minus(DEFAULT_DAYS - 1, DateTimeUnit.DAY), to = today))
        state = _state.asStateFlow()
    }

    fun onAction(action: ExportAction) {
        when (action) {
            is ExportAction.SetFrom -> _state.update { it.copy(from = action.date, problem = null, done = null) }
            is ExportAction.SetTo -> _state.update { it.copy(to = action.date, problem = null, done = null) }
            is ExportAction.ToggleSection ->
                _state.update {
                    val sections =
                        if (action.section in
                            it.sections
                        ) {
                            it.sections - action.section
                        } else {
                            it.sections + action.section
                        }
                    it.copy(sections = sections, problem = null, done = null)
                }
            is ExportAction.SetFormat -> _state.update { it.copy(format = action.format, done = null) }
            is ExportAction.Create -> create(action.share)
            is ExportAction.Handled -> _state.update { it.copy(busy = false, done = action.fileName) }
            ExportAction.HandOffFailed -> _state.update { it.copy(busy = false, problem = ExportProblem.FAILED) }
            ExportAction.DismissMessage -> _state.update { it.copy(problem = null, done = null) }
        }
    }

    private fun create(share: Boolean) {
        val s = _state.value
        if (s.busy) return
        val problem =
            when {
                s.sections.isEmpty() -> ExportProblem.NO_SECTION
                s.to < s.from -> ExportProblem.RANGE_INVALID
                else -> null
            }
        if (problem != null) {
            _state.update { it.copy(problem = problem) }
            return
        }
        _state.update { it.copy(busy = true, problem = null, done = null) }
        viewModelScope.launch {
            when (val result = exportService.export(s.format, s.sections, s.from, s.to)) {
                is BackupResult.Success ->
                    _events.send(
                        ExportEvent.Deliver(result.path, result.fileName, s.format, share),
                    )
                is BackupResult.Failure -> _state.update { it.copy(busy = false, problem = ExportProblem.FAILED) }
            }
        }
    }

    private companion object {
        const val DEFAULT_DAYS = 14
    }
}
