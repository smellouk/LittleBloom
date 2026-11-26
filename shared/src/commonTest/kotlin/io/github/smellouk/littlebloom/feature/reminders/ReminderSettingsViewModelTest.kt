package io.github.smellouk.littlebloom.feature.reminders

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.feature.feeding.FakeNotificationPermissionRequester
import io.github.smellouk.littlebloom.feature.feeding.TeamBEnv
import io.github.smellouk.littlebloom.feature.feeding.keepCollecting
import io.github.smellouk.littlebloom.feature.feeding.vmTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ReminderSettingsViewModelTest {
    private fun TestScope.setup(
        plan: ReminderPlan = ReminderPlan.Initial,
        permission: FakeNotificationPermissionRequester = FakeNotificationPermissionRequester(),
    ): Pair<TeamBEnv, ReminderSettingsViewModel> {
        val env = TeamBEnv(backgroundScope)
        env.reminders.plan.value = plan
        val viewModel =
            ReminderSettingsViewModel(
                env.activeBaby,
                env.reminders,
                env.reminderStatus,
                permission,
                env.clock,
                env.timeZone,
                env.ticks.ticks,
            )
        keepCollecting(viewModel.state)
        return env to viewModel
    }

    @Test
    fun parseInterval_validatesRanges() {
        assertThat(ReminderSettingsViewModel.parseInterval("2", "30")).isEqualTo(2.hours + 30.minutes)
        assertThat(ReminderSettingsViewModel.parseInterval("", "45")).isEqualTo(45.minutes)
        assertThat(ReminderSettingsViewModel.parseInterval("3", "")).isEqualTo(3.hours)
        assertThat(ReminderSettingsViewModel.parseInterval("0", "0")).isNull()
        assertThat(ReminderSettingsViewModel.parseInterval("", "")).isNull()
        assertThat(ReminderSettingsViewModel.parseInterval("2", "60")).isNull()
        assertThat(ReminderSettingsViewModel.parseInterval("25", "0")).isNull()
        assertThat(ReminderSettingsViewModel.parseInterval("24", "30")).isNull()
    }

    @Test
    fun initialState_hasNoDefaultInterval() =
        vmTest {
            val (_, viewModel) = setup()

            val state = viewModel.state.value
            assertThat(state.intervalHours).isEqualTo("")
            assertThat(state.intervalMinutes).isEqualTo("")
            assertThat(state.interval).isNull()
            assertThat(state.enabled).isFalse()
            assertThat(state.status.line).isEqualTo(ReminderLine.NotSetUp)
        }

    @Test
    fun enable_withoutIntervalOrTime_showsErrorAndStaysOff() =
        vmTest {
            val (env, viewModel) = setup()

            viewModel.onAction(ReminderSettingsAction.SetEnabled(true))
            runCurrent()

            assertThat(viewModel.state.value.enableError).isTrue()
            assertThat(env.reminders.plan.value.enabled).isFalse()
        }

    @Test
    fun interval_thenEnable_savesPlanAndAsksForNotifications() =
        vmTest {
            val permission = FakeNotificationPermissionRequester(granted = false)
            val (env, viewModel) = setup(permission = permission)

            viewModel.onAction(ReminderSettingsAction.IntervalHoursChanged("2"))
            viewModel.onAction(ReminderSettingsAction.IntervalMinutesChanged("30"))
            runCurrent()
            viewModel.onAction(ReminderSettingsAction.SetEnabled(true))
            runCurrent()

            val plan = env.reminders.plan.value
            assertThat(plan.interval).isEqualTo(2.hours + 30.minutes)
            assertThat(plan.enabled).isTrue()
            assertThat(permission.requestCount).isEqualTo(1)
            assertThat(viewModel.state.value.enableError).isFalse()
        }

    @Test
    fun invalidInterval_isShownAndNotSaved() =
        vmTest {
            val (env, viewModel) = setup()

            viewModel.onAction(ReminderSettingsAction.IntervalMinutesChanged("75"))
            runCurrent()

            assertThat(viewModel.state.value.intervalInvalid).isTrue()
            assertThat(env.reminders.plan.value.interval).isNull()
        }

    @Test
    fun enabledWithInterval_andFeeding_showsNextReminder() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(enabled = true, interval = 3.hours))
            env.feedings.setAll(listOf(aFeeding(startedAt = env.clock.now() - 1.hours)))
            env.ticks.tick()
            runCurrent()

            val line = viewModel.state.value.status.line
            assertThat(line).isInstanceOf(ReminderLine.Scheduled::class)
            // Started 09:00 UTC + 3 h = 12:00 UTC = 13:00 Berlin.
            assertThat((line as ReminderLine.Scheduled).at.time).isEqualTo(LocalTime(13, 0))
        }

    @Test
    fun switchToFixed_clearsInterval_andAddTimeSavesSortedTimes() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(enabled = true, interval = 3.hours))

            viewModel.onAction(ReminderSettingsAction.SelectMode(ReminderMode.FIXED))
            runCurrent()
            assertThat(env.reminders.plan.value.interval).isNull()
            assertThat(viewModel.state.value.mode).isEqualTo(ReminderMode.FIXED)

            viewModel.onAction(ReminderSettingsAction.AddFixedTime(LocalTime(14, 0)))
            runCurrent()
            viewModel.onAction(ReminderSettingsAction.AddFixedTime(LocalTime(6, 30)))
            runCurrent()
            viewModel.onAction(ReminderSettingsAction.AddFixedTime(LocalTime(14, 0)))
            runCurrent()
            assertThat(env.reminders.plan.value.fixedTimes).containsExactly(LocalTime(6, 30), LocalTime(14, 0))

            viewModel.onAction(ReminderSettingsAction.RemoveFixedTime(LocalTime(6, 30)))
            runCurrent()
            assertThat(env.reminders.plan.value.fixedTimes).containsExactly(LocalTime(14, 0))

            // Back to interval: the previous interval input is restored, fixed times are cleared.
            viewModel.onAction(ReminderSettingsAction.SelectMode(ReminderMode.INTERVAL))
            runCurrent()
            assertThat(env.reminders.plan.value.interval).isEqualTo(3.hours)
            assertThat(env.reminders.plan.value.fixedTimes).containsExactly()
        }

    @Test
    fun anchor_isSaved() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(interval = 2.hours))

            viewModel.onAction(ReminderSettingsAction.AnchorChanged(IntervalAnchor.END))
            runCurrent()

            assertThat(env.reminders.plan.value.intervalAnchor).isEqualTo(IntervalAnchor.END)
        }

    @Test
    fun pausePresets_nameTheirEndPoints() =
        vmTest {
            val (_, viewModel) = setup(plan = ReminderPlan(enabled = true, interval = 2.hours))
            // Now: 2026-01-15 11:00 Berlin.

            assertThat(viewModel.state.value.pauseEnds).isEqualTo(
                mapOf(
                    PausePreset.ONE_HOUR to LocalDateTime(2026, 1, 15, 12, 0),
                    PausePreset.UNTIL_SIX to LocalDateTime(2026, 1, 16, 6, 0),
                    PausePreset.UNTIL_TOMORROW to LocalDateTime(2026, 1, 16, 0, 0),
                ),
            )
        }

    @Test
    fun pausePresets_andResume() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(enabled = true, interval = 2.hours))
            // Now: 2026-01-15 10:00 UTC = 11:00 Berlin.

            viewModel.onAction(ReminderSettingsAction.Pause(PausePreset.ONE_HOUR))
            runCurrent()
            assertThat(env.reminders.plan.value.pausedUntil).isEqualTo(Instant.parse("2026-01-15T11:00:00Z"))

            viewModel.onAction(ReminderSettingsAction.Pause(PausePreset.UNTIL_SIX))
            runCurrent()
            assertThat(env.reminders.plan.value.pausedUntil).isEqualTo(Instant.parse("2026-01-16T05:00:00Z"))

            viewModel.onAction(ReminderSettingsAction.Pause(PausePreset.UNTIL_TOMORROW))
            runCurrent()
            assertThat(env.reminders.plan.value.pausedUntil).isEqualTo(Instant.parse("2026-01-15T23:00:00Z"))
            assertThat(viewModel.state.value.status.line).isInstanceOf(ReminderLine.Paused::class)

            viewModel.onAction(ReminderSettingsAction.Resume)
            runCurrent()
            assertThat(env.reminders.plan.value.pausedUntil).isNull()
            assertThat(viewModel.state.value.pausedUntil).isNull()
        }

    @Test
    fun healthIssues_openTheMatchingSettings() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(enabled = true, interval = 2.hours))
            env.health.issues.value = listOf(ReminderIssue.EXACT_ALARMS_DENIED)
            runCurrent()

            assertThat(viewModel.state.value.bannerIssues).containsExactly(ReminderIssue.EXACT_ALARMS_DENIED)
            viewModel.onAction(ReminderSettingsAction.OpenIssueSettings(ReminderIssue.EXACT_ALARMS_DENIED))
            viewModel.onAction(ReminderSettingsAction.Resumed)

            assertThat(env.health.openedSettings).containsExactly(ReminderIssue.EXACT_ALARMS_DENIED)
            assertThat(env.health.refreshCount).isEqualTo(1)
        }

    @Test
    fun disable_turnsRemindersOff() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(enabled = true, interval = 2.hours))

            viewModel.onAction(ReminderSettingsAction.SetEnabled(false))
            runCurrent()

            assertThat(env.reminders.plan.value.enabled).isFalse()
            assertThat(viewModel.state.value.status.line).isEqualTo(ReminderLine.Off)
        }

    @Test
    fun selectMode_alreadyActive_keepsSavedTimes() =
        vmTest {
            val (env, viewModel) = setup(plan = ReminderPlan(enabled = true, fixedTimes = listOf(LocalTime(6, 0))))
            viewModel.onAction(ReminderSettingsAction.AddFixedTime(LocalTime(14, 0)))
            runCurrent()

            viewModel.onAction(ReminderSettingsAction.SelectMode(ReminderMode.FIXED))
            runCurrent()

            assertThat(env.reminders.plan.value.fixedTimes).containsExactly(LocalTime(6, 0), LocalTime(14, 0))
        }

    @Test
    fun notificationsDenied_bannerKeepsSettingsLink() =
        vmTest {
            val (env, viewModel) =
                setup(
                    plan = ReminderPlan(enabled = true, interval = 2.hours),
                    permission = FakeNotificationPermissionRequester(granted = false, grantOnRequest = false),
                )
            env.health.issues.value = listOf(ReminderIssue.NOTIFICATIONS_DISABLED)
            runCurrent()

            assertThat(viewModel.state.value.notificationsGranted).isFalse()
            assertThat(viewModel.state.value.bannerIssues).containsExactly(ReminderIssue.NOTIFICATIONS_DISABLED)
        }
}
