package io.github.smellouk.littlebloom.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.smellouk.littlebloom.core.designsystem.component.LbExpandable
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavItem
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationBar
import io.github.smellouk.littlebloom.core.designsystem.component.RevealTarget
import io.github.smellouk.littlebloom.core.designsystem.component.SelectionReveal
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import io.github.smellouk.littlebloom.feature.about.aboutGraph
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherAction
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherHandle
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherSheet
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherViewModel
import io.github.smellouk.littlebloom.feature.babies.ProvideBabySwitcher
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.feature.feeding.FeedingBarViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingRoute
import io.github.smellouk.littlebloom.feature.feeding.feedingGraph
import io.github.smellouk.littlebloom.feature.feeding.navigateToFeedingStart
import io.github.smellouk.littlebloom.feature.growth.GrowthRoute
import io.github.smellouk.littlebloom.feature.growth.growthGraph
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.home.HomeRunningUi
import io.github.smellouk.littlebloom.feature.home.RunningFeedingBars
import io.github.smellouk.littlebloom.feature.home.homeGraph
import io.github.smellouk.littlebloom.feature.legal.legalGraph
import io.github.smellouk.littlebloom.feature.settings.settingsGraph
import io.github.smellouk.littlebloom.feature.symptoms.symptomsGraph
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.nav_timer_running
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Main app navigation (after onboarding). Each feature contributes its own graph; the bottom bar
 * shows on the five tab destinations only and each tab keeps its own back stack.
 *
 * The host handles side and bottom insets. Each screen handles its own top inset, so
 * feature scaffolds (e.g. [MainScreenScaffold]) never pad twice.
 *
 * @param startPage the tab a fresh launch opens on (AppGateViewModel's routing). It is read once
 *   and saved with the navigation state: returning to the app or restoring after process death
 *   keeps the current place, and changing the setting applies only to the next fresh launch.
 * @param openFeedingRequest non-zero to open the Feeding root (a feeding was started from the
 *   reminder alarm); [onFeedingRequestHandled] resets it so it is handled exactly once.
 */
@Composable
internal fun LittleBloomNavHost(
    theme: BabyTheme,
    startPage: StartPage = StartPage.HOME,
    feedingRunning: Boolean = false,
    sleepRunning: Boolean = false,
    openFeedingRequest: Int = 0,
    onFeedingRequestHandled: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    val openSleep by PendingAppIntent.openSleepTimer.collectAsStateWithLifecycle()
    LaunchedEffect(openSleep) {
        if (openSleep) navController.navigate(GrowthRoute) { launchSingleTop = true }
    }
    LaunchedEffect(openFeedingRequest) {
        if (openFeedingRequest > 0) {
            navController.navigateToFeedingStart()
            onFeedingRequestHandled()
        }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTab =
        TopLevelDestination.entries.firstOrNull { dest ->
            currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
        }
    val initialPage = rememberSaveable { startPage.name }
    val startDestination: Any = if (initialPage == StartPage.FEEDING.name) FeedingRoute else HomeRoute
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

    val switcher = koinViewModel<BabySwitcherViewModel>()
    val switcherState by switcher.state.collectAsStateWithLifecycle()
    val switcherHandle =
        remember(switcherState, currentTab) {
            BabySwitcherHandle(switcherState) { action ->
                if (action is BabySwitcherAction.Select &&
                    action.id != switcherState.active?.id &&
                    currentTab == null
                ) {
                    navController.navigate(HomeRoute) { popUpTo(navController.graph.id) }
                }
                switcher.onAction(action)
                if (action == BabySwitcherAction.AddBaby) {
                    navController.navigate(
                        BabyProfileRoute(addNew = true, makeActive = true),
                    ) { launchSingleTop = true }
                }
            }
        }
    ProvideBabySwitcher(switcherHandle) {
        val selected =
            setOfNotNull(
                RevealTarget.Mode(theme.mode),
                RevealTarget.Design(theme.design),
                switcherState.active?.id?.let { RevealTarget.Baby(it) },
            )
        SelectionReveal(selected) {
            MainScaffold(
                navController,
                startDestination,
                currentTab,
                items,
                feedingRunning && currentDestination?.showsFeedingBar() == true,
                { strips -> strips.on(currentDestination, switcherState.activeId) },
            )
            if (switcherState.sheetOpen && switcherState.isMulti) {
                BabySwitcherSheet(switcherState, switcherHandle.onAction, leavesScreen = currentTab == null)
            }
        }
    }
}

@Composable
private fun MainScaffold(
    navController: NavHostController,
    startDestination: Any,
    currentTab: TopLevelDestination?,
    items: List<LbNavItem<TopLevelDestination>>,
    showFeedingBar: Boolean,
    stripsHere: (List<HomeRunningUi>) -> List<HomeRunningUi>,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        // Each destination paints the status bar with its header and insets the controls below it.
        contentWindowInsets =
            ScaffoldDefaults.contentWindowInsets.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
            ),
        bottomBar = {
            Column {
                val bar = koinViewModel<FeedingBarViewModel>()
                val strips =
                    if (showFeedingBar) {
                        val running by bar.strips.collectAsStateWithLifecycle()
                        stripsHere(running).ifEmpty { null }
                    } else {
                        null
                    }
                // Emergency and other screens without tabs open at once, without a moving bar.
                LbExpandable(
                    strips,
                    animate = currentTab != null,
                ) { shown ->
                    Column(if (currentTab == null) Modifier.navigationBarsPadding() else Modifier) {
                        RunningFeedingBars(shown) { strip ->
                            bar.open(strip.babyId) { navController.navigateToFeedingStart() }
                        }
                    }
                }
                if (currentTab != null) {
                    LbNavigationBar(
                        items = items,
                        selectedKey = currentTab,
                        onSelect = { dest -> navController.navigateToTab(dest) },
                    )
                }
            }
        },
    ) { padding ->
        val motion = screenMotion(LittleBloomTheme.reducedMotion)
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = motion.enter,
            exitTransition = motion.exit,
            popEnterTransition = motion.popEnter,
            popExitTransition = motion.popExit,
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
