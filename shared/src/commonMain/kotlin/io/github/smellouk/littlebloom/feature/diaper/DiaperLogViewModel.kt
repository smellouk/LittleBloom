package io.github.smellouk.littlebloom.feature.diaper

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.feeding.SnackbarMessage
import io.github.smellouk.littlebloom.feature.feeding.everySecond
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.diaper_kind_both
import io.github.smellouk.littlebloom.resources.diaper_kind_dirty
import io.github.smellouk.littlebloom.resources.diaper_kind_wet
import io.github.smellouk.littlebloom.resources.diaper_saved
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

data class DiaperLogUiState(
    /** The time that will be saved: now, or the parent's adjusted time. */
    val time: LocalTime = LocalTime(0, 0),
    val isNow: Boolean = true,
    /** Minutes subtracted by a shortcut chip (15/30), null for "Now" or a picked time. */
    val shortcutMinutes: Int? = null,
    val note: String = "",
    val expanded: Boolean = false,
    /** The baby the diaper is logged for; only with two or more babies (PRD FR-25). */
    val babyName: String? = null,
)

sealed interface DiaperLogAction {
    data class Log(
        val kind: DiaperKind,
    ) : DiaperLogAction

    /** Back to "now". */
    data object UseNow : DiaperLogAction

    data class MinutesAgo(
        val minutes: Int,
    ) : DiaperLogAction

    data class PickTime(
        val time: LocalTime,
    ) : DiaperLogAction

    data class NoteChanged(
        val text: String,
    ) : DiaperLogAction

    data object ToggleExpanded : DiaperLogAction

    /** The sheet was opened: start fresh at "now". */
    data object Reset : DiaperLogAction
}

/** "Diaper saved · wet · 14:02 [Undo]". */
data class DiaperSaved(
    val diaper: Diaper,
    val time: LocalTime,
) : SnackbarMessage {
    override val undoable: Boolean get() = true

    override suspend fun text(): String =
        getString(
            Res.string.diaper_saved,
            getString(diaper.kind.shortLabel()),
            timeText(time),
        )
}

internal fun DiaperKind.shortLabel(): StringResource =
    when (this) {
        DiaperKind.WET -> Res.string.diaper_kind_wet
        DiaperKind.DIRTY -> Res.string.diaper_kind_dirty
        DiaperKind.BOTH -> Res.string.diaper_kind_both
    }

/** The diaper quick-log sheet (SCREENS.md §7): a type tap saves immediately with the time shown. */
class DiaperLogViewModel(
    private val activeBaby: ActiveBabyProvider,
    private val repository: DiaperRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val draft = MutableStateFlow(Draft())
    private val _events = Channel<DiaperSaved>(Channel.BUFFERED)
    val events: Flow<DiaperSaved> = _events.receiveAsFlow()

    val state: StateFlow<DiaperLogUiState> =
        combine(
            draft,
            combine(activeBaby.observeActiveBaby(), activeBaby.observeBabies()) { baby, all ->
                baby?.name?.takeIf { all.size > 1 }
            },
            ticks.onStart { emit(Unit) },
        ) { d, babyName, _ ->
            DiaperLogUiState(
                babyName = babyName,
                time = (d.at ?: clock.now()).toLocalDateTime(timeZoneProvider.current()).time,
                isNow = d.at == null,
                shortcutMinutes = d.shortcutMinutes,
                note = d.note,
                expanded = d.expanded,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            DiaperLogUiState(time = nowTime()),
        )

    fun onAction(action: DiaperLogAction) {
        when (action) {
            is DiaperLogAction.Log -> log(action.kind)
            DiaperLogAction.UseNow -> draft.update { it.copy(at = null, shortcutMinutes = null) }
            is DiaperLogAction.MinutesAgo ->
                draft.update { it.copy(at = clock.now() - action.minutes.minutes, shortcutMinutes = action.minutes) }
            is DiaperLogAction.PickTime -> draft.update { it.copy(at = latestAt(action.time), shortcutMinutes = null) }
            is DiaperLogAction.NoteChanged -> draft.update { it.copy(note = action.text) }
            DiaperLogAction.ToggleExpanded -> draft.update { it.copy(expanded = !it.expanded) }
            DiaperLogAction.Reset -> draft.value = Draft()
        }
    }

    fun undo(event: DiaperSaved) {
        viewModelScope.launch { repository.delete(event.diaper.id) }
    }

    private fun log(kind: DiaperKind) {
        val current = draft.value
        draft.value = Draft()
        viewModelScope.launch {
            val babyId = activeBaby.activeBabyId() ?: return@launch
            val now = clock.now()
            val diaper =
                Diaper(
                    id = RecordId.random(),
                    babyId = babyId,
                    at = minOf(current.at ?: now, now),
                    kind = kind,
                    note = current.note.takeIf { it.isNotBlank() },
                )
            repository.upsert(diaper)
            _events.send(DiaperSaved(diaper, diaper.at.toLocalDateTime(timeZoneProvider.current()).time))
        }
    }

    /** [time] today, or yesterday when that would be in the future. */
    private fun latestAt(time: LocalTime): Instant {
        val timeZone = timeZoneProvider.current()
        val today = clock.today(timeZone)
        val candidate = today.atTimeIn(time, timeZone)
        return if (candidate <= clock.now()) candidate else today.minus(DatePeriod(days = 1)).atTimeIn(time, timeZone)
    }

    private fun nowTime(): LocalTime = clock.now().toLocalDateTime(timeZoneProvider.current()).time

    private data class Draft(
        val at: Instant? = null,
        val shortcutMinutes: Int? = null,
        val note: String = "",
        val expanded: Boolean = false,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
