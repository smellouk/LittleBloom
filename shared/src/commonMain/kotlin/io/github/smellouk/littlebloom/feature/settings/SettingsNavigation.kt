package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.AboutLegalRoute
import io.github.smellouk.littlebloom.navigation.BabyProfileRoute
import io.github.smellouk.littlebloom.navigation.BackupRoute
import io.github.smellouk.littlebloom.navigation.ExportRoute
import io.github.smellouk.littlebloom.navigation.ReminderSettingsRoute
import io.github.smellouk.littlebloom.navigation.navigateIfRegistered
import io.github.smellouk.littlebloom.navigation.navigateToEmergency
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Entry route of the Settings feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object SettingsRoute

fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable<SettingsRoute> {
        SettingsDestination(
            SettingsNavigation(
                onBabyProfile = { navController.navigate(BabyProfileRoute) { launchSingleTop = true } },
                // Owned by feature teams B (reminders) and C (backup, export).
                onReminders = { navController.navigateIfRegistered(ReminderSettingsRoute) },
                onBackup = { navController.navigateIfRegistered(BackupRoute) },
                onExport = { navController.navigateIfRegistered(ExportRoute) },
                onEmergency = { navController.navigateToEmergency() },
                onAboutLegal = { navController.navigate(AboutLegalRoute) { launchSingleTop = true } },
            ),
        )
    }
    composable<BabyProfileRoute> {
        BabyProfileDestination(
            onBack = { navController.popBackStack() },
            onEmergency = { navController.navigateToEmergency() },
        )
    }
}

@Composable
private fun SettingsDestination(navigation: SettingsNavigation) {
    val viewModel = koinViewModel<SettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreen(state, viewModel::onAction, navigation)
}

@Composable
private fun BabyProfileDestination(
    onBack: () -> Unit,
    onEmergency: () -> Unit,
) {
    val viewModel = koinViewModel<BabyProfileViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    BabyProfileScreen(state, viewModel::onAction, onBack = onBack, onEmergency = onEmergency)
}
