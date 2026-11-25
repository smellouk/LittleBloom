package io.github.smellouk.littlebloom.feature.onboarding

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.PlaceholderScreen
import kotlinx.serialization.Serializable

/** Entry route of the Onboarding feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingGraph(navController: NavController) {
    composable<OnboardingRoute> { PlaceholderScreen("Onboarding") }
}
