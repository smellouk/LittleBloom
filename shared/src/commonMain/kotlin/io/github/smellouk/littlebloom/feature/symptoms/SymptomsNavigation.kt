package io.github.smellouk.littlebloom.feature.symptoms

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.smellouk.littlebloom.navigation.PlaceholderScreen
import kotlinx.serialization.Serializable

/** Entry route of the Symptoms feature. Feature-owned: add more routes/destinations in this package. */
@Serializable
data object SymptomsRoute

fun NavGraphBuilder.symptomsGraph(navController: NavController) {
    composable<SymptomsRoute> { PlaceholderScreen("Symptoms") }
}
