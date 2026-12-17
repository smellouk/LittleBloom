package io.github.smellouk.littlebloom.feature.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSegment
import io.github.smellouk.littlebloom.core.designsystem.component.LbSegmentGroup
import io.github.smellouk.littlebloom.core.designsystem.component.LbSwitchIndicator
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.feeding.FeatureTopBar
import io.github.smellouk.littlebloom.feature.feeding.TimePickerDialog
import io.github.smellouk.littlebloom.feature.feeding.durationText
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.quiet_clear
import io.github.smellouk.littlebloom.resources.quiet_end
import io.github.smellouk.littlebloom.resources.quiet_same
import io.github.smellouk.littlebloom.resources.quiet_start
import io.github.smellouk.littlebloom.resources.quiet_summary
import io.github.smellouk.littlebloom.resources.quiet_title
import io.github.smellouk.littlebloom.resources.reminders_action_resume
import io.github.smellouk.littlebloom.resources.reminders_anchor
import io.github.smellouk.littlebloom.resources.reminders_anchor_end
import io.github.smellouk.littlebloom.resources.reminders_anchor_start
import io.github.smellouk.littlebloom.resources.reminders_autosave
import io.github.smellouk.littlebloom.resources.reminders_banner_footnote
import io.github.smellouk.littlebloom.resources.reminders_enable
import io.github.smellouk.littlebloom.resources.reminders_enable_error
import io.github.smellouk.littlebloom.resources.reminders_enable_helper
import io.github.smellouk.littlebloom.resources.reminders_fixed_add
import io.github.smellouk.littlebloom.resources.reminders_fixed_empty
import io.github.smellouk.littlebloom.resources.reminders_fixed_remove
import io.github.smellouk.littlebloom.resources.reminders_interval_error
import io.github.smellouk.littlebloom.resources.reminders_interval_helper
import io.github.smellouk.littlebloom.resources.reminders_interval_hours
import io.github.smellouk.littlebloom.resources.reminders_interval_minutes
import io.github.smellouk.littlebloom.resources.reminders_interval_unsaved
import io.github.smellouk.littlebloom.resources.reminders_interval_words
import io.github.smellouk.littlebloom.resources.reminders_mode_fixed
import io.github.smellouk.littlebloom.resources.reminders_mode_interval
import io.github.smellouk.littlebloom.resources.reminders_notifications_allow
import io.github.smellouk.littlebloom.resources.reminders_notifications_off
import io.github.smellouk.littlebloom.resources.reminders_pause_1h
import io.github.smellouk.littlebloom.resources.reminders_pause_helper
import io.github.smellouk.littlebloom.resources.reminders_pause_pick
import io.github.smellouk.littlebloom.resources.reminders_pause_title
import io.github.smellouk.littlebloom.resources.reminders_pause_until_6
import io.github.smellouk.littlebloom.resources.reminders_pause_until_tomorrow
import io.github.smellouk.littlebloom.resources.reminders_paused_chip
import io.github.smellouk.littlebloom.resources.reminders_pick_time
import io.github.smellouk.littlebloom.resources.reminders_step_enable
import io.github.smellouk.littlebloom.resources.reminders_step_interval
import io.github.smellouk.littlebloom.resources.reminders_step_schedule
import io.github.smellouk.littlebloom.resources.reminders_step_times
import io.github.smellouk.littlebloom.resources.reminders_title
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Test tags used by Maestro flows. */
object ReminderTestTags {
    const val ENABLE = "reminder_enable"
    const val MODE_INTERVAL = "reminder_mode_interval"
    const val MODE_FIXED = "reminder_mode_fixed"
    const val INTERVAL_INPUT = "reminder_interval_input"
    const val INTERVAL_MINUTES_INPUT = "reminder_interval_minutes_input"
    const val ANCHOR_START = "reminder_anchor_start"
    const val ANCHOR_END = "reminder_anchor_end"
    const val ADD_TIME = "reminder_add_time"
    const val PAUSE_1H = "reminder_pause_1h"
    const val PAUSE_UNTIL_6 = "reminder_pause_until_6"
    const val PAUSE_TOMORROW = "reminder_pause_tomorrow"
    const val PAUSE_PICK = "reminder_pause_pick"
    const val RESUME = "reminder_resume"
    const val ALLOW_NOTIFICATIONS = "reminder_allow_notifications"
    const val ALARM_START_LEFT = "alarm_start_left"
    const val ALARM_START_RIGHT = "alarm_start_right"
    const val ALARM_SNOOZE = "alarm_snooze"
    const val ALARM_DISMISS = "alarm_dismiss"
}

