package io.github.smellouk.littlebloom.feature.diaper

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.feeding.DateTimeFields
import io.github.smellouk.littlebloom.feature.feeding.FeatureTopBar
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.diaper_add_title
import io.github.smellouk.littlebloom.resources.diaper_edit_error_future
import io.github.smellouk.littlebloom.resources.diaper_edit_title
import io.github.smellouk.littlebloom.resources.diaper_edit_type
import io.github.smellouk.littlebloom.resources.feeding_common_delete
import io.github.smellouk.littlebloom.resources.feeding_common_note
import io.github.smellouk.littlebloom.resources.feeding_common_save
import io.github.smellouk.littlebloom.resources.feeding_common_time
import io.github.smellouk.littlebloom.resources.feeding_edit_error_not_found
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
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

data class DiaperEditUiState(
    val isNew: Boolean,
    val today: LocalDate,
    val date: LocalDate,
    val time: LocalTime,
    val kind: DiaperKind = DiaperKind.WET,
    val note: String = "",
    val loading: Boolean = false,
    val saving: Boolean = false,
    val futureError: Boolean = false,
    val notFound: Boolean = false,
)

sealed interface DiaperEditAction {
    data class KindChanged(
        val kind: DiaperKind,
    ) : DiaperEditAction

    data class DateChanged(
        val date: LocalDate,
    ) : DiaperEditAction

    data class TimeChanged(
        val time: LocalTime,
    ) : DiaperEditAction

    data class NoteChanged(
        val text: String,
    ) : DiaperEditAction

    data object Save : DiaperEditAction

    // Handled by the route (the history screen deletes with Undo).
    data object Delete : DiaperEditAction

    data object Back : DiaperEditAction

    data object OpenEmergency : DiaperEditAction
}

/** Add or correct a diaper record (type, time, note). */
class DiaperEditViewModel(
    private val id: String?,
    private val activeBaby: ActiveBabyProvider,
    private val repository: DiaperRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private var original: Diaper? = null
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<DiaperEditUiState> = _state.asStateFlow()
    private val _saved = Channel<Unit>(Channel.BUFFERED)
    val saved: Flow<Unit> = _saved.receiveAsFlow()

    init {
        if (id != null) {
            _state.update { it.copy(loading = true) }
            viewModelScope.launch {
                val diaper = repository.get(RecordId(id))
                original = diaper
                if (diaper == null) {
                    _state.update { it.copy(loading = false, notFound = true) }
                } else {
                    val at = diaper.at.toLocalDateTime(timeZoneProvider.current())
                    _state.update {
                        it.copy(
                            loading = false,
                            date = at.date,
                            time = at.time,
                            kind = diaper.kind,
                            note = diaper.note.orEmpty(),
                        )
                    }
                }
            }
        }
    }

    fun onAction(action: DiaperEditAction) {
        when (action) {
            is DiaperEditAction.KindChanged -> _state.update { it.copy(kind = action.kind) }
            is DiaperEditAction.DateChanged -> _state.update { it.copy(date = action.date, futureError = false) }
            is DiaperEditAction.TimeChanged -> _state.update { it.copy(time = action.time, futureError = false) }
            is DiaperEditAction.NoteChanged -> _state.update { it.copy(note = action.text) }
            DiaperEditAction.Save -> save()
            DiaperEditAction.Delete, DiaperEditAction.Back, DiaperEditAction.OpenEmergency -> Unit
        }
    }

    private fun save() {
        val current = _state.value
        if (current.loading || current.notFound || current.saving) return
        val timeZone = timeZoneProvider.current()
        val previous = original
        val previousLocal = previous?.at?.toLocalDateTime(timeZone)
        val unchangedTime =
            previousLocal != null &&
                previousLocal.date == current.date &&
                previousLocal.hour == current.time.hour &&
                previousLocal.minute == current.time.minute
        val at = if (unchangedTime) previous.at else current.date.atTimeIn(current.time, timeZone)
        if (at > clock.now()) {
            _state.update { it.copy(futureError = true) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            // An edit keeps its baby; a new record goes to the active baby.
            val babyId = previous?.babyId ?: activeBaby.activeBabyId()
            if (babyId == null) {
                _state.update { it.copy(saving = false) }
                return@launch
            }
            repository.upsert(
                Diaper(
                    id = previous?.id ?: RecordId.random(),
                    babyId = babyId,
                    at = at,
                    kind = current.kind,
                    note = current.note.takeIf { it.isNotBlank() },
                ),
            )
            _saved.send(Unit)
        }
    }

    private fun initialState(): DiaperEditUiState {
        val now = clock.now().toLocalDateTime(timeZoneProvider.current())
        return DiaperEditUiState(
            isNew = id == null,
            today = now.date,
            date = now.date,
            time = LocalTime(now.hour, now.minute),
        )
    }
}

@Composable
fun DiaperEditScreen(
    state: DiaperEditUiState,
    onAction: (DiaperEditAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = stringResource(if (state.isNew) Res.string.diaper_add_title else Res.string.diaper_edit_title),
                onEmergency = { onAction(DiaperEditAction.OpenEmergency) },
                onBack = { onAction(DiaperEditAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
        bottomBar = {
            LbPinnedBottomBar {
                LbPrimaryButton(
                    stringResource(Res.string.feeding_common_save),
                    onClick = { onAction(DiaperEditAction.Save) },
                    enabled = !state.loading && !state.notFound && !state.saving,
                    modifier = Modifier.testTag(DiaperTestTags.EDIT_SAVE),
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(LbSpacing.screenPaddingCompact),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            if (state.notFound) {
                Text(
                    stringResource(Res.string.feeding_edit_error_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                return@Column
            }
            Text(stringResource(Res.string.diaper_edit_type), style = MaterialTheme.typography.titleMedium)
            DiaperTypeButtons(
                onLog = { onAction(DiaperEditAction.KindChanged(it)) },
                tagged = false,
                selected = state.kind,
            )
            DateTimeFields(
                label = stringResource(Res.string.feeding_common_time),
                date = state.date,
                time = state.time,
                today = state.today,
                onDateChange = { onAction(DiaperEditAction.DateChanged(it)) },
                onTimeChange = { onAction(DiaperEditAction.TimeChanged(it)) },
            )
            if (state.futureError) {
                Text(
                    stringResource(Res.string.diaper_edit_error_future),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            LbTextField(
                value = state.note,
                onValueChange = { onAction(DiaperEditAction.NoteChanged(it)) },
                label = stringResource(Res.string.feeding_common_note),
                singleLine = false,
            )
            if (!state.isNew) {
                LbTextButton(
                    stringResource(Res.string.feeding_common_delete),
                    onClick = { onAction(DiaperEditAction.Delete) },
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(DiaperTestTags.EDIT_DELETE),
                )
            }
        }
    }
}
