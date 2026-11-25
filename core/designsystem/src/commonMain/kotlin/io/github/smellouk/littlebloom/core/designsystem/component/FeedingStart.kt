package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.BreastSide

/** Font scale from which pinned feeding controls switch to their compact, content-sized form. */
public const val LB_LARGE_FONT_SCALE: Float = 1.5f

/** True at large font scales (≥ [LB_LARGE_FONT_SCALE]), where pinned bars must stay small. */
@Composable
public fun lbIsLargeFontScale(): Boolean = LocalDensity.current.fontScale >= LB_LARGE_FONT_SCALE

/**
 * One "Start left / Start right" button (DESIGN_SYSTEM.md §8.3): `feedingContainer` fill, `large`
 * shape, the label wraps. Both sides look the same: the app doesn't advise a side here.
 *
 * Regular: L/R glyph + label, min 96 dp. [compact] (large font scale): label only, min 48 dp,
 * less padding, so the pinned bar leaves room for the rest of the screen.
 *
 * @param label full sentence from the feature, e.g. "Start left" / "Links starten".
 */
@Composable
public fun LbFeedingStartButton(
    side: BreastSide,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val role = LittleBloomTheme.colors.feeding
    Surface(
        onClick = onClick,
        modifier =
            modifier
                .heightIn(min = if (compact) LbSizes.minTouchTarget else LbSizes.feedingStartButtonMinHeight)
                .semantics { this.role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
    ) {
        Row(
            Modifier.padding(
                horizontal = if (compact) LbSpacing.s3 else LbSpacing.s4,
                vertical = if (compact) LbSpacing.s2 else LbSpacing.s4,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            if (!compact) LbSideGlyph(side, containerColor = role.onContainer, contentColor = role.container)
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * The pinned feeding start bar on Home and the Feeding tab, directly above the navigation bar.
 * Put it in the `Scaffold` `bottomBar` so it stays visible at any font scale.
 */
@Composable
public fun LbFeedingStartBar(
    startLeftLabel: String,
    startRightLabel: String,
    onStart: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
    contextLabel: String? = null,
    buttonModifier: (BreastSide) -> Modifier = { Modifier },
) {
    LbPinnedBottomBar(modifier) {
        LbFeedingStartRow(
            startLeftLabel,
            startRightLabel,
            onStart,
            contextLabel = contextLabel,
            buttonModifier = buttonModifier,
        )
    }
}

/**
 * Two equal start buttons, stacked when a label would wrap beyond 2 lines, with an optional
 * neutral [contextLabel] above them ("Last finished: Left"). At large font scale the buttons are
 * compact and the context line is dropped (the screen shows it elsewhere).
 *
 * @param buttonModifier extra modifier per side (e.g. test tags).
 */
@Composable
public fun LbFeedingStartRow(
    startLeftLabel: String,
    startRightLabel: String,
    onStart: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
    contextLabel: String? = null,
    buttonModifier: (BreastSide) -> Modifier = { Modifier },
) {
    val compact = lbIsLargeFontScale()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
        if (contextLabel != null && !compact) {
            Text(
                contextLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LbAdaptivePair(
            texts = listOf(startLeftLabel, startRightLabel).map { it to MaterialTheme.typography.titleMedium },
            chrome = if (compact) LbSpacing.s3 * 2 else 36.dp + LbSpacing.s3 + LbSpacing.s4 * 2,
            first = {
                LbFeedingStartButton(
                    BreastSide.LEFT,
                    startLeftLabel,
                    onClick = { onStart(BreastSide.LEFT) },
                    modifier = it.then(buttonModifier(BreastSide.LEFT)),
                    compact = compact,
                )
            },
            second = {
                LbFeedingStartButton(
                    BreastSide.RIGHT,
                    startRightLabel,
                    onClick = { onStart(BreastSide.RIGHT) },
                    modifier = it.then(buttonModifier(BreastSide.RIGHT)),
                    compact = compact,
                )
            },
        )
    }
}

@Preview
@Composable
private fun FeedingStartBarPreview() {
    LbPreviewThemes {
        LbFeedingStartBar("Start left", "Start right", onStart = {}, contextLabel = "Last finished: Left")
    }
}
