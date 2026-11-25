package io.github.smellouk.littlebloom.feature.backup

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.junit.Test
import kotlin.time.Duration.Companion.days

private val today = LocalDate(2026, 11, 25)

class BackupScreenshotTest : LbScreenshotTest() {
    @Test
    fun neverBackedUp() =
        captureThemed("backup/never", padding = 0) {
            BackupScreen(BackupUiState(loading = false, lastBackupAt = null), {}, {}, {}, {}, {})
        }

    @Test
    fun restoreWrongPassword() =
        captureThemed("backup/restore_wrong_password", padding = 0) {
            BackupScreen(
                BackupUiState(
                    loading = false,
                    lastBackupAt = LocalDateTime(LocalDate(2026, 11, 18), LocalTime(21, 3)),
                    reminderInterval = 14.days,
                    restoreFileName = "littlebloom-2026-11-18.lbbackup",
                    restoreFileDate = LocalDate(2026, 11, 18),
                    restorePassword = "secret",
                    problem = BackupProblem.WRONG_PASSWORD,
                    undoAvailableSince = LocalDateTime(today, LocalTime(9, 12)),
                ),
                {},
                {},
                {},
                {},
                {},
            )
        }

    @Test
    fun passwordSheet() =
        captureThemed("backup/password_sheet") {
            BackupPasswordContent(
                BackupUiState(
                    loading = false,
                    showPasswordSheet = true,
                    password = "correct horse",
                    passwordConfirm = "correct hors",
                    strength = PasswordStrength.FAIR,
                    passwordProblem = PasswordProblem.MISMATCH,
                ),
                {},
            )
        }

    @Test
    fun restoreConfirm() =
        captureThemed("backup/restore_confirm", fontScales = listOf(1f, 2f)) {
            RestoreConfirmContent(
                timerRunning = false,
                onAction = {},
                fileName = "littlebloom-2026-11-18.lbbackup",
                fileDate = LocalDate(2026, 11, 18),
            )
        }

    @Test
    fun restoreConfirmTimerRunning() =
        captureThemed("backup/restore_confirm_timer", fontScales = listOf(1f, 2f)) {
            RestoreConfirmContent(
                timerRunning = true,
                onAction = {},
                fileName = "littlebloom-2026-11-18.lbbackup",
                fileDate = LocalDate(2026, 11, 18),
            )
        }

    @Test
    fun export() =
        captureThemed("backup/export", padding = 0) {
            ExportScreen(
                ExportUiState(
                    from = LocalDate(2026, 11, 12),
                    to = today,
                    sections = ExportSection.entries.toSet() - ExportSection.DIAPERS,
                    format = ExportFormat.PDF,
                ),
                {},
                {},
                {},
            )
        }

    @Test
    fun exportReady() =
        captureThemed("backup/export_ready", padding = 0, fontScales = listOf(1f, 2f)) {
            ExportScreen(
                ExportUiState(from = LocalDate(2026, 11, 12), to = today, ready = "littlebloom-report.pdf"),
                {},
                {},
                {},
            )
        }

    @Test
    fun exportError() =
        captureThemed("backup/export_error", padding = 0) {
            ExportScreen(
                ExportUiState(
                    from = LocalDate(2026, 11, 30),
                    to = today,
                    sections = emptySet(),
                    problem = ExportProblem.NO_SECTION,
                ),
                {},
                {},
                {},
            )
        }
}
