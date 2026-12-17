package io.github.smellouk.littlebloom.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeBackupService
import io.github.smellouk.littlebloom.core.testing.FakeExportService
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.core.testing.aSecondBaby
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.feature.growth.common.FakeRestoreUndo
import io.github.smellouk.littlebloom.feature.growth.common.FakeTempFiles
import io.github.smellouk.littlebloom.feature.growth.common.ViewModelTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Duration.Companion.days

class BackupViewModelTest : ViewModelTest() {
    private val clock = TestClock()
    private val backup = FakeBackupService()
    private val settings = FakeSettingsRepository()
    private val feedings = FakeFeedingRepository()
    private val sleeps = FakeSleepRepository()
    private val tempFiles = FakeTempFiles()
    private val undo = FakeRestoreUndo()

    private fun viewModel() =
        BackupViewModel(
            backup,
            undo,
            settings,
            FeedingSessionUseCases(feedings, clock, sleeps),
            SleepSessionUseCases(sleeps, clock, FakeFeedingRepository()),
            tempFiles,
            clock,
            TestTimeZoneProvider(),
        )

    @Test
    fun passwordRules_tooShortAndMismatch() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.CreateBackup)
            vm.onAction(BackupAction.SetPassword("short"))
            vm.onAction(BackupAction.SetPasswordConfirm("short"))
            vm.onAction(BackupAction.ConfirmPassword)
            advanceUntilIdle()
            assertThat(vm.state.value.passwordProblem).isEqualTo(PasswordProblem.TOO_SHORT)

            vm.onAction(BackupAction.SetPassword("long enough words"))
            vm.onAction(BackupAction.SetPasswordConfirm("long enough word"))
            vm.onAction(BackupAction.ConfirmPassword)
            advanceUntilIdle()
            assertThat(vm.state.value.passwordProblem).isEqualTo(PasswordProblem.MISMATCH)
            assertThat(backup.backupCount).isEqualTo(0)
        }

    @Test
    fun strength_isAHintFromLengthAndVariety() {
        assertThat(strengthOf("")).isNull()
        assertThat(strengthOf("abcdefgh")).isEqualTo(PasswordStrength.WEAK)
        assertThat(strengthOf("Abcdef1!")).isEqualTo(PasswordStrength.FAIR)
        assertThat(strengthOf("abcdefghijkl")).isEqualTo(PasswordStrength.FAIR)
        assertThat(strengthOf("Abcdefghij1!")).isEqualTo(PasswordStrength.STRONG)
        assertThat(strengthOf("correct horse battery")).isEqualTo(PasswordStrength.STRONG)
    }

    @Test
    fun createBackup_asksToSave_andRecordsLastBackupOnlyAfterSaving() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.events.test {
                vm.onAction(BackupAction.CreateBackup)
                vm.onAction(BackupAction.SetPassword("correct horse battery"))
                vm.onAction(BackupAction.SetPasswordConfirm("correct horse battery"))
                vm.onAction(BackupAction.ConfirmPassword)
                assertThat(
                    awaitItem(),
                ).isEqualTo(BackupEvent.SaveBackup("cache/littlebloom.lbbackup", "littlebloom.lbbackup"))
            }
            assertThat(vm.state.value.password).isEmpty()
            assertThat(settings.settings.value.lastBackupAt).isNull()

            vm.onAction(BackupAction.BackupSaved("littlebloom.lbbackup"))
            advanceUntilIdle()
            assertThat(settings.settings.value.lastBackupAt).isEqualTo(FixtureNow)
            assertThat(vm.state.value.outcome).isEqualTo(BackupOutcome.Saved("littlebloom.lbbackup"))
            assertThat(tempFiles.deleted).containsExactly("cache/littlebloom.lbbackup")
        }

    @Test
    fun cancelledSave_doesNotCountAsBackup() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.BackupSaved(null))
            advanceUntilIdle()
            assertThat(settings.settings.value.lastBackupAt).isNull()
            assertThat(vm.state.value.outcome).isNull()
        }

    @Test
    fun backupFailure_showsProblem() =
        runTest(dispatcher) {
            backup.backupResult = BackupResult.Failure(BackupError.IO_ERROR)
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.SetPassword("correct horse battery"))
            vm.onAction(BackupAction.SetPasswordConfirm("correct horse battery"))
            vm.onAction(BackupAction.ConfirmPassword)
            advanceUntilIdle()
            assertThat(vm.state.value.problem).isEqualTo(BackupProblem.BACKUP_FAILED)
        }

    @Test
    fun restore_wrongPassword_keepsFileForRetry_thenSucceeds() =
        runTest(dispatcher) {
            backup.expectedPassword = "right password"
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.RestoreFilePicked("cache/import/b.lbbackup", "b.lbbackup"))
            vm.onAction(BackupAction.SetRestorePassword("wrong password"))
            vm.onAction(BackupAction.RequestRestore)
            advanceUntilIdle()
            assertThat(vm.state.value.showRestoreConfirm).isTrue()
            vm.onAction(BackupAction.ConfirmRestore)
            advanceUntilIdle()
            assertThat(vm.state.value.problem).isEqualTo(BackupProblem.WRONG_PASSWORD)
            assertThat(tempFiles.deleted).isEmpty()

            vm.onAction(BackupAction.SetRestorePassword("right password"))
            vm.onAction(BackupAction.RequestRestore)
            vm.onAction(BackupAction.ConfirmRestore)
            advanceUntilIdle()
            assertThat(vm.state.value.outcome).isEqualTo(BackupOutcome.Restored)
            assertThat(tempFiles.deleted).containsExactly("cache/import/b.lbbackup")
            assertThat(backup.restoredPaths).containsExactly("cache/import/b.lbbackup", "cache/import/b.lbbackup")
        }

    @Test
    fun restoreErrors_mapToSpecificProblems() {
        assertThat(BackupError.WRONG_PASSWORD.toProblem()).isEqualTo(BackupProblem.WRONG_PASSWORD)
        assertThat(BackupError.CORRUPT_FILE.toProblem()).isEqualTo(BackupProblem.CORRUPT_FILE)
        assertThat(BackupError.UNSUPPORTED_VERSION.toProblem()).isEqualTo(BackupProblem.NEWER_VERSION)
        assertThat(BackupError.IO_ERROR.toProblem()).isEqualTo(BackupProblem.RESTORE_FAILED)
        assertThat(BackupError.TIMER_RUNNING.toProblem()).isEqualTo(BackupProblem.CHANGED_DURING_RESTORE)
        assertThat(BackupError.DATA_CHANGED.toProblem()).isEqualTo(BackupProblem.CHANGED_DURING_RESTORE)
    }

    @Test
    fun undo_abortedBecauseTimerStartedMeanwhile_explainsNothingWasReplaced() =
        runTest(dispatcher) {
            undo.snapshotAt = FixtureNow
            undo.result = RestoreResult.Failure(BackupError.TIMER_RUNNING)
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.ConfirmUndoRestore)
            advanceUntilIdle()
            assertThat(vm.state.value.problem).isEqualTo(BackupProblem.CHANGED_DURING_RESTORE)
        }

    @Test
    fun restore_blockedWhileTimerRuns_untilStopped() =
        runTest(dispatcher) {
            feedings.setAll(listOf(aRunningFeeding()))
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.RestoreFilePicked("cache/import/b.lbbackup", "b.lbbackup"))
            vm.onAction(BackupAction.SetRestorePassword("pw"))
            vm.onAction(BackupAction.RequestRestore)
            advanceUntilIdle()
            assertThat(vm.state.value.timerRunning).isTrue()
            vm.onAction(BackupAction.ConfirmRestore)
            advanceUntilIdle()
            assertThat(backup.restoredPaths).isEmpty()

            vm.onAction(BackupAction.StopTimers)
            advanceUntilIdle()
            assertThat(vm.state.value.timerRunning).isFalse()
        }

    @Test
    fun undoRestore_usesRecoverySnapshot() =
        runTest(dispatcher) {
            undo.snapshotAt = FixtureNow
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            assertThat(vm.state.value.undoAvailableSince).isNotNull()
            vm.onAction(BackupAction.RequestUndoRestore)
            vm.onAction(BackupAction.ConfirmUndoRestore)
            advanceUntilIdle()
            assertThat(undo.undoCount).isEqualTo(1)
            assertThat(vm.state.value.outcome).isEqualTo(BackupOutcome.Undone)
            assertThat(vm.state.value.undoAvailableSince).isNull()
        }

    @Test
    fun undoFailure_isReported() =
        runTest(dispatcher) {
            undo.snapshotAt = FixtureNow
            undo.result = RestoreResult.Failure(BackupError.IO_ERROR)
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.ConfirmUndoRestore)
            advanceUntilIdle()
            assertThat(vm.state.value.problem).isEqualTo(BackupProblem.UNDO_FAILED)
        }

    @Test
    fun reminderInterval_isStored() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.SetReminder(null))
            advanceUntilIdle()
            assertThat(settings.settings.value.backupReminderInterval).isNull()
            vm.onAction(BackupAction.SetReminder(14.days))
            advanceUntilIdle()
            assertThat(vm.state.value.reminderInterval).isEqualTo(14.days)
        }
}

