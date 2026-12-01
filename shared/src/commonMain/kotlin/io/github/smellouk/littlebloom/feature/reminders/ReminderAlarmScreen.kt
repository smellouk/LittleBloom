package io.github.smellouk.littlebloom.feature.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignImage
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.TABULAR_FIGURES
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.feature.feeding.AdaptivePair
import io.github.smellouk.littlebloom.feature.feeding.durationText
import io.github.smellouk.littlebloom.feature.feeding.lastFinishedText
import io.github.smellouk.littlebloom.feature.feeding.sideText
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.reminders_alarm_dismiss
import io.github.smellouk.littlebloom.resources.reminders_alarm_last_feeding
import io.github.smellouk.littlebloom.resources.reminders_alarm_last_feeding_no_side
import io.github.smellouk.littlebloom.resources.reminders_alarm_no_feeding
import io.github.smellouk.littlebloom.resources.reminders_alarm_snooze
import io.github.smellouk.littlebloom.resources.reminders_alarm_start_left
import io.github.smellouk.littlebloom.resources.reminders_alarm_start_right
import io.github.smellouk.littlebloom.resources.reminders_alarm_title
import io.github.smellouk.littlebloom.resources.reminders_alarm_title_baby
import org.jetbrains.compose.resources.stringResource

private val PrimaryAlarmButtonHeight = 72.dp
private val AlarmButtonHeight = 56.dp

/**
 * The app-owned full-screen reminder alert. Uses the active theme (Night stays Night, never a white
 * screen). Copy is neutral: "Feeding reminder" — never urgency or "not time yet".
 */
@Composable
fun ReminderAlarmScreen(
    state: ReminderAlarmUiState,
    onAction: (ReminderAlarmAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val minHeight = maxHeight
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .padding(horizontal = LbSpacing.s6, vertical = LbSpacing.s8),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                AlarmHeader(state)
                // Buttons sit low, within thumb reach of a parent holding the phone one-handed.
                Spacer(Modifier.weight(1f).heightIn(min = LbSpacing.s8))
                AlarmButtons(state, onAction)
            }
        }
    }
}

@Composable
private fun AlarmHeader(state: ReminderAlarmUiState) {
    Column(
        Modifier.fillMaxWidth().padding(top = LbSpacing.s8).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        if (lbIsLargeFontScale()) {
            Icon(LbIcons.Reminder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        } else {
            DesignImage(DesignArt.Night, Modifier.size(80.dp))
        }
        Text(
            state.babyName?.let { stringResource(Res.string.reminders_alarm_title_baby, it) }
                ?: stringResource(Res.string.reminders_alarm_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            timeText(state.now),
            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = TABULAR_FIGURES),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            lastFeedingText(state),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun lastFeedingText(state: ReminderAlarmUiState): String {
    val ago = state.lastFeedingAgo ?: return stringResource(Res.string.reminders_alarm_no_feeding)
    // The side is shown once, next to the start buttons ("Last finished: Left").
    val side = state.lastFeedingSide.takeIf { state.suggestedSide == null }
    return if (side == null) {
        stringResource(Res.string.reminders_alarm_last_feeding_no_side, durationText(ago))
    } else {
        stringResource(Res.string.reminders_alarm_last_feeding, durationText(ago), sideText(side))
    }
}

@Composable
private fun AlarmButtons(
    state: ReminderAlarmUiState,
    onAction: (ReminderAlarmAction) -> Unit,
) {
    val enabled = !state.busy
    val startLeft = stringResource(Res.string.reminders_alarm_start_left)
    val startRight = stringResource(Res.string.reminders_alarm_start_right)
    val labelStyle = MaterialTheme.typography.titleMedium
    val suggested = state.suggestedSide
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
        // Exactly two start buttons. The side not finished last is filled (primary), the other
        // tonal; with no history both are primary — never an invented side.
        val startButton: @Composable (BreastSide, String, Modifier) -> Unit = { side, label, m ->
            val tag =
                if (side ==
                    BreastSide.LEFT
                ) {
                    ReminderTestTags.ALARM_START_LEFT
                } else {
                    ReminderTestTags.ALARM_START_RIGHT
                }
            if (suggested == null || suggested == side) {
                PrimaryAlarmButton(label, enabled, m.testTag(tag)) { onAction(ReminderAlarmAction.StartFeeding(side)) }
            } else {
                TonalAlarmButton(label, enabled, m.testTag(tag)) { onAction(ReminderAlarmAction.StartFeeding(side)) }
            }
        }
        AdaptivePair(
            texts = listOf(startLeft to labelStyle, startRight to labelStyle),
            chrome = LbSpacing.s6 * 2,
            first = { m -> startButton(BreastSide.LEFT, startLeft, m) },
            second = { m -> startButton(BreastSide.RIGHT, startRight, m) },
        )
        if (suggested != null) {
            Text(
                lastFinishedText(suggested.opposite),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val snooze = stringResource(Res.string.reminders_alarm_snooze)
        val dismiss = stringResource(Res.string.reminders_alarm_dismiss)
        AdaptivePair(
            texts = listOf(snooze to labelStyle, dismiss to labelStyle),
            chrome = LbSpacing.s6 * 2,
            first = { m ->
                OutlinedAlarmButton(snooze, enabled, m.testTag(ReminderTestTags.ALARM_SNOOZE)) {
                    onAction(ReminderAlarmAction.Snooze)
                }
            },
            second = { m ->
                OutlinedAlarmButton(dismiss, enabled, m.testTag(ReminderTestTags.ALARM_DISMISS)) {
                    onAction(ReminderAlarmAction.Dismiss)
                }
            },
        )
    }
}

@Composable
private fun ButtonLabel(
    text: String,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    Text(text, style = style, textAlign = TextAlign.Center)
}

@Composable
private fun PrimaryAlarmButton(
    text: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = PrimaryAlarmButtonHeight)) {
        ButtonLabel(text)
    }
}

@Composable
private fun TonalAlarmButton(
    text: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = PrimaryAlarmButtonHeight),
    ) {
        ButtonLabel(text)
    }
}

@Composable
private fun OutlinedAlarmButton(
    text: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = AlarmButtonHeight)) {
        ButtonLabel(text)
    }
}
