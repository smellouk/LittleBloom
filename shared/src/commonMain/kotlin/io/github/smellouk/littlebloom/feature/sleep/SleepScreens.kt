package io.github.smellouk.littlebloom.feature.sleep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbDayHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbListRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.growth.common.DateTimeFields
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.InfoNote
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.feature.symptoms.ErrorText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_cancel
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_save
import io.github.smellouk.littlebloom.resources.sleep_add_title
import io.github.smellouk.littlebloom.resources.sleep_day_total
import io.github.smellouk.littlebloom.resources.sleep_delete_text
import io.github.smellouk.littlebloom.resources.sleep_delete_title
import io.github.smellouk.littlebloom.resources.sleep_edit_title
import io.github.smellouk.littlebloom.resources.sleep_end_date
import io.github.smellouk.littlebloom.resources.sleep_end_time
import io.github.smellouk.littlebloom.resources.sleep_error_another_running
import io.github.smellouk.littlebloom.resources.sleep_error_end_before_start
import io.github.smellouk.littlebloom.resources.sleep_error_future
import io.github.smellouk.littlebloom.resources.sleep_error_not_found
import io.github.smellouk.littlebloom.resources.sleep_history_empty
import io.github.smellouk.littlebloom.resources.sleep_history_title
import io.github.smellouk.littlebloom.resources.sleep_note
import io.github.smellouk.littlebloom.resources.sleep_running_note
import io.github.smellouk.littlebloom.resources.sleep_start_date
import io.github.smellouk.littlebloom.resources.sleep_start_time
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun SleepEditDestination(
    id: RecordId?,
    onClose: () -> Unit,
    onEmergency: () -> Unit,
    viewModel: SleepEditViewModel = koinViewModel(key = "sleep-edit-${id?.value}") { parametersOf(id) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.events.collect { onClose() } }
    SleepEditScreen(state, viewModel::onAction, onClose, onEmergency)
}

@Composable
internal fun SleepEditScreen(
    state: SleepEditUiState,
    onAction: (SleepEditAction) -> Unit,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
) {
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                stringResource(if (state.isNew) Res.string.sleep_add_title else Res.string.sleep_edit_title),
                onEmergency,
                onBack = onBack,
                baby = BabyHeaderMode.LABEL,
            )
        },
        bottomBar = {
            LbPinnedBottomBar {
                LbPrimaryButton(
                    stringResource(Res.string.c_save),
                    onClick = { onAction(SleepEditAction.Save) },
                    modifier = Modifier.testTag("sleep_save"),
                )
                if (!state.isNew) {
                    LbTextButton(
                        stringResource(Res.string.c_delete),
                        onClick = { onAction(SleepEditAction.Delete) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            DateTimeFields(
                dateLabel = stringResource(Res.string.sleep_start_date),
                timeLabel = stringResource(Res.string.sleep_start_time),
                date = state.startDate,
                time = state.startTime,
                onDate = { onAction(SleepEditAction.SetStartDate(it)) },
                onTime = { onAction(SleepEditAction.SetStartTime(it)) },
                formats = formats,
            )
            if (state.running) {
                InfoNote(stringResource(Res.string.sleep_running_note))
            } else {
                DateTimeFields(
                    dateLabel = stringResource(Res.string.sleep_end_date),
                    timeLabel = stringResource(Res.string.sleep_end_time),
                    date = state.endDate,
                    time = state.endTime,
                    onDate = { onAction(SleepEditAction.SetEndDate(it)) },
                    onTime = { onAction(SleepEditAction.SetEndTime(it)) },
                    formats = formats,
                )
            }
            state.errors
                .mapNotNull { it.message() }
                .distinct()
                .forEach { ErrorText(stringResource(it)) }
            LbTextField(
                value = state.note,
                onValueChange = { onAction(SleepEditAction.SetNote(it)) },
                label = stringResource(Res.string.sleep_note),
                singleLine = false,
            )
        }
    }
    if (state.showDeleteDialog) {
        LbConfirmDialog(
            title = stringResource(Res.string.sleep_delete_title),
            text = stringResource(Res.string.sleep_delete_text),
            confirmLabel = stringResource(Res.string.c_delete),
            dismissLabel = stringResource(Res.string.c_cancel),
            onConfirm = { onAction(SleepEditAction.ConfirmDelete) },
            onDismiss = { onAction(SleepEditAction.CancelDelete) },
            destructive = true,
        )
    }
}

private fun ValidationError.message() =
    when (this) {
        ValidationError.START_IN_FUTURE, ValidationError.END_IN_FUTURE, ValidationError.TIME_IN_FUTURE ->
            Res.string.sleep_error_future
        ValidationError.END_BEFORE_START, ValidationError.END_NOT_AFTER_START, ValidationError.NEGATIVE_DURATION ->
            Res.string.sleep_error_end_before_start
        ValidationError.ANOTHER_SESSION_RUNNING -> Res.string.sleep_error_another_running
        ValidationError.NOT_FOUND -> Res.string.sleep_error_not_found
        else -> null
    }

@Composable
internal fun SleepHistoryDestination(
    onBack: () -> Unit,
    onEdit: (RecordId) -> Unit,
    onEmergency: () -> Unit,
    viewModel: SleepHistoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SleepHistoryScreen(state, onBack, onEdit, onEmergency)
}

@Composable
internal fun SleepHistoryScreen(
    state: SleepHistoryUiState,
    onBack: () -> Unit,
    onEdit: (RecordId) -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
) {
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                stringResource(Res.string.sleep_history_title),
                onEmergency,
                onBack = onBack,
                baby = BabyHeaderMode.LABEL,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            if (state.loading) item { LbLoadingState() }
            if (!state.loading && state.days.isEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.sleep_history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = LbSpacing.s6),
                    )
                }
            }
            state.days.forEach { day ->
                item(key = "day-${day.date}") {
                    Column {
                        LbDayHeader(formats.dayHeader(day.date, state.today))
                        Text(
                            fill(stringResource(Res.string.sleep_day_total), formats.duration(day.total)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(day.sessions, key = { it.id.value }) { row ->
                    LbListRow {
                        SleepSessionRow(row, formats, onClick = { onEdit(row.id) }, onDelete = null)
                    }
                }
            }
        }
    }
}
