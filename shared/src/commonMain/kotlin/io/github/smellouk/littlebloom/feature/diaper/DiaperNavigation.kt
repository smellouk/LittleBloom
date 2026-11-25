package io.github.smellouk.littlebloom.feature.diaper

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute
import io.github.smellouk.littlebloom.feature.feeding.DeleteRequests
import io.github.smellouk.littlebloom.feature.feeding.SnackbarEvents
import io.github.smellouk.littlebloom.feature.feeding.insetsHandledByHost
import io.github.smellouk.littlebloom.feature.feeding.requestDeleteAndClose
import io.github.smellouk.littlebloom.navigation.DiaperEditRoute
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Diaper history (Home → Diapers stat card). Feature-owned route. */
@Serializable
data object DiaperHistoryRoute

/** Diaper destinations; registered in the home graph. */
fun NavGraphBuilder.diaperDestinations(navController: NavController) {
    composable<DiaperHistoryRoute> { entry ->
        val viewModel = koinViewModel<DiaperHistoryViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        SnackbarEvents(viewModel.events, snackbarHostState, onUndo = viewModel::undo)
        DeleteRequests(entry) { viewModel.onAction(DiaperHistoryAction.Delete(it)) }
        DiaperHistoryScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            modifier = Modifier.insetsHandledByHost(),
            onAction = { action ->
                when (action) {
                    is DiaperHistoryAction.Edit -> navController.navigate(DiaperEditRoute(action.id))
                    DiaperHistoryAction.Add -> navController.navigate(DiaperEditRoute())
                    DiaperHistoryAction.Back -> navController.popBackStack()
                    DiaperHistoryAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                    is DiaperHistoryAction.Delete -> viewModel.onAction(action)
                }
            },
        )
    }
    composable<DiaperEditRoute> { entry -> DiaperEditDestination(navController, entry.toRoute<DiaperEditRoute>().id) }
}

@Composable
private fun DiaperEditDestination(
    navController: NavController,
    id: String?,
) {
    val viewModel = koinViewModel<DiaperEditViewModel>(key = "diaper-edit-$id") { parametersOf(id) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.saved.collect { navController.popBackStack() } }
    DiaperEditScreen(
        state = state,
        modifier = Modifier.insetsHandledByHost(),
        onAction = { action ->
            when (action) {
                DiaperEditAction.Back -> navController.popBackStack()
                DiaperEditAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                DiaperEditAction.Delete -> requestDeleteAndClose(navController, id)
                else -> viewModel.onAction(action)
            }
        },
    )
}
