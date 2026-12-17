package io.github.smellouk.littlebloom.feature.growth

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.sleep.SleepDayTotal
import io.github.smellouk.littlebloom.feature.sleep.SleepEditScreen
import io.github.smellouk.littlebloom.feature.sleep.SleepEditUiState
import io.github.smellouk.littlebloom.feature.sleep.SleepHistoryDay
import io.github.smellouk.littlebloom.feature.sleep.SleepHistoryScreen
import io.github.smellouk.littlebloom.feature.sleep.SleepHistoryUiState
import io.github.smellouk.littlebloom.feature.sleep.SleepRow
import io.github.smellouk.littlebloom.feature.sleep.SleepUiState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private val today = LocalDate(2026, 11, 25)

internal object GrowthFixtures {
    private val nav = GrowthNavigation({}, {}, {}, {}, {}, {})

    val growthEmpty = GrowthUiState(loading = false)

    val growthTypical =
        GrowthUiState(
            loading = false,
            metric = GrowthMetric.WEIGHT,
            points =
                listOf(
                    GrowthPoint(LocalDate(2026, 10, 20), 3_450, isBirth = true),
                    GrowthPoint(LocalDate(2026, 11, 2), 3_620),
                    GrowthPoint(LocalDate(2026, 11, 9), 3_880),
                    GrowthPoint(LocalDate(2026, 11, 16), 4_050),
                    GrowthPoint(LocalDate(2026, 11, 23), 4_210),
                ),
            rows =
                listOf(
                    MeasurementRow(
                        RecordId("4"),
                        LocalDate(2026, 11, 23),
                        4_210,
                        540,
                        370,
                        WeightChange(160, LocalDate(2026, 11, 16)),
                    ),
                    MeasurementRow(
                        RecordId("3"),
                        LocalDate(2026, 11, 16),
                        4_050,
                        null,
                        null,
                        WeightChange(170, LocalDate(2026, 11, 9)),
                    ),
                    MeasurementRow(
                        RecordId("2"),
                        LocalDate(2026, 11, 9),
                        3_880,
                        525,
                        362,
                        WeightChange(260, LocalDate(2026, 11, 2)),
                    ),
                    MeasurementRow(RecordId("1"), LocalDate(2026, 11, 2), 3_620, null, null, null),
                ),
        )

    private val week =
        (6 downTo 0).map { back ->
            SleepDayTotal(
                today.minus(back, DateTimeUnit.DAY),
                listOf(14, 15, 13, 16, 12, 15, 9)[6 - back].hours + 20.minutes,
            )
        }

    val sleepRunning =
        SleepUiState(
            loading = false,
            today = today,
            runningSince = LocalDateTime(today, LocalTime(14, 10)),
            runningElapsed = 42.minutes + 10.minutes / 60,
            week = week,
            selectedDay = today,
            sessions =
                listOf(
                    SleepRow(RecordId("r"), LocalDateTime(today, LocalTime(14, 10)), null, 42.minutes, null),
                    SleepRow(
                        RecordId("a"),
                        LocalDateTime(today, LocalTime(11, 0)),
                        LocalDateTime(today, LocalTime(12, 15)),
                        75.minutes,
                        "In the pram",
                    ),
                ),
        )

    val sleepIdle =
        sleepRunning.copy(
            runningSince = null,
            sessions = emptyList(),
            selectedDay = today.minus(1, DateTimeUnit.DAY),
        )

    fun tab(
        tab: GrowthTab,
        growth: GrowthUiState = growthTypical,
        sleep: SleepUiState = sleepRunning,
    ) = Triple(tab, growth, sleep)

    val navigation = nav
}

class GrowthScreenshotTest : LbScreenshotTest() {
    @Test
    fun growthEmpty() =
        captureThemed("growth/growth_empty", padding = 0) {
            GrowthTabScreen(GrowthTab.GROWTH, {
            }, GrowthFixtures.growthEmpty, {}, GrowthFixtures.sleepRunning, {}, GrowthFixtures.navigation)
        }

    @Test
    fun growthTypical() =
        captureThemed("growth/growth_typical", padding = 0, fontScales = listOf(1f, 2f)) {
            GrowthTabScreen(GrowthTab.GROWTH, {
            }, GrowthFixtures.growthTypical, {}, GrowthFixtures.sleepRunning, {}, GrowthFixtures.navigation)
        }

    @Test
    fun sleepRunning() =
        captureThemed("sleep/sleep_running", padding = 0, fontScales = listOf(1f, 2f)) {
            GrowthTabScreen(GrowthTab.SLEEP, {
            }, GrowthFixtures.growthTypical, {}, GrowthFixtures.sleepRunning, {}, GrowthFixtures.navigation)
        }

    @Test
    fun sleepPaused() =
        captureThemed("sleep/sleep_paused", padding = 0) {
            GrowthTabScreen(
                GrowthTab.SLEEP,
                {
                },
                GrowthFixtures.growthTypical,
                {},
                GrowthFixtures.sleepRunning.copy(
                    paused = true,
                ),
                {},
                GrowthFixtures.navigation,
            )
        }

    @Test
    fun sleepIdle() =
        captureThemed("sleep/sleep_idle", padding = 0) {
            GrowthTabScreen(GrowthTab.SLEEP, {
            }, GrowthFixtures.growthTypical, {}, GrowthFixtures.sleepIdle, {}, GrowthFixtures.navigation)
        }

    @Test
    fun measurementFormErrors() =
        captureThemed("growth/measurement_form_errors", padding = 0) {
            MeasurementEditScreen(
                MeasurementEditUiState(
                    isNew = true,
                    loading = false,
                    date = today,
                    weight = "4210",
                    length = "54,5",
                    head = "abc",
                    fieldErrors =
                        mapOf(
                            MeasurementField.WEIGHT to MeasurementError.OUT_OF_RANGE,
                            MeasurementField.HEAD to MeasurementError.NOT_A_NUMBER,
                        ),
                ),
                {},
                {},
                {},
            )
        }

    @Test
    fun measurementFormEdit() =
        captureThemed("growth/measurement_form_edit", padding = 0) {
            MeasurementEditScreen(
                MeasurementEditUiState(
                    isNew = false,
                    loading = false,
                    date = today,
                    weight = "4,21",
                    length = "54",
                    head = "37",
                ),
                {},
                {},
                {},
            )
        }

    @Test
    fun sleepEditError() =
        captureThemed("sleep/edit_error", padding = 0) {
            SleepEditScreen(
                SleepEditUiState(
                    isNew = true,
                    loading = false,
                    startDate = today,
                    startTime = LocalTime(14, 10),
                    endDate = today,
                    endTime = LocalTime(13, 0),
                    errors = setOf(ValidationError.END_NOT_AFTER_START),
                ),
                {},
                {},
                {},
            )
        }

    @Test
    fun sleepHistory() =
        captureThemed("sleep/history", padding = 0) {
            SleepHistoryScreen(
                SleepHistoryUiState(
                    loading = false,
                    today = today,
                    days =
                        listOf(
                            SleepHistoryDay(today, 9.hours + 20.minutes, GrowthFixtures.sleepRunning.sessions),
                            SleepHistoryDay(
                                today.minus(1, DateTimeUnit.DAY),
                                15.hours,
                                listOf(
                                    SleepRow(
                                        RecordId("n"),
                                        LocalDateTime(today.minus(1, DateTimeUnit.DAY), LocalTime(23, 10)),
                                        LocalDateTime(today, LocalTime(2, 0)),
                                        170.minutes,
                                        null,
                                    ),
                                ),
                            ),
                        ),
                ),
                {},
                {},
                {},
            )
        }
}
