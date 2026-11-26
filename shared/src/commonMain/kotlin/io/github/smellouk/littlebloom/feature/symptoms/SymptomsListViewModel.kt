package io.github.smellouk.littlebloom.feature.symptoms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.ObservationRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.UNDO_WINDOW_MILLIS
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class ObservationListItem(
    val id: RecordId,
    val category: ObservationCategory,
    val description: String,
    val at: LocalDateTime,
    val photos: Int,
    val audios: Int,
    val videos: Int,
)

data class ObservationDay(
    val date: LocalDate,
    val items: List<ObservationListItem>,
)

data class SymptomsListUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate(1970, 1, 1),
    val filter: ObservationCategory? = null,
    val days: List<ObservationDay> = emptyList(),
    /** Whether any observation exists at all (vs. none in the selected category). */
    val hasAny: Boolean = false,
    val infoVisible: Boolean = true,
    /** Set while a delete can still be undone. */
    val pendingDelete: RecordId? = null,
)

sealed interface SymptomsListAction {
    data class SelectFilter(val category: ObservationCategory?) : SymptomsListAction

    /**
     * Soft-deletes the record now (so the delete survives process death). Its encrypted
     * attachment files are kept for undo and removed when the undo window ends (or by the purge
     * on the next app start).
     */
    data class Delete(val id: RecordId) : SymptomsListAction

    data object UndoDelete : SymptomsListAction

    data object DismissInfo : SymptomsListAction
}

class SymptomsListViewModel(
    activeBaby: ActiveBabyProvider,
    private val repository: ObservationRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val infoNotice: ObservationInfoNotice = ObservationInfoNotice(),
) : ViewModel() {
    private val local = MutableStateFlow(Local())
    private var deleteJob: Job? = null

    /** Delete, undo and finish run in the order they were requested. */
    private val writes = Mutex()

    val state: StateFlow<SymptomsListUiState> =
        combine(
            activeBaby.flatMapActive(emptyList()) { repository.observeAll(it) },
            local,
            infoNotice.dismissed,
        ) { all, l, infoDismissed ->
            val zone = timeZoneProvider.current()
            val visible = all.filter { it.id != l.pendingDelete }
            val filtered = visible.filter { l.filter == null || it.category == l.filter }
            SymptomsListUiState(
                loading = false,
                today = clock.today(zone),
                filter = l.filter,
                days =
                    filtered
                        .map { it.toItem(it.at.toLocalDateTime(zone)) }
                        .groupBy { it.at.date }
                        .map { (date, items) -> ObservationDay(date, items) },
                hasAny = visible.isNotEmpty(),
                infoVisible = !infoDismissed,
                pendingDelete = l.pendingDelete,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SymptomsListUiState())

    fun onAction(action: SymptomsListAction) {
        when (action) {
            is SymptomsListAction.SelectFilter -> local.value = local.value.copy(filter = action.category)
            is SymptomsListAction.Delete -> scheduleDelete(action.id)
            SymptomsListAction.UndoDelete -> undoDelete()
            SymptomsListAction.DismissInfo -> infoNotice.dismiss()
        }
    }

    private fun scheduleDelete(id: RecordId) {
        // A second delete ends the first one's undo window right away (one undo at a time).
        val previous = local.value.pendingDelete
        deleteJob?.cancel()
        local.value = local.value.copy(pendingDelete = id)
        viewModelScope.launch {
            writes.withLock {
                if (previous != null && previous != id) repository.finishDelete(previous)
                repository.deleteWithUndo(id)
            }
        }
        deleteJob =
            viewModelScope.launch {
                delay(UNDO_WINDOW_MILLIS)
                // From here on undo is no longer offered, so the kept files can go.
                local.value = local.value.copy(pendingDelete = null)
                writes.withLock { repository.finishDelete(id) }
            }
    }

    private fun undoDelete() {
        val id = local.value.pendingDelete ?: return
        deleteJob?.cancel()
        deleteJob = null
        local.value = local.value.copy(pendingDelete = null)
        viewModelScope.launch { writes.withLock { repository.undoDelete(id) } }
    }

    private data class Local(
        val filter: ObservationCategory? = null,
        val pendingDelete: RecordId? = null,
    )

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}

private fun Observation.toItem(at: LocalDateTime) =
    ObservationListItem(
        id = id,
        category = category,
        description = description,
        at = at,
        photos = attachments.count { it.kind == AttachmentKind.PHOTO },
        audios = attachments.count { it.kind == AttachmentKind.AUDIO },
        videos = attachments.count { it.kind == AttachmentKind.VIDEO },
    )
