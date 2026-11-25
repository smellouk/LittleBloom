package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/**
 * The emergency entry point in every main tab's top bar (DESIGN_SYSTEM.md §8.1): a tonal pill in
 * `emergencyContainer` with the `emergency` icon and an always-visible label. Calm on purpose —
 * the saturated red appears only on the Emergency screen itself.
 *
 * @param label "Emergency" / "Notfall".
 * @param contentDescription "Emergency information" / "Notfall-Informationen".
 * @param contentPadding inner padding; callers may tighten it (the 48 dp height is kept).
 */
@Composable
public fun LbEmergencyAction(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = LbEmergencyActionPadding,
) {
    val role = LittleBloomTheme.colors.emergency
    Button(
        onClick = onClick,
        modifier =
            modifier
                .heightIn(min = LbSizes.minTouchTarget)
                .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = role.container, contentColor = role.onContainer),
        contentPadding = contentPadding,
    ) {
        Icon(LbIcons.Emergency, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = LbSpacing.s2),
        )
    }
}

private val LbEmergencyActionPadding =
    PaddingValues(start = LbSpacing.s3, end = LbSpacing.s4, top = LbSpacing.s2, bottom = LbSpacing.s2)

/**
 * Moon / sun quick toggle (Home and Feeding top bars, onboarding header). 48 dp icon button.
 *
 * @param isNight whether Night is active; shows the sun icon to switch back.
 * @param contentDescription e.g. "Night mode" / "Nachtmodus".
 */
@Composable
public fun LbNightModeToggle(
    isNight: Boolean,
    contentDescription: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onToggle, modifier = modifier.size(LbSizes.minTouchTarget)) {
        Icon(
            if (isNight) LbIcons.DayMode else LbIcons.NightMode,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Top app bar of the main tabs. The emergency action is always the right-most item.
 *
 * At large font scale (≥ 1.3) it switches to a medium bar (title on its own row below the actions)
 * so the emergency pill keeps its label.
 *
 * @param centered `CenterAlignedTopAppBar` (Home) vs small `TopAppBar`.
 * @param navigationIcon e.g. back button.
 * @param actions extra actions placed *before* the emergency action (e.g. [LbNightModeToggle]).
 * @param emergencyAction usually [LbEmergencyAction].
 * @param titleContent replaces the plain [title] text (e.g. the title plus the active baby's
 *   [LbBabyChip]); [title] is then unused.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LbTopAppBar(
    title: String,
    emergencyAction: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null,
) {
    val colors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        )
    val resolvedTitle: @Composable () -> Unit = titleContent ?: { Text(title) }
    val allActions: @Composable RowScope.() -> Unit = {
        actions()
        Row(Modifier.padding(end = LbSpacing.s2)) { emergencyAction() }
    }
    when {
        LocalDensity.current.fontScale >= LARGE_FONT_SCALE ->
            MediumTopAppBar(
                title = resolvedTitle,
                modifier = modifier,
                navigationIcon = navigationIcon,
                actions = allActions,
                colors = colors,
            )
        centered ->
            CenterAlignedTopAppBar(
                title = resolvedTitle,
                modifier = modifier,
                navigationIcon = navigationIcon,
                actions = allActions,
                colors = colors,
            )
        else ->
            TopAppBar(
                title = resolvedTitle,
                modifier = modifier,
                navigationIcon = navigationIcon,
                actions = allActions,
                colors = colors,
            )
    }
}

private const val LARGE_FONT_SCALE = 1.3f

@Preview
@Composable
private fun TopBarPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
            LbTopAppBar(
                title = "Home",
                centered = true,
                emergencyAction = { LbEmergencyAction("Emergency", "Emergency information", onClick = {}) },
                actions = { LbNightModeToggle(isNight = false, contentDescription = "Night mode", onToggle = {}) },
            )
        }
    }
}
