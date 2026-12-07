package io.github.smellouk.littlebloom.feature.diaper

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbSelectionCheck
import io.github.smellouk.littlebloom.core.designsystem.component.LbSheetHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.component.lbChipColors
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbColorRole
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.feature.feeding.TimePickerDialog
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.diaper_both
import io.github.smellouk.littlebloom.resources.diaper_change_time_or_note
import io.github.smellouk.littlebloom.resources.diaper_dirty
import io.github.smellouk.littlebloom.resources.diaper_log_title
import io.github.smellouk.littlebloom.resources.diaper_log_title_baby
import io.github.smellouk.littlebloom.resources.diaper_now_time
import io.github.smellouk.littlebloom.resources.diaper_tap_type_to_save
import io.github.smellouk.littlebloom.resources.diaper_time_minus_15
import io.github.smellouk.littlebloom.resources.diaper_time_minus_30
import io.github.smellouk.littlebloom.resources.diaper_time_now
import io.github.smellouk.littlebloom.resources.diaper_time_pick
import io.github.smellouk.littlebloom.resources.diaper_wet
import io.github.smellouk.littlebloom.resources.feeding_common_close
import io.github.smellouk.littlebloom.resources.feeding_common_note
import io.github.smellouk.littlebloom.resources.feeding_common_time
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Test tags used by Maestro flows. */
object DiaperTestTags {
    const val WET = "diaper_wet"
    const val DIRTY = "diaper_dirty"
    const val BOTH = "diaper_both"

    /** The sheet saves on a type tap; this tag marks the type row ("tap a type to save"). */
    const val SAVE = "diaper_save"
    const val EXPAND = "diaper_expand"
    const val NOTE = "diaper_note"
    const val HISTORY_LIST = "diaper_history_list"
    const val EDIT_SAVE = "diaper_edit_save"
    const val EDIT_DELETE = "diaper_edit_delete"
}

