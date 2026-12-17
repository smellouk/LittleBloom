package io.github.smellouk.littlebloom.feature.diaper

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.designsystem.component.LbDayHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbExtendedFab
import io.github.smellouk.littlebloom.core.designsystem.component.LbListRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.time.localDate
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.feeding.FeatureTopBar
import io.github.smellouk.littlebloom.feature.feeding.SnackbarMessage
import io.github.smellouk.littlebloom.feature.feeding.dayText
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.diaper_add_past
import io.github.smellouk.littlebloom.resources.diaper_deleted
import io.github.smellouk.littlebloom.resources.diaper_history_day
import io.github.smellouk.littlebloom.resources.diaper_history_empty
import io.github.smellouk.littlebloom.resources.diaper_history_empty_body
import io.github.smellouk.littlebloom.resources.diaper_history_title
import io.github.smellouk.littlebloom.resources.diaper_row_both
import io.github.smellouk.littlebloom.resources.diaper_row_dirty
import io.github.smellouk.littlebloom.resources.diaper_row_wet
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

data class DiaperRowUi(
    val id: String,
    val time: LocalTime,
    val kind: DiaperKind,
    val note: String?,
)

data class DiaperDayUi(
    val date: LocalDate,
    val wet: Int,
    val dirty: Int,
    val rows: List<DiaperRowUi>,
)

data class DiaperHistoryUiState(
    val today: LocalDate,
    val days: List<DiaperDayUi> = emptyList(),
    val loading: Boolean = true,
)

sealed interface DiaperHistoryAction {
    data class Delete(
        val id: String,
    ) : DiaperHistoryAction

    data class Edit(
        val id: String,
    ) : DiaperHistoryAction

    data object Add : DiaperHistoryAction

    data object Back : DiaperHistoryAction

    data object OpenEmergency : DiaperHistoryAction
}

data class DiaperDeleted(
    val diaper: Diaper,
) : SnackbarMessage {
    override val undoable: Boolean get() = true

    override suspend fun text(): String = getString(Res.string.diaper_deleted)
}

/** Diaper records by day with wet/dirty counts (SCREENS.md §7 "Diaper history"). */
class DiaperHistoryViewModel(
    activeBaby: ActiveBabyProvider,
    private val repository: DiaperRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val _events = Channel<DiaperDeleted>(Channel.BUFFERED)
    val events: Flow<DiaperDeleted> = _events.receiveAsFlow()

    val state: StateFlow<DiaperHistoryUiState> =
        activeBaby
            .flatMapActive(emptyList()) { repository.observeAll(it) }
            .map { diapers ->
                val timeZone = timeZoneProvider.current()
                DiaperHistoryUiState(
                    today = clock.today(timeZone),
                    loading = false,
                    days =
                        diapers
                            .groupBy { it.at.localDate(timeZone) }
                            .entries
                            .sortedByDescending { it.key }
                            .map { (date, items) ->
                                DiaperDayUi(
                                    date = date,
                                    wet = items.count { it.kind.isWet },
                                    dirty = items.count { it.kind.isDirty },
                                    rows =
                                        items.sortedByDescending { it.at }.map {
                                            DiaperRowUi(
                                                it.id.value,
                                                it.at.toLocalDateTime(timeZone).time,
                                                it.kind,
                                                it.note,
                                            )
                                        },
                                )
                            },
                )
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                DiaperHistoryUiState(today = clock.today(timeZoneProvider.current())),
            )

    fun onAction(action: DiaperHistoryAction) {
        if (action is DiaperHistoryAction.Delete) {
            viewModelScope.launch {
                val diaper = repository.get(RecordId(action.id)) ?: return@launch
                repository.delete(diaper.id)
                _events.send(DiaperDeleted(diaper))
            }
        }
    }

    fun undo(event: DiaperDeleted) {
        viewModelScope.launch { repository.upsert(event.diaper) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

@Composable
fun DiaperHistoryScreen(
    state: DiaperHistoryUiState,
    onAction: (DiaperHistoryAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = stringResource(Res.string.diaper_history_title),
                onEmergency = { onAction(DiaperHistoryAction.OpenEmergency) },
                onBack = { onAction(DiaperHistoryAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
        floatingActionButton = {
            LbExtendedFab(
                label = stringResource(Res.string.diaper_add_past),
                icon = LbIcons.Diaper,
                onClick = { onAction(DiaperHistoryAction.Add) },
            )
        },
        snackbarHost = { LbSnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag(DiaperTestTags.HISTORY_LIST),
            contentPadding =
                PaddingValues(
                    start = LbSpacing.screenPaddingCompact,
                    end = LbSpacing.screenPaddingCompact,
                    top = LbSpacing.s2,
                    bottom = LbSpacing.fabListBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            if (state.loading) item { LbLoadingState() }
            if (!state.loading && state.days.isEmpty()) {
                item(key = "empty") {
                    LbEmptyState(
                        title = stringResource(Res.string.diaper_history_empty),
                        body = stringResource(Res.string.diaper_history_empty_body),
                    )
                }
            }
            state.days.forEach { day ->
                item(key = "day-${day.date}") {
                    LbDayHeader(
                        stringResource(
                            Res.string.diaper_history_day,
                            dayText(day.date, state.today),
                            day.wet.toString(),
                            day.dirty.toString(),
                        ),
                    )
                }
                items(day.rows, key = { it.id }) { row ->
                    LbListRow {
                        LbTimelineRow(
                            headline = stringResource(row.kind.rowLabel()),
                            time = timeText(row.time),
                            type = if (row.kind == DiaperKind.WET) LbRecordType.DiaperWet else LbRecordType.DiaperDirty,
                            onClick = { onAction(DiaperHistoryAction.Edit(row.id)) },
                            supporting = row.note,
                        )
                    }
                }
            }
        }
    }
}

internal fun DiaperKind.rowLabel(): StringResource =
    when (this) {
        DiaperKind.WET -> Res.string.diaper_row_wet
        DiaperKind.DIRTY -> Res.string.diaper_row_dirty
        DiaperKind.BOTH -> Res.string.diaper_row_both
    }
