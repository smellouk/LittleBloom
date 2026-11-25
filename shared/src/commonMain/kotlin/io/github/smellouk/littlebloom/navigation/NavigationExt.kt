package io.github.smellouk.littlebloom.navigation

import androidx.navigation.NavController
import co.touchlab.kermit.Logger
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute

/** Opens the Emergency screen (one tap from every main screen, SCREENS.md §12). */
fun NavController.navigateToEmergency() {
    navigate(EmergencyRoute) { launchSingleTop = true }
}

/**
 * Navigates to [route] if a destination for it is registered in the current graph, otherwise does
 * nothing (a route owned by another feature that isn't wired yet must not crash the app).
 */
fun NavController.navigateIfRegistered(route: Any) {
    runCatching { navigate(route) { launchSingleTop = true } }
        .onFailure { Logger.w { "No destination for ${route::class.simpleName}" } }
}
