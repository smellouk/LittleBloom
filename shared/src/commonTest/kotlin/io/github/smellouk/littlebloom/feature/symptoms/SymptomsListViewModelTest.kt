package io.github.smellouk.littlebloom.feature.symptoms

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeObservationRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.core.testing.anObservation
import io.github.smellouk.littlebloom.feature.growth.common.UNDO_WINDOW_MILLIS
import io.github.smellouk.littlebloom.feature.growth.common.ViewModelTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class SymptomsListViewModelTest : ViewModelTest() {
    private val todayId = RecordId("today")
    private val yesterdayId = RecordId("yesterday")
    private val repository =
        FakeObservationRepository(
            listOf(
                anObservation(
                    id = todayId,
                    at = FixtureNow - 1.hours,
                    category = ObservationCategory.NOISY_BREATHING,
                    attachments =
                        listOf(Attachment(RecordId("a1"), todayId, AttachmentKind.AUDIO, "audio/mp4", 10, FixtureNow)),
                ),
                anObservation(id = yesterdayId, at = FixtureNow - 1.days, category = ObservationCategory.CHOKING),
            ),
        )

    private fun viewModel() = SymptomsListViewModel(activeBabyOf(), repository, TestClock(), TestTimeZoneProvider())

    @Test
    fun state_groupsByLocalDayNewestFirst() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()

            val state = vm.state.value
            assertThat(state.today).isEqualTo(LocalDate(2026, 1, 15))
            assertThat(state.days.map { it.date }).containsExactly(LocalDate(2026, 1, 15), LocalDate(2026, 1, 14))
            assertThat(state.days[0].items[0].audios).isEqualTo(1)
            assertThat(state.hasAny).isTrue()
        }

    @Test
    fun selectFilter_showsOnlyThatCategory_andKeepsHasAny() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SymptomsListAction.SelectFilter(ObservationCategory.CHOKING))
            advanceUntilIdle()
            assertThat(
                vm.state.value.days
                    .flatMap { d -> d.items.map { it.id } },
            ).containsExactly(yesterdayId)

            vm.onAction(SymptomsListAction.SelectFilter(ObservationCategory.REFLUX_VOMITING))
            advanceUntilIdle()
            assertThat(vm.state.value.days).isEmpty()
            assertThat(vm.state.value.hasAny).isTrue()
        }

    @Test
    fun delete_hidesImmediately_undoRestores_nothingDeleted() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SymptomsListAction.Delete(todayId))
            runCurrent()
            assertThat(vm.state.value.pendingDelete).isEqualTo(todayId)
            assertThat(
                vm.state.value.days
                    .flatMap { d -> d.items.map { it.id } },
            ).containsExactly(yesterdayId)

            vm.onAction(SymptomsListAction.UndoDelete)
            advanceTimeBy(UNDO_WINDOW_MILLIS * 2)
            runCurrent()
            assertThat(vm.state.value.pendingDelete).isNull()
            assertThat(repository.deletedIds).isEmpty()
            assertThat(repository.attachmentStore.attachments.value.size).isEqualTo(1)
        }

    @Test
    fun delete_commitsAfterUndoWindow_withAttachments() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SymptomsListAction.Delete(todayId))
            advanceTimeBy(UNDO_WINDOW_MILLIS + 1)
            runCurrent()
            assertThat(repository.deletedIds).isEqualTo(setOf(todayId))
            assertThat(repository.attachmentStore.attachments.value).isEmpty()
            assertThat(vm.state.value.pendingDelete).isNull()
        }

    @Test
    fun delete_isPersistedRightAway_butKeepsAttachmentsForUndo() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SymptomsListAction.Delete(todayId))
            runCurrent()

            // Survives process death inside the undo window: the record is already soft-deleted.
            assertThat(repository.deletedIds).isEqualTo(setOf(todayId))
            assertThat(repository.attachmentStore.attachments.value.size).isEqualTo(1)
            assertThat(repository.finishedDeletes).isEmpty()

            vm.onAction(SymptomsListAction.UndoDelete)
            advanceTimeBy(UNDO_WINDOW_MILLIS * 2)
            runCurrent()
            assertThat(repository.deletedIds).isEmpty()
            assertThat(repository.finishedDeletes).isEmpty()
            assertThat(repository.attachmentStore.attachments.value.size).isEqualTo(1)
            assertThat(
                vm.state.value.days
                    .flatMap { d -> d.items.map { it.id } },
            ).containsExactly(todayId, yesterdayId)
        }

    @Test
    fun secondDelete_endsFirstUndoWindow() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SymptomsListAction.Delete(todayId))
            runCurrent()
            vm.onAction(SymptomsListAction.Delete(yesterdayId))
            runCurrent()
            assertThat(repository.finishedDeletes).containsExactly(todayId)

            vm.onAction(SymptomsListAction.UndoDelete)
            runCurrent()
            assertThat(repository.deletedIds).isEqualTo(setOf(todayId))
        }

    @Test
    fun dismissInfo_hidesInfoLine() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SymptomsListAction.DismissInfo)
            advanceUntilIdle()
            assertThat(vm.state.value.infoVisible).isFalse()
        }
}