class ExportViewModelTest : ViewModelTest() {
    private val export = FakeExportService()
    private val tempFiles = FakeTempFiles()

    private fun viewModel() =
        ExportViewModel(
            export,
            tempFiles,
            TestClock(),
            TestTimeZoneProvider(),
            FakeBabyRepository(aBaby()),
            activeBabyOf(),
        )

    /** Create the report, then ask to save or share it; returns the hand-off event. */
    private suspend fun TestScope.createAndDeliver(
        vm: ExportViewModel,
        share: Boolean,
    ): ExportEvent.Deliver {
        var delivered: ExportEvent.Deliver? = null
        vm.events.test {
            vm.onAction(ExportAction.Create)
            advanceUntilIdle()
            vm.onAction(if (share) ExportAction.Share else ExportAction.Save)
            advanceUntilIdle()
            delivered = awaitItem() as ExportEvent.Deliver
        }
        return delivered!!
    }

    @Test
    fun create_twoBabies_exportsChosenBabyOrAll() =
        runTest(dispatcher) {
            val babies = FakeBabyRepository(listOf(aBaby(), aSecondBaby()))
            val vm =
                ExportViewModel(export, tempFiles, TestClock(), TestTimeZoneProvider(), babies, activeBabyOf(babies))
            advanceUntilIdle()
            assertThat(vm.state.value.babyId).isEqualTo(FixtureBabyId.value)

            vm.onAction(ExportAction.Create)
            advanceUntilIdle()
            vm.onAction(ExportAction.SelectBaby(null))
            vm.onAction(ExportAction.Create)
            advanceUntilIdle()

            assertThat(export.requests.map { it.babyId }).isEqualTo(listOf(FixtureBabyId, null))
        }

