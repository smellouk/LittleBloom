package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/**
 * Secondary quick-action tile on Home (DESIGN_SYSTEM.md §8.3): icon bubble + `titleMedium` label,
 * `surfaceContainerLow`, `large` shape, min 72 dp. 1 dp `outline` border in Light only (3:1
 * boundary); none in Dark/Night.
 *
 * @param supportingText optional second line, e.g. "0:42" while sleep runs.
 */
@Composable
public fun LbQuickActionTile(
    label: String,
    type: LbRecordType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = LbIcons.forType(type),
    supportingText: String? = null,
) {
    val light = LittleBloomTheme.resolvedTheme == LbResolvedTheme.Light
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.quickActionTileMinHeight),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (light) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
    ) {
        Row(
            Modifier.padding(LbSpacing.s4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            LbIconBubble(type, icon = icon)
            Column {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (supportingText != null) {
                    Text(
                        supportingText,
                        style = LittleBloomTheme.typography.timeLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Stat card (DESIGN_SYSTEM.md §8.4): icon bubble (32) + label on top, value (`statValue`, tabular)
 * below, optional meta line. `large` shape, `surfaceContainerLow`, min 88 dp. Whole card is
 * tappable and read as one sentence.
 *
 * @param label "Feedings today".
 * @param value "6", "4 wet · 2 dirty", "9 h 20 min".
 * @param meta e.g. "3 days ago".
 */
@Composable
public fun LbStatCard(
    label: String,
    value: String,
    type: LbRecordType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = LbIcons.forType(type),
    meta: String? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.statCardMinHeight).semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(LbSpacing.cardPadding), verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            ) {
                LbIconBubble(type, icon = icon, size = 32.dp)
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(value, style = LittleBloomTheme.typography.statValue)
            if (meta != null) {
                Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Timeline row (DESIGN_SYSTEM.md §8.5): 40 dp icon bubble, headline (`titleMedium`), supporting
 * line, trailing `HH:mm` (tabular), and an overflow button (48 dp) for Edit / Delete. Min 64 dp,
 * grows with text. Tapping the row opens the edit sheet; no swipe-only actions.
 *
 * @param supporting e.g. "Interval to previous: 2 h 40 min".
 * @param time "14:30".
 * @param onMoreClick opens the Edit / Delete menu; `null` hides the button.
 * @param moreContentDescription "More options" / "Weitere Optionen".
 */
@Composable
public fun LbTimelineRow(
    headline: String,
    time: String,
    type: LbRecordType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    icon: ImageVector = LbIcons.forType(type),
    onMoreClick: (() -> Unit)? = null,
    moreContentDescription: String? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.timelineRowMinHeight),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.padding(start = LbSpacing.s4, top = LbSpacing.s3, bottom = LbSpacing.s3, end = LbSpacing.s1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Row(
                Modifier.weight(1f).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                LbIconBubble(type, icon = icon)
                Column(Modifier.weight(1f)) {
                    Text(headline, style = MaterialTheme.typography.titleMedium)
                    if (supporting != null) {
                        Text(
                            supporting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    time,
                    style = LittleBloomTheme.typography.timeLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onMoreClick != null) {
                IconButton(onClick = onMoreClick, modifier = Modifier.size(LbSizes.minTouchTarget)) {
                    Icon(LbIcons.More, contentDescription = moreContentDescription)
                }
            }
        }
    }
}

@Preview
@Composable
private fun CardsPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            LbQuickActionTile("Diaper", LbRecordType.DiaperWet, onClick = {})
            LbStatCard("Feedings today", "6", LbRecordType.Feeding, onClick = {}, meta = "Last 2 h 10 min ago")
            LbTimelineRow(
                "Feeding · L 12 min, R 8 min",
                "14:30",
                LbRecordType.Feeding,
                onClick = {},
                supporting = "Interval to previous: 2 h 40 min",
                onMoreClick = {},
                moreContentDescription = "More options",
            )
        }
    }
}
