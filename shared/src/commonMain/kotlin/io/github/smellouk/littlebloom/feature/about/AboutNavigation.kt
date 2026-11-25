package io.github.smellouk.littlebloom.feature.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.smellouk.littlebloom.feature.legal.DocumentLinkHost
import io.github.smellouk.littlebloom.feature.legal.navigateToLegalDocument
import io.github.smellouk.littlebloom.navigation.AboutLegalRoute
import io.github.smellouk.littlebloom.navigation.LicensesRoute
import io.github.smellouk.littlebloom.navigation.WhatsNewHistoryRoute
import io.github.smellouk.littlebloom.navigation.navigateToEmergency
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Full licence text of a bundled font/icon set; [asset] is a [BundledAsset] name. */
@Serializable
data class LicenseTextRoute(
    val asset: String,
)

/** About & legal hub, licences and What's new history. Requires `legalGraph` and `emergencyGraph`. */
fun NavGraphBuilder.aboutGraph(navController: NavController) {
    val back: () -> Unit = { navController.popBackStack() }
    val emergency: () -> Unit = { navController.navigateToEmergency() }
    composable<AboutLegalRoute> {
        val viewModel = koinViewModel<AboutLegalViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        DocumentLinkHost(onOpenDocument = { navController.navigateToLegalDocument(it) }) { onLink ->
            AboutLegalScreen(
                state = state,
                navigation =
                    AboutLegalNavigation(
                        onBack = back,
                        onEmergency = emergency,
                        onWhatsNew = { navController.navigate(WhatsNewHistoryRoute) { launchSingleTop = true } },
                        onDocument = { navController.navigateToLegalDocument(it) },
                        onLicenses = { navController.navigate(LicensesRoute) { launchSingleTop = true } },
                        onExternalLink = onLink,
                    ),
            )
        }
    }
    composable<WhatsNewHistoryRoute> {
        val viewModel = koinViewModel<WhatsNewHistoryViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        WhatsNewHistoryScreen(state, onBack = back, onEmergency = emergency)
    }
    composable<LicensesRoute> {
        val viewModel = koinViewModel<LicensesViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LicensesScreen(
            state,
            onBack = back,
            onEmergency = emergency,
            onAsset = { navController.navigate(LicenseTextRoute(it.name)) { launchSingleTop = true } },
        )
    }
    composable<LicenseTextRoute> { entry ->
        val asset =
            BundledAsset.entries.firstOrNull { it.name == entry.toRoute<LicenseTextRoute>().asset }
                ?: BundledAsset.INTER
        LicenseTextDestination(asset, onBack = back, onEmergency = emergency)
    }
}

@Composable
private fun LicenseTextDestination(
    asset: BundledAsset,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
) {
    val viewModel = koinViewModel<LicenseTextViewModel> { parametersOf(asset) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LicenseTextScreen(state, onBack = onBack, onEmergency = onEmergency)
}
