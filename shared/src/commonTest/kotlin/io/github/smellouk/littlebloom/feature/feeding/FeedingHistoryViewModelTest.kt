package io.github.smellouk.littlebloom.feature.feeding

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.aFeeding
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class FeedingHistoryViewModelTest {
    private fun TestScope.setup(): Pair<TeamBEnv, FeedingHistoryViewModel> {
        val env = TeamBEnv(backgroundScope)
        val now = env.clock.now() // 2026-01-15 11:00 Berlin
        env.feedings.setAll(
            listOf(
                aFeeding(id = RecordId("a"), startedAt = now - 1.days - 2.hours, leftDuration = 10.minutes),
                aFeeding(
                    id = RecordId("b"),
                    startedAt = now - 3.hours,
                    leftDuration = 12.minutes,
                    rightDuration = 8.minutes,
                ),
                aFeeding(
                    id = RecordId("c"),
                    startedAt = now - 30.minutes,
                    leftDuration = 0.minutes,
                    rightDuration = 15.minutes,
                ),
            ),
        )
        val viewModel =
            FeedingHistoryViewModel(
                env.activeBaby,
                env.feedingHistory,
                env.feedingSession,
                env.feedings,
                env.clock,
                env.timeZone,
                env.ticks.ticks,
            )
        keepCollecting(viewModel.state)
        return env to viewModel
    }

    @Test
    fun today_groupsSessionsWithTotalsAndIntervals() =
        vmTest {
            val (_, viewModel) = setup()

            val state = viewModel.state.value
            assertThat(state.days).hasSize(1)
            val today = state.days.single()
            assertThat(today.date).isEqualTo(LocalDate(2026, 1, 15))
            assertThat(today.count).isEqualTo(2)
            assertThat(today.total).isEqualTo(35.minutes)
            assertThat(today.entries.map { it.id }).containsExactly("c", "b")
            assertThat(today.entries.first().sincePrevious).isEqualTo(150.minutes)
            assertThat(state.count).isEqualTo(2)
            assertThat(state.average).isEqualTo(17.5.minutes)
        }

    @Test
    fun weekFilter_includesEarlierDays() =
        vmTest {
            val (_, viewModel) = setup()

            viewModel.onAction(FeedingHistoryAction.SelectFilter(FeedingHistoryFilter.WEEK))
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.filter).isEqualTo(FeedingHistoryFilter.WEEK)
            assertThat(state.days.map { it.date }).containsExactly(LocalDate(2026, 1, 15), LocalDate(2026, 1, 14))
            assertThat(state.count).isEqualTo(3)
        }

    @Test
    fun customRange_reversedDates_areNormalized() =
        vmTest {
            val (_, viewModel) = setup()

            viewModel.onAction(FeedingHistoryAction.SetCustomRange(LocalDate(2026, 1, 14), LocalDate(2026, 1, 10)))
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.from).isEqualTo(LocalDate(2026, 1, 10))
            assertThat(state.to).isEqualTo(LocalDate(2026, 1, 14))
            assertThat(state.days.map { it.date }).containsExactly(LocalDate(2026, 1, 14))
        }

    @Test
    fun delete_thenUndo_restoresTheFeeding() =
        vmTest {
            val (env, viewModel) = setup()
            val events = mutableListOf<FeedingDeleted>()
            backgroundScope.launch { viewModel.events.collect { events += it } }

            viewModel.onAction(FeedingHistoryAction.Delete("b"))
            runCurrent()
            assertThat(env.feedings.current.map { it.id.value }).containsExactly("c", "a")
            assertThat(
                viewModel.state.value.days
                    .single()
                    .entries
                    .map { it.id },
            ).containsExactly("c")

            viewModel.undo(events.single())
            runCurrent()
            assertThat(env.feedings.current.map { it.id.value }).containsExactly("c", "b", "a")
            assertThat(env.feedings.deletedIds).isEmpty()
        }

    @Test
    fun todayFilter_followsTheDateAfterMidnight() =
        vmTest {
            val (env, viewModel) = setup()
            env.clock.advanceBy(14.hours) // 01:00 Berlin on Jan 16
            env.ticks.tick()
            runCurrent()

            val state = viewModel.state.value
            assertThat(state.from).isEqualTo(LocalDate(2026, 1, 16))
            assertThat(state.days).isEmpty()
        }
}
