package io.github.smellouk.littlebloom.feature.symptoms

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeAttachmentStore
import io.github.smellouk.littlebloom.core.testing.FakeObservationRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.core.testing.anObservation
import io.github.smellouk.littlebloom.feature.growth.common.FakeAudioPlayer
import io.github.smellouk.littlebloom.feature.growth.common.FakeTempFiles
import io.github.smellouk.littlebloom.feature.growth.common.ViewModelTest
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ObservationDetailViewModelTest : ViewModelTest() {
    private val id = RecordId("obs")
    private val photo = Attachment(RecordId("p"), id, AttachmentKind.PHOTO, "image/jpeg", 10, FixtureNow)
    private val audio = Attachment(RecordId("a"), id, AttachmentKind.AUDIO, "audio/mp4", 10, FixtureNow)
    private val video = Attachment(RecordId("v"), id, AttachmentKind.VIDEO, "video/mp4", 10, FixtureNow)
    private val store = FakeAttachmentStore()
    private val repository =
        FakeObservationRepository(listOf(anObservation(id = id, attachments = listOf(photo, audio, video))), store)
    private val player = FakeAudioPlayer()

    private fun viewModel() =
        ObservationDetailViewModel(
            id,
            activeBabyOf(),
            repository,
            store,
            player,
            FakeTempFiles(),
            TestTimeZoneProvider(),
        )

    @Test
    fun load_decryptsPhotosOnly() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            assertThat(vm.state.value.photoPaths).isEqualTo(mapOf(photo.id to "cache/${photo.id}"))
            assertThat(store.decryptedPaths).isEqualTo(listOf("cache/${photo.id}"))
        }

    @Test
    fun playAudio_decryptsAndPlays_stopResets() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationDetailAction.PlayAudio(audio.id))
            advanceUntilIdle()
            assertThat(player.playing.value).isEqualTo("cache/${audio.id}")
            assertThat(vm.state.value.playingAudio).isEqualTo(audio.id)

            vm.onAction(ObservationDetailAction.StopAudio)
            advanceUntilIdle()
            assertThat(vm.state.value.playingAudio).isEqualTo(null)
        }

    @Test
    fun openVideo_emitsExternalOpenWithMime() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.events.test {
                vm.onAction(ObservationDetailAction.OpenMedia(video.id))
                assertThat(
                    awaitItem(),
                ).isEqualTo(ObservationDetailEvent.OpenExternally("cache/${video.id}", "video/mp4"))
            }
        }

    @Test
    fun confirmDelete_handsIdBackWithoutDeletingYet() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(ObservationDetailAction.Delete)
            assertThat(vm.state.value.showDeleteDialog).isTrue()
            vm.events.test {
                vm.onAction(ObservationDetailAction.ConfirmDelete)
                assertThat(awaitItem()).isEqualTo(ObservationDetailEvent.Deleted(id))
            }
            assertThat(repository.deletedIds.isEmpty()).isTrue()
        }
}