    @Test
    fun create_makesReportReady_withoutHandingItOff() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.events.test {
                vm.onAction(ExportAction.Create)
                advanceUntilIdle()
                expectNoEvents()
            }
            assertThat(vm.state.value.ready).isNotNull()
            assertThat(vm.state.value.busy).isFalse()
        }

    @Test
    fun savedExport_isDeletedFromCacheRightAway() =
        runTest(dispatcher) {
            val vm = viewModel()
            val event = createAndDeliver(vm, share = false)
            assertThat(event.share).isFalse()
            assertThat(tempFiles.deleted).isEmpty()
            vm.onAction(ExportAction.Handled(event.fileName))
            assertThat(tempFiles.deleted).containsExactly(event.path)
            assertThat(vm.state.value.ready).isNull()
            assertThat(vm.state.value.done).isEqualTo(event.fileName)
        }

    @Test
    fun cancelledSave_keepsReportForShare_failedSaveDeletesIt() =
        runTest(dispatcher) {
            val vm = viewModel()
            val cancelled = createAndDeliver(vm, share = false)
            vm.onAction(ExportAction.Handled(null))
            assertThat(tempFiles.deleted).isEmpty()
            assertThat(vm.state.value.ready).isEqualTo(cancelled.fileName)

            vm.onAction(ExportAction.Save)
            vm.onAction(ExportAction.HandOffFailed)
            assertThat(tempFiles.deleted).containsExactly(cancelled.path)
            assertThat(vm.state.value.ready).isNull()
            assertThat(vm.state.value.problem).isEqualTo(ExportProblem.FAILED)
        }

    @Test
    fun changingSettings_dropsTheCreatedReport() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.onAction(ExportAction.Create)
            advanceUntilIdle()
            val path = export.requests.size
            assertThat(path).isEqualTo(1)
            vm.onAction(ExportAction.SetFormat(ExportFormat.CSV))
            assertThat(vm.state.value.ready).isNull()
            assertThat(tempFiles.deleted).hasSize(1)
        }

    @Test
    fun sharedExport_isKeptForTheShareTarget_untilTheScreenCloses() =
        runTest(dispatcher) {
            val vm = viewModel()
            val event = createAndDeliver(vm, share = true)
            vm.onAction(ExportAction.Handled(event.fileName))
            assertThat(tempFiles.deleted).isEmpty()

            vm.clearForTest()
            assertThat(tempFiles.deleted).containsExactly(event.path)
        }

    @Test
    fun defaults_lastTwoWeeks_allSections_pdf() {
        val s = viewModel().state.value
        assertThat(s.from).isEqualTo(LocalDate(2026, 1, 2))
        assertThat(s.to).isEqualTo(LocalDate(2026, 1, 15))
        assertThat(s.sections).isEqualTo(ExportSection.entries.toSet())
        assertThat(s.format).isEqualTo(ExportFormat.PDF)
    }

    @Test
    fun create_validatesSectionsAndRange() =
        runTest(dispatcher) {
            val vm = viewModel()
            ExportSection.entries.forEach { vm.onAction(ExportAction.ToggleSection(it)) }
            vm.onAction(ExportAction.Create)
            assertThat(vm.state.value.problem).isEqualTo(ExportProblem.NO_SECTION)

            vm.onAction(ExportAction.ToggleSection(ExportSection.SLEEP))
            vm.onAction(ExportAction.SetFrom(LocalDate(2026, 2, 1)))
            vm.onAction(ExportAction.Create)
            assertThat(vm.state.value.problem).isEqualTo(ExportProblem.RANGE_INVALID)
            assertThat(export.requests).isEmpty()
        }

    @Test
    fun create_usesChosenFormat_andShareDelivers() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.onAction(ExportAction.SetFormat(ExportFormat.CSV))
            val event = createAndDeliver(vm, share = true)
            assertThat(event.share).isTrue()
            assertThat(event.format).isEqualTo(ExportFormat.CSV)
            assertThat(export.requests.single().format).isEqualTo(ExportFormat.CSV)
            vm.onAction(ExportAction.Handled("littlebloom-export.csv"))
            assertThat(vm.state.value.done).isEqualTo("littlebloom-export.csv")
            assertThat(vm.state.value.busy).isFalse()
        }

    @Test
    fun exportFailure_showsProblem() =
        runTest(dispatcher) {
            export.result = BackupResult.Failure(BackupError.IO_ERROR)
            val vm = viewModel()
            vm.onAction(ExportAction.Create)
            advanceUntilIdle()
            assertThat(vm.state.value.problem).isEqualTo(ExportProblem.FAILED)
            assertThat(vm.state.value.busy).isFalse()
            assertThat(vm.state.value.ready).isNull()
        }

    @Test
    fun backupDateFromName_readsTheDateOfAppBackups() {
        assertThat(backupDateFromName("littlebloom-2026-11-18.lbbackup")).isEqualTo(LocalDate(2026, 11, 18))
        assertThat(backupDateFromName("littlebloom-2026-11-18 (1).lbbackup")).isEqualTo(LocalDate(2026, 11, 18))
        assertThat(backupDateFromName("my-backup.lbbackup")).isNull()
        assertThat(backupDateFromName("littlebloom-2026-13-40.lbbackup")).isNull()
    }
}

/** Runs [ViewModel.onCleared] the way the framework does when the screen leaves the back stack. */
internal fun ViewModel.clearForTest() {
    val store = ViewModelStore()
    store.put("vm", this)
    store.clear()
}
