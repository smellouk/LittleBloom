package io.github.smellouk.littlebloom.feature.feeding

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.aFeeding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class FeedingViewModelTest {
    private fun TestScope.setup(): Pair<TeamBEnv, FeedingViewModel> {
        val env = TeamBEnv(backgroundScope)
        val viewModel =
            FeedingViewModel(
                env.activeBaby,
                env.feedingSession,
                env.dailySummary,
                env.reminderStatus,
                env.notificationSync,
                env.clock,
                env.timeZone,
                env.ticks.ticks,
            )
        keepCollecting(viewModel.state)
        return env to viewModel
    }

    private fun TestScope.advance(
        env: TeamBEnv,
        seconds: Int,
    ) {
        env.clock.advanceBy(seconds.seconds)
        env.ticks.tick()
        runCurrent()
    }

    @Test
    fun start_left_showsRunningTimerWithLeftActive() =
        vmTest {
            val (_, viewModel) = setup()

            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()

            val running = viewModel.state.value.running
            assertThat(running).isNotNull()
            assertThat(running!!.side).isEqualTo(BreastSide.LEFT)
            assertThat(running.countingSide).isEqualTo(BreastSide.LEFT)
            assertThat(running.total).isEqualTo(0.seconds)
        }

    @Test
    fun timer_ticks_deriveElapsedFromStoredStart() =
        vmTest {
            val (env, viewModel) = setup()
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()

            advance(env, 90)
            assertThat(
                viewModel.state.value.running!!
                    .total,
            ).isEqualTo(90.seconds)
            assertThat(
                viewModel.state.value.running!!
                    .left,
            ).isEqualTo(90.seconds)

            advance(env, 30)
            assertThat(
                viewModel.state.value.running!!
                    .total,
            ).isEqualTo(2.minutes)
        }

    @Test
    fun selectSide_inactiveSide_switchesAndKeepsAccumulatedTime() =
        vmTest {
            val (env, viewModel) = setup()
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()
            advance(env, 60)

            viewModel.onAction(FeedingAction.SelectSide(BreastSide.RIGHT))
            runCurrent()
            advance(env, 30)

            val running = viewModel.state.value.running!!
            assertThat(running.left).isEqualTo(60.seconds)
            assertThat(running.right).isEqualTo(30.seconds)
            assertThat(running.countingSide).isEqualTo(BreastSide.RIGHT)
            assertThat(running.total).isEqualTo(90.seconds)
        }

    @Test
    fun switchSide_togglesToOppositeSide() =
        vmTest {
            val (_, viewModel) = setup()
            viewModel.onAction(FeedingAction.Start(BreastSide.RIGHT))
            runCurrent()

            viewModel.onAction(FeedingAction.SwitchSide)
            runCurrent()

            assertThat(
                viewModel.state.value.running!!
                    .side,
            ).isEqualTo(BreastSide.LEFT)
        }

    @Test
    fun pauseResume_pausedTimeIsNotCounted() =
        vmTest {
            val (env, viewModel) = setup()
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()
            advance(env, 60)

            viewModel.onAction(FeedingAction.PauseResume)
            runCurrent()
            advance(env, 300)
            assertThat(
                viewModel.state.value.running!!
                    .paused,
            ).isTrue()
            assertThat(
                viewModel.state.value.running!!
                    .total,
            ).isEqualTo(60.seconds)

            viewModel.onAction(FeedingAction.PauseResume)
            runCurrent()
            advance(env, 10)
            assertThat(
                viewModel.state.value.running!!
                    .paused,
            ).isFalse()
            assertThat(
                viewModel.state.value.running!!
                    .total,
            ).isEqualTo(70.seconds)
        }

    @Test
    fun stop_savesSessionAndEmitsUndoableEvent() =
        vmTest {
            val (env, viewModel) = setup()
            val events = mutableListOf<FeedingEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()
            advance(env, 600)

            viewModel.onAction(FeedingAction.Stop)
            runCurrent()

            assertThat(viewModel.state.value.running).isNull()
            assertThat(env.feedings.current).hasSize(1)
            val saved = env.feedings.current.single()
            assertThat(saved.endedAt).isEqualTo(env.clock.now())
            assertThat(saved.leftDuration).isEqualTo(10.minutes)
            assertThat(events).hasSize(1)
            assertThat(events.single().undoable).isTrue()
        }

    @Test
    fun undoStop_restoresRunningSessionWithoutLosingTime() =
        vmTest {
            val (env, viewModel) = setup()
            val events = mutableListOf<FeedingEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()
            advance(env, 300)
            viewModel.onAction(FeedingAction.Stop)
            runCurrent()

            advance(env, 5)
            viewModel.undo(events.single())
            runCurrent()
            advance(env, 0)

            val running = viewModel.state.value.running
            assertThat(running).isNotNull()
            assertThat(running!!.total).isEqualTo(305.seconds)
        }

    @Test
    fun noteChanged_isSavedWithTheSessionOnStop() =
        vmTest {
            val (env, viewModel) = setup()
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()

            viewModel.onAction(FeedingAction.NoteChanged("Calm feed"))
            runCurrent()
            assertThat(viewModel.state.value.note).isEqualTo("Calm feed")
            // Stop right away, before the debounced save ran.
            viewModel.onAction(FeedingAction.Stop)
            runCurrent()

            assertThat(viewModel.state.value.running).isNull()
            assertThat(
                env.feedings.current
                    .single()
                    .note,
            ).isEqualTo("Calm feed")
        }

    @Test
    fun noteChanged_debouncedSaveReachesRepository() =
        vmTest {
            val (env, viewModel) = setup()
            viewModel.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()

            viewModel.onAction(FeedingAction.NoteChanged("Sleepy"))
            advanceTimeBy(1.seconds)
            runCurrent()

            assertThat(
                env.feedings.current
                    .single()
                    .note,
            ).isEqualTo("Sleepy")
            viewModel.onAction(FeedingAction.Stop)
            runCurrent()
            assertThat(
                env.feedings.current
                    .single()
                    .note,
            ).isEqualTo("Sleepy")
        }

    @Test
    fun runningNotification_followsStartAndStop() =
        vmTest {
            val (env, viewModel) = setup()
            runCurrent()

            viewModel.onAction(FeedingAction.Start(BreastSide.RIGHT))
            runCurrent()
            assertThat(
                env.notifier.calls.last(),
            ).isEqualTo(FakeReminderNotifier.Call.ShowRunning(env.clock.now(), BreastSide.RIGHT))

            viewModel.onAction(FeedingAction.Stop)
            runCurrent()
            assertThat(env.notifier.calls.last()).isEqualTo(FakeReminderNotifier.Call.HideRunning())
        }

    @Test
    fun idle_showsTodaySummaryAndSuggestedSide() =
        vmTest {
            val (env, viewModel) = setup()
            env.feedings.setAll(
                listOf(
                    aFeeding(startedAt = env.clock.now() - 3.hours, leftDuration = 10.minutes),
                    aFeeding(
                        startedAt = env.clock.now() - 1.hours,
                        leftDuration = 12.minutes,
                        rightDuration = 8.minutes,
                    ),
                ),
            )
            advance(env, 60)

            val state = viewModel.state.value
            assertThat(state.summary.count).isEqualTo(2)
            assertThat(state.summary.total).isEqualTo(30.minutes)
            // Last feeding finished on the right side → left is suggested.
            assertThat(state.suggestedSide).isEqualTo(BreastSide.LEFT)
            assertThat(env.feedingSession.observeSuggestedNextSide(FixtureBabyId).first()).isEqualTo(BreastSide.LEFT)
        }

    @Test
    fun stop_withoutRunningSession_doesNothing() =
        vmTest {
            val (env, viewModel) = setup()
            viewModel.onAction(FeedingAction.Stop)
            runCurrent()
            assertThat(env.feedings.current).hasSize(0)
            assertThat(env.notifier.calls.filterIsInstance<FakeReminderNotifier.Call.ShowRunning>()).containsExactly()
        }

    @Test
    fun lastBottle_isTheMostRecentOneEvenAfterABreastfeed() =
        vmTest {
            val (env, viewModel) = setup()
            val now = env.clock.now()
            val older = Bottle(60.0, BottleUnit.ML, MilkType.EXPRESSED)
            val newer = Bottle(90.0, BottleUnit.ML, MilkType.FORMULA)
            env.feedings.setAll(
                listOf(
                    aFeeding(
                        id = RecordId("new"),
                        startedAt = now - 5.hours,
                        endedAt = now - 5.hours,
                    ).copy(bottle = newer),
                    aFeeding(
                        id = RecordId("old"),
                        startedAt = now - 9.hours,
                        endedAt = now - 9.hours,
                    ).copy(bottle = older),
                    aFeeding(id = RecordId("breast"), startedAt = now - 2.hours),
                ),
            )
            runCurrent()

            assertThat(viewModel.state.value.lastBottle).isEqualTo(newer)
        }

    @Test
    fun repeatBottle_logsItNowAndUndoRemovesIt() =
        vmTest {
            val (env, viewModel) = setup()
            val events = mutableListOf<FeedingEvent>()
            backgroundScope.launch { viewModel.events.collect { events += it } }
            val bottle = Bottle(90.0, BottleUnit.ML, MilkType.FORMULA)

            viewModel.onAction(FeedingAction.RepeatBottle(bottle))
            runCurrent()

            val saved = env.feedings.current.single()
            assertThat(saved.bottle).isEqualTo(bottle)
            assertThat(saved.startedAt).isEqualTo(env.clock.now())
            assertThat(events).hasSize(1)

            viewModel.undo(events.single())
            runCurrent()
            assertThat(env.feedings.current).hasSize(0)
        }

    @Test
    fun repeatBottle_doubleTap_logsOnce_butLaterTapLogsAgain() =
        vmTest {
            val (env, viewModel) = setup()
            val bottle = Bottle(90.0, BottleUnit.ML, null)

            viewModel.onAction(FeedingAction.RepeatBottle(bottle))
            viewModel.onAction(FeedingAction.RepeatBottle(bottle))
            runCurrent()
            assertThat(env.feedings.current).hasSize(1)

            advance(env, 3)
            viewModel.onAction(FeedingAction.RepeatBottle(bottle))
            runCurrent()
            assertThat(env.feedings.current).hasSize(2)
        }
}
