package io.github.smellouk.littlebloom

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import io.github.smellouk.littlebloom.core.designsystem.component.DarkCovers
import io.github.smellouk.littlebloom.core.designsystem.component.LocalDarkCovers
import io.github.smellouk.littlebloom.core.designsystem.component.RevealTarget
import io.github.smellouk.littlebloom.core.designsystem.component.SelectionReveal
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import io.github.smellouk.littlebloom.feature.legal.ReacceptanceFlow
import io.github.smellouk.littlebloom.feature.onboarding.AppAction
import io.github.smellouk.littlebloom.feature.onboarding.AppGate
import io.github.smellouk.littlebloom.feature.onboarding.AppGateViewModel
import io.github.smellouk.littlebloom.feature.onboarding.OnboardingFlow
import io.github.smellouk.littlebloom.feature.reminders.ReminderAlarmGate
import io.github.smellouk.littlebloom.navigation.LittleBloomNavHost
import org.koin.compose.viewmodel.koinViewModel

internal val LocalMeasurementSystem = staticCompositionLocalOf { MeasurementSystem.METRIC }

internal val LocalScreenKeptOn = staticCompositionLocalOf { false }

/**
 * App root: applies the theme from settings and gates the content — onboarding until it is done,
 * then legal re-acceptance if a bundled text is newer than the accepted one, then the main app.
 * The reminder alarm (team B) is rendered above everything.
 *
 * @param onSystemBarAppearance `dark` is the theme (null follows the system); `darkCover` asks for
 *   light status bar icons although the theme is light.
 */
@Composable
fun App(onSystemBarAppearance: (dark: Boolean?, darkCover: Boolean) -> Unit = { _, _ -> }) {
    val darkCovers = remember { DarkCovers() }
    val viewModel = koinViewModel<AppGateViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val keepAwake = state.keepScreenOn && lifecycleState == Lifecycle.State.RESUMED
    // Set when a feeding is started from the reminder alarm: the main app opens the Feeding root.
    // Reset once handled, so a nav host that re-enters composition (e.g. after re-acceptance)
    // doesn't replay an old request.
    val openLiveTimer by PendingAppIntent.openFeedingTimer.collectAsStateWithLifecycle()
    var openFeedingRequest by remember { mutableIntStateOf(0) }
    LittleBloomTheme(
        themeMode = state.themeMode,
        visualDesign = state.visualDesign,
        reducedMotion = !state.animationsEnabled,
    ) {
        CompositionLocalProvider(
            LocalScreenKeptOn provides keepAwake,
            LocalDarkCovers provides darkCovers,
            LocalMeasurementSystem provides state.measurementSystem,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (keepAwake) Modifier.keepScreenOn() else Modifier)
                    .background(MaterialTheme.colorScheme.surface)
                    .testTagsAsResourceIds(),
            ) {
                when (state.gate) {
                    // Settings load from local storage within a frame; show only the surface meanwhile.
                    AppGate.LOADING -> Unit
                    AppGate.ONBOARDING ->
                        SelectionReveal(
                            setOf(RevealTarget.Mode(state.themeMode), RevealTarget.Design(state.visualDesign)),
                        ) { OnboardingFlow() }
                    AppGate.REACCEPTANCE ->
                        ReacceptanceFlow(
                            onRecordFeeding = { viewModel.onAction(AppAction.RecordFeedingFirst) },
                        )
                    AppGate.MAIN ->
                        LittleBloomNavHost(
                            theme = BabyTheme(state.visualDesign, state.themeMode),
                            startPage = state.startPage,
                            feedingRunning = state.feedingRunning,
                            sleepRunning = state.sleepRunning,
                            openFeedingRequest = if (openLiveTimer) 1 else openFeedingRequest,
                            onFeedingRequestHandled = {
                                openFeedingRequest = 0
                                PendingAppIntent.feedingTimerOpened()
                            },
                        )
                }
                ReminderAlarmGate(
                    appMode = state.themeMode,
                    darkCover = darkCovers.visible,
                    onSystemBarAppearance = onSystemBarAppearance,
                    onFeedingStarted = {
                        // Outside main (re-acceptance) the running feeding opens main on the Feeding tab.
                        if (state.gate ==
                            AppGate.MAIN
                        ) {
                            openFeedingRequest++
                        } else {
                            viewModel.onAction(AppAction.RecordFeedingFirst)
                        }
                    },
                )
            }
        }
    }
}
