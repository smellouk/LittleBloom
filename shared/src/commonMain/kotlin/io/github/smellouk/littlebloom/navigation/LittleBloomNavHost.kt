package io.github.smellouk.littlebloom.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.feature.feeding.feedingGraph
import io.github.smellouk.littlebloom.feature.growth.growthGraph
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.home.homeGraph
import io.github.smellouk.littlebloom.feature.settings.settingsGraph
import io.github.smellouk.littlebloom.feature.symptoms.symptomsGraph
import org.jetbrains.compose.resources.stringResource

/** Main app navigation (after onboarding). Each feature contributes its own graph. */
@Composable
internal fun LittleBloomNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar =
        TopLevelDestination.entries.any { dest ->
            currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
        }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.label), maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding),
        ) {
            homeGraph(navController)
            feedingGraph(navController)
            symptomsGraph(navController)
            growthGraph(navController)
            settingsGraph(navController)
            emergencyGraph(navController)
        }
    }
}
