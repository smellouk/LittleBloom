package io.github.smellouk.littlebloom.navigation

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.feature.about.aboutGraph
import io.github.smellouk.littlebloom.feature.emergency.emergencyGraph
import io.github.smellouk.littlebloom.feature.feeding.feedingGraph
import io.github.smellouk.littlebloom.feature.growth.growthGraph
import io.github.smellouk.littlebloom.feature.home.HomeRoute
import io.github.smellouk.littlebloom.feature.home.homeGraph
import io.github.smellouk.littlebloom.feature.legal.legalGraph
import io.github.smellouk.littlebloom.feature.settings.settingsGraph
import io.github.smellouk.littlebloom.feature.symptoms.symptomsGraph
import org.junit.Test
import kotlin.test.assertEquals

/** Uses the app's real graph, so a new Settings page has to be placed on one side deliberately. */
class FeedingBarPlacementTest : LbScreenshotTest() {
    @Test
    fun showsFeedingBar_everyRoute_hiddenOnHomeAndSettingsPagesOnly() {
        val nav = NavHostController(ApplicationProvider.getApplicationContext())
        nav.navigatorProvider.addNavigator(ComposeNavigator())
        val graph =
            nav.createGraph(startDestination = HomeRoute) {
                homeGraph(nav)
                feedingGraph(nav)
                symptomsGraph(nav)
                growthGraph(nav)
                settingsGraph(nav)
                emergencyGraph(nav)
                legalGraph(nav)
                aboutGraph(nav)
            }
        assertEquals("HomeRoute", graph.findStartDestination().shortName())

        val (shown, hidden) = graph.partition { it.showsFeedingBar() }

        assertEquals(
            setOf(
                "HomeRoute",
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
                "FeedingRoute",
                "FeedingHistoryRoute",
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

    private fun androidx.navigation.NavDestination.shortName() =
        route
            .orEmpty()
            .substringBefore('/')
            .substringBefore('?')
            .substringAfterLast('.')
}
