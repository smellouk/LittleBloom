package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_timer_unit_hours
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_timer_unit_minutes
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_timer_unit_seconds
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Formats a timer value: `m:ss` below one hour, `h:mm:ss` from one hour. Negative values show `0:00`.
 */
public fun formatTimer(elapsed: Duration): String {
    val total = elapsed.inWholeSeconds.coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "$h:${m.pad()}:${s.pad()}" else "$m:${s.pad()}"
}

private fun Long.pad() = toString().padStart(2, '0')

/**
 * The hero timer digits (`timerDisplay`, 64 sp, tabular figures).
 *
 * The base style is never shrunk for large font scales. If the scaled value doesn't fit the
 * width, it reflows into labelled rows (`1 h` / `05 min` / `12 s`), units in `titleLarge`.
 * Either way it's one accessibility node reading [contentDescription]; it is not a live region
 * (announce discrete changes on a separate status node).
 *
 * @param contentDescription full spoken value from the feature, e.g. "Feeding, left active,
 *   12 minutes 47 seconds".
 */
@Composable
public fun LbTimerDisplay(
    elapsed: Duration,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val digitsStyle = LittleBloomTheme.typography.timerDisplay
    val text = formatTimer(elapsed)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val maxPx = with(density) { maxWidth.roundToPx() }
        val width =
            measurer
                .measure(
                    text,
                    digitsStyle,
                    constraints = Constraints(maxWidth = Constraints.Infinity),
                ).size.width
        if (width <= maxPx) {
            Text(text, style = digitsStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
        } else {
            TimerRows(elapsed)
        }
    }
}

@Composable
private fun TimerRows(elapsed: Duration) {
    val total = elapsed.inWholeSeconds.coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val rows =
        buildList {
            if (h > 0) add(h.toString() to stringResource(Res.string.lb_timer_unit_hours))
            add((if (h > 0) m.pad() else m.toString()) to stringResource(Res.string.lb_timer_unit_minutes))
            add(s.pad() to stringResource(Res.string.lb_timer_unit_seconds))
        }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { (value, unit) ->
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                Text(
                    value,
                    style = LittleBloomTheme.typography.timerDisplay,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    unit,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LbSpacing.s3),
                )
            }
        }
    }
}

/**
 * One side button of the feeding timer (DESIGN_SYSTEM.md §8.6): min 120 dp, `extraLarge` shape.
 * Active = `feedingContainer` fill + 3 dp `feeding` border + explicit [stateLabel] ("Active");
 * inactive = `surfaceContainerHigh` + 1 dp `outline` + "Tap to switch". Radio-button semantics.
 *
 * @param sideLabel "Left" / "Links".
 * @param time this side's accumulated time, shown with tabular figures.
 * @param stateLabel "Active" / "Aktiv" when [active], "Tap to switch" / "Tippen zum Wechseln" otherwise.
 * @param stateDescription spoken state, e.g. "active" / "aktiv" (empty when inactive).
 */
