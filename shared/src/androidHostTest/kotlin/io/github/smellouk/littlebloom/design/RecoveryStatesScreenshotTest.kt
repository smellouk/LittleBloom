package io.github.smellouk.littlebloom.design

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.feature.backup.BackupBusy
import io.github.smellouk.littlebloom.feature.backup.BackupProblem
import io.github.smellouk.littlebloom.feature.backup.BackupScreen
import io.github.smellouk.littlebloom.feature.backup.BackupUiState
import io.github.smellouk.littlebloom.feature.backup.ExportProblem
import io.github.smellouk.littlebloom.feature.backup.ExportScreen
import io.github.smellouk.littlebloom.feature.backup.ExportUiState
import io.github.smellouk.littlebloom.feature.feeding.FeedingHistoryScreen
import io.github.smellouk.littlebloom.feature.feeding.FeedingHistoryUiState
import io.github.smellouk.littlebloom.feature.learn.LearnScreen
import io.github.smellouk.littlebloom.feature.learn.LearnUiState
import io.github.smellouk.littlebloom.feature.settings.BabyProfileScreen
import io.github.smellouk.littlebloom.feature.settings.BabyProfileUiState
import io.github.smellouk.littlebloom.feature.symptoms.ObservationDetailScreen
import io.github.smellouk.littlebloom.feature.symptoms.ObservationDetailUiState
import io.github.smellouk.littlebloom.feature.symptoms.SymptomsFixtures
import io.github.smellouk.littlebloom.feature.symptoms.SymptomsListScreen
import io.github.smellouk.littlebloom.feature.symptoms.SymptomsListUiState
import kotlinx.datetime.LocalDate
import org.junit.Test

/** Recovery and in-progress states use the same visual system as the happy paths. */
class RecoveryStatesScreenshotTest : LbScreenshotTest() {
    @Test
    fun backupProblems() {
        BackupProblem.entries.forEach { problem ->
            captureThemed("recovery/backup_${problem.name.lowercase()}", padding = 0) {
                BackupScreen(BackupUiState(loading = false, problem = problem), {}, {}, {}, {}, {})
            }
        }
    }

    @Test
    fun backupBusy() {
        BackupBusy.entries.forEach { busy ->
            captureThemed("recovery/backup_${busy.name.lowercase()}", padding = 0) {
                BackupScreen(BackupUiState(loading = false, busy = busy), {}, {}, {}, {}, {})
            }
        }
    }

    @Test
    fun exportProblems() {
        ExportProblem.entries.forEach { problem ->
            captureThemed("recovery/export_${problem.name.lowercase()}", padding = 0) {
                ExportScreen(ExportUiState(problem = problem), {}, {}, {})
            }
        }
    }

    @Test
    fun exportBusy() =
        captureThemed("recovery/export_busy", padding = 0) {
            ExportScreen(ExportUiState(busy = true), {}, {}, {})
        }

    @Test
    fun learnLoading() =
        captureThemed("recovery/learn_loading", padding = 0) {
            LearnScreen(LearnUiState(), {}, {}, {})
        }

    @Test
    fun learnFailed() =
        captureThemed("recovery/learn_failed", padding = 0) {
            LearnScreen(LearnUiState(failed = true), {}, {}, {})
        }

    @Test
    fun journalLoading() =
        captureThemed("recovery/journal_loading", padding = 0) {
            SymptomsListScreen(SymptomsListUiState(), {}, {}, {}, {}, {})
        }

    @Test
    fun journalFilterEmpty() =
        captureThemed("recovery/journal_filter_empty", padding = 0) {
            SymptomsListScreen(
                SymptomsListUiState(loading = false, hasAny = true, filter = ObservationCategory.OTHER),
                {},
                {},
                {},
                {},
                {},
            )
        }

    @Test
    fun observationMissing() =
        captureThemed("recovery/observation_missing", padding = 0) {
            ObservationDetailScreen(ObservationDetailUiState(loading = false), {}, {}, {}, {})
        }

    @Test
    fun observationMediaFailed() =
        captureThemed("recovery/observation_media_failed", padding = 0) {
            ObservationDetailScreen(SymptomsFixtures.detail.copy(mediaFailed = true), {}, {}, {}, {})
        }

    @Test
    fun feedingHistoryLoading() =
        captureThemed("recovery/feeding_loading", padding = 0) {
            FeedingHistoryScreen(FeedingHistoryUiState(today = LocalDate(2026, 11, 28)), {})
        }

    @Test
    fun profileLoading() =
        captureThemed("recovery/profile_loading", padding = 0) {
            BabyProfileScreen(BabyProfileUiState(today = LocalDate(2026, 11, 28)), {}, {}, {})
        }
}
