package io.github.smellouk.littlebloom.feature.diaper

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.aDiaper
import io.github.smellouk.littlebloom.feature.feeding.TeamBEnv
import io.github.smellouk.littlebloom.feature.feeding.keepCollecting
import io.github.smellouk.littlebloom.feature.feeding.vmTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DiaperViewModelsTest {
    @Test
    fun log_wet_savesNowAndEmitsUndoableEvent() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = DiaperLogViewModel(env.activeBaby, env.diapers, env.clock, env.timeZone, env.ticks.ticks)
            keepCollecting(viewModel.state)
            val events = mutableListOf<DiaperSaved>()
            backgroundScope.launch { viewModel.events.collect { events += it } }

            assertThat(viewModel.state.value.time).isEqualTo(LocalTime(11, 0))
            viewModel.onAction(DiaperLogAction.Log(DiaperKind.WET))
            runCurrent()

            val diaper = env.diapers.current.single()
            assertThat(diaper.kind).isEqualTo(DiaperKind.WET)
            assertThat(diaper.at).isEqualTo(env.clock.now())
            assertThat(events.single().time).isEqualTo(LocalTime(11, 0))

            viewModel.undo(events.single())
            runCurrent()
            assertThat(env.diapers.current).isEmpty()
        }

    @Test
    fun log_withShortcutAndNote_usesAdjustedTime() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = DiaperLogViewModel(env.activeBaby, env.diapers, env.clock, env.timeZone, env.ticks.ticks)
            keepCollecting(viewModel.state)

            viewModel.onAction(DiaperLogAction.ToggleExpanded)
            viewModel.onAction(DiaperLogAction.MinutesAgo(15))
            viewModel.onAction(DiaperLogAction.NoteChanged("Leaked"))
            runCurrent()
            assertThat(viewModel.state.value.isNow).isFalse()
            assertThat(viewModel.state.value.time).isEqualTo(LocalTime(10, 45))

            viewModel.onAction(DiaperLogAction.Log(DiaperKind.BOTH))
            runCurrent()

            val diaper = env.diapers.current.single()
            assertThat(diaper.at).isEqualTo(env.clock.now() - 15.minutes)
            assertThat(diaper.note).isEqualTo("Leaked")
            // The sheet starts fresh afterwards.
            assertThat(viewModel.state.value.isNow).isTrue()
            assertThat(viewModel.state.value.expanded).isFalse()
        }

    @Test
    fun pickTime_inTheFuture_meansYesterday() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val viewModel = DiaperLogViewModel(env.activeBaby, env.diapers, env.clock, env.timeZone, env.ticks.ticks)
            keepCollecting(viewModel.state)

            viewModel.onAction(DiaperLogAction.PickTime(LocalTime(23, 30)))
            viewModel.onAction(DiaperLogAction.Log(DiaperKind.DIRTY))
            runCurrent()

            assertThat(
                env.diapers.current
                    .single()
                    .at,
            ).isEqualTo(Instant.parse("2026-01-14T22:30:00Z"))
        }

    @Test
    fun history_groupsByDayWithCounts_andDeleteUndo() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val now = env.clock.now()
            env.diapers.setAll(
                listOf(
                    aDiaper(id = RecordId("a"), at = now - 10.minutes, kind = DiaperKind.WET),
                    aDiaper(id = RecordId("b"), at = now - 20.minutes, kind = DiaperKind.BOTH),
                    aDiaper(id = RecordId("c"), at = now - 1.days, kind = DiaperKind.DIRTY),
                ),
            )
            val viewModel = DiaperHistoryViewModel(env.activeBaby, env.diapers, env.clock, env.timeZone)
            keepCollecting(viewModel.state)
            val events = mutableListOf<DiaperDeleted>()
            backgroundScope.launch { viewModel.events.collect { events += it } }

            val days = viewModel.state.value.days
            assertThat(days.map { it.date }).containsExactly(LocalDate(2026, 1, 15), LocalDate(2026, 1, 14))
            assertThat(days.first().wet).isEqualTo(2)
            assertThat(days.first().dirty).isEqualTo(1)

            viewModel.onAction(DiaperHistoryAction.Delete("b"))
            runCurrent()
            assertThat(env.diapers.current).hasSize(2)
            viewModel.undo(events.single())
            runCurrent()
            assertThat(env.diapers.current).hasSize(3)
        }

    @Test
    fun edit_changesKindAndRejectsFuture() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val original = aDiaper(id = RecordId("d"), at = env.clock.now() - 30.minutes, kind = DiaperKind.WET)
            env.diapers.setAll(listOf(original))
            val viewModel = DiaperEditViewModel("d", env.activeBaby, env.diapers, env.clock, env.timeZone)
            runCurrent()

            viewModel.onAction(DiaperEditAction.TimeChanged(LocalTime(12, 0))) // after now (11:00)
            viewModel.onAction(DiaperEditAction.Save)
            runCurrent()
            assertThat(viewModel.state.value.futureError).isTrue()

            viewModel.onAction(DiaperEditAction.TimeChanged(LocalTime(10, 30)))
            viewModel.onAction(DiaperEditAction.KindChanged(DiaperKind.DIRTY))
            viewModel.onAction(DiaperEditAction.Save)
            runCurrent()

            val saved = env.diapers.current.single()
            assertThat(saved.kind).isEqualTo(DiaperKind.DIRTY)
            assertThat(saved.at).isEqualTo(original.at)
        }
}