/** Modal sheet wrapper; the content is [DiaperLogContent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaperLogSheet(
    state: DiaperLogUiState,
    onAction: (DiaperLogAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // Sheets render in their own window; expose test tags there too (Maestro).
        modifier = Modifier.testTagsAsResourceIds(),
    ) {
        DiaperLogContent(state, onAction, onClose = onDismiss)
    }
}

/** Sheet content (SCREENS.md §7): three large type buttons that save immediately. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiaperLogContent(
    state: DiaperLogUiState,
    onAction: (DiaperLogAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickTime by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LbSpacing.s6),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        LbSheetHeader(
            title =
                state.babyName?.let { stringResource(Res.string.diaper_log_title_baby, it) }
                    ?: stringResource(Res.string.diaper_log_title),
            closeContentDescription = stringResource(Res.string.feeding_common_close),
            onClose = onClose,
        )
        Column(
            Modifier.padding(horizontal = LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Text(
                if (state.isNow) {
                    stringResource(
                        Res.string.diaper_now_time,
                        timeText(state.time),
                    )
                } else {
                    timeText(state.time)
                },
                style = LittleBloomTheme.typography.timeLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val saveActions: @Composable () -> Unit = {
                Text(
                    stringResource(Res.string.diaper_tap_type_to_save),
                    style = MaterialTheme.typography.bodyLarge,
                )
                DiaperTypeButtons(onLog = { onAction(DiaperLogAction.Log(it)) })
            }
            if (!state.expanded) saveActions()
            TextButton(
                onClick = { onAction(DiaperLogAction.ToggleExpanded) },
                modifier = Modifier.heightIn(min = LbSizes.minTouchTarget).testTag(DiaperTestTags.EXPAND),
            ) {
                Text(stringResource(Res.string.diaper_change_time_or_note), style = MaterialTheme.typography.labelLarge)
                Icon(
                    if (state.expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.padding(start = LbSpacing.s1),
                )
            }
            if (state.expanded) {
                Text(stringResource(Res.string.feeding_common_time), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                    TimeChip(Res.string.diaper_time_now, state.isNow) { onAction(DiaperLogAction.UseNow) }
                    TimeChip(Res.string.diaper_time_minus_15, state.shortcutMinutes == MINUS_15) {
                        onAction(DiaperLogAction.MinutesAgo(MINUS_15))
                    }
                    TimeChip(Res.string.diaper_time_minus_30, state.shortcutMinutes == MINUS_30) {
                        onAction(DiaperLogAction.MinutesAgo(MINUS_30))
                    }
                    TimeChip(Res.string.diaper_time_pick, !state.isNow && state.shortcutMinutes == null) {
                        pickTime =
                            true
                    }
                }
                LbTextField(
                    value = state.note,
                    onValueChange = { onAction(DiaperLogAction.NoteChanged(it)) },
                    label = stringResource(Res.string.feeding_common_note),
                    singleLine = false,
                    modifier = Modifier.testTag(DiaperTestTags.NOTE),
                )
                saveActions()
            }
        }
    }
    if (pickTime) {
        TimePickerDialog(
            initial = state.time,
            title = stringResource(Res.string.feeding_common_time),
            onDismiss = { pickTime = false },
            onConfirm = {
                pickTime = false
                onAction(DiaperLogAction.PickTime(it))
            },
        )
    }
}

private const val MINUS_15 = 15
private const val MINUS_30 = 30

@Composable
private fun TimeChip(
    label: StringResource,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        border = null,
        colors = lbChipColors(),
        leadingIcon =
            if (selected) {
                { LbSelectionCheck() }
            } else {
                null
            },
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(label), style = MaterialTheme.typography.labelLarge) },
        shape = MaterialTheme.shapes.small,
    )
}

/** Wet / Dirty / Both, ≥ 88 dp tall; stacked at large font scale. */
@Composable
internal fun DiaperTypeButtons(
    onLog: (DiaperKind) -> Unit,
    modifier: Modifier = Modifier,
    tagged: Boolean = true,
    selected: DiaperKind? = null,
) {
    val colors = LittleBloomTheme.colors
    val buttons: List<Triple<DiaperKind, StringResource, Pair<ImageVector, LbColorRole>>> =
        listOf(
            Triple(DiaperKind.WET, Res.string.diaper_wet, LbIcons.DiaperWet to colors.diaperWet),
            Triple(DiaperKind.DIRTY, Res.string.diaper_dirty, LbIcons.DiaperDirty to colors.diaperDirty),
            Triple(DiaperKind.BOTH, Res.string.diaper_both, LbIcons.Diaper to colors.diaperDirty),
        )
    val stack = LocalDensity.current.fontScale >= STACK_FONT_SCALE
    val content: @Composable (Modifier) -> Unit = { itemModifier ->
        buttons.forEach { (kind, label, visual) ->
            val tag =
                when (kind) {
                    DiaperKind.WET -> DiaperTestTags.WET
                    DiaperKind.DIRTY -> DiaperTestTags.DIRTY
                    DiaperKind.BOTH -> DiaperTestTags.BOTH
                }
            DiaperTypeButton(
                label = stringResource(label),
                icon = visual.first,
                role = visual.second,
                selected = selected == kind,
                onClick = { onLog(kind) },
                modifier = if (tagged) itemModifier.testTag(tag) else itemModifier,
            )
        }
    }
    val rowModifier = if (tagged) modifier.testTag(DiaperTestTags.SAVE) else modifier
    if (stack) {
        Column(rowModifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            content(Modifier.fillMaxWidth())
        }
    } else {
        Row(rowModifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            content(Modifier.weight(1f))
        }
    }
}

private const val STACK_FONT_SCALE = 1.5f

@Composable
private fun DiaperTypeButton(
    label: String,
    icon: ImageVector,
    role: LbColorRole,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 88.dp),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primary else role.container,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else role.onContainer,
    ) {
        Column(
            Modifier.padding(LbSpacing.s3),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2, Alignment.CenterVertically),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else role.accent,
            )
            Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}
