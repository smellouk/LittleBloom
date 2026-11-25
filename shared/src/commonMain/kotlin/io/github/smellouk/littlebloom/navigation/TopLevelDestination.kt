package io.github.smellouk.littlebloom.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.smellouk.littlebloom.feature.feeding.FeedingRoute
import io.github.smellouk.littlebloom.feature.growth.GrowthRoute
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.settings.SettingsRoute
import io.github.smellouk.littlebloom.feature.symptoms.SymptomsRoute
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.nav_feeding
import io.github.smellouk.littlebloom.resources.nav_growth
import io.github.smellouk.littlebloom.resources.nav_home
import io.github.smellouk.littlebloom.resources.nav_settings
import io.github.smellouk.littlebloom.resources.nav_symptoms
import org.jetbrains.compose.resources.StringResource

/** The five bottom-navigation tabs (PRD §5). */
internal enum class TopLevelDestination(
    val route: Any,
    val label: StringResource,
    val icon: ImageVector,
) {
    HOME(HomeRoute, Res.string.nav_home, Icons.Rounded.Home),
    FEEDING(FeedingRoute, Res.string.nav_feeding, Icons.Rounded.Favorite),
    SYMPTOMS(SymptomsRoute, Res.string.nav_symptoms, Icons.Rounded.Air),
    GROWTH(GrowthRoute, Res.string.nav_growth, Icons.Rounded.ShowChart),
    SETTINGS(SettingsRoute, Res.string.nav_settings, Icons.Rounded.Settings),
}
