package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingOverview
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingOverviewDay
import io.github.smellouk.littlebloom.core.domain.feeding.MilkTotal
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Fixture states for the Feeding tab, history and edit (SCREENS.md §3, §4). */
object FeedingFixtures {
    val today = LocalDate(2026, 11, 25)

    private val runningUi =
        RunningFeedingUi(
            id = "r",
            startedAt = LocalTime(21, 14),
            total = 12.minutes + 47.seconds,
            left = 9.minutes + 2.seconds,
            right = 3.minutes + 45.seconds,
            side = BreastSide.LEFT,
            paused = false,
            longRunning = false,
        )

    val running = FeedingUiState(today = today, running = runningUi)

    val paused =
        FeedingUiState(
            today = today,
            running = runningUi.copy(paused = true, longRunning = true),
            note = "Sleepy, short breaks",
        )

    val idle =
        FeedingUiState(
            today = today,
            suggestedSide = BreastSide.RIGHT,
            summary = TodayFeedingSummary(6, 1.hours + 52.minutes, 18.minutes, LocalTime(11, 45)),
            reminder =
                ReminderStatus(
                    line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 25, 14, 30)),
                    issues = listOf(ReminderIssue.NOTIFICATIONS_DISABLED),
                    enabled = true,
                ),
        )

    val history =
        FeedingHistoryUiState(
            today = today,
            filter = FeedingHistoryFilter.WEEK,
            from = LocalDate(2026, 11, 19),
            to = today,
            days =
                listOf(
                    FeedingHistoryDayUi(
                        today,
                        3,
                        52.minutes,
                        listOf(
                            FeedingHistoryEntryUi(
                                "1",
                                LocalTime(11, 45),
                                12.minutes,
                                8.minutes,
                                20.minutes,
                                2.hours + 40.minutes,
                                false,
                            ),
                            FeedingHistoryEntryUi(
                                "2",
                                LocalTime(9, 5),
                                0.minutes,
                                15.minutes,
                                15.minutes,
                                3.hours + 10.minutes,
                                false,
                            ),
                            FeedingHistoryEntryUi(
                                "3",
                                LocalTime(5, 55),
                                17.minutes,
                                0.minutes,
                                17.minutes,
                                null,
                                false,
                            ),
                        ),
                    ),
                    FeedingHistoryDayUi(
                        LocalDate(2026, 11, 24),
                        2,
                        38.minutes,
                        listOf(
                            FeedingHistoryEntryUi(
                                "4",
                                LocalTime(22, 10),
                                10.minutes,
                                10.minutes,
                                20.minutes,
                                3.hours,
                                false,
                            ),
                            FeedingHistoryEntryUi(
                                "5",
                                LocalTime(19, 10),
                                18.minutes,
                                0.minutes,
                                18.minutes,
                                null,
                                false,
                            ),
                        ),
                    ),
                ),
            count = 5,
            total = 1.hours + 30.minutes,
            average = 18.minutes,
            lastAt = LocalDateTime(2026, 11, 25, 11, 45),
            suggestedSide = BreastSide.RIGHT,
            loading = false,
        )

    val idleWithBottle =
        idle.copy(
            summary = TodayFeedingSummary(6, 1.hours + 12.minutes, 18.minutes, LocalTime(11, 45), bottleMl = 180.0),
            lastBottle = Bottle(90.0, BottleUnit.ML, MilkType.FORMULA),
        )

    val overview =
        FeedingOverviewUiState(
            today = today,
            overview =
                FeedingOverview(
                    days =
                        listOf(
                            FeedingOverviewDay(LocalDate(2026, 11, 19), 8, 2.hours + 20.minutes),
                            FeedingOverviewDay(LocalDate(2026, 11, 20), 7, 2.hours + 5.minutes, 1, 60.0),
                            FeedingOverviewDay(LocalDate(2026, 11, 21), 5, 1.hours + 30.minutes, 3, 240.0),
                            FeedingOverviewDay(LocalDate(2026, 11, 22)),
                            FeedingOverviewDay(LocalDate(2026, 11, 23), 0, 0.minutes, 6, 520.0),
                            FeedingOverviewDay(LocalDate(2026, 11, 24), 6, 1.hours + 52.minutes, 2, 170.0),
                            FeedingOverviewDay(today, 3, 52.minutes, 1, 90.0),
                        ),
                    milk =
                        listOf(
                            MilkTotal(MilkType.FORMULA, 8, 690.0),
                            MilkTotal(MilkType.EXPRESSED, 4, 330.0),
                            MilkTotal(null, 1, 60.0),
                        ),
                    typicalGap = 2.hours + 50.minutes,
                    longestGap = 5.hours + 10.minutes,
                    daytimeCount = 30,
                    nighttimeCount = 12,
                    previousCount = 44,
                ),
        )

    val overviewEmpty =
        FeedingOverviewUiState(
            today = today,
            overview = FeedingOverview.compute(today, TimeZone.UTC, today.atStartOfDayIn(TimeZone.UTC), emptyList()),
        )

    val historyEmpty = FeedingHistoryUiState(today = today, loading = false)

    val historyBottlesOnly =
        FeedingHistoryUiState(
            today = today,
            days =
                listOf(
                    FeedingHistoryDayUi(
                        today,
                        1,
                        0.minutes,
                        listOf(
                            FeedingHistoryEntryUi(
                                "b",
                                LocalTime(9, 5),
                                0.minutes,
                                0.minutes,
                                0.minutes,
                                null,
                                false,
                                bottle = Bottle(90.0, BottleUnit.ML, MilkType.FORMULA),
                            ),
                        ),
                    ),
                ),
            count = 1,
            lastAt = LocalDateTime(2026, 11, 25, 9, 5),
            bottleMl = 90.0,
            loading = false,
        )

    val edit =
        FeedingEditUiState(
            isNew = false,
            today = today,
            date = today,
            time = LocalTime(9, 5),
            leftMinutes = "12",
            rightMinutes = "8",
            finishingSide = BreastSide.RIGHT,
            finishingSideChosen = true,
            note = "Very sleepy",
        )

    val addWithError =
        FeedingEditUiState(
            isNew = true,
            today = today,
            date = today,
            time = LocalTime(23, 50),
            leftMinutes = "20",
            errors = setOf(FeedingEditError.FUTURE),
        )
}

