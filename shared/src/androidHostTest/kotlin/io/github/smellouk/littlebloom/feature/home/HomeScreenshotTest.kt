package io.github.smellouk.littlebloom.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavIcons
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavItem
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationBar
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTheme
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.domain.reminder.NoReminderReason
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.feature.feeding.FeedingStartContent
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatus
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.nav_feeding
import io.github.smellouk.littlebloom.resources.nav_growth
import io.github.smellouk.littlebloom.resources.nav_home
import io.github.smellouk.littlebloom.resources.nav_settings
import io.github.smellouk.littlebloom.resources.nav_symptoms
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Fixture states for Home (SCREENS.md §2). */
object HomeFixtures {
    val today = LocalDate(2026, 11, 25)

    val empty = HomeUiState(today = today, babyName = "Mila", babyAge = BabyAge(3, AgeUnit.DAYS))

    val typical =
        HomeUiState(
            today = today,
            babyName = "Mila",
            babyAge = BabyAge(5, AgeUnit.WEEKS),
            lastFeeding =
                LastFeedingUi(
                    id = "f1",
                    startedAt = LocalDateTime(2026, 11, 25, 11, 45),
                    sinceStart = 2.hours + 10.minutes,
                    left = 12.minutes,
                    right = 8.minutes,
                    total = 20.minutes,
                    finishingSide = BreastSide.LEFT,
                ),
            reminder =
                ReminderStatus(
                    line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 25, 14, 30)),
                    enabled = true,
                ),
            stats =
                TodayStatsUi(
                    feedings = 6,
                    wet = 4,
                    dirty = 2,
                    sleep = 9.hours + 20.minutes,
                    weightGrams = 4210,
                    weightDate = LocalDate(2026, 11, 24),
                ),
            recentObservations =
                listOf(
                    RecentObservationUi("o1", ObservationCategory.NOISY_BREATHING, LocalDateTime(2026, 11, 25, 10, 5)),
                    RecentObservationUi(
                        "o2",
                        ObservationCategory.REFLUX_VOMITING,
                        LocalDateTime(2026, 11, 24, 21, 40),
                        hasAttachments = true,
                    ),
                ),
        )

    val feedingRunning =
        typical.copy(
            running =
                RunningFeedingUi(
                    id = "r",
                    startedAt = LocalTime(13, 55),
                    total = 7.minutes + 42.seconds,
                    left = 7.minutes + 42.seconds,
                    right = 0.seconds,
                    side = BreastSide.LEFT,
                    paused = false,
                    longRunning = false,
                ),
            reminder =
                ReminderStatus(
                    line = ReminderLine.NoneScheduled(NoReminderReason.FEEDING_RUNNING, fixedTimesMode = false),
                    enabled = true,
                ),
            sleepRunning = null,
        )

    val feedingPaused =
        feedingRunning.copy(running = feedingRunning.running!!.copy(paused = true))

    val sleepRunning = typical.copy(sleepRunning = 42.minutes)

    val permissionProblem =
        typical.copy(
            reminder =
                ReminderStatus(
                    line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 26, 1, 30)),
                    issues = listOf(ReminderIssue.EXACT_ALARMS_DENIED, ReminderIssue.FULL_SCREEN_DENIED),
                    enabled = true,
                    snoozedUntil = LocalDateTime(2026, 11, 25, 14, 40),
                ),
        )

    val whatsNewState = typical.copy(whatsNewVersions = listOf(100))

    val backupTip = typical.copy(showBackupTip = true)

    val whatsNewCardEn =
        WhatsNewCardUi(
            "0.1.0",
            listOf(
                "Welcome to Little Bloom! Track feeds, diapers, sleep, growth and symptoms — fully offline.",
                "Feeding reminders at the times your healthcare team recommends.",
            ),
        )

    val whatsNewCardDe =
        WhatsNewCardUi(
            "0.1.0",
            listOf(
                "Willkommen bei Little Bloom! Halte Stillen, Windeln, Schlaf, Wachstum und Symptome fest – komplett offline.",
                "Still-Erinnerungen zu den Zeiten, die dein Behandlungsteam empfiehlt.",
            ),
        )
}

private const val TALL_DEVICE = "w411dp-h1500dp-xxhdpi"

class HomeScreenshotTest : LbScreenshotTest() {
    @Test
    fun illustrationStyles() {
        for (design in VisualDesign.entries) {
            captureThemed(
                "home/styles/${design.name.lowercase()}",
                themes = listOf(LbScreenshotTheme.Light, LbScreenshotTheme.Dark, LbScreenshotTheme.Night),
                locales = listOf(LbScreenshotLocale.EN),
                fontScales = listOf(1f),
                padding = 0,
                visualDesign = design,
            ) {
                WithNavigation { HomeScreen(HomeFixtures.typical, onAction = {}) }
            }
        }
    }

