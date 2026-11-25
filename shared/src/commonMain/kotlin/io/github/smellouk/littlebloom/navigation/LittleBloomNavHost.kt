package io.github.smellouk.littlebloom.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavItem
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationBar
import io.github.smellouk.littlebloom.feature.about.aboutGraph
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.feature.feeding.FeedingRoute
import io.github.smellouk.littlebloom.feature.feeding.feedingGraph
import io.github.smellouk.littlebloom.feature.growth.growthGraph
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.home.homeGraph
import io.github.smellouk.littlebloom.feature.legal.legalGraph
import io.github.smellouk.littlebloom.feature.settings.settingsGraph
import io.github.smellouk.littlebloom.feature.symptoms.symptomsGraph
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.nav_timer_running
import org.jetbrains.compose.resources.stringResource

/**
 * Main app navigation (after onboarding). Each feature contributes its own graph; the bottom bar
 * shows on the five tab destinations only and each tab keeps its own back stack.
 *
 * The bottom bar's height is consumed as window insets, so feature scaffolds (e.g.
 * [MainScreenScaffold]) don't pad for the navigation bar twice.
 *
 * @param startOnFeeding open on the Feeding tab (re-acceptance → "Record a feeding first").
 */
@Composable
internal fun LittleBloomNavHost(
    startOnFeeding: Boolean = false,
    feedingRunning: Boolean = false,
    sleepRunning: Boolean = false,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTab =
        TopLevelDestination.entries.firstOrNull { dest ->
            currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
        }
    val startDestination: Any = remember { if (startOnFeeding) FeedingRoute else HomeRoute }
    val timerRunning = stringResource(Res.string.nav_timer_running)
    val items =
        TopLevelDestination.entries.map { dest ->
            LbNavItem(
                key = dest,
                label = stringResource(dest.label),
                icon = dest.icon,
                showDot =
                    (dest == TopLevelDestination.FEEDING && feedingRunning) ||
                        (dest == TopLevelDestination.GROWTH && sleepRunning),
                dotDescription = timerRunning,
                testTag = dest.testTag,
            )
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (currentTab != null) {
                LbNavigationBar(
                    items = items,
                    selectedKey = currentTab,
                    onSelect = { dest -> navController.navigateToTab(dest) },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            homeGraph(navController)
            feedingGraph(navController)
            symptomsGraph(navController)
            growthGraph(navController)
            settingsGraph(navController)
            emergencyGraph(navController)
            legalGraph(navController)
            aboutGraph(navController)
        }
    }
}

private fun NavHostController.navigateToTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
