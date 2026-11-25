package io.github.smellouk.littlebloom.feature.feeding

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.PlaceholderScreen
import kotlinx.serialization.Serializable

/** Entry route of the Feeding feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object FeedingRoute

fun NavGraphBuilder.feedingGraph(navController: NavController) {
    composable<FeedingRoute> { PlaceholderScreen("Feeding") }
}
