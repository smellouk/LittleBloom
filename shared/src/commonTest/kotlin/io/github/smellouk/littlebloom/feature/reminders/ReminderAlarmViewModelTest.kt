package io.github.smellouk.littlebloom.feature.reminders

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.feature.feeding.FakeAlarmScreenRequests
import io.github.smellouk.littlebloom.feature.feeding.FakeReminderActions
import io.github.smellouk.littlebloom.feature.feeding.FakeReminderNotifier
import io.github.smellouk.littlebloom.feature.feeding.TeamBEnv
import io.github.smellouk.littlebloom.feature.feeding.keepCollecting
import io.github.smellouk.littlebloom.feature.feeding.vmTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class ReminderAlarmViewModelTest {
    private class Setup(
        val env: TeamBEnv,
        val requests: FakeAlarmScreenRequests,
        val actions: FakeReminderActions,
        val viewModel: ReminderAlarmViewModel,
        val events: MutableList<ReminderAlarmEvent>,
    )

    private fun TestScope.setup(): Setup {
        val env = TeamBEnv(backgroundScope)
        val requests = FakeAlarmScreenRequests(open = true)
        val actions = FakeReminderActions()
        val viewModel =
            ReminderAlarmViewModel(
                requests,
                actions,
                env.notifier,
                env.activeBaby,
                env.feedingSession,
                env.feedings,
                env.clock,
                env.timeZone,
                env.settings,
                env.ticks.ticks,
            )
        keepCollecting(viewModel.state)
        val events = mutableListOf<ReminderAlarmEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        return Setup(env, requests, actions, viewModel, events)
    }

    @Test
    fun state_privateAlarm_hidesNameUntilUnlockAndHidesAgainWhenRelocked() =
        vmTest {
            val s = setup()
            s.requests.deviceLocked.value = true
            runCurrent()
            assertThat(s.viewModel.state.value.babyName).isEqualTo("Mila")
            s.env.settings.update { it.copy(showBabyNameOnLockScreen = false) }
            runCurrent()
            assertThat(s.viewModel.state.value.babyName).isEqualTo(null)
            s.requests.deviceLocked.value = false
            runCurrent()
            assertThat(s.viewModel.state.value.babyName).isEqualTo("Mila")
            s.requests.deviceLocked.value = true
            runCurrent()
            assertThat(s.viewModel.state.value.babyName).isEqualTo(null)
            s.viewModel.onAction(ReminderAlarmAction.Snooze)
            runCurrent()
            assertThat(s.events).containsExactly(ReminderAlarmEvent.Snoozed)
        }

    @Test
    fun state_showsLastFeedingAndSuggestedSide() =
        vmTest {
            val s = setup()
            s.env.feedings.setAll(
                listOf(aFeeding(startedAt = s.env.clock.now() - 2.hours - 30.minutes, leftDuration = 10.minutes)),
            )
            runCurrent()

            val state = s.viewModel.state.value
            assertThat(state.open).isTrue()
            assertThat(state.lastFeedingAgo).isEqualTo(2.hours + 30.minutes)
            assertThat(state.lastFeedingSide).isEqualTo(BreastSide.LEFT)
            assertThat(state.suggestedSide).isEqualTo(BreastSide.RIGHT)
        }

    @Test
    fun startLeft_startsFromReminder_clearsAlertAndCloses() =
        vmTest {
            val s = setup()

            s.viewModel.onAction(ReminderAlarmAction.StartFeeding(BreastSide.LEFT))
            runCurrent()

            assertThat(s.actions.started).containsExactly(BreastSide.LEFT)
            assertThat(s.env.notifier.calls).containsExactly(FakeReminderNotifier.Call.CancelReminder())
            assertThat(s.requests.closedCount).isEqualTo(1)
            assertThat(s.viewModel.state.value.open).isFalse()
            assertThat(s.events).containsExactly(ReminderAlarmEvent.FeedingStarted)
        }

    @Test
    fun snooze_isTenMinutesOneOff_andCloses() =
        vmTest {
            val s = setup()

            s.viewModel.onAction(ReminderAlarmAction.Snooze)
            runCurrent()

            assertThat(s.actions.snoozes).containsExactly(10.minutes)
            assertThat(s.actions.started).containsExactly()
            assertThat(s.requests.closedCount).isEqualTo(1)
            assertThat(s.events).containsExactly(ReminderAlarmEvent.Snoozed)
        }

    @Test
    fun dismiss_closesWithoutStartingOrSnoozing() =
        vmTest {
            val s = setup()

            s.viewModel.onAction(ReminderAlarmAction.Dismiss)
            runCurrent()

            assertThat(s.actions.started).containsExactly()
            assertThat(s.actions.snoozes).containsExactly()
            assertThat(s.env.notifier.calls).containsExactly(FakeReminderNotifier.Call.CancelReminder())
            assertThat(s.requests.closedCount).isEqualTo(1)
        }

    @Test
    fun reopened_afterClose_showsAgain() =
        vmTest {
            val s = setup()
            s.viewModel.onAction(ReminderAlarmAction.Dismiss)
            runCurrent()

            s.requests.open()
            runCurrent()

            assertThat(s.viewModel.state.value.open).isTrue()
        }
}
