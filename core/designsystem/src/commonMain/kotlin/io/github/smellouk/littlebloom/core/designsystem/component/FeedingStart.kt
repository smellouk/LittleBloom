package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.BreastSide

/**
 * One big "Start left / Start right" button (DESIGN_SYSTEM.md §8.3): `feedingContainer` fill,
 * `large` shape, min 96 dp tall, the label wraps.
 *
 * @param label full sentence from the feature, e.g. "Start left" / "Links starten".
 * @param suggestedLabel shown under the label when [isSuggested] ("Suggested" / "Vorschlag").
 * @param isSuggested the side not finished last; gets a 2 dp `feeding` border. Informational only.
 */
@Composable
public fun LbFeedingStartButton(
    side: BreastSide,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSuggested: Boolean = false,
    suggestedLabel: String? = null,
) {
    val role = LittleBloomTheme.colors.feeding
    Surface(
        onClick = onClick,
        modifier =
            modifier
                .heightIn(min = LbSizes.feedingStartButtonMinHeight)
                .semantics { this.role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
        border = if (isSuggested) BorderStroke(2.dp, role.accent) else null,
    ) {
        Row(
            Modifier.padding(LbSpacing.s4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            LbSideGlyph(side, containerColor = role.onContainer, contentColor = role.container)
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (isSuggested && suggestedLabel != null) {
                    Text(suggestedLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/**
 * The pinned feeding start bar on Home, directly above the navigation bar: two
 * [LbFeedingStartButton]s sharing the width, stacked when a label would wrap beyond 2 lines.
 * Put it in the `Scaffold` `bottomBar` (above the nav bar) so it stays visible at any font scale.
 *
 * @param suggestedSide side to mark as suggested; `null` → no marker (first feeding / unknown).
 */
@Composable
public fun LbFeedingStartBar(
    startLeftLabel: String,
    startRightLabel: String,
    onStart: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
    suggestedSide: BreastSide? = null,
    suggestedLabel: String? = null,
) {
    LbPinnedBottomBar(modifier) {
        LbFeedingStartRow(
            startLeftLabel,
            startRightLabel,
            onStart,
            suggestedSide = suggestedSide,
            suggestedLabel = suggestedLabel,
        )
    }
}

/** The start buttons without the pinned container (e.g. inside a card or an empty state). */
@Composable
public fun LbFeedingStartRow(
    startLeftLabel: String,
    startRightLabel: String,
    onStart: (BreastSide) -> Unit,
    modifier: Modifier = Modifier,
    suggestedSide: BreastSide? = null,
    suggestedLabel: String? = null,
) {
    LbAdaptivePair(
        texts =
            listOfNotNull(startLeftLabel, startRightLabel, suggestedLabel.takeIf { suggestedSide != null })
                .map { it to MaterialTheme.typography.titleMedium },
        chrome = 36.dp + LbSpacing.s3 + LbSpacing.s4 * 2,
        modifier = modifier,
        first = {
            LbFeedingStartButton(
                BreastSide.LEFT,
                startLeftLabel,
                onClick = { onStart(BreastSide.LEFT) },
                modifier = it,
                isSuggested = suggestedSide == BreastSide.LEFT,
                suggestedLabel = suggestedLabel,
            )
        },
        second = {
            LbFeedingStartButton(
                BreastSide.RIGHT,
                startRightLabel,
                onClick = { onStart(BreastSide.RIGHT) },
                modifier = it,
                isSuggested = suggestedSide == BreastSide.RIGHT,
                suggestedLabel = suggestedLabel,
            )
        },
    )
}

@Preview
@Composable
private fun FeedingStartBarPreview() {
    LbPreviewThemes {
        LbFeedingStartBar("Start left", "Start right", onStart = {
        }, suggestedSide = BreastSide.RIGHT, suggestedLabel = "Suggested")
    }
}
