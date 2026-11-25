package io.github.smellouk.littlebloom.feature.home

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.PlaceholderScreen
import kotlinx.serialization.Serializable

/** Entry route of the Home feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object HomeRoute

fun NavGraphBuilder.homeGraph(navController: NavController) {
    composable<HomeRoute> { PlaceholderScreen("Home") }
}
