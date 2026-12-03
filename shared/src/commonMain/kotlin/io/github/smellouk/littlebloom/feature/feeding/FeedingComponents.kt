package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbFeedingSideButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbFeedingStartRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.formatTimer
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LocalVisualDesign
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_active
import io.github.smellouk.littlebloom.resources.feeding_pause
import io.github.smellouk.littlebloom.resources.feeding_resume
import io.github.smellouk.littlebloom.resources.feeding_side_active_description
import io.github.smellouk.littlebloom.resources.feeding_start_left
import io.github.smellouk.littlebloom.resources.feeding_start_right
import io.github.smellouk.littlebloom.resources.feeding_stop_and_save
import io.github.smellouk.littlebloom.resources.feeding_summary_average
import io.github.smellouk.littlebloom.resources.feeding_summary_last
import io.github.smellouk.littlebloom.resources.feeding_summary_sessions
import io.github.smellouk.littlebloom.resources.feeding_summary_suggested
import io.github.smellouk.littlebloom.resources.feeding_summary_suggested_hint
import io.github.smellouk.littlebloom.resources.feeding_summary_total
import io.github.smellouk.littlebloom.resources.feeding_switch_to_left
import io.github.smellouk.littlebloom.resources.feeding_switch_to_right
import io.github.smellouk.littlebloom.resources.feeding_tap_to_resume
import io.github.smellouk.littlebloom.resources.feeding_tap_to_switch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** Test tags used by Maestro flows (e2e/maestro). */
object FeedingTestTags {
    const val START_LEFT = "home_start_left"
    const val START_RIGHT = "home_start_right"
    const val STOP = "feeding_stop"

    /** "Switch to right/left" in the timer's bottom controls. */
    const val SWITCH_SIDE = "feeding_switch_side"

    /** The inactive side button in the middle of the timer (tap to switch). */
    const val INACTIVE_SIDE = "feeding_side_inactive"
    const val ACTIVE_SIDE = "feeding_side_active"
    const val PAUSE_RESUME = "feeding_pause_resume"
    const val ADD_NOTE = "feeding_add_note"
    const val NOTE = "feeding_note"
    const val HISTORY_LIST = "feeding_history_list"
    const val HISTORY_ADD = "feeding_history_add"
    const val EDIT_SAVE = "feeding_edit_save"
    const val EDIT_DELETE = "feeding_edit_delete"
    const val OPEN_HISTORY = "feeding_open_history"
    const val ADD_PAST = "feeding_add_past"
}

/**
 * Two equal-width children side by side, or stacked when any of [texts] would need more than two
 * lines (or break a word) at half width — same rule as the design system's start bar.
 */
