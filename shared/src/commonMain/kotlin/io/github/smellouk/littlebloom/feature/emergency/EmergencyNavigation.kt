package io.github.smellouk.littlebloom.feature.emergency

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.legal.navigateToLegalDocument
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Entry route of the Emergency feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object EmergencyRoute

/** Registers Emergency. The NavHost must also register `legalGraph` ("Read the full disclaimer"). */
fun NavGraphBuilder.emergencyGraph(navController: NavController) {
    composable<EmergencyRoute> {
        EmergencyDestination(
            onClose = { navController.popBackStack() },
            onReadDisclaimer = { navController.navigateToLegalDocument(LegalDocument.DISCLAIMER) },
        )
    }
}

@Composable
private fun EmergencyDestination(
    onClose: () -> Unit,
    onReadDisclaimer: () -> Unit,
) {
    val viewModel = koinViewModel<EmergencyViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    EmergencyScreen(state, viewModel::onAction, onClose = onClose, onReadDisclaimer = onReadDisclaimer)
}
