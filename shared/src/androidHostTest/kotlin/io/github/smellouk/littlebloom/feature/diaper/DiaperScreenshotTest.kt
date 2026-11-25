package io.github.smellouk.littlebloom.feature.diaper

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.DiaperKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Test

object DiaperFixtures {
    val today = LocalDate(2026, 11, 25)

    val sheet = DiaperLogUiState(time = LocalTime(14, 2))

    val sheetExpanded =
        DiaperLogUiState(
            time = LocalTime(13, 47),
            isNow = false,
            shortcutMinutes = 15,
            note = "Leaked a bit",
            expanded = true,
        )

    val history =
        DiaperHistoryUiState(
            today = today,
            loading = false,
            days =
                listOf(
                    DiaperDayUi(
                        today,
                        3,
                        2,
                        listOf(
                            DiaperRowUi("1", LocalTime(14, 2), DiaperKind.WET, null),
                            DiaperRowUi("2", LocalTime(11, 30), DiaperKind.BOTH, "Leaked a bit"),
                            DiaperRowUi("3", LocalTime(8, 15), DiaperKind.DIRTY, null),
                        ),
                    ),
                    DiaperDayUi(
                        LocalDate(2026, 11, 24),
                        1,
                        0,
                        listOf(DiaperRowUi("4", LocalTime(22, 40), DiaperKind.WET, null)),
                    ),
                ),
        )

    val edit =
        DiaperEditUiState(
            isNew = false,
            today = today,
            date = today,
            time = LocalTime(11, 30),
            kind = DiaperKind.BOTH,
            note = "Leaked",
        )
}

/** The sheet's surface, as the modal bottom sheet draws it. */
@Composable
private fun SheetFrame(content: @Composable () -> Unit) {
    Box {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.extraLarge,
        ) { content() }
    }
}

class DiaperScreenshotTest : LbScreenshotTest() {
    @Test
    fun sheet() =
        captureThemed("diaper/sheet", padding = 0, fontScales = listOf(1f, 2f)) {
            SheetFrame { DiaperLogContent(DiaperFixtures.sheet, onAction = {}, onClose = {}) }
        }

    @Test
    fun sheetExpanded() =
        captureThemed("diaper/sheet_expanded", padding = 0) {
            SheetFrame { DiaperLogContent(DiaperFixtures.sheetExpanded, onAction = {}, onClose = {}) }
        }

    @Test
    fun history() =
        captureThemed("diaper/history", padding = 0) {
            DiaperHistoryScreen(DiaperFixtures.history, onAction = {})
        }

    @Test
    fun edit() =
        captureThemed("diaper/edit", padding = 0) {
            DiaperEditScreen(DiaperFixtures.edit, onAction = {})
        }
}
