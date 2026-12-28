package io.github.smellouk.littlebloom.feature.growth

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aMeasurement
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.feature.growth.common.ViewModelTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Duration.Companion.days

class GrowthViewModelTest : ViewModelTest() {
    private val older =
        aMeasurement(
            id = RecordId("old"),
            at = FixtureNow - 7.days,
            weightGrams = 4_050,
            lengthMm = null,
            headCircumferenceMm = null,
        )
    private val newer =
        aMeasurement(
            id = RecordId("new"),
            at = FixtureNow,
            weightGrams = 4_210,
            lengthMm = 540,
            headCircumferenceMm = 370,
        )
    private val measurements = FakeMeasurementRepository(listOf(older, newer))

    private fun viewModel() =
        GrowthViewModel(
            measurements,
            activeBabyOf(FakeBabyRepository(aBaby())),
            TestTimeZoneProvider(),
        )

    @Test
    fun rows_newestFirst_withNeutralWeightChange() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            val rows = vm.state.value.rows
            assertThat(rows.map { it.id }).containsExactly(RecordId("new"), RecordId("old"))
            assertThat(rows[0].weightChange).isEqualTo(WeightChange(160, LocalDate(2026, 1, 8)))
            assertThat(rows[1].weightChange).isNull()
        }

    @Test
    fun points_startWithBirthValue_andFollowMetric() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            advanceUntilIdle()
            val weight = vm.state.value.points
            assertThat(weight.map { it.value }).containsExactly(3_400, 4_050, 4_210)
            assertThat(weight.first().isBirth).isTrue()

            vm.onAction(GrowthAction.SelectMetric(GrowthMetric.HEAD))
            advanceUntilIdle()
            assertThat(
                vm.state.value.points
                    .map { it.value },
            ).containsExactly(370)
        }

    @Test
    fun delete_thenUndo_restoresMeasurement() =
        runTest(dispatcher) {
            val vm = viewModel()
            backgroundScope.launch { vm.state.collect {} }
            vm.onAction(GrowthAction.Delete(newer.id))
            advanceUntilIdle()
            assertThat(vm.state.value.undoAvailable).isTrue()
            assertThat(measurements.current).containsExactly(older)

            vm.onAction(GrowthAction.UndoDelete)
            advanceUntilIdle()
            assertThat(vm.state.value.undoAvailable).isFalse()
            assertThat(measurements.current).containsExactly(newer, older)
        }
}

class MeasurementEditViewModelTest : ViewModelTest() {
    private val clock = TestClock()
    private val repository = FakeMeasurementRepository()

    private fun viewModel(id: RecordId? = null, system: MeasurementSystem = MeasurementSystem.METRIC) =
        MeasurementEditViewModel(
            id,
            activeBabyOf(),
            repository,
            clock,
            TestTimeZoneProvider(),
            system,
        )

    @Test
    fun usUnits_saveAndReopen_withoutRoundingStoredValues() =
        runTest(dispatcher) {
            val vm = viewModel(system = MeasurementSystem.US)
            advanceUntilIdle()
            vm.onAction(MeasurementEditAction.SetWeight("8,5"))
            vm.onAction(MeasurementEditAction.SetLength("20"))
            vm.onAction(MeasurementEditAction.SetHead("14"))
            vm.onAction(MeasurementEditAction.Save)
            advanceUntilIdle()
            val saved = repository.current.single()
            assertThat(saved.weightGrams).isEqualTo(3856)
            assertThat(saved.lengthMm).isEqualTo(508)
            assertThat(saved.headCircumferenceMm).isEqualTo(356)
            val edit = viewModel(saved.id, MeasurementSystem.US)
            advanceUntilIdle()
            edit.onAction(MeasurementEditAction.Save)
            advanceUntilIdle()
            assertThat(repository.current.single()).isEqualTo(saved)
        }

    @Test
    fun save_parsesLocaleDecimals_intoGramsAndMillimetres() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.events.test {
                vm.onAction(MeasurementEditAction.SetWeight("4,21"))
                vm.onAction(MeasurementEditAction.SetLength("54.5"))
                vm.onAction(MeasurementEditAction.SetHead("37"))
                vm.onAction(MeasurementEditAction.Save)
                awaitItem()
            }
            val saved = repository.current.single()
            assertThat(saved.weightGrams).isEqualTo(4_210)
            assertThat(saved.lengthMm).isEqualTo(545)
            assertThat(saved.headCircumferenceMm).isEqualTo(370)
            assertThat(saved.at).isEqualTo(FixtureNow)
        }

    @Test
    fun gramsUnit_andConversionBetweenUnits() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(MeasurementEditAction.UseDecimalSeparator(','))
            vm.onAction(MeasurementEditAction.SetWeight("4,2"))
            vm.onAction(MeasurementEditAction.SetWeightUnit(WeightUnit.G))
            assertThat(vm.state.value.weight).isEqualTo("4200")
            vm.onAction(MeasurementEditAction.SetWeight("3450"))
            vm.onAction(MeasurementEditAction.SetWeightUnit(WeightUnit.KG))
            assertThat(vm.state.value.weight).isEqualTo("3,45")
        }

    @Test
    fun save_invalidInputs_showFieldErrors() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(MeasurementEditAction.SetWeight("4210"))
            vm.onAction(MeasurementEditAction.SetLength("abc"))
            vm.onAction(MeasurementEditAction.Save)
            advanceUntilIdle()
            assertThat(vm.state.value.fieldErrors).isEqualTo(
                mapOf(
                    MeasurementField.WEIGHT to MeasurementError.OUT_OF_RANGE,
                    MeasurementField.LENGTH to MeasurementError.NOT_A_NUMBER,
                ),
            )
            assertThat(repository.current).isEmpty()
        }

    @Test
    fun save_noValues_showsNoValue() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(MeasurementEditAction.Save)
            advanceUntilIdle()
            assertThat(vm.state.value.noValue).isTrue()
        }

    @Test
    fun edit_prefillsWithLocaleSeparator_andKeepsTimestamp() =
        runTest(dispatcher) {
            val existing =
                aMeasurement(
                    id = RecordId("m"),
                    at = FixtureNow - 3.days,
                    weightGrams = 4_210,
                    lengthMm = 540,
                    headCircumferenceMm = null,
                )
            repository.setAll(listOf(existing))
            val vm = viewModel(existing.id)
            vm.onAction(MeasurementEditAction.UseDecimalSeparator(','))
            advanceUntilIdle()
            assertThat(vm.state.value.weight).isEqualTo("4,21")
            assertThat(vm.state.value.length).isEqualTo("54")
            vm.events.test {
                vm.onAction(MeasurementEditAction.SetHead("36,5"))
                vm.onAction(MeasurementEditAction.Save)
                awaitItem()
            }
            val saved = repository.current.single()
            assertThat(saved.at).isEqualTo(existing.at)
            assertThat(saved.headCircumferenceMm).isEqualTo(365)
        }

    @Test
    fun futureDate_isRejected() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(MeasurementEditAction.SetDate(LocalDate(2026, 2, 1)))
            vm.onAction(MeasurementEditAction.SetWeight("4"))
            vm.onAction(MeasurementEditAction.Save)
            advanceUntilIdle()
            assertThat(vm.state.value.dateInFuture).isTrue()
        }
}