@Composable
public fun LbFeedingSideButton(
    side: BreastSide,
    sideLabel: String,
    time: Duration,
    stateLabel: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    stateDescription: String = if (active) stateLabel else "",
) {
    val role = LittleBloomTheme.colors.feeding
    val container = if (active) role.container else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (active) role.onContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        selected = active,
        onClick = onClick,
        modifier =
            modifier
                .heightIn(min = LbSizes.feedingSideButtonMinHeight)
                .semantics {
                    this.role = Role.RadioButton
                    selected = active
                    if (stateDescription.isNotEmpty()) this.stateDescription = stateDescription
                },
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        contentColor = content,
        border = if (active) BorderStroke(3.dp, role.accent) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            Modifier.padding(LbSpacing.s4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s1, Alignment.CenterVertically),
        ) {
            LbSideGlyph(
                side,
                containerColor = if (active) role.accent else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (active) role.container else MaterialTheme.colorScheme.onSurface,
            )
            Text(sideLabel, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(formatTimer(time), style = LittleBloomTheme.typography.timerSide)
            Text(
                stateLabel,
                // The hint on the inactive side stays quiet; "Active" is the explicit state label.
                style = if (active) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = if (active) content else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Labels for [LbFeedingTimer], all from the feature's strings.
 *
 * @param activeLabel "Active" / "Aktiv".
 * @param tapToSwitchLabel "Tap to switch" / "Tippen zum Wechseln".
 */
public data class LbFeedingTimerLabels(
    val leftLabel: String,
    val rightLabel: String,
    val activeLabel: String,
    val tapToSwitchLabel: String,
)

/**
 * The big feeding timer: total elapsed as the hero number ([LbTimerDisplay]) and the two side
 * buttons below. Tapping the inactive side switches immediately (no confirm) with a
 * `SegmentTick` haptic. The side buttons stack when their labels would exceed 2 lines.
 *
 * State comes from stored timestamps; this component only displays it.
 *
 * @param activeSide side currently running; `null` while paused (no side is marked active).
 * @param status optional slot above the digits, e.g. [LbRunningChip].
 */
@Composable
public fun LbFeedingTimer(
    total: Duration,
    leftTime: Duration,
    rightTime: Duration,
    activeSide: BreastSide?,
    labels: LbFeedingTimerLabels,
    timerContentDescription: String,
    onSwitchSide: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
    status: (@Composable () -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
    ) {
        status?.invoke()
        LbTimerDisplay(total, timerContentDescription)
        val sideButton: @Composable (BreastSide, Modifier) -> Unit = { side, m ->
            val active = side == activeSide
            LbFeedingSideButton(
                side = side,
                sideLabel = if (side == BreastSide.LEFT) labels.leftLabel else labels.rightLabel,
                time = if (side == BreastSide.LEFT) leftTime else rightTime,
                stateLabel = if (active) labels.activeLabel else labels.tapToSwitchLabel,
                active = active,
                onClick = {
                    if (!active) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSwitchSide(side)
                    }
                },
                modifier = m,
            )
        }
        LbAdaptivePair(
            texts =
                listOf(labels.leftLabel, labels.rightLabel).map { it to MaterialTheme.typography.titleMedium } +
                    (labels.activeLabel to MaterialTheme.typography.labelLarge) +
                    (labels.tapToSwitchLabel to MaterialTheme.typography.bodyMedium) +
                    listOf(leftTime, rightTime).map { formatTimer(it) to LittleBloomTheme.typography.timerSide },
            chrome = LbSpacing.s4 * 2,
            first = { sideButton(BreastSide.LEFT, it) },
            second = { sideButton(BreastSide.RIGHT, it) },
        )
    }
}

/** Small static "Running" chip with a dot (no pulsing, no blinking). */
@Composable
public fun LbRunningChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    val role = LittleBloomTheme.colors.feeding
    Row(
        modifier
            .background(role.container, CircleShape)
            .padding(horizontal = LbSpacing.s3, vertical = LbSpacing.s1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
    ) {
        Row(Modifier.size(8.dp).background(role.accent, CircleShape)) {}
        Text(label, style = MaterialTheme.typography.labelMedium, color = role.onContainer)
    }
}

/**
 * Pinned timer controls: Pause / Resume (outlined, 56) and Stop & save (filled, 56, full width).
 * Put it in the `Scaffold` `bottomBar` so Stop is always reachable.
 *
 * @param paused shows [resumeLabel] with a play icon instead of [pauseLabel].
 */
@Composable
public fun LbTimerControlsBar(
    pauseLabel: String,
    resumeLabel: String,
    stopLabel: String,
    paused: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LbPinnedBottomBar(modifier) {
        LbSecondaryButton(
            text = if (paused) resumeLabel else pauseLabel,
            onClick = onPauseResume,
            icon = if (paused) LbIcons.Resume else LbIcons.Pause,
        )
        LbPrimaryButton(text = stopLabel, onClick = onStop, icon = LbIcons.Stop)
    }
}

/**
 * Compact running-feeding card (Home, pinned bar while a feeding runs): icon + title + elapsed +
 * `[Switch]` `[Stop]` (48 dp). Text is merged for screen readers; the buttons stay separate.
 *
 * @param title "Feeding running · L" / "Stillen läuft · L".
 * @param elapsedDescription spoken elapsed time.
 */
@Composable
public fun LbCompactFeedingCard(
    title: String,
    elapsed: Duration,
    elapsedDescription: String,
    switchLabel: String,
    stopLabel: String,
    onSwitch: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val role = LittleBloomTheme.colors.feeding
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
    ) {
        Column(Modifier.padding(LbSpacing.s4), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                LbIconBubble(LbIcons.Feeding, role.onContainer, role.container)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatTimer(elapsed),
                        style = LittleBloomTheme.typography.statValue,
                        modifier = Modifier.semantics { contentDescription = elapsedDescription },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                OutlinedButton(
                    onClick = onSwitch,
                    modifier = Modifier.weight(1f).heightIn(min = LbSizes.minTouchTarget),
                    border = BorderStroke(1.dp, role.onContainer),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = role.onContainer),
                ) {
                    Icon(LbIcons.SwitchSide, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        switchLabel,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = LbSpacing.s2),
                    )
                }
                Button(
                    onClick = onStop,
                    modifier = Modifier.weight(1f).heightIn(min = LbSizes.minTouchTarget),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = role.onContainer,
                            contentColor = role.container,
                        ),
                ) {
                    Icon(LbIcons.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        stopLabel,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = LbSpacing.s2),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun FeedingTimerPreview() {
    LbPreviewThemes {
        LbFeedingTimer(
            total = 20.minutes + 47.seconds,
            leftTime = 12.minutes + 47.seconds,
            rightTime = 8.minutes,
            activeSide = BreastSide.LEFT,
            labels = LbFeedingTimerLabels("Left", "Right", "Active", "Tap to switch"),
            timerContentDescription = "Feeding, left active, 20 minutes 47 seconds",
            onSwitchSide = {},
            status = { LbRunningChip("Running") },
        )
    }
}
