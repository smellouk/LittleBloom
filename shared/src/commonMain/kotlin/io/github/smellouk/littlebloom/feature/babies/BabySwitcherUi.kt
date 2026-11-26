package io.github.smellouk.littlebloom.feature.babies

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbBabyAvatar
import io.github.smellouk.littlebloom.core.designsystem.component.LbBabyChip
import io.github.smellouk.littlebloom.core.designsystem.component.LbSheetHeader
import io.github.smellouk.littlebloom.core.designsystem.component.formatTimer
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.feature.home.ageText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.babies_add
import io.github.smellouk.littlebloom.resources.babies_swap_to
import io.github.smellouk.littlebloom.resources.babies_switch_action
import io.github.smellouk.littlebloom.resources.babies_switcher_feeding
import io.github.smellouk.littlebloom.resources.babies_switcher_showing
import io.github.smellouk.littlebloom.resources.babies_switcher_sleeping
import io.github.smellouk.littlebloom.resources.babies_switcher_title
import io.github.smellouk.littlebloom.resources.feeding_common_close
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import org.jetbrains.compose.resources.stringResource

/** Test tags of the baby switcher (Maestro). Items are numbered from 1 in display order. */
object BabySwitcherTags {
    const val CHIP = "baby_switcher"
    const val SWAP = "baby_switcher_swap"
    const val ADD = "baby_add"

    fun item(position: Int): String = "baby_switcher_item_$position"
}

/** The switcher's state and actions, provided at the navigation root. */
class BabySwitcherHandle(
    val state: BabySwitcherUiState,
    val onAction: (BabySwitcherAction) -> Unit,
)

/** Null outside the main app (onboarding, previews) — headers then show no baby. */
val LocalBabySwitcher = compositionLocalOf<BabySwitcherHandle?> { null }

/** How a header shows the active baby. */
enum class BabyHeaderMode {
    NONE,

    /** Main tabs: the baby chip opens the switcher. */
    SWITCH,

    /** Sub-screens: whose data this is, not tappable (switching happens on the main tabs). */
    LABEL,
}

/**
 * Title content for a top bar: [title] plus the active baby, or null to keep the plain title —
 * always the case with a single baby, so a one-baby family sees today's UI.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun babyAwareTitle(
    title: String,
    mode: BabyHeaderMode,
): (@Composable () -> Unit)? {
    if (mode == BabyHeaderMode.NONE) return null
    val handle = LocalBabySwitcher.current ?: return null
    val state = handle.state
    val active = state.active?.takeIf { state.isMulti } ?: return null
    return {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            verticalArrangement = Arrangement.Center,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BabyChip(active, if (mode == BabyHeaderMode.SWITCH) handle else null)
        }
    }
}

/**
 * Home's title with two or more babies: the chip carries name and age ("Mila · 3 weeks ▾").
 * Null with a single baby (Home then keeps its plain "Mila · 3 weeks" title).
 */
@Composable
fun homeBabyTitle(): (@Composable () -> Unit)? {
    val handle = LocalBabySwitcher.current ?: return null
    val active = handle.state.active?.takeIf { handle.state.isMulti } ?: return null
    return { BabyChip(active, handle, detail = active.age?.let { ageText(it) }) }
}

@Composable
private fun BabyChip(
    baby: BabyItemUi,
    handle: BabySwitcherHandle?,
    detail: String? = null,
) {
    LbBabyChip(
        name = baby.name,
        initial = baby.initial,
        color = baby.color,
        detail = detail,
        onClick = handle?.let { { it.onAction(BabySwitcherAction.Open) } },
        clickLabel = stringResource(Res.string.babies_switch_action),
        // Switching is announced ("Leo, 5 weeks") so a mis-tap never goes unnoticed.
        modifier =
            if (handle != null) {
                Modifier.testTag(BabySwitcherTags.CHIP).semantics { liveRegion = LiveRegionMode.Polite }
            } else {
                Modifier
            },
    )
}

/** With exactly two babies: one tap shows the other one (avatar of the baby it switches to). */
@Composable
fun BabySwapButton(modifier: Modifier = Modifier) {
    val handle = LocalBabySwitcher.current ?: return
    val target = handle.state.swapTarget ?: return
    val label = stringResource(Res.string.babies_swap_to, target.name)
    IconButton(
        onClick = { handle.onAction(BabySwitcherAction.Swap) },
        modifier =
            modifier
                .size(LbSizes.minTouchTarget)
                .testTag(BabySwitcherTags.SWAP)
                .semantics { contentDescription = label },
    ) {
        // Outlined with a swap glyph so it reads as a button, not a second profile picture.
        Box(contentAlignment = Alignment.BottomEnd) {
            LbBabyAvatar(
                target.initial,
                target.color,
                size = 30.dp,
                modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Icon(
                Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .size(14.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

/** The switcher sheet: every baby with colour, name, age and running timer, plus "Add baby". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BabySwitcherSheet(
    state: BabySwitcherUiState,
    onAction: (BabySwitcherAction) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { onAction(BabySwitcherAction.Dismiss) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // Sheets render in their own window; expose test tags there too (Maestro).
        modifier = Modifier.testTagsAsResourceIds(),
    ) {
        BabySwitcherContent(state, onAction)
    }
}

/** Sheet content, separate for screenshots. */
@Composable
fun BabySwitcherContent(
    state: BabySwitcherUiState,
    onAction: (BabySwitcherAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LbSpacing.s6),
    ) {
        LbSheetHeader(
            title = stringResource(Res.string.babies_switcher_title),
            closeContentDescription = stringResource(Res.string.feeding_common_close),
            onClose = { onAction(BabySwitcherAction.Dismiss) },
        )
        state.babies.forEachIndexed { index, baby ->
            BabyRow(
                baby = baby,
                active = baby.id == state.active?.id,
                onClick = { onAction(BabySwitcherAction.Select(baby.id)) },
                modifier = Modifier.testTag(BabySwitcherTags.item(index + 1)),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = LbSpacing.s2), color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = LbSizes.minTouchTarget)
                .clickable(role = Role.Button) { onAction(BabySwitcherAction.AddBaby) }
                .testTag(BabySwitcherTags.ADD)
                .padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp).padding(LbSpacing.s2),
            )
            Text(
                stringResource(Res.string.babies_add),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun BabyRow(
    baby: BabyItemUi,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feeding = LittleBloomTheme.colors.feeding
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) { selected = active }
            .padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s4),
    ) {
        LbBabyAvatar(baby.initial, baby.color, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                baby.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val details =
                listOfNotNull(
                    baby.age?.let { ageText(it) },
                    if (active) stringResource(Res.string.babies_switcher_showing) else null,
                )
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            baby.feedingElapsed?.let {
                Text(
                    stringResource(Res.string.babies_switcher_feeding, formatTimer(it)),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = feeding.accent,
                )
            }
            if (baby.sleeping) {
                Text(
                    stringResource(Res.string.babies_switcher_sleeping),
                    style = MaterialTheme.typography.labelLarge,
                    color = LittleBloomTheme.colors.sleep.accent,
                )
            }
        }
        if (active) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
