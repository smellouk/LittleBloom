package io.github.smellouk.littlebloom.feature.reminders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute
import io.github.smellouk.littlebloom.feature.feeding.insetsHandledByHost
import org.koin.compose.viewmodel.koinViewModel

/** Destination for [io.github.smellouk.littlebloom.navigation.ReminderSettingsRoute] (registered in the feeding graph). */
@Composable
internal fun ReminderSettingsDestination(navController: NavController) {
    val viewModel = koinViewModel<ReminderSettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(ReminderSettingsAction.Resumed)
        onPauseOrDispose { }
    }
    ReminderSettingsScreen(
        state = state,
        modifier = Modifier.insetsHandledByHost(),
        onAction = { action ->
            when (action) {
                ReminderSettingsAction.Back -> navController.popBackStack()
                ReminderSettingsAction.OpenEmergency -> navController.navigate(EmergencyRoute)
                else -> viewModel.onAction(action)
            }
        },
    )
}