@Composable
internal fun AdaptivePair(
    texts: List<Pair<String, TextStyle>>,
    chrome: Dp,
    modifier: Modifier = Modifier,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = LbSpacing.s2
        val slotPx = with(density) { ((maxWidth - gap) / 2 - chrome).roundToPx() }.coerceAtLeast(1)
        val stack =
            texts.any { (text, style) ->
                measurer.measure(text, style, constraints = Constraints(maxWidth = slotPx)).lineCount > 2 ||
                    text.split(' ').any { word -> measurer.measure(word, style).size.width > slotPx }
            }
        if (stack) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                first(Modifier.weight(1f).fillMaxHeight())
                second(Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/**
 * The pinned "Start left / Start right" bar (DESIGN_SYSTEM.md §8.3) with Maestro test tags. Both
 * buttons look the same; [lastFinishedSide] adds the neutral "Last finished: Left" line.
 */
@Composable
internal fun FeedingStartBar(
    lastFinishedSide: BreastSide?,
    onStart: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    LbPinnedBottomBar(modifier) {
        FeedingStartRow(lastFinishedSide, onStart)
    }
}

@Composable
internal fun FeedingStartRow(
    lastFinishedSide: BreastSide?,
    onStart: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    LbFeedingStartRow(
        startLeftLabel = stringResource(Res.string.feeding_start_left),
        startRightLabel = stringResource(Res.string.feeding_start_right),
        onStart = onStart,
        modifier = modifier,
        contextLabel = lastFinishedSide?.let { lastFinishedText(it) },
        buttonModifier = { side ->
            Modifier.testTag(if (side == BreastSide.LEFT) FeedingTestTags.START_LEFT else FeedingTestTags.START_RIGHT)
        },
    )
}

/** "Switch to right" / "Switch to left": the side the button switches *to*. */
@Composable
internal fun switchToText(current: BreastSide): String =
    stringResource(
        if (current == BreastSide.LEFT) Res.string.feeding_switch_to_right else Res.string.feeding_switch_to_left,
    )

/** The two side buttons of the running timer; tapping the inactive one switches immediately. */
@Composable
internal fun FeedingSideButtons(
    running: RunningFeedingUi,
    onSelectSide: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val activeLabel = stringResource(Res.string.feeding_active)
    val tapLabel = stringResource(Res.string.feeding_tap_to_switch)
    val resumeLabel = stringResource(Res.string.feeding_tap_to_resume)
    val button: @Composable (BreastSide, Modifier) -> Unit = { side, m ->
        val active = side == running.countingSide
        val name = sideText(side)
        val time = if (side == BreastSide.LEFT) running.left else running.right
        LbFeedingSideButton(
            side = side,
            sideLabel = name,
            time = time,
            stateLabel =
                when {
                    active -> activeLabel
                    running.paused && side == running.side -> resumeLabel
                    else -> tapLabel
                },
            active = active,
            onClick = {
                if (!active) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSelectSide(side)
                }
            },
            modifier = m.testTag(if (active) FeedingTestTags.ACTIVE_SIDE else FeedingTestTags.INACTIVE_SIDE),
            stateDescription = if (active) stringResource(Res.string.feeding_side_active_description, name) else "",
            timeDescription = spokenDurationText(time),
        )
    }
    val sideStyle = MaterialTheme.typography.titleMedium
    AdaptivePair(
        texts =
            listOf(
                sideText(BreastSide.LEFT) to sideStyle,
                sideText(BreastSide.RIGHT) to sideStyle,
                activeLabel to MaterialTheme.typography.labelLarge,
                tapLabel to MaterialTheme.typography.bodyMedium,
                (if (running.paused) resumeLabel else "") to MaterialTheme.typography.bodyMedium,
                formatTimer(running.left) to LittleBloomTheme.typography.timerSide,
                formatTimer(running.right) to LittleBloomTheme.typography.timerSide,
            ),
        chrome = LbSpacing.s4 * 2,
        modifier = modifier,
        first = { button(BreastSide.LEFT, it) },
        second = { button(BreastSide.RIGHT, it) },
    )
}

/**
 * Pinned timer controls within thumb reach: "Switch to …" and Pause/Resume side by side (stacked
 * when they don't fit), then Stop & save as the primary action.
 *
 * @param side the side currently recorded; `null` hides Switch and Pause (no side chosen yet).
 */
@Composable
internal fun FeedingControlsBar(
    side: BreastSide?,
    paused: Boolean,
    onSwitch: () -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LbPinnedBottomBar(modifier) {
        if (side != null) {
            val switchLabel = switchToText(side)
            val pauseLabel = stringResource(if (paused) Res.string.feeding_resume else Res.string.feeding_pause)
            AdaptivePair(
                texts = listOf(switchLabel, pauseLabel).map { it to MaterialTheme.typography.labelLarge },
                chrome = LbSpacing.s6 * 2 + 28.dp,
                first = { m ->
                    LbSecondaryButton(
                        text = switchLabel,
                        onClick = onSwitch,
                        icon = LbIcons.SwitchSide,
                        modifier = m.testTag(FeedingTestTags.SWITCH_SIDE),
                    )
                },
                second = { m ->
                    LbSecondaryButton(
                        text = pauseLabel,
                        onClick = onPauseResume,
                        icon = if (paused) LbIcons.Resume else LbIcons.Pause,
                        modifier = m.testTag(FeedingTestTags.PAUSE_RESUME),
                    )
                },
            )
        }
        val feeding = LittleBloomTheme.colors.feeding
        val dim = LittleBloomTheme.colors.isNight && LocalVisualDesign.current == VisualDesign.OTTER_TIDE
        LbPrimaryButton(
            text = stringResource(Res.string.feeding_stop_and_save),
            onClick = onStop,
            icon = LbIcons.Stop,
            modifier = Modifier.testTag(FeedingTestTags.STOP),
            containerColor = if (dim) feeding.container else feeding.onContainer,
            contentColor = if (dim) feeding.onContainer else feeding.container,
        )
    }
}

/**
 * Summary numbers (sessions, total, average, last) plus the optional suggested-side hint. The hint
 * names the side it is based on ("Last finished: Left") so it reads as bookkeeping, not advice.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FeedingSummaryCard(
    title: String,
    count: Int,
    total: Duration,
    average: Duration?,
    lastAt: LocalTime?,
    suggestedSide: BreastSide?,
    modifier: Modifier = Modifier,
    lastAtText: String? = lastAt?.let(::timeText),
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(LbSpacing.cardPadding), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s6),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                SummaryValue(stringResource(Res.string.feeding_summary_sessions), count.toString())
                SummaryValue(stringResource(Res.string.feeding_summary_total), durationText(total))
                SummaryValue(
                    stringResource(Res.string.feeding_summary_average),
                    average?.let { durationText(it) } ?: "—",
                )
                SummaryValue(stringResource(Res.string.feeding_summary_last), lastAtText ?: "—")
            }
            if (suggestedSide != null) {
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        stringResource(Res.string.feeding_summary_suggested, sideText(suggestedSide)),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        stringResource(Res.string.feeding_summary_suggested_hint, sideText(suggestedSide.opposite)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryValue(
    label: String,
    value: String,
) {
    Column(Modifier.widthIn(min = 120.dp).semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = LittleBloomTheme.typography.statValue)
    }
}
