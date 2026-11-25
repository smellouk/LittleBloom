package io.github.smellouk.littlebloom.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.backup.ExportService
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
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

/** A baby the export can be limited to (archived babies too: their data is kept). */
data class ExportBaby(
    val id: String,
    val name: String,
    val color: BabyColor,
)

data class ExportUiState(
    /** Every baby; the chooser is shown only with two or more. */
    val babies: List<ExportBaby> = emptyList(),
    /** The baby to export, or null for all babies. */
    val babyId: String? = null,
    val from: LocalDate = LocalDate(1970, 1, 1),
    val to: LocalDate = LocalDate(1970, 1, 1),
    val sections: Set<ExportSection> = ExportSection.entries.toSet(),
    val format: ExportFormat = ExportFormat.PDF,
    val busy: Boolean = false,
    val problem: ExportProblem? = null,
    /** File name of a created report that can now be saved or shared. */
    val ready: String? = null,
    /** File name of the last report that was saved or shared. */
    val done: String? = null,
)

sealed interface ExportAction {
    /** [id] null = all babies. */
    data class SelectBaby(val id: String?) : ExportAction

    data class SetFrom(val date: LocalDate) : ExportAction

    data class SetTo(val date: LocalDate) : ExportAction

    data class ToggleSection(val section: ExportSection) : ExportAction

    data class SetFormat(val format: ExportFormat) : ExportAction

    /** Creates the report; Save and Share are offered once it is ready. */
    data object Create : ExportAction

    data object Save : ExportAction

    data object Share : ExportAction

    /** The save dialog or share sheet finished: [fileName] is null when the save was cancelled. */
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

/**
 * PDF/CSV export for a date range: "Create report" first, then Save or Share. The file is
 * unencrypted; the screen warns before creating it. The copy in the app cache is deleted as soon
 * as it was saved (or saving failed), when any setting changes, when a new report is created, when
 * this screen closes, or by the startup cleanup after a crash. A shared file is kept until then
 * because the share target may still read it and the share sheet reports no result.
 */
class ExportViewModel(
    private val exportService: ExportService,
    private val tempFiles: TempFiles,
    clock: Clock,
    timeZoneProvider: TimeZoneProvider,
    babies: BabyRepository,
    activeBaby: ActiveBabyProvider,
) : ViewModel() {
    private val _state: MutableStateFlow<ExportUiState>
    val state: StateFlow<ExportUiState>

    private val _events = Channel<ExportEvent>(Channel.BUFFERED)
    val events: Flow<ExportEvent> = _events.receiveAsFlow()

    /** The plaintext report in the app cache, until it is deleted. */
    private var exportedPath: String? = null
    private var exportedFormat: ExportFormat = ExportFormat.PDF

    /** The pending hand-off is a share (keep the file) rather than a save (delete once saved). */
    private var sharing = false

    init {
        val today = clock.today(timeZoneProvider)
        _state = MutableStateFlow(ExportUiState(from = today.minus(DEFAULT_DAYS - 1, DateTimeUnit.DAY), to = today))
        state = _state.asStateFlow()
        viewModelScope.launch {
            // Preselect the baby the parent is looking at; "All babies" is one tap away.
            val activeId = activeBaby.activeBabyId()?.value
            babies.observeBabies().collect { list ->
                _state.update { s ->
                    val ids = list.map { it.id.value }
                    s.copy(
                        babies = list.map { ExportBaby(it.id.value, it.name, it.color) },
                        babyId =
                            when {
                                s.babies.isEmpty() -> activeId?.takeIf { it in ids } ?: ids.firstOrNull()
                                s.babyId == null || s.babyId in ids -> s.babyId
                                else -> ids.firstOrNull()
                            },
                    )
                }
            }
        }
    }

    fun onAction(action: ExportAction) {
        when (action) {
            is ExportAction.SetFrom -> changeSettings { it.copy(from = action.date) }
            is ExportAction.SetTo -> changeSettings { it.copy(to = action.date) }
            is ExportAction.ToggleSection ->
                changeSettings {
                    val sections =
                        if (action.section in
                            it.sections
                        ) {
                            it.sections - action.section
                        } else {
                            it.sections + action.section
                        }
                    it.copy(sections = sections)
                }
            is ExportAction.SetFormat -> changeSettings { it.copy(format = action.format) }
            is ExportAction.SelectBaby -> changeSettings { it.copy(babyId = action.id) }
            ExportAction.Create -> create()
            ExportAction.Save -> deliver(share = false)
            ExportAction.Share -> deliver(share = true)
            is ExportAction.Handled -> handled(action.fileName)
            ExportAction.HandOffFailed -> {
                deleteExport()
                _state.update { it.copy(busy = false, ready = null, problem = ExportProblem.FAILED) }
            }
            ExportAction.DismissMessage -> _state.update { it.copy(problem = null, done = null) }
        }
    }

    /** Any change makes a created report stale: drop it so Save/Share never hand out old data. */
    private fun changeSettings(transform: (ExportUiState) -> ExportUiState) {
        if (_state.value.busy) return
        deleteExport()
        _state.update { transform(it).copy(problem = null, done = null, ready = null) }
    }

    private fun create() {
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
        _state.update { it.copy(busy = true, problem = null, done = null, ready = null) }
        deleteExport()
        viewModelScope.launch {
            // With a single baby "all" and "this baby" are the same report.
            val babyId = s.babyId?.takeIf { s.babies.size > 1 }?.let(::RecordId)
            when (val result = exportService.export(s.format, s.sections, s.from, s.to, babyId)) {
                is BackupResult.Success -> {
                    exportedPath = result.path
                    exportedFormat = s.format
                    _state.update { it.copy(busy = false, ready = result.fileName) }
                }
                is BackupResult.Failure -> _state.update { it.copy(busy = false, problem = ExportProblem.FAILED) }
            }
        }
    }

    private fun deliver(share: Boolean) {
        val path = exportedPath ?: return
        val name = _state.value.ready ?: return
        if (_state.value.busy) return
        sharing = share
        _state.update { it.copy(busy = true, problem = null, done = null) }
        viewModelScope.launch { _events.send(ExportEvent.Deliver(path, name, exportedFormat, share)) }
    }

    private fun handled(fileName: String?) {
        when {
            sharing -> _state.update { it.copy(busy = false, done = fileName) }
            // Saved: the cached copy is no longer needed.
            fileName != null -> {
                deleteExport()
                _state.update { it.copy(busy = false, ready = null, done = fileName) }
            }
            // Save dialog cancelled: keep the report so the parent can share it or save again.
            else -> _state.update { it.copy(busy = false) }
        }
    }

    private fun deleteExport() {
        exportedPath?.let(tempFiles::delete)
        exportedPath = null
    }

    override fun onCleared() {
        deleteExport()
    }

    private companion object {
        const val DEFAULT_DAYS = 14
    }
}
