package io.github.smellouk.littlebloom.feature.growth

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.PlaceholderScreen
import kotlinx.serialization.Serializable

/** Entry route of the Growth feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object GrowthRoute

fun NavGraphBuilder.growthGraph(navController: NavController) {
    composable<GrowthRoute> { PlaceholderScreen("Growth") }
}