@Composable
fun ReminderSettingsScreen(
    state: ReminderSettingsUiState,
    onAction: (ReminderSettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickFixedTime by rememberSaveable { mutableStateOf(false) }
    var pickPauseTime by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = stringResource(Res.string.reminders_title),
                onEmergency = { onAction(ReminderSettingsAction.OpenEmergency) },
                onBack = { onAction(ReminderSettingsAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            // Setup reads top to bottom: choose a schedule → enter it → turn reminders on.
            Text(
                stringResource(Res.string.reminders_autosave),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.pausedUntil?.let { until ->
                PausedRow(whenText(until, state.today), onResume = { onAction(ReminderSettingsAction.Resume) })
            }
            SectionTitle(Res.string.reminders_step_schedule)
            Segmented(
                options =
                    listOf(
                        Triple(
                            ReminderMode.INTERVAL,
                            Res.string.reminders_mode_interval,
                            ReminderTestTags.MODE_INTERVAL,
                        ),
                        Triple(ReminderMode.FIXED, Res.string.reminders_mode_fixed, ReminderTestTags.MODE_FIXED),
                    ),
                selected = state.mode,
                onSelect = { onAction(ReminderSettingsAction.SelectMode(it)) },
            )
            when (state.mode) {
                ReminderMode.INTERVAL -> IntervalSection(state, onAction)
                ReminderMode.FIXED -> FixedTimesSection(state, onAction, onAdd = { pickFixedTime = true })
            }
            HorizontalDivider()
            SectionTitle(Res.string.reminders_step_enable)
            EnableRow(state, onAction)
            // Permission problems sit right next to the switch they affect.
            if (!state.notificationsGranted) {
                NotificationsRow(onAllow = { onAction(ReminderSettingsAction.RequestNotifications) })
            }
            if (state.bannerIssues.isNotEmpty()) {
                ReminderDeliveryBanner(
                    state.bannerIssues,
                    onOpenSettings = { onAction(ReminderSettingsAction.OpenIssueSettings(it)) },
                )
            }
            // Confirms what is saved: "Next reminder: today 14:30".
            ReminderStatusCard(
                status = state.status,
                today = state.today,
                onAction = { action ->
                    when (action) {
                        ReminderCardAction.TurnOn -> onAction(ReminderSettingsAction.SetEnabled(true))
                        ReminderCardAction.Resume -> onAction(ReminderSettingsAction.Resume)
                        ReminderCardAction.AddTime -> pickFixedTime = true
                        ReminderCardAction.SetUp -> Unit
                    }
                },
                onOpenSettings = null,
                // The full banner with per-problem links is right above: don't repeat the warning.
                onCheckSettings = null,
                showQualifier = false,
            )
            QuietHoursSection(state.quietHours, onAction)
            if (state.enabled) {
                HorizontalDivider()
                PauseSection(state, onAction, onPick = { pickPauseTime = true })
            }
            Text(
                stringResource(Res.string.reminders_banner_footnote),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (pickFixedTime) {
        TimePickerDialog(
            initial = LocalTime(12, 0),
            title = stringResource(Res.string.reminders_pick_time),
            onDismiss = { pickFixedTime = false },
            onConfirm = {
                pickFixedTime = false
                onAction(ReminderSettingsAction.AddFixedTime(it))
            },
        )
    }
    if (pickPauseTime) {
        TimePickerDialog(
            initial = LocalTime(6, 0),
            title = stringResource(Res.string.reminders_pause_title),
            onDismiss = { pickPauseTime = false },
            onConfirm = {
                pickPauseTime = false
                onAction(ReminderSettingsAction.PauseUntil(it))
            },
        )
    }
}

@Composable
private fun QuietHoursSection(hours: QuietHours?, onAction: (ReminderSettingsAction) -> Unit) {
    var pickingStart by rememberSaveable { mutableStateOf(false) }
    var startMinutes by rememberSaveable { mutableStateOf<Int?>(null) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    SectionTitle(Res.string.quiet_title)
    if (hours != null) {
        Text(stringResource(Res.string.quiet_summary, timeText(hours.start), timeText(hours.end)))
    }
    PauseButton(stringResource(Res.string.quiet_start), "quiet_hours_set") { pickingStart = true }
    if (hours != null) {
        LbTextButton(
            stringResource(Res.string.quiet_clear),
            onClick = { onAction(ReminderSettingsAction.SetQuietHours(null)) },
        )
    }
    if (pickingStart) {
        TimePickerDialog(
            initial = hours?.start ?: LocalTime(22, 0),
            title = stringResource(Res.string.quiet_start),
            onDismiss = { pickingStart = false },
            onConfirm = {
                pickingStart = false
                invalid = false
                startMinutes = it.hour * 60 + it.minute
            },
        )
    }
    startMinutes?.let { minutes ->
        val start = LocalTime(minutes / 60, minutes % 60)
        TimePickerDialog(
            initial = hours?.end ?: LocalTime(7, 0),
            title = stringResource(if (invalid) Res.string.quiet_same else Res.string.quiet_end),
            onDismiss = { startMinutes = null },
            onConfirm = { end ->
                if (start == end) {
                    invalid = true
                } else {
                    startMinutes = null
                    onAction(ReminderSettingsAction.SetQuietHours(QuietHours(start, end)))
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun EnableRow(
    state: ReminderSettingsUiState,
    onAction: (ReminderSettingsAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = LbSizes.minTouchTarget)
                .toggleable(
                    value = state.enabled,
                    role = Role.Switch,
                    onValueChange = { onAction(ReminderSettingsAction.SetEnabled(it)) },
                ).testTag(ReminderTestTags.ENABLE),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.reminders_enable),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            LbSwitchIndicator(state.enabled)
        }
        val configured = state.interval != null || state.fixedTimes.isNotEmpty()
        when {
            state.enableError ->
                Text(
                    stringResource(Res.string.reminders_enable_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            !state.enabled && !configured ->
                Text(
                    stringResource(Res.string.reminders_enable_helper),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
    }
}

@Composable
private fun <K> Segmented(
    options: List<Triple<K, StringResource, String>>,
    selected: K,
    onSelect: (K) -> Unit,
) {
    LbSegmentGroup { choiceModifier ->
        options.forEach { (key, label, tag) ->
            LbSegment(
                selected = key == selected,
                onClick = { onSelect(key) },
                modifier = choiceModifier.testTag(tag),
                label = stringResource(label),
            )
        }
    }
}

@Composable
private fun IntervalSection(
    state: ReminderSettingsUiState,
    onAction: (ReminderSettingsAction) -> Unit,
) {
    SectionTitle(Res.string.reminders_step_interval)
    Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
        LbTextField(
            value = state.intervalHours,
            onValueChange = { onAction(ReminderSettingsAction.IntervalHoursChanged(it)) },
            label = stringResource(Res.string.reminders_interval_hours),
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(1f).testTag(ReminderTestTags.INTERVAL_INPUT),
        )
        LbTextField(
            value = state.intervalMinutes,
            onValueChange = { onAction(ReminderSettingsAction.IntervalMinutesChanged(it)) },
            label = stringResource(Res.string.reminders_interval_minutes),
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(1f).testTag(ReminderTestTags.INTERVAL_MINUTES_INPUT),
        )
    }
    when {
        state.intervalInvalid ->
            Text(
                stringResource(Res.string.reminders_interval_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        state.interval != null ->
            Text(
                stringResource(Res.string.reminders_interval_words, durationText(state.interval)),
                style = MaterialTheme.typography.bodyLarge,
            )
        else ->
            Text(
                stringResource(Res.string.reminders_interval_unsaved),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }
    Text(
        stringResource(Res.string.reminders_interval_helper),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SectionTitle(Res.string.reminders_anchor)
    Segmented(
        options =
            listOf(
                Triple(IntervalAnchor.START, Res.string.reminders_anchor_start, ReminderTestTags.ANCHOR_START),
                Triple(IntervalAnchor.END, Res.string.reminders_anchor_end, ReminderTestTags.ANCHOR_END),
            ),
        selected = state.anchor,
        onSelect = { onAction(ReminderSettingsAction.AnchorChanged(it)) },
    )
}

@Composable
private fun FixedTimesSection(
    state: ReminderSettingsUiState,
    onAction: (ReminderSettingsAction) -> Unit,
    onAdd: () -> Unit,
) {
    SectionTitle(Res.string.reminders_step_times)
    if (state.fixedTimes.isEmpty()) {
        Text(
            stringResource(Res.string.reminders_fixed_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    state.fixedTimes.forEach { time ->
        val text = timeText(time)
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(
                Modifier.fillMaxWidth().padding(start = LbSpacing.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(LbIcons.Reminder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).padding(start = LbSpacing.s3),
                )
                IconButton(onClick = {
                    onAction(ReminderSettingsAction.RemoveFixedTime(time))
                }, modifier = Modifier.size(LbSizes.minTouchTarget)) {
                    Icon(LbIcons.Close, contentDescription = stringResource(Res.string.reminders_fixed_remove, text))
                }
            }
        }
    }
    LbSecondaryButton(
        stringResource(Res.string.reminders_fixed_add),
        onClick = onAdd,
        icon = LbIcons.Reminder,
        modifier = Modifier.testTag(ReminderTestTags.ADD_TIME),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PauseSection(
    state: ReminderSettingsUiState,
    onAction: (ReminderSettingsAction) -> Unit,
    onPick: () -> Unit,
) {
    SectionTitle(Res.string.reminders_pause_title)
    Text(
        stringResource(Res.string.reminders_pause_helper),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    // Every preset names its end point ("Until tomorrow 06:00"), never just "tomorrow".
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
    ) {
        state.pauseEnds[PausePreset.ONE_HOUR]?.let { end ->
            PauseButton(
                stringResource(Res.string.reminders_pause_1h, whenText(end, state.today)),
                ReminderTestTags.PAUSE_1H,
            ) {
                onAction(ReminderSettingsAction.Pause(PausePreset.ONE_HOUR))
            }
        }
        state.pauseEnds[PausePreset.UNTIL_SIX]?.let { end ->
            PauseButton(
                stringResource(Res.string.reminders_pause_until_6, whenText(end, state.today)),
                ReminderTestTags.PAUSE_UNTIL_6,
            ) {
                onAction(ReminderSettingsAction.Pause(PausePreset.UNTIL_SIX))
            }
        }
        PauseButton(stringResource(Res.string.reminders_pause_until_tomorrow), ReminderTestTags.PAUSE_TOMORROW) {
            onAction(ReminderSettingsAction.Pause(PausePreset.UNTIL_TOMORROW))
        }
        PauseButton(stringResource(Res.string.reminders_pause_pick), ReminderTestTags.PAUSE_PICK, onPick)
    }
}

@Composable
private fun PauseButton(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = LbSizes.minTouchTarget).testTag(tag)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PausedRow(
    until: String,
    onResume: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(
                start = LbSpacing.s4,
                end = LbSpacing.s2,
                top = LbSpacing.s1,
                bottom = LbSpacing.s1,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Icon(LbIcons.ReminderPaused, contentDescription = null)
            Text(
                stringResource(Res.string.reminders_paused_chip, until),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            LbTextButton(
                stringResource(Res.string.reminders_action_resume),
                onClick = onResume,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.testTag(ReminderTestTags.RESUME),
            )
        }
    }
}

@Composable
private fun NotificationsRow(onAllow: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            Modifier.fillMaxWidth().padding(
                start = LbSpacing.s4,
                end = LbSpacing.s2,
                top = LbSpacing.s2,
                bottom = LbSpacing.s2,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Text(
                stringResource(Res.string.reminders_notifications_off),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            LbTextButton(
                stringResource(Res.string.reminders_notifications_allow),
                onClick = onAllow,
                modifier = Modifier.testTag(ReminderTestTags.ALLOW_NOTIFICATIONS),
            )
        }
    }
}
