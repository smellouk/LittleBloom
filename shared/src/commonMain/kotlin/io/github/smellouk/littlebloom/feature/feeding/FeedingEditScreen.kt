package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.bottle_edit
import io.github.smellouk.littlebloom.resources.bottle_error
import io.github.smellouk.littlebloom.resources.bottle_log
import io.github.smellouk.littlebloom.resources.feeding_add_title
import io.github.smellouk.littlebloom.resources.feeding_common_delete
import io.github.smellouk.littlebloom.resources.feeding_common_note
import io.github.smellouk.littlebloom.resources.feeding_common_save
import io.github.smellouk.littlebloom.resources.feeding_edit_duration_left
import io.github.smellouk.littlebloom.resources.feeding_edit_duration_right
import io.github.smellouk.littlebloom.resources.feeding_edit_error_duration
import io.github.smellouk.littlebloom.resources.feeding_edit_error_future
import io.github.smellouk.littlebloom.resources.feeding_edit_error_not_found
import io.github.smellouk.littlebloom.resources.feeding_edit_error_running
import io.github.smellouk.littlebloom.resources.feeding_edit_finishing_side
import io.github.smellouk.littlebloom.resources.feeding_edit_minus
import io.github.smellouk.littlebloom.resources.feeding_edit_not_sure
import io.github.smellouk.littlebloom.resources.feeding_edit_plus
import io.github.smellouk.littlebloom.resources.feeding_edit_running_hint
import io.github.smellouk.littlebloom.resources.feeding_edit_start
import io.github.smellouk.littlebloom.resources.feeding_edit_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun FeedingEditScreen(
    state: FeedingEditUiState,
    onAction: (FeedingEditAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title =
                    stringResource(
                        when {
                            state.isBottle -> if (state.isNew) Res.string.bottle_log else Res.string.bottle_edit
                            state.isNew -> Res.string.feeding_add_title
                            else -> Res.string.feeding_edit_title
                        },
                    ),
                onEmergency = { onAction(FeedingEditAction.OpenEmergency) },
                onBack = { onAction(FeedingEditAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
        bottomBar = {
            LbPinnedBottomBar {
                LbPrimaryButton(
                    stringResource(Res.string.feeding_common_save),
                    onClick = { onAction(FeedingEditAction.Save) },
                    enabled = !state.loading && !state.saving && FeedingEditError.NOT_FOUND !in state.errors,
                    modifier = Modifier.testTag(FeedingTestTags.EDIT_SAVE),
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
            if (state.running) {
                Text(
                    stringResource(Res.string.feeding_edit_running_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val editable = !state.running && !state.loading
            DateTimeFields(
                label = stringResource(Res.string.feeding_edit_start),
                date = state.date,
                time = state.time,
                today = state.today,
                onDateChange = { onAction(FeedingEditAction.DateChanged(it)) },
                onTimeChange = { onAction(FeedingEditAction.TimeChanged(it)) },
                enabled = editable,
            )
            if (state.isBottle) {
                BottleFields(state, onAction)
            } else {
                MinutesStepper(
                    label = Res.string.feeding_edit_duration_left,
                    value = state.leftMinutes,
                    enabled = editable,
                    onValueChange = { onAction(FeedingEditAction.LeftChanged(it)) },
                    onStep = { onAction(FeedingEditAction.Step(BreastSide.LEFT, it)) },
                )
                MinutesStepper(
                    label = Res.string.feeding_edit_duration_right,
                    value = state.rightMinutes,
                    enabled = editable,
                    onValueChange = { onAction(FeedingEditAction.RightChanged(it)) },
                    onStep = { onAction(FeedingEditAction.Step(BreastSide.RIGHT, it)) },
                )
                if (editable) {
                    Text(
                        stringResource(Res.string.feeding_edit_finishing_side),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LbChipSet(
                        options =
                            listOf(
                                LbChipOption(FinishingChoice.LEFT, sideText(BreastSide.LEFT)),
                                LbChipOption(FinishingChoice.RIGHT, sideText(BreastSide.RIGHT)),
                                LbChipOption(
                                    FinishingChoice.NOT_SURE,
                                    stringResource(Res.string.feeding_edit_not_sure),
                                ),
                            ),
                        selected =
                            setOf(
                                when (state.shownFinishingSide) {
                                    BreastSide.LEFT -> FinishingChoice.LEFT
                                    BreastSide.RIGHT -> FinishingChoice.RIGHT
                                    null -> FinishingChoice.NOT_SURE
                                },
                            ),
                        onToggle = { choice -> onAction(FeedingEditAction.FinishingSideChanged(choice.side)) },
                    )
                }
            }
            LbTextField(
                value = state.note,
                onValueChange = { onAction(FeedingEditAction.NoteChanged(it)) },
                label = stringResource(Res.string.feeding_common_note),
                singleLine = false,
            )
            state.errors.forEach { error ->
                Text(
                    stringResource(error.message()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (!state.isNew && !state.running && !state.loading) {
                LbTextButton(
                    stringResource(Res.string.feeding_common_delete),
                    onClick = { onAction(FeedingEditAction.Delete) },
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(FeedingTestTags.EDIT_DELETE),
                )
            }
        }
    }
}

private enum class FinishingChoice(
    val side: BreastSide?,
) {
    LEFT(BreastSide.LEFT),
    RIGHT(BreastSide.RIGHT),
    NOT_SURE(null),
}

private fun FeedingEditError.message(): StringResource =
    when (this) {
        FeedingEditError.AMOUNT -> Res.string.bottle_error
        FeedingEditError.FUTURE -> Res.string.feeding_edit_error_future
        FeedingEditError.DURATION -> Res.string.feeding_edit_error_duration
        FeedingEditError.RUNNING -> Res.string.feeding_edit_error_running
        FeedingEditError.NOT_FOUND -> Res.string.feeding_edit_error_not_found
    }

/** Number field with −/+ 1 minute buttons (48 dp). */
@Composable
private fun MinutesStepper(
    label: StringResource,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onStep: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
        FilledTonalIconButton(
            onClick = { onStep(-1) },
            enabled = enabled,
            modifier = Modifier.size(LbSizes.minTouchTarget),
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(Res.string.feeding_edit_minus))
        }
        LbTextField(
            value = value,
            onValueChange = onValueChange,
            label = stringResource(label),
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(
            onClick = { onStep(1) },
            enabled = enabled,
            modifier = Modifier.size(LbSizes.minTouchTarget),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.feeding_edit_plus))
        }
    }
}
