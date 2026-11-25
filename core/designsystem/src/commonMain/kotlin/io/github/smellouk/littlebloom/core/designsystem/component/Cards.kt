package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/**
 * Border every tappable card gets in every theme (`outline`, 1 dp). In Night the card fill is
 * almost the background colour (about 1.04:1), so the outline (about 3.9:1) is what tells a
 * tired parent "this opens something"; information-only cards have no outline.
 */
@Composable
public fun lbInteractiveBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

/** Small trailing chevron for cards and rows that open another screen. Decorative. */
@Composable
public fun LbChevron(modifier: Modifier = Modifier) {
    Icon(
        LbIcons.Chevron,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(24.dp),
    )
}

/**
 * Secondary quick-action tile on Home (DESIGN_SYSTEM.md §8.3): icon bubble + `titleMedium` label,
 * `surfaceContainerLow`, `large` shape, min 72 dp, [lbInteractiveBorder] in every theme.
 *
 * With an [action] (e.g. "Stop & save" while sleep runs) the tile itself is not one button: the
 * top row opens details via [onClick] and the action sits below it as its own control, so the two
 * can't be mixed up and get separate screen-reader focus.
 *
 * @param supportingText optional second line.
 * @param showChevron marks a tile that opens another screen.
 */
@Composable
public fun LbQuickActionTile(
    label: String,
    type: LbRecordType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = LbIcons.forType(type),
    supportingText: String? = null,
    showChevron: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val content: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            // The chevron brings its own visual margin; a smaller end padding keeps two tiles per row.
            rowModifier.padding(
                start = LbSpacing.s4,
                top = LbSpacing.s4,
                bottom = LbSpacing.s4,
                end = if (showChevron) LbSpacing.s2 else LbSpacing.s4,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            LbIconBubble(type, icon = icon)
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (supportingText != null) {
                    Text(
                        supportingText,
                        style = LittleBloomTheme.typography.timeLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (showChevron) LbChevron()
        }
    }
    val shape = MaterialTheme.shapes.large
    val tileModifier = modifier.heightIn(min = LbSizes.quickActionTileMinHeight)
    if (action == null) {
        Surface(
            onClick = onClick,
            modifier = tileModifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = lbInteractiveBorder(),
        ) { content(Modifier) }
    } else {
        Surface(
            modifier = tileModifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = lbInteractiveBorder(),
        ) {
            Column {
                content(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = LbSizes.minTouchTarget)
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics(mergeDescendants = true) {},
                )
                Box(Modifier.padding(start = LbSpacing.s4, end = LbSpacing.s4, bottom = LbSpacing.s3)) { action() }
            }
        }
    }
}

/**
 * Stat card (DESIGN_SYSTEM.md §8.4): icon bubble (32) + label + chevron on top, value
 * (`statValue`, tabular) below, optional meta line. `large` shape, `surfaceContainerLow`,
 * [lbInteractiveBorder], min 88 dp. Whole card is tappable and read as one sentence.
 *
 * @param label "Feedings today".
 * @param value "6", "4 wet · 2 dirty", "9 h 20 min", or a sentence such as "No sleep recorded".
 * @param meta e.g. "25 Nov".
 * @param valueIsPlaceholder [value] says that nothing is recorded; shown quieter than a number.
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
    valueIsPlaceholder: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.statCardMinHeight).semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = lbInteractiveBorder(),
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
                    modifier = Modifier.weight(1f),
                )
                LbChevron()
            }
            if (valueIsPlaceholder) {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(value, style = LittleBloomTheme.typography.statValue)
            }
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
 * A quiet full-width link row (icon + label + chevron), e.g. Home's "Emergency information" or
 * "Feeding history" on the Feeding tab. Neutral colours, [lbInteractiveBorder], min 56 dp.
 */
@Composable
public fun LbNavigationRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.primaryButtonHeight),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = lbInteractiveBorder(),
    ) {
        Row(
            Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (supportingText != null) {
                    Text(
                        supportingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LbChevron()
        }
    }
}

/**
 * Timeline row (DESIGN_SYSTEM.md §8.5): 40 dp icon bubble, headline (`titleMedium`), supporting
 * line, trailing `HH:mm` (tabular), and an overflow button (48 dp) for Edit / Delete. Min 64 dp,
 * grows with text. Tapping the row opens the edit sheet; no swipe-only actions.
 *
 * @param supporting e.g. "Interval to previous: 2 h 40 min".
 * @param time trailing "14:30"; `null` when the headline already leads with the time.
 * @param onMoreClick opens the Edit / Delete menu; `null` hides the button.
 * @param moreContentDescription "More options" / "Weitere Optionen".
 */
@Composable
public fun LbTimelineRow(
    headline: String,
    time: String?,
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
                // At large font scale the headline gets the full width: no icon bubble, and the
                // time moves under it, so long words ("Geräuschvolle") never break mid-word.
                val large = lbIsLargeFontScale()
                if (!large) LbIconBubble(type, icon = icon)
                Column(Modifier.weight(1f)) {
                    Text(headline, style = MaterialTheme.typography.titleMedium)
                    if (large && time != null) {
                        Text(
                            time,
                            style = LittleBloomTheme.typography.timeLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (supporting != null) {
                        Text(
                            supporting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!large && time != null) {
                    Text(
                        time,
                        style = LittleBloomTheme.typography.timeLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
            LbQuickActionTile("Log diaper", LbRecordType.DiaperWet, onClick = {})
            LbNavigationRow("Emergency information", LbIcons.Emergency, onClick = {})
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
