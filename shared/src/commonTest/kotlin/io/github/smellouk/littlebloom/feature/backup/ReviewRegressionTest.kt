package io.github.smellouk.littlebloom.feature.backup

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.ObserveWeeklyOverview
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeAttachmentStore
import io.github.smellouk.littlebloom.core.testing.FakeBackupService
import io.github.smellouk.littlebloom.core.testing.FakeDiaperRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FakeObservationRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.feature.growth.common.FakeRestoreUndo
import io.github.smellouk.littlebloom.feature.growth.common.FakeTempFiles
import io.github.smellouk.littlebloom.feature.growth.common.ViewModelTest
import io.github.smellouk.littlebloom.feature.sleep.SleepAction
import io.github.smellouk.littlebloom.feature.sleep.SleepViewModel
import io.github.smellouk.littlebloom.feature.symptoms.ObservationEditAction
import io.github.smellouk.littlebloom.feature.symptoms.ObservationEditViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/** Regressions for the Codex review findings. */
class ReviewRegressionTest : ViewModelTest() {
    private val clock = TestClock()

    @Test
    fun undoRestore_isBlockedWhileATimerRuns() =
        runTest(dispatcher) {
            val undo = FakeRestoreUndo(snapshotAt = FixtureNow)
            val vm =
                BackupViewModel(
                    FakeBackupService(),
                    undo,
                    FakeSettingsRepository(),
                    FeedingSessionUseCases(
                        FakeFeedingRepository(listOf(aRunningFeeding())),
                        clock,
                        FakeSleepRepository(),
                    ),
                    SleepSessionUseCases(FakeSleepRepository(), clock, FakeFeedingRepository()),
                    FakeTempFiles(),
                    clock,
                    TestTimeZoneProvider(),
                )
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(BackupAction.ConfirmUndoRestore)
            advanceUntilIdle()
            assertThat(undo.undoCount).isEqualTo(0)
            assertThat(vm.state.value.problem).isEqualTo(BackupProblem.TIMER_RUNNING)
        }

    @Test
    fun saveWhileAttachmentEncrypts_neverDropsTheAttachment() =
        runTest(dispatcher) {
            val store = FakeAttachmentStore(clock)
            val gate = CompletableDeferred<Unit>()
            val slowStore =
                object : AttachmentStore by store {
                    override suspend fun add(
                        observationId: RecordId,
                        kind: AttachmentKind,
                        mimeType: String,
                        sourcePath: String,
                    ): Attachment {
                        gate.await()
                        return store.add(observationId, kind, mimeType, sourcePath)
                    }
                }
            val repo = FakeObservationRepository(attachmentStore = store)
            val vm =
                ObservationEditViewModel(
                    null,
                    activeBabyOf(),
                    repo,
                    slowStore,
                    FakeTempFiles(),
                    clock,
                    TestTimeZoneProvider(),
                )
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.SelectCategory(ObservationCategory.OTHER))
            vm.onAction(ObservationEditAction.SetDescription("x"))
            vm.onAction(ObservationEditAction.AttachmentReady(AttachmentKind.AUDIO, "audio/mp4", "cache/import/a.m4a"))
            runCurrent()
            vm.events.test {
                // Closing now would cancel the encryption: Save waits until it is done.
                vm.onAction(ObservationEditAction.Save)
                runCurrent()
                expectNoEvents()
                gate.complete(Unit)
                advanceUntilIdle()
                vm.onAction(ObservationEditAction.Save)
                advanceUntilIdle()
                awaitItem()
            }
            assertThat(store.attachments.value).hasSize(1)
        }

    @Test
    fun sleepUndo_neverCreatesASecondRunningSession() =
        runTest(dispatcher) {
            val repository = FakeSleepRepository()
            val zone = TestTimeZoneProvider()
            val weekly =
                ObserveWeeklyOverview(
                    FakeFeedingRepository(),
                    FakeDiaperRepository(),
                    repository,
                    FakeMeasurementRepository(),
                    clock,
                    zone,
                )
            val vm =
                SleepViewModel(
                    activeBabyOf(),
                    SleepSessionUseCases(repository, clock, FakeFeedingRepository()),
                    repository,
                    weekly,
                    clock,
                    zone,
                )
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SleepAction.Start)
            runCurrent()
            val first = repository.current.single()
            clock.advanceBy(10.minutes)
            vm.onAction(SleepAction.Delete(first.id))
            runCurrent()
            vm.onAction(SleepAction.Start)
            runCurrent()
            vm.onAction(SleepAction.UndoDelete)
            runCurrent()
            assertThat(repository.current.count { it.isRunning }).isEqualTo(1)
            assertThat(repository.current.first { it.id == first.id }.endedAt).isNotNull()
        }
}
