package io.github.smellouk.littlebloom.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavIcons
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

/** The five bottom-navigation tabs (PRD §5, DESIGN_SYSTEM.md §8.2). */
internal enum class TopLevelDestination(
    val route: Any,
    val label: StringResource,
    val icon: ImageVector,
    /** Maestro test tag of the tab. */
    val testTag: String,
) {
    HOME(HomeRoute, Res.string.nav_home, LbNavIcons.Home, "nav_home"),
    FEEDING(FeedingRoute, Res.string.nav_feeding, LbNavIcons.Feeding, "nav_feeding"),
    SYMPTOMS(SymptomsRoute, Res.string.nav_symptoms, LbNavIcons.Symptoms, "nav_symptoms"),
    GROWTH(GrowthRoute, Res.string.nav_growth, LbNavIcons.Growth, "nav_growth"),
    SETTINGS(SettingsRoute, Res.string.nav_settings, LbNavIcons.Settings, "nav_settings"),
}
