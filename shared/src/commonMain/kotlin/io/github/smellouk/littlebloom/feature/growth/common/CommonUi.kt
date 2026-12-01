package io.github.smellouk.littlebloom.feature.growth.common

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.LbAdaptivePair
import io.github.smellouk.littlebloom.core.designsystem.component.LbTopAppBar
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.babies.babyAwareTitle
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_back
import io.github.smellouk.littlebloom.resources.c_cancel
import io.github.smellouk.littlebloom.resources.c_ok
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * Top bar of the team-C screens. Kept in one place so it can be swapped for the shared top-bar
 * scaffold (team A) once that exists. The Emergency action is always the right-most item.
 */
@Composable
internal fun FeatureTopBar(
    title: String?,
    onEmergency: () -> Unit,
    onBack: (() -> Unit)? = null,
    artwork: DesignArt? = null,
    artworkScrollState: ScrollableState? = null,
    baby: BabyHeaderMode = BabyHeaderMode.NONE,
) {
    LbTopAppBar(
        title = title,
        artwork = artwork,
        artworkScrollState = artworkScrollState,
        titleContent = title?.let { babyAwareTitle(it, baby) },
        emergencyAction = { EmergencyTopBarAction(onClick = onEmergency) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(LbSizes.minTouchTarget)) {
                    Icon(LbIcons.Back, contentDescription = stringResource(Res.string.c_back))
                }
            }
        },
    )
}

/** A neutral tonal note (info line, export/backup warnings). Text first, never colour-only. */
@Composable
internal fun InfoNote(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = LbIcons.Info,
    warning: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val role = LittleBloomTheme.colors.warning
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (warning) role.container else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (warning) role.onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(Modifier.padding(LbSpacing.s4), verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            if (action != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { action() }
        }
    }
}

/** A labelled value button (date or time) that opens a picker. */
@Composable
internal fun PickerButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.primaryButtonHeight),
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Date + time picker buttons side by side; each opens the M3 picker (24 h). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateTimeFields(
    dateLabel: String,
    timeLabel: String,
    date: LocalDate,
    time: LocalTime?,
    onDate: (LocalDate) -> Unit,
    onTime: (LocalTime) -> Unit,
    formats: LbFormats,
    modifier: Modifier = Modifier,
) {
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    if (time == null) {
        PickerButton(
            dateLabel,
            formats.dateLong(date),
            onClick = { showDate = true },
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        LbAdaptivePair(
            texts = listOf(formats.dateLong(date), formats.time(time)).map { it to MaterialTheme.typography.bodyLarge },
            chrome = LbSpacing.s4 * 2,
            modifier = modifier,
            first = { PickerButton(dateLabel, formats.dateLong(date), onClick = { showDate = true }, modifier = it) },
            second = { PickerButton(timeLabel, formats.time(time), onClick = { showTime = true }, modifier = it) },
        )
    }
    if (showDate) {
        DatePickerDialogFor(date, onDismiss = { showDate = false }, onPicked = {
            showDate = false
            onDate(it)
        })
    }
    if (showTime && time != null) {
        val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    showTime = false
                    onTime(LocalTime(state.hour, state.minute))
                }) { Text(stringResource(Res.string.c_ok)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTime = false },
                ) { Text(stringResource(Res.string.c_cancel)) }
            },
            text = { TimePicker(state = state) },
        )
    }
}

/** M3 date picker dialog for a [LocalDate] (picker millis are UTC midnight). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DatePickerDialogFor(
    date: LocalDate,
    onDismiss: () -> Unit,
    onPicked: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDays() * MILLIS_PER_DAY)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis
                if (millis != null) onPicked(LocalDate.fromEpochDays(millis / MILLIS_PER_DAY)) else onDismiss()
            }) { Text(stringResource(Res.string.c_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.c_cancel)) } },
    ) {
        DatePicker(state = state, showModeToggle = false)
    }
}

private const val MILLIS_PER_DAY = 86_400_000L

/**
 * Bottom padding for lists under an extended FAB: the last row and its menu can scroll fully
 * above the button, also when the FAB label wraps at large font sizes.
 */
internal val FAB_CLEARANCE = 128.dp

/** Routes system back (gesture / button) to [onBack] while [enabled]. */
@Composable
internal fun InterceptBack(
    enabled: Boolean = true,
    onBack: () -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = enabled,
        onBackCompleted = onBack,
    )
}

/** Gutter for a body item in a list with a full-width illustrated heading. */
@Composable
internal fun InsetListContent(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = LbSpacing.screenPaddingCompact)) { content() }
}

internal fun LazyListScope.insetItem(key: String? = null, content: @Composable () -> Unit) {
    item(key = key) { InsetListContent(content) }
}