    @Test
    fun empty() =
        captureThemed("home/empty", padding = 0) {
            HomeScreen(HomeFixtures.empty, onAction = {})
        }

    @Test
    fun typical() =
        captureThemed("home/typical", padding = 0, fontScales = listOf(1f, 2f)) {
            HomeScreen(HomeFixtures.typical, onAction = {})
        }

    @Test
    fun typicalFullLength() =
        captureThemed("home/typical_full", padding = 0, device = TALL_DEVICE) {
            HomeScreen(HomeFixtures.typical, onAction = {})
        }

    @Test
    fun feedingRunning() =
        captureThemed("home/feeding_running", padding = 0, fontScales = listOf(1f, 2f)) {
            HomeScreen(HomeFixtures.feedingRunning, onAction = {})
        }

    @Test
    fun feedingPaused() =
        captureThemed("home/feeding_paused", padding = 0) {
            HomeScreen(HomeFixtures.feedingPaused, onAction = {})
        }

    @Test
    fun sleepRunning() =
        captureThemed("home/sleep_running", padding = 0, fontScales = listOf(1f, 2f)) {
            HomeScreen(HomeFixtures.sleepRunning, onAction = {})
        }

    @Test
    fun emptyWithNavigation() =
        captureThemed("home/empty_with_navigation", padding = 0, fontScales = listOf(1f, 2f)) {
            WithNavigation { HomeScreen(HomeFixtures.empty, onAction = {}) }
        }

    @Test
    fun permissionProblem() =
        captureThemed("home/permission_problem", padding = 0) {
            HomeScreen(HomeFixtures.permissionProblem, onAction = {})
        }

    @Test
    fun backupTip() =
        captureThemed("home/backup_tip", padding = 0, device = TALL_DEVICE) {
            HomeScreen(HomeFixtures.backupTip, onAction = {})
        }

    /** The whole shell at 200 %: Home plus the app's bottom navigation (review P0). */
    @Test
    fun withNavigation() =
        captureThemed(
            "home/with_navigation",
            padding = 0,
            fontScales = listOf(1f, 2f),
            locales = listOf(LbScreenshotLocale.EN, LbScreenshotLocale.DE),
        ) {
            WithNavigation { HomeScreen(HomeFixtures.typical, onAction = {}) }
        }

    @Test
    fun runningWithNavigation() =
        captureThemed("home/running_with_navigation", padding = 0, fontScales = listOf(1f, 2f)) {
            WithNavigation { HomeScreen(HomeFixtures.feedingRunning, onAction = {}) }
        }

    @Test
    fun feedingSheet() =
        captureThemed("home/feeding_sheet", padding = 0, fontScales = listOf(1f, 2f)) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                FeedingStartContent(null, BreastSide.LEFT, {}, {}, {}, lastBottle = null, onRepeatBottle = {})
            }
        }

    @Test
    fun feedingSheetRepeatBottle() =
        captureThemed("home/feeding_sheet_repeat_bottle", padding = 0, fontScales = listOf(1f, 2f)) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                FeedingStartContent(
                    babyName = null,
                    lastFinishedSide = BreastSide.LEFT,
                    onStart = {},
                    onClose = {},
                    onBottle = {},
                    lastBottle = Bottle(90.0, BottleUnit.ML, MilkType.EXPRESSED),
                    onRepeatBottle = {},
                )
            }
        }

    @Test
    fun whatsNew() =
        captureThemed("home/whats_new", padding = 0, device = TALL_DEVICE) {
            val card = if (Locale.current.language == "de") HomeFixtures.whatsNewCardDe else HomeFixtures.whatsNewCardEn
            HomeScreen(HomeFixtures.whatsNewState, onAction = {}, whatsNew = card)
        }
}

@Composable
private fun WithNavigation(content: @Composable () -> Unit) {
    Scaffold(
        bottomBar = {
            LbNavigationBar(
                items =
                    listOf(
                        LbNavItem(0, stringResource(Res.string.nav_home), LbNavIcons.Home),
                        LbNavItem(1, stringResource(Res.string.nav_feeding), LbNavIcons.Feeding),
                        LbNavItem(2, stringResource(Res.string.nav_symptoms), LbNavIcons.Symptoms),
                        LbNavItem(3, stringResource(Res.string.nav_growth), LbNavIcons.Growth),
                        LbNavItem(4, stringResource(Res.string.nav_settings), LbNavIcons.Settings),
                    ),
                selectedKey = 0,
                onSelect = {},
            )
        },
    ) { insets ->
        Box(Modifier.padding(insets).consumeWindowInsets(insets)) { content() }
    }
}
