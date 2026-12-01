package io.github.smellouk.littlebloom.navigation

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyAction
import io.github.smellouk.littlebloom.core.designsystem.component.LbTopAppBar
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_back
import io.github.smellouk.littlebloom.resources.common_emergency
import io.github.smellouk.littlebloom.resources.common_emergency_description
import io.github.smellouk.littlebloom.resources.common_night_theme_turn_off
import io.github.smellouk.littlebloom.resources.common_night_theme_turn_on
import org.jetbrains.compose.resources.stringResource

/** Test tag of the emergency action in every top bar / flow header (Maestro). */
const val EMERGENCY_BUTTON_TAG: String = "emergency_button"

/**
 * The emergency pill (`LbEmergencyAction`) with the app's localized label, description and the
 * [EMERGENCY_BUTTON_TAG] test tag. Use it in every top bar and flow header so Emergency stays one
 * tap away (CLAUDE.md rule 5).
 */
@Composable
fun EmergencyTopBarAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LbEmergencyAction(
        label = stringResource(Res.string.common_emergency),
        contentDescription = stringResource(Res.string.common_emergency_description),
        onClick = onClick,
        modifier = modifier.testTag(EMERGENCY_BUTTON_TAG),
        // Slimmer than the DS default so it doesn't compete with the title (UX review 2026-11-25);
        // label, one-tap access and the 48 dp height stay.
        contentPadding = EmergencyPillPadding,
    )
}

private val EmergencyPillPadding =
    PaddingValues(start = LbSpacing.s2, end = LbSpacing.s2, top = LbSpacing.s2, bottom = LbSpacing.s2)

/** Spoken name of the moon/sun toggle, by action and state: "Turn on Night theme" / "Turn off …". */
@Composable
fun nightThemeToggleLabel(isNight: Boolean): String =
    stringResource(if (isNight) Res.string.common_night_theme_turn_off else Res.string.common_night_theme_turn_on)

/** 48 dp back arrow for [MainScreenScaffold.onBack] and custom top bars. */
@Composable
fun TopBarBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(LbSizes.minTouchTarget)) {
        Icon(LbIcons.Back, contentDescription = stringResource(Res.string.common_back))
    }
}

/**
 * Standard scaffold for main tabs and their sub-screens: `LbTopAppBar` with the emergency action
 * as the right-most item (SCREENS.md global rules), plus the usual Scaffold slots.
 *
 * Inside the main NavHost the bottom navigation bar's height is already consumed, so the content
 * padding only covers this scaffold's own bars and the remaining system insets.
 *
 * ```
 * MainScreenScaffold(
 *     title = stringResource(Res.string.feeding_title),
 *     onEmergency = onEmergency,             // navController.navigateToEmergency()
 *     actions = { LbNightModeToggle(...) },   // optional, placed before Emergency
 * ) { padding -> FeedingContent(Modifier.padding(padding)) }
 * ```
 *
 * @param onBack shows a back arrow when not null (sub-screens).
 * @param centered `CenterAlignedTopAppBar` (Home only).
 * @param actions extra top-bar actions, placed before the emergency action.
 */
@Composable
fun MainScreenScaffold(
    title: String?,
    onEmergency: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    artwork: DesignArt? = null,
    artworkScrollState: ScrollableState? = null,
    centered: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LbTopAppBar(
                title = title,
                artwork = artwork,
                artworkScrollState = artworkScrollState,
                centered = centered,
                navigationIcon = { if (onBack != null) TopBarBackButton(onBack) },
                actions = actions,
                emergencyAction = { EmergencyTopBarAction(onClick = onEmergency) },
            )
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        bottomBar = bottomBar,
        content = content,
    )
}
