package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.navigation.navigateToEmergency
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** The re-acceptance screen inside [ReacceptanceFlow]. */
@Serializable
data object ReacceptanceRoute

/**
 * Shown by the app root when bundled legal texts are newer than the accepted versions, with the
 * legal reader and Emergency reachable. Accepting updates the consents and the root moves on.
 *
 * @param onRecordFeeding "Record a feeding first": the root opens the Feeding tab instead.
 */
@Composable
fun ReacceptanceFlow(onRecordFeeding: () -> Unit) {
    val navController = rememberNavController()
    val closeApp = rememberCloseApp()
    NavHost(navController = navController, startDestination = ReacceptanceRoute) {
        composable<ReacceptanceRoute> {
            val viewModel = koinViewModel<ReacceptanceViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            ReacceptanceScreen(
                state = state,
                onAction = viewModel::onAction,
                onReadDocument = { navController.navigateToLegalDocument(it) },
                onRecordFeeding = onRecordFeeding,
                onCloseApp = { closeApp?.invoke() },
                onEmergency = { navController.navigateToEmergency() },
                canCloseApp = closeApp != null,
            )
        }
        emergencyGraph(navController)
        legalGraph(navController)
    }
}
