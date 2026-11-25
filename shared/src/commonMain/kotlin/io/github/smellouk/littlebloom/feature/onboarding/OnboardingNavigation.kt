package io.github.smellouk.littlebloom.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.feature.legal.DocumentLinkHost
import io.github.smellouk.littlebloom.feature.legal.legalGraph
import io.github.smellouk.littlebloom.feature.legal.navigateToLegalDocument
import io.github.smellouk.littlebloom.navigation.navigateToEmergency
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Entry route of the Onboarding feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingGraph(navController: NavController) {
    composable<OnboardingRoute> {
        val viewModel = koinViewModel<OnboardingViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        DocumentLinkHost(onOpenDocument = { navController.navigateToLegalDocument(it) }) { onLink ->
            OnboardingScreen(
                state = state,
                onAction = viewModel::onAction,
                onEmergency = { navController.navigateToEmergency() },
                onReadDocument = { navController.navigateToLegalDocument(it) },
                onLink = onLink,
            )
        }
    }
}

/**
 * The onboarding flow shown by the app root until onboarding is done: the steps plus Emergency and
 * the legal reader (both reachable from every step). The root switches to the main app when the
 * last step persists `OnboardingStep.DONE`.
 */
@Composable
fun OnboardingFlow() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = OnboardingRoute) {
        onboardingGraph(navController)
        emergencyGraph(navController)
        legalGraph(navController)
    }
}