private const val OVERVIEW_DEVICE = "w411dp-h1700dp-xxhdpi"

class FeedingScreenshotTest : LbScreenshotTest() {
    @Test
    fun bottleEntry() =
        captureThemed("feeding/bottle_entry", padding = 0, fontScales = listOf(1f, 2f)) {
            FeedingEditScreen(
                FeedingFixtures.edit.copy(isNew = true, isBottle = true, amount = "90", note = ""),
                onAction = {},
            )
        }

    @Test
    fun timerRunning() =
        captureThemed("feeding/timer_running", padding = 0, fontScales = listOf(1f, 2f)) {
            FeedingScreen(FeedingFixtures.running, onAction = {})
        }

    @Test
    fun timerPausedLongRunning() =
        captureThemed("feeding/timer_paused", padding = 0) {
            FeedingScreen(FeedingFixtures.paused, onAction = {})
        }

    @Test
    fun idle() =
        captureThemed("feeding/idle", padding = 0) {
            FeedingScreen(FeedingFixtures.idle, onAction = {})
        }

    @Test
    fun idle_everyCollection_headerIsReadable() =
        VisualDesign.entries.filter { it != VisualDesign.OTTER_TIDE }.forEach { design ->
            captureThemed(
                "feeding/idle_${design.name.lowercase()}",
                padding = 0,
                fontScales = listOf(1f),
                locales = listOf(LbScreenshotLocale.EN),
                visualDesign = design,
            ) {
                FeedingScreen(FeedingFixtures.idle, onAction = {})
            }
        }

    @Test
    fun idleRepeatBottle() =
        captureThemed("feeding/idle_repeat_bottle", padding = 0, fontScales = listOf(1f, 2f)) {
            FeedingScreen(FeedingFixtures.idleWithBottle, onAction = {})
        }

    @Test
    fun overview() =
        captureThemed("feeding/overview", padding = 0, fontScales = listOf(1f, 2f), device = OVERVIEW_DEVICE) {
            FeedingOverviewScreen(FeedingFixtures.overview, onAction = {})
        }

    @Test
    fun overviewEmpty() =
        captureThemed("feeding/overview_empty", padding = 0) {
            FeedingOverviewScreen(FeedingFixtures.overviewEmpty, onAction = {})
        }

    @Test
    fun historyMixedSummary() =
        captureThemed("feeding/history_mixed", padding = 0) {
            FeedingHistoryScreen(FeedingFixtures.history.copy(count = 7, bottleMl = 180.0), onAction = {})
        }

    @Test
    fun historyBottlesOnlySummary() =
        captureThemed("feeding/history_bottles_only", padding = 0) {
            FeedingHistoryScreen(FeedingFixtures.historyBottlesOnly, onAction = {})
        }

    @Test
    fun history() =
        captureThemed("feeding/history", padding = 0) {
            FeedingHistoryScreen(FeedingFixtures.history, onAction = {})
        }

    @Test
    fun historyEmpty() =
        captureThemed("feeding/history_empty", padding = 0) {
            FeedingHistoryScreen(FeedingFixtures.historyEmpty, onAction = {})
        }

    @Test
    fun edit() =
        captureThemed("feeding/edit", padding = 0) {
            FeedingEditScreen(FeedingFixtures.edit, onAction = {})
        }

    @Test
    fun addWithError() =
        captureThemed("feeding/add_error", padding = 0) {
            FeedingEditScreen(FeedingFixtures.addWithError, onAction = {})
        }
}
