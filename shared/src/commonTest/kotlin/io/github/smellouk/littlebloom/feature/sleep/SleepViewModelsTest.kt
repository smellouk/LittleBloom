package io.github.smellouk.littlebloom.feature.sleep

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.ObserveWeeklyOverview
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeDiaperRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aSleep
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SleepViewModelTest : ViewModelTest() {
    private val clock = TestClock()
    private val zone = TestTimeZoneProvider()
    private val repository = FakeSleepRepository()

    private fun viewModel(): SleepViewModel {
        val weekly =
            ObserveWeeklyOverview(
                FakeFeedingRepository(),
                FakeDiaperRepository(),
                repository,
                FakeMeasurementRepository(),
                clock,
                zone,
            )
        return SleepViewModel(
            activeBabyOf(),
            SleepSessionUseCases(repository, clock, FakeFeedingRepository()),
            repository,
            weekly,
            clock,
            zone,
        )
    }

    @Test
    fun startStop_runningTimerDerivesFromStoredStart() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            runCurrent()
            assertThat(vm.state.value.runningSince).isNull()

            vm.onAction(SleepAction.Start)
            runCurrent()
            clock.advanceBy(90.seconds)
            advanceTimeBy(1_001)
            runCurrent()
            assertThat(vm.state.value.runningSince).isNotNull()
            assertThat(vm.state.value.runningElapsed).isEqualTo(90.seconds)

            vm.onAction(SleepAction.Stop)
            advanceTimeBy(1_001)
            runCurrent()
            assertThat(vm.state.value.runningSince).isNull()
            assertThat(repository.current.single().endedAt).isEqualTo(FixtureNow + 90.seconds)
        }

    @Test
    fun week_splitsSessionsByLocalDay_andListsSelectedDay() =
        runTest(dispatcher) {
            // 22:00–02:00 Berlin across midnight into "today" (15 Jan): 2 h on each day.
            repository.setAll(
                listOf(
                    aSleep(
                        id = RecordId("night"),
                        startedAt = FixtureNow - 13.hours,
                        endedAt =
                            FixtureNow - 9.hours,
                    ),
                ),
            )
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            runCurrent()
            val state = vm.state.value
            assertThat(state.week).hasSize(7)
            assertThat(state.week.last().date).isEqualTo(LocalDate(2026, 1, 15))
            assertThat(state.todayTotal).isEqualTo(2.hours)
            assertThat(state.week[5].duration).isEqualTo(2.hours)
            assertThat(state.sessions.map { it.id }).containsExactly(RecordId("night"))

            vm.onAction(SleepAction.SelectDay(LocalDate(2026, 1, 13)))
            runCurrent()
            assertThat(vm.state.value.sessions).isEmpty()
        }

    @Test
    fun delete_thenUndo_restoresSession() =
        runTest(dispatcher) {
            val sleep = aSleep(id = RecordId("s"))
            repository.setAll(listOf(sleep))
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(SleepAction.Delete(sleep.id))
            runCurrent()
            assertThat(vm.state.value.undoAvailable).isTrue()
            assertThat(repository.current).isEmpty()
            vm.onAction(SleepAction.UndoDelete)
            runCurrent()
            assertThat(repository.current).containsExactly(sleep)
        }
}

class SleepEditViewModelTest : ViewModelTest() {
    private val clock = TestClock()
    private val repository = FakeSleepRepository()

    private fun viewModel(id: RecordId? = null) =
        SleepEditViewModel(
            id,
            activeBabyOf(),
            SleepSessionUseCases(repository, clock, FakeFeedingRepository()),
            repository,
            clock,
            TestTimeZoneProvider(),
        )

    @Test
    fun new_defaultsToLastHour_andSaves() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            assertThat(vm.state.value.startTime).isEqualTo(LocalTime(10, 0))
            assertThat(vm.state.value.endTime).isEqualTo(LocalTime(11, 0))
            vm.events.test {
                vm.onAction(SleepEditAction.SetNote("nap"))
                vm.onAction(SleepEditAction.Save)
                awaitItem()
            }
            val saved = repository.current.single()
            assertThat(saved.endedAt!! - saved.startedAt).isEqualTo(60.minutes)
            assertThat(saved.note).isEqualTo("nap")
        }

    @Test
    fun endBeforeStart_showsError() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(SleepEditAction.SetEndTime(LocalTime(9, 0)))
            vm.onAction(SleepEditAction.Save)
            advanceUntilIdle()
            assertThat(vm.state.value.errors).isEqualTo(setOf(ValidationError.END_NOT_AFTER_START))
            assertThat(repository.current).isEmpty()
        }

    @Test
    fun editRunning_hasNoEnd_andKeepsRunning() =
        runTest(dispatcher) {
            val running = aSleep(id = RecordId("r"), startedAt = FixtureNow - 30.minutes, endedAt = null)
            repository.setAll(listOf(running))
            val vm = viewModel(running.id)
            advanceUntilIdle()
            assertThat(vm.state.value.running).isTrue()
            vm.events.test {
                vm.onAction(SleepEditAction.SetStartTime(LocalTime(10, 40)))
                vm.onAction(SleepEditAction.Save)
                awaitItem()
            }
            val saved = repository.current.single()
            assertThat(saved.endedAt).isNull()
            assertThat(saved.startedAt).isEqualTo(FixtureNow - 20.minutes)
        }

    @Test
    fun editNoteOnly_keepsRecordedInstantsWithSeconds() =
        runTest(dispatcher) {
            val start = FixtureNow - 2.hours + 17.seconds + 250.milliseconds
            val sleep = aSleep(id = RecordId("s"), startedAt = start, endedAt = start + 61.minutes + 42.seconds)
            repository.setAll(listOf(sleep))
            val vm = viewModel(sleep.id)
            advanceUntilIdle()
            vm.events.test {
                vm.onAction(SleepEditAction.SetNote("woke up once"))
                vm.onAction(SleepEditAction.Save)
                awaitItem()
            }
            assertThat(repository.current.single()).isEqualTo(sleep.copy(note = "woke up once"))
        }

    @Test
    fun editStartTimeOnly_keepsRecordedEnd() =
        runTest(dispatcher) {
            val start = FixtureNow - 2.hours + 17.seconds
            val sleep = aSleep(id = RecordId("s"), startedAt = start, endedAt = start + 61.minutes + 42.seconds)
            repository.setAll(listOf(sleep))
            val vm = viewModel(sleep.id)
            advanceUntilIdle()
            vm.events.test {
                // 08:00 UTC = 09:00 Berlin; move the start to 08:30 UTC.
                vm.onAction(SleepEditAction.SetStartTime(LocalTime(9, 30)))
                vm.onAction(SleepEditAction.Save)
                awaitItem()
            }
            val saved = repository.current.single()
            assertThat(saved.startedAt).isEqualTo(FixtureNow - 90.minutes)
            assertThat(saved.endedAt).isEqualTo(sleep.endedAt)
        }

    @Test
    fun confirmDelete_deletesAndCloses() =
        runTest(dispatcher) {
            val sleep = aSleep(id = RecordId("s"))
            repository.setAll(listOf(sleep))
            val vm = viewModel(sleep.id)
            advanceUntilIdle()
            vm.events.test {
                vm.onAction(SleepEditAction.Delete)
                vm.onAction(SleepEditAction.ConfirmDelete)
                awaitItem()
            }
            assertThat(repository.deletedIds).isEqualTo(setOf(sleep.id))
        }
}
