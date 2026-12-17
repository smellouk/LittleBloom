package io.github.smellouk.littlebloom.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import io.github.smellouk.littlebloom.core.designsystem.theme.LbMotion
import io.github.smellouk.littlebloom.feature.emergency.EmergencyRoute

private typealias Scope = AnimatedContentTransitionScope<NavBackStackEntry>

/** How one screen replaces another (DESIGN_SYSTEM.md §5). */
internal class ScreenMotion(
    val enter: Scope.() -> EnterTransition,
    val exit: Scope.() -> ExitTransition,
    val popEnter: Scope.() -> EnterTransition,
    val popExit: Scope.() -> ExitTransition,
)

internal enum class ScreenChange { INSTANT, FADE, SLIDE }

/** Emergency opens and closes at once. Tabs have no order, so they only fade. */
internal fun screenChange(
    from: NavDestination,
    to: NavDestination,
    reducedMotion: Boolean,
): ScreenChange =
    when {
        reducedMotion || from.hasRoute(EmergencyRoute::class) || to.hasRoute(EmergencyRoute::class) ->
            ScreenChange.INSTANT
        from.isTab() && to.isTab() -> ScreenChange.FADE
        else -> ScreenChange.SLIDE
    }

private fun NavDestination.isTab() =
    TopLevelDestination.entries.any { tab -> hierarchy.any { it.hasRoute(tab.route::class) } }

internal fun screenMotion(reducedMotion: Boolean): ScreenMotion {
    fun Scope.change() = screenChange(initialState.destination, targetState.destination, reducedMotion)
    return ScreenMotion(
        enter = { enter(change(), SlideDirection.Start) },
        exit = { exit(change(), SlideDirection.Start) },
        popEnter = { enter(change(), SlideDirection.End) },
        popExit = { exit(change(), SlideDirection.End) },
    )
}

private fun Scope.enter(change: ScreenChange, towards: SlideDirection): EnterTransition {
    val fade = fadeIn(tween(LbMotion.MEDIUM_MILLIS, LEAVE_MILLIS, LbMotion.emphasizedDecelerate))
    return when (change) {
        ScreenChange.INSTANT -> EnterTransition.None
        ScreenChange.FADE -> fade
        ScreenChange.SLIDE ->
            fade + slideIntoContainer(towards, tween(LbMotion.LONG_MILLIS, easing = LbMotion.emphasized)) { it / SHIFT }
    }
}

private fun Scope.exit(change: ScreenChange, towards: SlideDirection): ExitTransition {
    val fade = fadeOut(tween(LEAVE_MILLIS))
    return when (change) {
        ScreenChange.INSTANT -> ExitTransition.None
        ScreenChange.FADE -> fade
        ScreenChange.SLIDE ->
            fade +
                slideOutOfContainer(towards, tween(LbMotion.LONG_MILLIS, easing = LbMotion.emphasized)) { it / SHIFT }
    }
}

/** The old screen is gone before the new one shows, so their texts never overlap. */
private const val LEAVE_MILLIS = 90

/** Screens move by this part of their width only. */
private const val SHIFT = 10
