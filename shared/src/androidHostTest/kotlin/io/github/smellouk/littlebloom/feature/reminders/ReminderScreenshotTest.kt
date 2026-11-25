package io.github.smellouk.littlebloom.feature.reminders

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

object ReminderFixtures {
    val today = LocalDate(2026, 11, 25)

    private val pauseEnds =
        mapOf(
            PausePreset.ONE_HOUR to LocalDateTime(2026, 11, 25, 13, 12),
            PausePreset.UNTIL_SIX to LocalDateTime(2026, 11, 26, 6, 0),
            PausePreset.UNTIL_TOMORROW to LocalDateTime(2026, 11, 26, 0, 0),
        )

    val notSetUp =
        ReminderSettingsUiState(
            today = today,
            loading = false,
            status = ReminderStatus(ReminderLine.NotSetUp),
            notificationsGranted = false,
        )

    val interval =
        ReminderSettingsUiState(
            today = today,
            loading = false,
            enabled = true,
            mode = ReminderMode.INTERVAL,
            intervalHours = "2",
            intervalMinutes = "30",
            interval = 2.hours + 30.minutes,
            anchor = IntervalAnchor.START,
            pauseEnds = pauseEnds,
            status =
                ReminderStatus(
                    line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 25, 14, 30)),
                    issues = listOf(ReminderIssue.EXACT_ALARMS_DENIED),
                    enabled = true,
                    snoozedUntil = LocalDateTime(2026, 11, 25, 12, 40),
                ),
        )

    val fixed =
        ReminderSettingsUiState(
            today = today,
            loading = false,
            enabled = true,
            mode = ReminderMode.FIXED,
            fixedTimes = listOf(LocalTime(6, 0), LocalTime(10, 0), LocalTime(14, 0), LocalTime(18, 0)),
            pauseEnds = pauseEnds,
            status = ReminderStatus(line = ReminderLine.Scheduled(LocalDateTime(2026, 11, 25, 14, 0)), enabled = true),
        )

    val paused =
        interval.copy(
            pausedUntil = LocalDateTime(2026, 11, 26, 6, 0),
            status = ReminderStatus(line = ReminderLine.Paused(LocalDateTime(2026, 11, 26, 6, 0)), enabled = true),
        )

    val alarm =
        ReminderAlarmUiState(
            open = true,
            now = LocalTime(3, 12),
            suggestedSide = BreastSide.RIGHT,
            lastFeedingAgo = 2.hours + 30.minutes,
            lastFeedingSide = BreastSide.LEFT,
        )

    val alarmNoSuggestion = ReminderAlarmUiState(open = true, now = LocalTime(3, 12))
}

class ReminderScreenshotTest : LbScreenshotTest() {
    @Test
    fun notSetUp() =
        captureThemed("reminders/settings_not_set_up", padding = 0) {
            ReminderSettingsScreen(ReminderFixtures.notSetUp, onAction = {})
        }

    @Test
    fun interval() =
        captureThemed("reminders/settings_interval", padding = 0, device = "w411dp-h1300dp-xxhdpi") {
            ReminderSettingsScreen(ReminderFixtures.interval, onAction = {})
        }

    @Test
    fun fixed() =
        captureThemed("reminders/settings_fixed", padding = 0) {
            ReminderSettingsScreen(ReminderFixtures.fixed, onAction = {})
        }

    @Test
    fun paused() =
        captureThemed("reminders/settings_paused", padding = 0) {
            ReminderSettingsScreen(ReminderFixtures.paused, onAction = {})
        }

    @Test
    fun alarm() =
        captureThemed("reminders/alarm", padding = 0, fontScales = listOf(1f, 2f)) {
            ReminderAlarmScreen(ReminderFixtures.alarm, onAction = {})
        }

    @Test
    fun alarmNoSuggestion() =
        captureThemed("reminders/alarm_no_suggestion", padding = 0) {
            ReminderAlarmScreen(ReminderFixtures.alarmNoSuggestion, onAction = {})
        }
}
