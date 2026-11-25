package io.github.smellouk.littlebloom.feature.home

import androidx.compose.ui.text.intl.Locale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.domain.reminder.NoReminderReason
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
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
                    startedAt = LocalDateTime(2026, 11, 25, 11, 45),
                    sinceStart = 2.hours + 10.minutes,
                    left = 12.minutes,
                    right = 8.minutes,
                    total = 20.minutes,
                    finishingSide = BreastSide.LEFT,
                ),
            suggestedSide = BreastSide.RIGHT,
            reminder =
                ReminderStatus(
                    line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 25, 14, 30)),
                    enabled = true,
                ),
            stats =
                TodayStatsUi(
                    feedings = 6,
                    feedingTotal = 1.hours + 52.minutes,
                    wet = 4,
                    dirty = 2,
                    sleep = 9.hours + 20.minutes,
                    weightGrams = 4210,
                ),
            recentObservations =
                listOf(
                    RecentObservationUi("o1", ObservationCategory.NOISY_BREATHING, LocalDateTime(2026, 11, 25, 10, 5)),
                    RecentObservationUi("o2", ObservationCategory.REFLUX_VOMITING, LocalDateTime(2026, 11, 24, 21, 40)),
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

    val permissionProblem =
        typical.copy(
            reminder =
                ReminderStatus(
                    line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 26, 1, 30)),
                    issues = listOf(ReminderIssue.EXACT_ALARMS_DENIED, ReminderIssue.FULL_SCREEN_DENIED),
                    enabled = true,
                    snoozedUntil = LocalDateTime(2026, 11, 25, 14, 40),
                ),
            sleepRunning = 42.minutes,
        )

    val whatsNewState = typical.copy(whatsNewVersions = listOf(100))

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
    fun permissionProblem() =
        captureThemed("home/permission_problem", padding = 0) {
            HomeScreen(HomeFixtures.permissionProblem, onAction = {})
        }

    @Test
    fun whatsNew() =
        captureThemed("home/whats_new", padding = 0, device = TALL_DEVICE) {
            val card = if (Locale.current.language == "de") HomeFixtures.whatsNewCardDe else HomeFixtures.whatsNewCardEn
            HomeScreen(HomeFixtures.whatsNewState, onAction = {}, whatsNew = card)
        }
}
