package io.github.smellouk.littlebloom.feature.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.diaper.DiaperHistoryRoute
import io.github.smellouk.littlebloom.feature.diaper.DiaperLogAction
import io.github.smellouk.littlebloom.feature.diaper.DiaperLogSheet
import io.github.smellouk.littlebloom.feature.diaper.DiaperLogViewModel
import io.github.smellouk.littlebloom.feature.diaper.diaperDestinations
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute
import io.github.smellouk.littlebloom.feature.feeding.FeedingAction
import io.github.smellouk.littlebloom.feature.feeding.FeedingStartSheet
import io.github.smellouk.littlebloom.feature.feeding.FeedingViewModel
import io.github.smellouk.littlebloom.feature.feeding.SnackbarEvents
import io.github.smellouk.littlebloom.feature.growth.GrowthRoute
import io.github.smellouk.littlebloom.feature.reminders.ReminderCardAction
import io.github.smellouk.littlebloom.feature.symptoms.SymptomsRoute
import io.github.smellouk.littlebloom.navigation.BackupRoute
import io.github.smellouk.littlebloom.navigation.FeedingEditRoute
import io.github.smellouk.littlebloom.navigation.FeedingHistoryRoute
import io.github.smellouk.littlebloom.navigation.LegalDocumentRoute
import io.github.smellouk.littlebloom.navigation.MeasurementEditRoute
import io.github.smellouk.littlebloom.navigation.ObservationDetailRoute
import io.github.smellouk.littlebloom.navigation.ObservationEditRoute
import io.github.smellouk.littlebloom.navigation.ReminderSettingsRoute
import io.github.smellouk.littlebloom.navigation.SleepHistoryRoute
import io.github.smellouk.littlebloom.navigation.WhatsNewHistoryRoute
import io.github.smellouk.littlebloom.navigation.navigateIfRegistered
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Entry route of the Home feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object HomeRoute

fun NavGraphBuilder.homeGraph(navController: NavController) {
    composable<HomeRoute> { HomeDestination(navController) }
    diaperDestinations(navController)
}

@Composable
private fun HomeDestination(navController: NavController) {
    val viewModel = koinViewModel<HomeViewModel>()
    val timer = koinViewModel<FeedingViewModel>()
    val diaperViewModel = koinViewModel<DiaperLogViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val diaperState by diaperViewModel.state.collectAsStateWithLifecycle()
    var showDiaperSheet by rememberSaveable { mutableStateOf(false) }
    var showFeedingSheet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    SnackbarEvents(timer.events, snackbarHostState, onUndo = timer::undo)
    SnackbarEvents(viewModel.events, snackbarHostState, onUndo = {})
    SnackbarEvents(diaperViewModel.events, snackbarHostState, onUndo = diaperViewModel::undo)
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(HomeAction.Resumed)
        onPauseOrDispose { }
    }
    val entries = rememberWhatsNewEntries()
    HomeScreen(
        state = state,
        whatsNew = whatsNewCard(entries, state.whatsNewVersions),
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                is HomeAction.Timer -> timer.onAction(action.action)
                HomeAction.OpenDiaperSheet -> {
                    diaperViewModel.onAction(DiaperLogAction.Reset)
                    showDiaperSheet = true
                }
                HomeAction.OpenFeedingSheet -> showFeedingSheet = true
                is HomeAction.OpenLastFeeding -> navController.navigate(FeedingEditRoute(action.id))
                HomeAction.OpenFeedingHistory -> navController.navigate(FeedingHistoryRoute)
                HomeAction.OpenReminderSettings -> navController.navigate(ReminderSettingsRoute)
                HomeAction.AddObservation -> navController.navigate(ObservationEditRoute())
                is HomeAction.OpenObservation -> navController.navigate(ObservationDetailRoute(action.id))
                HomeAction.SeeAllObservations -> navController.navigateToTab(SymptomsRoute)
                HomeAction.OpenDiaperHistory -> navController.navigate(DiaperHistoryRoute)
                HomeAction.OpenSleepHistory -> navController.navigate(SleepHistoryRoute)
                HomeAction.OpenBackup -> navController.navigateIfRegistered(BackupRoute)
                HomeAction.OpenGrowth -> navController.navigateToTab(GrowthRoute)
                HomeAction.AddWeight -> navController.navigateIfRegistered(MeasurementEditRoute())
                HomeAction.OpenWhatsNewHistory -> navController.navigate(WhatsNewHistoryRoute)
                HomeAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                HomeAction.OpenDisclaimer -> navController.navigate(LegalDocumentRoute(LegalDocument.DISCLAIMER.name))
                is HomeAction.Reminder ->
                    when (action.action) {
                        ReminderCardAction.SetUp, ReminderCardAction.AddTime ->
                            navController.navigate(
                                ReminderSettingsRoute,
                            )
                        else -> viewModel.onAction(action)
                    }
                else -> viewModel.onAction(action)
            }
        },
    )
    if (showFeedingSheet) {
        val lastBottle by timer.lastBottle.collectAsStateWithLifecycle(null)
        FeedingStartSheet(
            babyName = diaperState.babyName,
            lastFinishedSide = state.lastBreastSide,
            onBottle = {
                showFeedingSheet = false
                navController.navigate(FeedingEditRoute(bottle = true))
            },
            lastBottle = lastBottle,
            onRepeatBottle = { bottle ->
                showFeedingSheet = false
                timer.onAction(FeedingAction.RepeatBottle(bottle))
            },
            onStart = { side ->
                showFeedingSheet = false
                timer.onAction(FeedingAction.Start(side))
            },
            onDismiss = { showFeedingSheet = false },
        )
    }
    if (showDiaperSheet) {
        DiaperLogSheet(
            state = diaperState,
            onAction = { action ->
                if (action is DiaperLogAction.Log) showDiaperSheet = false
                diaperViewModel.onAction(action)
            },
            onDismiss = { showDiaperSheet = false },
        )
    }
}

/** Switches bottom-navigation tab the same way the navigation bar does (state saved and restored). */
private fun NavController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
