package io.github.smellouk.littlebloom.feature.home

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aDiaper
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aMeasurement
import io.github.smellouk.littlebloom.core.testing.anObservation
import io.github.smellouk.littlebloom.feature.feeding.FeedingSaved
import io.github.smellouk.littlebloom.feature.feeding.SnackbarMessage
import io.github.smellouk.littlebloom.feature.feeding.TeamBEnv
import io.github.smellouk.littlebloom.feature.feeding.keepCollecting
import io.github.smellouk.littlebloom.feature.feeding.vmTest
import io.github.smellouk.littlebloom.feature.reminders.ReminderCardAction
import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class HomeViewModelTest {
    private class Setup(
        val env: TeamBEnv,
        val viewModel: HomeViewModel,
        val events: MutableList<SnackbarMessage>,
    )

    private fun TestScope.setup(prepare: TeamBEnv.() -> Unit = {}): Setup {
        val env = TeamBEnv(backgroundScope)
        env.prepare()
        val viewModel =
            HomeViewModel(
                babyRepository = env.babies,
                settingsRepository = env.settings,
                feedingSession = env.feedingSession,
                feedingRepository = env.feedings,
                sleepSession = env.sleepSession,
                observeDailySummary = env.dailySummary,
                reminderStatus = env.reminderStatus,
                observationRepository = env.observations,
                whatsNew = env.whatsNew(),
                notificationSync = env.notificationSync,
                clock = env.clock,
                timeZoneProvider = env.timeZone,
                ticks = env.ticks.ticks,
            )
        keepCollecting(viewModel.state)
        val events = mutableListOf<SnackbarMessage>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        return Setup(env, viewModel, events)
    }

    @Test
    fun empty_firstDay_showsZeroStatsAndNoFeeding() =
        vmTest {
            val s = setup()

            val state = s.viewModel.state.value
            assertThat(state.lastFeeding).isNull()
            assertThat(state.running).isNull()
            assertThat(state.suggestedSide).isNull()
            assertThat(state.stats.feedings).isEqualTo(0)
            assertThat(state.stats.weightGrams).isNull()
            assertThat(state.recentObservations).hasSize(0)
            assertThat(state.reminder.line).isEqualTo(ReminderLine.NotSetUp)
            assertThat(state.whatsNewVersions).hasSize(0)
        }

    @Test
    fun typical_showsBabyAgeLastFeedingAndTodayStats() =
        vmTest {
            val s =
                setup {
                    babies.baby.value = aBaby(birthDate = LocalDate(2025, 12, 10))
                    val now = clock.now()
                    feedings.setAll(
                        listOf(
                            aFeeding(
                                startedAt = now - 2.hours - 10.minutes,
                                leftDuration = 12.minutes,
                                rightDuration = 8.minutes,
                            ),
                        ),
                    )
                    diapers.setAll(
                        listOf(aDiaper(kind = DiaperKind.WET), aDiaper(at = now - 2.hours, kind = DiaperKind.BOTH)),
                    )
                    measurements.setAll(listOf(aMeasurement(weightGrams = 4210)))
                    observations.setAll(listOf(anObservation()))
                }

            val state = s.viewModel.state.value
            assertThat(state.babyName).isEqualTo("Mila")
            assertThat(state.babyAge).isEqualTo(BabyAge(5, AgeUnit.WEEKS))
            assertThat(state.lastFeeding!!.sinceStart).isEqualTo(2.hours + 10.minutes)
            assertThat(state.lastFeeding!!.left).isEqualTo(12.minutes)
            assertThat(state.suggestedSide).isEqualTo(BreastSide.LEFT)
            assertThat(state.stats.feedings).isEqualTo(1)
            assertThat(state.stats.wet).isEqualTo(2)
            assertThat(state.stats.dirty).isEqualTo(1)
            assertThat(state.stats.weightGrams).isEqualTo(4210)
            assertThat(state.recentObservations).hasSize(1)
        }

    @Test
    fun startThenStop_fromHome_emitsUndoableSaveAndUndoResumes() =
        vmTest {
            val s = setup()

            s.viewModel.onAction(HomeAction.StartFeeding(BreastSide.RIGHT))
            runCurrent()
            assertThat(
                s.viewModel.state.value.running!!
                    .side,
            ).isEqualTo(BreastSide.RIGHT)

            s.env.clock.advanceBy(20.minutes)
            s.viewModel.onAction(HomeAction.SwitchSide)
            runCurrent()
            assertThat(
                s.viewModel.state.value.running!!
                    .side,
            ).isEqualTo(BreastSide.LEFT)

            s.viewModel.onAction(HomeAction.StopFeeding)
            runCurrent()
            assertThat(s.viewModel.state.value.running).isNull()
            val saved = s.events.single() as FeedingSaved
            assertThat(saved.stopped.rightDuration).isEqualTo(20.minutes)

            s.viewModel.undo(saved)
            runCurrent()
            assertThat(s.viewModel.state.value.running).isNotNull()
        }

    @Test
    fun timeSinceLastFeeding_updatesOnTick() =
        vmTest {
            val s = setup { feedings.setAll(listOf(aFeeding(startedAt = clock.now() - 1.hours))) }

            s.env.clock.advanceBy(30.seconds)
            s.env.ticks.tick()
            runCurrent()

            assertThat(
                s.viewModel.state.value.lastFeeding!!
                    .sinceStart,
            ).isEqualTo(1.hours + 30.seconds)
        }

    @Test
    fun startAndStopSleep_savesWithDuration() =
        vmTest {
            val s = setup()

            s.viewModel.onAction(HomeAction.StartSleep)
            runCurrent()
            assertThat(s.viewModel.state.value.sleepRunning).isEqualTo(0.seconds)

            s.env.clock.advanceBy(40.minutes)
            s.viewModel.onAction(HomeAction.StopSleep)
            runCurrent()
            assertThat(s.viewModel.state.value.sleepRunning).isNull()
            assertThat(
                s.env.sleeps.current
                    .single()
                    .endedAt,
            ).isEqualTo(s.env.clock.now())
            assertThat(s.events.map { (it as SleepMessage).stoppedAfter }).containsExactly(null, 40.minutes)
        }

    @Test
    fun remindersOff_turnOnFromCard_enablesConfiguredPlan() =
        vmTest {
            val s = setup { reminders.plan.value = ReminderPlan(enabled = false, interval = 3.hours) }
            assertThat(s.viewModel.state.value.reminder.line).isEqualTo(ReminderLine.Off)

            s.viewModel.onAction(HomeAction.Reminder(ReminderCardAction.TurnOn))
            runCurrent()

            assertThat(s.env.reminders.plan.value.enabled).isTrue()
            assertThat(s.viewModel.state.value.reminder.line).isInstanceOf(ReminderLine.NoneScheduled::class)
        }

    @Test
    fun permissionProblem_isShownOnlyWhileRemindersAreOn() =
        vmTest {
            val s =
                setup {
                    health.issues.value = listOf(ReminderIssue.NOTIFICATIONS_DISABLED)
                    reminders.plan.value = ReminderPlan(enabled = false, interval = 3.hours)
                }
            assertThat(s.viewModel.state.value.reminder.showDeliveryProblems).isEqualTo(false)

            s.env.reminders.plan.value = ReminderPlan(enabled = true, interval = 3.hours)
            runCurrent()
            assertThat(s.viewModel.state.value.reminder.showDeliveryProblems).isTrue()
        }

    @Test
    fun whatsNew_dismiss_marksSeen() =
        vmTest {
            val s =
                setup {
                    settings.settings.value =
                        AppSettings(onboardingStep = OnboardingStep.DONE, lastSeenVersionCode = 90)
                }
            assertThat(s.viewModel.state.value.whatsNewVersions).containsExactly(100)

            s.viewModel.onAction(HomeAction.DismissWhatsNew)
            runCurrent()

            assertThat(s.viewModel.state.value.whatsNewVersions).hasSize(0)
            assertThat(s.env.settings.settings.value.lastSeenVersionCode).isEqualTo(100)
        }

    @Test
    fun toggleNight_switchesBetweenNightAndSystem() =
        vmTest {
            val s = setup()

            s.viewModel.onAction(HomeAction.ToggleNight)
            runCurrent()
            assertThat(s.env.settings.settings.value.themeMode).isEqualTo(ThemeMode.NIGHT)
            assertThat(s.viewModel.state.value.isNight).isTrue()

            s.viewModel.onAction(HomeAction.ToggleNight)
            runCurrent()
            assertThat(s.env.settings.settings.value.themeMode).isEqualTo(ThemeMode.SYSTEM)
        }

    @Test
    fun whatsNewCard_buildsFromEntries() {
        val entries =
            parseWhatsNew(
                """[{"versionCode":100,"versionName":"0.1.0","date":"2026-11-25","items":["Hello! World.","Two"]}]""",
            )
        assertThat(
            whatsNewCard(entries, listOf(100)),
        ).isEqualTo(WhatsNewCardUi("0.1.0", listOf("Hello! World.", "Two")))
        assertThat(whatsNewCard(entries, listOf(101))).isNull()
        assertThat(splitWhatsNewItem("Hello! World.")).isEqualTo("Hello!" to "World.")
        assertThat(splitWhatsNewItem("Only one sentence.")).isEqualTo("Only one sentence" to "")
    }

    @Test
    fun firstHomeVisit_recordsFirstUse() =
        vmTest {
            val s = setup()
            runCurrent()

            assertThat(s.env.settings.settings.value.firstUseAt).isEqualTo(s.env.clock.now())
            assertThat(s.viewModel.state.value.showBackupTip).isFalse()
        }

    @Test
    fun dismissBackupTip_persists() =
        vmTest {
            val s = setup()
            s.viewModel.onAction(HomeAction.DismissBackupTip)
            runCurrent()

            assertThat(s.env.settings.settings.value.backupTipDismissed).isTrue()
        }

    @Test
    fun shouldShowBackupTip_afterSevenDaysWithoutRecentBackup() {
        val now = Instant.parse("2026-11-25T12:00:00Z")
        val week = AppSettings(firstUseAt = now - 7.days)
        assertThat(AppSettings().shouldShowBackupTip(now)).isFalse()
        assertThat(AppSettings(firstUseAt = now - 6.days).shouldShowBackupTip(now)).isFalse()
        assertThat(week.shouldShowBackupTip(now)).isTrue()
        assertThat(week.copy(backupTipDismissed = true).shouldShowBackupTip(now)).isFalse()
        assertThat(week.copy(lastBackupAt = now - 1.days).shouldShowBackupTip(now)).isFalse()
        assertThat(week.copy(lastBackupAt = now - 8.days).shouldShowBackupTip(now)).isTrue()
        assertThat(
            week.copy(lastBackupAt = now - 30.days, backupReminderInterval = null).shouldShowBackupTip(now),
        ).isFalse()
    }
}
