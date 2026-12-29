package io.github.smellouk.littlebloom.feature.reminders

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.reminders_alarm_snoozed
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel

/**
 * Rendered once at the app root, above all navigation. Shows the full-screen reminder alarm
 * (SCREENS.md §6) when the platform asks for it (Android: PendingAppIntent.openAlarmScreen).
 * Owned by feature team B.
 *
 * @param onFeedingStarted called after "Start feeding" so the app root can show the Feeding tab.
 */
@Composable
fun ReminderAlarmGate(
    appMode: ThemeMode,
    darkCover: Boolean,
    onSystemBarAppearance: (dark: Boolean?, darkCover: Boolean) -> Unit,
    onFeedingStarted: () -> Unit = {},
) {
    val viewModel = koinViewModel<ReminderAlarmViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val mode = if (state.open) state.theme.mode else appMode
    // The alarm hides the screen below, and its own background follows its theme.
    val coverShown = darkCover && !state.open
    LaunchedEffect(mode, coverShown, onSystemBarAppearance) {
        onSystemBarAppearance(
            when (mode) {
                ThemeMode.SYSTEM -> null
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.NIGHT -> true
            },
            coverShown,
        )
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentOnFeedingStarted by rememberUpdatedState(onFeedingStarted)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ReminderAlarmEvent.FeedingStarted -> currentOnFeedingStarted()
                ReminderAlarmEvent.Snoozed ->
                    snackbarHostState.showSnackbar(
                        getString(Res.string.reminders_alarm_snoozed),
                    )
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (state.open) {
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                isBackEnabled = true,
                onBackCompleted = { viewModel.onAction(ReminderAlarmAction.Dismiss) },
            )
            // The alarm never moves.
            LittleBloomTheme(state.theme.mode, reducedMotion = true, visualDesign = state.theme.design) {
                ReminderAlarmScreen(state, onAction = viewModel::onAction)
            }
        }
        LbSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}
