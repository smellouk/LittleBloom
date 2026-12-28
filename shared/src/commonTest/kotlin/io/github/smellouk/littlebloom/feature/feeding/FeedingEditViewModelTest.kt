package io.github.smellouk.littlebloom.feature.feeding

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsOnly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.aFeeding
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FeedingEditViewModelTest {
    private fun TestScope.viewModel(
        env: TeamBEnv,
        id: String?,
    ): FeedingEditViewModel {
        val viewModel =
            FeedingEditViewModel(id, env.activeBaby, env.feedingSession, env.feedings, env.clock, env.timeZone)
        runCurrent()
        return viewModel
    }

    @Test
    fun bottleEntry_rejectsEmptyAmount_andEditsSavedBottle() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val add =
                FeedingEditViewModel(
                    null,
                    env.activeBaby,
                    env.feedingSession,
                    env.feedings,
                    env.clock,
                    env.timeZone,
                    true,
                )
            add.onAction(FeedingEditAction.Save)
            runCurrent()
            assertThat(add.state.value.errors).containsOnly(FeedingEditError.AMOUNT)
            add.onAction(FeedingEditAction.AmountChanged("2,5"))
            add.onAction(FeedingEditAction.UnitChanged(BottleUnit.US_FL_OZ))
            add.onAction(FeedingEditAction.MilkChanged(MilkType.FORMULA))
            add.onAction(FeedingEditAction.Save)
            runCurrent()
            val saved = env.feedings.current.single()
            assertThat(saved.bottle).isEqualTo(Bottle(2.5, BottleUnit.US_FL_OZ, MilkType.FORMULA))
            val edit = viewModel(env, saved.id.value)
            edit.onAction(FeedingEditAction.AmountChanged("3"))
            edit.onAction(FeedingEditAction.MilkChanged(MilkType.FORMULA))
            edit.onAction(FeedingEditAction.Save)
            runCurrent()
            assertThat(
                env.feedings.current
                    .single()
                    .bottle,
            ).isEqualTo(Bottle(3.0, BottleUnit.US_FL_OZ))
        }

    @Test
    fun addPast_validInput_savesManualFeedingWithDerivedFinishingSide() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = viewModel(env, null)
            val saved = mutableListOf<FeedingEditEvent>()
            backgroundScope.launch { viewModel.events.collect { saved += it } }

            viewModel.onAction(FeedingEditAction.TimeChanged(LocalTime(9, 0)))
            viewModel.onAction(FeedingEditAction.LeftChanged("12"))
            viewModel.onAction(FeedingEditAction.Step(BreastSide.LEFT, 1))
            assertThat(viewModel.state.value.shownFinishingSide).isEqualTo(BreastSide.LEFT)
            viewModel.onAction(FeedingEditAction.Save)
            runCurrent()

            val feeding = env.feedings.current.single()
            // 09:00 Berlin = 08:00 UTC in January.
            assertThat(feeding.startedAt).isEqualTo(Instant.parse("2026-01-15T08:00:00Z"))
            assertThat(feeding.leftDuration).isEqualTo(13.minutes)
            assertThat(feeding.finishingSide).isEqualTo(BreastSide.LEFT)
            assertThat(saved).containsExactly(FeedingEditEvent.Saved)
        }

    @Test
    fun addPast_endingInFuture_showsFutureError() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = viewModel(env, null)

            viewModel.onAction(FeedingEditAction.TimeChanged(LocalTime(10, 55))) // now is 11:00 Berlin
            viewModel.onAction(FeedingEditAction.LeftChanged("20"))
            viewModel.onAction(FeedingEditAction.Save)
            runCurrent()

            assertThat(viewModel.state.value.errors).containsOnly(FeedingEditError.FUTURE)
            assertThat(env.feedings.current).hasSize(0)
        }

    @Test
    fun addPast_invalidMinutes_showsDurationError() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = viewModel(env, null)

            viewModel.onAction(FeedingEditAction.LeftChanged(""))
            viewModel.onAction(FeedingEditAction.Save)
            runCurrent()

            assertThat(viewModel.state.value.errors).containsOnly(FeedingEditError.DURATION)
        }

    @Test
    fun edit_onlyNoteChanged_keepsExactTimesAndSeconds() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val start = Instant.parse("2026-01-15T07:12:34Z")
            val original = aFeeding(id = RecordId("f"), startedAt = start, leftDuration = 10.minutes + 20.seconds)
            env.feedings.setAll(listOf(original))
            val viewModel = viewModel(env, "f")
            assertThat(viewModel.state.value.leftMinutes).isEqualTo("10")
            assertThat(viewModel.state.value.date).isEqualTo(LocalDate(2026, 1, 15))

            viewModel.onAction(FeedingEditAction.NoteChanged("Sleepy"))
            viewModel.onAction(FeedingEditAction.Save)
            runCurrent()

            val saved = env.feedings.current.single()
            assertThat(saved.startedAt).isEqualTo(start)
            assertThat(saved.leftDuration).isEqualTo(10.minutes + 20.seconds)
            assertThat(saved.endedAt).isEqualTo(original.endedAt)
            assertThat(saved.note).isEqualTo("Sleepy")
        }

    @Test
    fun edit_durationChanged_shiftsEnd() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val start = Instant.parse("2026-01-15T07:00:00Z")
            env.feedings.setAll(listOf(aFeeding(id = RecordId("f"), startedAt = start, leftDuration = 10.minutes)))
            val viewModel = viewModel(env, "f")

            viewModel.onAction(FeedingEditAction.RightChanged("5"))
            viewModel.onAction(FeedingEditAction.Save)
            runCurrent()

            val saved = env.feedings.current.single()
            assertThat(saved.rightDuration).isEqualTo(5.minutes)
            assertThat(saved.endedAt).isEqualTo(start + 15.minutes)
        }

    @Test
    fun edit_missingRecord_showsNotFound() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = viewModel(env, "missing")

            assertThat(viewModel.state.value.errors).containsOnly(FeedingEditError.NOT_FOUND)
            assertThat(viewModel.state.value.loading).isFalse()
            assertThat(env.feedings.current.firstOrNull()).isNull()
        }

    @Test
    fun save_tappedTwice_addsOneFeeding() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = viewModel(env, null)
            viewModel.onAction(FeedingEditAction.TimeChanged(LocalTime(9, 0)))
            viewModel.onAction(FeedingEditAction.LeftChanged("10"))

            viewModel.onAction(FeedingEditAction.Save)
            viewModel.onAction(FeedingEditAction.Save)
            runCurrent()

            assertThat(env.feedings.current).hasSize(1)
        }
}
