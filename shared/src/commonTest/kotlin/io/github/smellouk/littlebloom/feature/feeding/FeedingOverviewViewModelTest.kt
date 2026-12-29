package io.github.smellouk.littlebloom.feature.feeding

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.aFeeding
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class FeedingOverviewViewModelTest {
    @Test
    fun state_followsRecordsAndMidnight() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel =
                FeedingOverviewViewModel(
                    env.activeBaby,
                    env.feedingOverview,
                    env.clock,
                    env.timeZone,
                    env.ticks.ticks,
                )
            keepCollecting(viewModel.state)
            assertThat(viewModel.state.value.overview).isNotNull()
            val firstDay = viewModel.state.value.today
            val start = env.clock.now() - 2.hours

            env.feedings.setAll(
                listOf(
                    aFeeding(id = RecordId("breast"), startedAt = start - 3.hours),
                    aFeeding(
                        id = RecordId("bottle"),
                        startedAt = start,
                    ).copy(bottle = Bottle(90.0, BottleUnit.ML, null)),
                ),
            )
            runCurrent()

            val overview = viewModel.state.value.overview!!
            assertThat(overview.breastCount).isEqualTo(1)
            assertThat(overview.bottleMl).isEqualTo(90.0)

            env.clock.advanceBy(1.days)
            env.ticks.tick()
            runCurrent()

            assertThat(
                viewModel.state.value.today
                    .toEpochDays(),
            ).isEqualTo(firstDay.toEpochDays() + 1)
        }
}
