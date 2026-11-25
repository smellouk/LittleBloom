package io.github.smellouk.littlebloom.feature.symptoms

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeAttachmentStore
import io.github.smellouk.littlebloom.core.testing.FakeObservationRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.core.testing.anObservation
import io.github.smellouk.littlebloom.feature.growth.common.FakeAudioRecorder
import io.github.smellouk.littlebloom.feature.growth.common.FakeTempFiles
import io.github.smellouk.littlebloom.feature.growth.common.ViewModelTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class ObservationEditViewModelTest : ViewModelTest() {
    private val clock = TestClock()
    private val store = FakeAttachmentStore(clock)
    private val repository = FakeObservationRepository(attachmentStore = store)
    private val recorder = FakeAudioRecorder()
    private val tempFiles = FakeTempFiles()

    private fun viewModel(
        id: RecordId? = null,
        attachments: AttachmentStore = store,
    ) = ObservationEditViewModel(
        id,
        activeBabyOf(),
        repository,
        attachments,
        recorder,
        tempFiles,
        clock,
        TestTimeZoneProvider(),
    )

    @Test
    fun dismissInfo_hidesItForTheRestOfTheSession_inFormAndList() =
        runTest(dispatcher) {
            val notice = ObservationInfoNotice()
            val form =
                ObservationEditViewModel(
                    null,
                    activeBabyOf(),
                    repository,
                    store,
                    recorder,
                    tempFiles,
                    clock,
                    TestTimeZoneProvider(),
                    notice,
                )
            advanceUntilIdle()
            assertThat(form.state.value.infoVisible).isTrue()
            form.onAction(ObservationEditAction.DismissInfo)
            assertThat(form.state.value.infoVisible).isEqualTo(false)

            val next =
                ObservationEditViewModel(
                    null,
                    activeBabyOf(),
                    repository,
                    store,
                    recorder,
                    tempFiles,
                    clock,
                    TestTimeZoneProvider(),
                    notice,
                )
            advanceUntilIdle()
            assertThat(next.state.value.infoVisible).isEqualTo(false)
            val list = SymptomsListViewModel(activeBabyOf(), repository, clock, TestTimeZoneProvider(), notice)
            backgroundScope.launch { list.state.collect {} }
            advanceUntilIdle()
            assertThat(list.state.value.infoVisible).isEqualTo(false)
        }

    @Test
    fun new_defaultsToNow_inLocalTime() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            // 10:00 UTC = 11:00 in Berlin (winter).
            assertThat(vm.state.value.date).isEqualTo(LocalDate(2026, 1, 15))
            assertThat(vm.state.value.time).isEqualTo(LocalTime(11, 0))
        }

    @Test
    fun save_withoutCategoryOrDescription_showsErrors_andSavesNothing() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.SetDescription("   "))
            vm.onAction(ObservationEditAction.Save)
            advanceUntilIdle()
            assertThat(vm.state.value.errors)
                .isEqualTo(setOf(ObservationFormError.CATEGORY_MISSING, ObservationFormError.DESCRIPTION_MISSING))
            assertThat(repository.current).isEmpty()
        }

    @Test
    fun save_inTheFuture_isRejected() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.SelectCategory(ObservationCategory.OTHER))
            vm.onAction(ObservationEditAction.SetDescription("x"))
            vm.onAction(ObservationEditAction.SetTime(LocalTime(23, 0)))
            vm.onAction(ObservationEditAction.Save)
            advanceUntilIdle()
            assertThat(vm.state.value.errors).isEqualTo(setOf(ObservationFormError.TIME_IN_FUTURE))
        }

    @Test
    fun save_valid_upsertsTrimmedAndCloses() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.events.test {
                vm.onAction(ObservationEditAction.SelectCategory(ObservationCategory.REFLUX_VOMITING))
                vm.onAction(ObservationEditAction.SetDescription("  After feeding  "))
                vm.onAction(ObservationEditAction.SetNote("  "))
                vm.onAction(ObservationEditAction.Save)
                assertThat(awaitItem()).isEqualTo(ObservationEditEvent.Close)
            }
            val saved = repository.current.single()
            assertThat(saved.description).isEqualTo("After feeding")
            assertThat(saved.note).isNull()
            assertThat(saved.category).isEqualTo(ObservationCategory.REFLUX_VOMITING)
            assertThat(saved.at).isEqualTo(FixtureNow)
        }

    @Test
    fun attachmentReady_isEncryptedImmediately_andDiscardRemovesIt() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.AttachmentReady(AttachmentKind.PHOTO, "image/jpeg", "cache/import/p.jpg"))
            advanceUntilIdle()
            assertThat(vm.state.value.attachments).hasSize(1)
            assertThat(store.attachments.value).hasSize(1)

            vm.onAction(ObservationEditAction.Back)
            assertThat(vm.state.value.showDiscardDialog).isTrue()
            vm.events.test {
                vm.onAction(ObservationEditAction.Discard)
                assertThat(awaitItem()).isEqualTo(ObservationEditEvent.Close)
            }
            assertThat(store.attachments.value).isEmpty()
        }

    @Test
    fun attachmentEncryptionFails_showsProblem_deletesTemp_keepsForm() =
        runTest(dispatcher) {
            val failing =
                object : AttachmentStore by store {
                    override suspend fun add(
                        observationId: RecordId,
                        kind: AttachmentKind,
                        mimeType: String,
                        sourcePath: String,
                    ): Attachment = throw IllegalStateException("disk full")
                }
            val vm = viewModel(attachments = failing)
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.SetDescription("keep me"))
            vm.onAction(ObservationEditAction.AttachmentReady(AttachmentKind.VIDEO, "video/mp4", "cache/import/v.mp4"))
            advanceUntilIdle()
            assertThat(vm.state.value.attachmentProblem).isEqualTo(AttachmentProblem.VIDEO_FAILED)
            assertThat(vm.state.value.description).isEqualTo("keep me")
            assertThat(tempFiles.deleted).containsExactly("cache/import/v.mp4")
        }

    @Test
    fun removeExistingAttachment_appliesOnlyOnSave() =
        runTest(dispatcher) {
            val id = RecordId("obs")
            val attachment = Attachment(RecordId("att"), id, AttachmentKind.PHOTO, "image/jpeg", 5, FixtureNow)
            val repo =
                FakeObservationRepository(listOf(anObservation(id = id, attachments = listOf(attachment))), store)
            val vm =
                ObservationEditViewModel(
                    id,
                    activeBabyOf(),
                    repo,
                    store,
                    recorder,
                    tempFiles,
                    clock,
                    TestTimeZoneProvider(),
                )
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.RemoveAttachment(attachment.id))
            advanceUntilIdle()
            assertThat(vm.state.value.attachments).isEmpty()
            assertThat(store.attachments.value).hasSize(1)

            vm.onAction(ObservationEditAction.Save)
            advanceUntilIdle()
            assertThat(store.attachments.value).isEmpty()
        }

    @Test
    fun saveWhileRecording_stopsAndAttachesTheRecording() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.SelectCategory(ObservationCategory.NOISY_BREATHING))
            vm.onAction(ObservationEditAction.SetDescription("Louder at night"))
            vm.onAction(ObservationEditAction.StartRecording)
            runCurrent()
            vm.events.test {
                vm.onAction(ObservationEditAction.Save)
                advanceUntilIdle()
                assertThat(awaitItem()).isEqualTo(ObservationEditEvent.Close)
            }
            assertThat(recorder.recordingTo).isNull()
            assertThat(
                store.attachments.value
                    .single()
                    .kind,
            ).isEqualTo(AttachmentKind.AUDIO)
        }

    @Test
    fun saveWhileRecording_whenRecordingFails_staysOnFormAndExplains_thenSavesWithoutAudio() =
        runTest(dispatcher) {
            recorder.stopResult = false
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.SelectCategory(ObservationCategory.NOISY_BREATHING))
            vm.onAction(ObservationEditAction.SetDescription("Louder at night"))
            vm.onAction(ObservationEditAction.StartRecording)
            runCurrent()
            vm.events.test {
                vm.onAction(ObservationEditAction.Save)
                advanceUntilIdle()
                expectNoEvents()
                assertThat(vm.state.value.attachmentProblem).isEqualTo(AttachmentProblem.AUDIO_FAILED)

                vm.onAction(ObservationEditAction.Save)
                advanceUntilIdle()
                assertThat(awaitItem()).isEqualTo(ObservationEditEvent.Close)
            }
            assertThat(store.attachments.value).isEmpty()
        }

    @Test
    fun recording_tracksElapsed_andStopEncryptsTheFile() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.StartRecording)
            runCurrent()
            assertThat(recorder.recordingTo).isNotNull()
            clock.advanceBy(3.seconds)
            advanceTimeBy(600)
            runCurrent()
            assertThat(vm.state.value.recording).isEqualTo(3.seconds)

            vm.onAction(ObservationEditAction.StopRecording)
            advanceUntilIdle()
            assertThat(vm.state.value.recording).isNull()
            assertThat(
                store.attachments.value
                    .single()
                    .kind,
            ).isEqualTo(AttachmentKind.AUDIO)
            assertThat(
                store.attachments.value
                    .single()
                    .mimeType,
            ).isEqualTo("audio/mp4")
        }

    @Test
    fun recorderFailsToStart_showsProblem_andDeletesTempFile() =
        runTest(dispatcher) {
            recorder.failOnStart = true
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationEditAction.StartRecording)
            assertThat(vm.state.value.attachmentProblem).isEqualTo(AttachmentProblem.AUDIO_FAILED)
            assertThat(tempFiles.deleted).isEqualTo(tempFiles.created)
        }

    @Test
    fun edit_loadsExistingValues() =
        runTest(dispatcher) {
            val id = RecordId("obs")
            val repo =
                FakeObservationRepository(
                    listOf(anObservation(id = id, at = FixtureNow - 2.hours, description = "Loud", note = "n")),
                    store,
                )
            val vm =
                ObservationEditViewModel(
                    id,
                    activeBabyOf(),
                    repo,
                    store,
                    recorder,
                    tempFiles,
                    clock,
                    TestTimeZoneProvider(),
                )
            advanceUntilIdle()
            val s = vm.state.value
            assertThat(s.isNew).isEqualTo(false)
            assertThat(s.description).isEqualTo("Loud")
            assertThat(s.note).isEqualTo("n")
            assertThat(s.time).isEqualTo(LocalTime(9, 0))
        }

    @Test
    fun editNoteOnly_keepsRecordedTimeWithSeconds() =
        runTest(dispatcher) {
            val id = RecordId("obs")
            val original = anObservation(id = id, at = FixtureNow - 2.hours + 37.seconds, description = "Loud")
            val repo = FakeObservationRepository(listOf(original), store)
            val vm =
                ObservationEditViewModel(
                    id,
                    activeBabyOf(),
                    repo,
                    store,
                    recorder,
                    tempFiles,
                    clock,
                    TestTimeZoneProvider(),
                )
            advanceUntilIdle()
            vm.events.test {
                vm.onAction(ObservationEditAction.SetNote("after the bottle"))
                vm.onAction(ObservationEditAction.Save)
                awaitItem()
            }
            assertThat(repo.current.single().at).isEqualTo(original.at)
        }
}
