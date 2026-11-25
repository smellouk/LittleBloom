package io.github.smellouk.littlebloom.feature.emergency

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.PlaceholderScreen
import kotlinx.serialization.Serializable

/** Entry route of the Emergency feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object EmergencyRoute

fun NavGraphBuilder.emergencyGraph(navController: NavController) {
    composable<EmergencyRoute> { PlaceholderScreen("Emergency") }
}
