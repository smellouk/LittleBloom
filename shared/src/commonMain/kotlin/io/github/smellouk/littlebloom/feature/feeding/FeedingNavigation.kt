package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.smellouk.littlebloom.feature.diaper.DiaperHistoryRoute
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute
import io.github.smellouk.littlebloom.feature.reminders.ReminderCardAction
import io.github.smellouk.littlebloom.feature.reminders.ReminderSettingsDestination
import io.github.smellouk.littlebloom.navigation.FeedingEditRoute
import io.github.smellouk.littlebloom.navigation.FeedingHistoryRoute
import io.github.smellouk.littlebloom.navigation.FeedingOverviewRoute
import io.github.smellouk.littlebloom.navigation.LearnRoute
import io.github.smellouk.littlebloom.navigation.MeasurementEditRoute
import io.github.smellouk.littlebloom.navigation.ObservationEditRoute
import io.github.smellouk.littlebloom.navigation.ReminderSettingsRoute
import io.github.smellouk.littlebloom.navigation.SleepHistoryRoute
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Entry route of the Feeding feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object FeedingRoute

/** Key on the previous back-stack entry: the edit screen asks the list to delete (with Undo). */
internal const val DELETE_RESULT_KEY = "teamb_delete_record_id"

/**
 * An explicit request for the feeding itself (the running bar, the reminder alarm): the Feeding
 * tab's root — start controls when idle, the timer while one runs — never a restored history or
 * edit screen.
 */
fun NavController.navigateToFeedingStart() {
    navigate(FeedingRoute) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = false
    }
}

fun NavGraphBuilder.feedingGraph(navController: NavController) {
    composable<FeedingRoute> { FeedingDestination(navController) }
    composable<FeedingHistoryRoute> { entry -> FeedingHistoryDestination(navController, entry) }
    composable<FeedingOverviewRoute> { FeedingOverviewDestination(navController) }
    composable<FeedingEditRoute> { entry ->
        FeedingEditDestination(navController, entry.toRoute<FeedingEditRoute>())
    }
    composable<ReminderSettingsRoute> { ReminderSettingsDestination(navController) }
}

@Composable
private fun FeedingDestination(navController: NavController) {
    val viewModel = koinViewModel<FeedingViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    SnackbarEvents(viewModel.events, snackbarHostState, onUndo = viewModel::undo)
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(FeedingAction.Resumed)
        onPauseOrDispose { }
    }
    FeedingScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                FeedingAction.OpenLearn -> navController.navigate(LearnRoute)
                FeedingAction.SleepLog -> navController.navigate(SleepHistoryRoute)
                FeedingAction.DiaperLog -> navController.navigate(DiaperHistoryRoute)
                FeedingAction.AddWeight -> navController.navigate(MeasurementEditRoute())
                FeedingAction.AddObservation -> navController.navigate(ObservationEditRoute())
                FeedingAction.OpenHistory -> navController.navigate(FeedingHistoryRoute)
                FeedingAction.OpenOverview -> navController.navigate(FeedingOverviewRoute)
                FeedingAction.LogBottle -> navController.navigate(FeedingEditRoute(bottle = true))
                FeedingAction.AddPastFeeding -> navController.navigate(FeedingEditRoute())
                FeedingAction.OpenReminderSettings -> navController.navigate(ReminderSettingsRoute)
                FeedingAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                is FeedingAction.Reminder ->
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
}

@Composable
private fun FeedingHistoryDestination(
    navController: NavController,
    entry: NavBackStackEntry,
) {
    val viewModel = koinViewModel<FeedingHistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    SnackbarEvents(viewModel.events, snackbarHostState, onUndo = viewModel::undo)
    DeleteRequests(entry) { viewModel.onAction(FeedingHistoryAction.Delete(it)) }
    FeedingHistoryScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                is FeedingHistoryAction.Edit -> navController.navigate(FeedingEditRoute(action.id))
                FeedingHistoryAction.Add -> navController.navigate(FeedingEditRoute())
                FeedingHistoryAction.Back -> navController.popBackStack()
                FeedingHistoryAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                else -> viewModel.onAction(action)
            }
        },
    )
}

@Composable
private fun FeedingOverviewDestination(navController: NavController) {
    val viewModel = koinViewModel<FeedingOverviewViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    FeedingOverviewScreen(
        state = state,
        onAction = { action ->
            when (action) {
                FeedingOverviewAction.Back -> navController.popBackStack()
                FeedingOverviewAction.OpenEmergency -> navController.navigate(EmergencyRoute)
            }
        },
    )
}

@Composable
private fun FeedingEditDestination(
    navController: NavController,
    route: FeedingEditRoute,
) {
    val id = route.id
    val viewModel = koinViewModel<FeedingEditViewModel> { parametersOf(id, route.bottle) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { navController.popBackStack() }
    }
    FeedingEditScreen(
        state = state,
        onAction = { action ->
            when (action) {
                FeedingEditAction.Back -> navController.popBackStack()
                FeedingEditAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                FeedingEditAction.Delete -> requestDeleteAndClose(navController, id)
                else -> viewModel.onAction(action)
            }
        },
    )
}

/** Hands the id to the previous screen (which deletes it and offers Undo) and closes this one. */
internal fun requestDeleteAndClose(
    navController: NavController,
    id: String?,
) {
    if (id != null) navController.previousBackStackEntry?.savedStateHandle?.set(DELETE_RESULT_KEY, id)
    navController.popBackStack()
}

/** Collects delete requests left on [entry] by an edit screen. */
@Composable
internal fun DeleteRequests(
    entry: NavBackStackEntry,
    onDelete: (String) -> Unit,
) {
    LaunchedEffect(entry) {
        val handle = entry.savedStateHandle
        handle.getStateFlow<String?>(DELETE_RESULT_KEY, null).collect { id ->
            if (id != null) {
                handle[DELETE_RESULT_KEY] = null
                onDelete(id)
            }
        }
    }
}
