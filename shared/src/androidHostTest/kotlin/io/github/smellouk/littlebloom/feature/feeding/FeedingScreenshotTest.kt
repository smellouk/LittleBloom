package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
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

    val historyEmpty = FeedingHistoryUiState(today = today, loading = false)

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
