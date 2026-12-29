package io.github.smellouk.littlebloom.navigation

import androidx.navigation.NavGraph
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.feature.about.aboutGraph
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.feeding.feedingGraph
import io.github.smellouk.littlebloom.feature.growth.growthGraph
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.home.HomeRunningUi
import io.github.smellouk.littlebloom.feature.home.homeGraph
import io.github.smellouk.littlebloom.feature.legal.legalGraph
import io.github.smellouk.littlebloom.feature.settings.settingsGraph
import io.github.smellouk.littlebloom.feature.symptoms.symptomsGraph
import kotlinx.datetime.LocalTime
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/** Uses the app's real graph, so a new Settings page has to be placed on one side deliberately. */
class FeedingBarPlacementTest : LbScreenshotTest() {
    @Test
    fun strips_screenWithTheTimer_keepOnlyOtherBabies() {
        val graph = appGraph()
        val strips = listOf("mila", "leo").map { HomeRunningUi(it, it, running) }

        val complete = graph.filter { strips.on(it, "mila") == strips }.map { it.shortName() }

        assertEquals(graph.map { it.shortName() } - setOf("HomeRoute", "FeedingRoute"), complete)
        val home = graph.first { it.shortName() == "HomeRoute" }
        assertEquals(listOf("leo"), strips.on(home, "mila").map { it.babyId })
    }

    @Test
    fun showsFeedingBar_everyRoute_hiddenOnSettingsPagesOnly() {
        val graph = appGraph()
        assertEquals("HomeRoute", graph.findStartDestination().shortName())

        val (shown, hidden) = graph.partition { it.showsFeedingBar() }

        assertEquals(
            setOf(
                "SettingsRoute",
                "BabyProfileRoute",
                "BabiesRoute",
                "ReminderSettingsRoute",
                "BackupRoute",
                "ExportRoute",
                "AboutLegalRoute",
                "WhatsNewHistoryRoute",
                "LicensesRoute",
                "LicenseTextRoute",
                "LegalDocumentRoute",
            ),
            hidden.map { it.shortName() }.toSet(),
        )
        assertEquals(
            setOf(
                "HomeRoute",
                "FeedingRoute",
                "FeedingHistoryRoute",
                "FeedingOverviewRoute",
                "FeedingEditRoute",
                "DiaperHistoryRoute",
                "DiaperEditRoute",
                "SleepHistoryRoute",
                "SleepEditRoute",
                "SymptomsRoute",
                "ObservationDetailRoute",
                "ObservationEditRoute",
                "GrowthRoute",
                "MeasurementEditRoute",
                "LearnRoute",
                "EmergencyRoute",
            ),
            shown.map { it.shortName() }.toSet(),
        )
    }

    @Test
    fun screenChange_tabsSubScreensAndEmergency_moveDifferently() {
        val routes = appGraph().associateBy { it.shortName() }

        fun change(from: String, to: String, reduced: Boolean = false) =
            screenChange(routes.getValue(from), routes.getValue(to), reduced)

        assertEquals(ScreenChange.FADE, change("HomeRoute", "GrowthRoute"))
        assertEquals(ScreenChange.SLIDE, change("SettingsRoute", "BackupRoute"))
        assertEquals(ScreenChange.INSTANT, change("HomeRoute", "EmergencyRoute"))
        assertEquals(ScreenChange.INSTANT, change("EmergencyRoute", "HomeRoute"))
        assertEquals(ScreenChange.INSTANT, change("SettingsRoute", "BackupRoute", reduced = true))
    }

    private val running =
        RunningFeedingUi(
            id = "r",
            startedAt = LocalTime(13, 55),
            total = 7.minutes,
            left = 7.minutes,
            right = 0.minutes,
            side = BreastSide.LEFT,
            paused = false,
            longRunning = false,
        )

    private fun appGraph(): NavGraph {
        val nav = NavHostController(ApplicationProvider.getApplicationContext())
        nav.navigatorProvider.addNavigator(ComposeNavigator())
        return nav.createGraph(startDestination = HomeRoute) {
            homeGraph(nav)
            feedingGraph(nav)
            symptomsGraph(nav)
            growthGraph(nav)
            settingsGraph(nav)
            emergencyGraph(nav)
            legalGraph(nav)
            aboutGraph(nav)
        }
    }

    private fun androidx.navigation.NavDestination.shortName() =
        route
            .orEmpty()
            .substringBefore('/')
            .substringBefore('?')
            .substringAfterLast('.')
}
