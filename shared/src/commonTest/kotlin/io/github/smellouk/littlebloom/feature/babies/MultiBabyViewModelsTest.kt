package io.github.smellouk.littlebloom.feature.babies

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aDiaper
import io.github.smellouk.littlebloom.core.testing.aSecondBaby
import io.github.smellouk.littlebloom.feature.diaper.DiaperLogAction
import io.github.smellouk.littlebloom.feature.diaper.DiaperLogViewModel
import io.github.smellouk.littlebloom.feature.feeding.FakeAlarmScreenRequests
import io.github.smellouk.littlebloom.feature.feeding.FakeReminderActions
import io.github.smellouk.littlebloom.feature.feeding.FakeReminderNotifier
import io.github.smellouk.littlebloom.feature.feeding.FeedingAction
import io.github.smellouk.littlebloom.feature.feeding.FeedingBarViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingViewModel
import io.github.smellouk.littlebloom.feature.feeding.TeamBEnv
import io.github.smellouk.littlebloom.feature.feeding.keepCollecting
import io.github.smellouk.littlebloom.feature.feeding.vmTest
import io.github.smellouk.littlebloom.feature.home.HomeViewModel
import io.github.smellouk.littlebloom.feature.reminders.ReminderAlarmAction
import io.github.smellouk.littlebloom.feature.reminders.ReminderAlarmViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/** PRD FR-25: the switcher, per-baby screens, tandem feeds and Settings → Babies. */
class MultiBabyViewModelsTest {
    private fun TestScope.twins(): TeamBEnv =
        TeamBEnv(backgroundScope).apply { babies.babies.value = listOf(aBaby(), aSecondBaby()) }

    private fun TestScope.switcher(env: TeamBEnv) =
        BabySwitcherViewModel(
            env.activeBaby,
            env.feedingSession,
            env.sleepSession,
            env.clock,
            env.timeZone,
            env.ticks.ticks,
        ).also { keepCollecting(it.state) }

    private fun TestScope.home(env: TeamBEnv) =
        HomeViewModel(
            activeBaby = env.activeBaby,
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
        ).also { keepCollecting(it.state) }

    private fun TestScope.feedingBar(env: TeamBEnv) =
        FeedingBarViewModel(
            env.activeBaby,
            env.feedings,
            env.clock,
            env.timeZone,
            env.ticks.ticks,
        ).also { keepCollecting(it.strips) }

    private fun TestScope.feeding(env: TeamBEnv) =
        FeedingViewModel(
            env.activeBaby,
            env.feedingSession,
            env.dailySummary,
            env.reminderStatus,
            env.notificationSync,
            env.clock,
            env.timeZone,
            env.ticks.ticks,
        ).also { keepCollecting(it.state) }

    // --- Switcher ---

    @Test
    fun switcher_singleBaby_isHiddenAndCannotOpen() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val vm = switcher(env)

            vm.onAction(BabySwitcherAction.Open)

            assertThat(vm.state.value.isMulti).isFalse()
            assertThat(vm.state.value.sheetOpen).isFalse()
            assertThat(vm.state.value.swapTarget).isNull()
        }

    @Test
    fun switcher_selectBaby_switchesActiveBabyAndClosesSheet() =
        vmTest {
            val env = twins()
            val vm = switcher(env)
            vm.onAction(BabySwitcherAction.Open)
            assertThat(vm.state.value.sheetOpen).isTrue()

            vm.onAction(BabySwitcherAction.Select(SecondBabyId.value))
            runCurrent()

            assertThat(vm.state.value.sheetOpen).isFalse()
            assertThat(
                vm.state.value.active
                    ?.name,
            ).isEqualTo("Leo")
            assertThat(env.activeBaby.activeBabyId()).isEqualTo(SecondBabyId)
        }

    @Test
    fun switcher_twoBabies_swapShowsTheOther() =
        vmTest {
            val env = twins()
            val vm = switcher(env)
            assertThat(
                vm.state.value.swapTarget
                    ?.name,
            ).isEqualTo("Leo")

            vm.onAction(BabySwitcherAction.Swap)
            runCurrent()

            assertThat(
                vm.state.value.active
                    ?.name,
            ).isEqualTo("Leo")
            assertThat(
                vm.state.value.swapTarget
                    ?.name,
            ).isEqualTo("Mila")
        }

    @Test
    fun switcher_showsRunningFeedOfEachBaby() =
        vmTest {
            val env = twins()
            val vm = switcher(env)
            env.feedingSession.start(SecondBabyId, BreastSide.LEFT)
            runCurrent()

            val items = vm.state.value.babies
            assertThat(items.first { it.id == FixtureBabyId.value }.feedingElapsed).isNull()
            assertThat(items.first { it.id == SecondBabyId.value }.feedingElapsed).isNotNull()
        }

    // --- Data never leaks between babies ---

    @Test
    fun home_switchingBaby_showsOnlyThatBabysData() =
        vmTest {
            val env = twins()
            env.diapers.setAll(listOf(aDiaper(), aDiaper(babyId = SecondBabyId), aDiaper(babyId = SecondBabyId)))
            val vm = home(env)
            assertThat(vm.state.value.babyName).isEqualTo("Mila")
            assertThat(vm.state.value.stats.wet).isEqualTo(1)

            env.activeBaby.select(SecondBabyId)
            runCurrent()

            assertThat(vm.state.value.babyName).isEqualTo("Leo")
            assertThat(vm.state.value.stats.wet).isEqualTo(2)
        }

    @Test
    fun feedingBar_tandemFeeds_stripPerBabyActiveFirstWithNames() =
        vmTest {
            val env = twins()
            val vm = feedingBar(env)
            env.feedingSession.start(SecondBabyId, BreastSide.RIGHT)
            env.feedingSession.start(FixtureBabyId, BreastSide.LEFT)
            runCurrent()

            assertThat(vm.strips.value.map { it.babyName }).containsExactly("Mila", "Leo")
        }

    @Test
    fun feedingBar_singleBaby_stripHasNoName() =
        vmTest {
            val env = TeamBEnv(backgroundScope)
            val vm = feedingBar(env)
            env.feedingSession.start(FixtureBabyId, BreastSide.RIGHT)
            runCurrent()

            assertThat(
                vm.strips.value
                    .single()
                    .babyName,
            ).isNull()
        }

    @Test
    fun feedingBar_openOtherBaby_selectsThatBaby() =
        vmTest {
            val env = twins()
            val vm = feedingBar(env)
            var opened = false

            vm.open(SecondBabyId.value) { opened = true }
            runCurrent()

            assertThat(env.activeBaby.activeBabyId()).isEqualTo(SecondBabyId)
            assertThat(opened).isTrue()
        }

    @Test
    fun feeding_startForSecondBaby_keepsFirstBabysFeedRunning() =
        vmTest {
            val env = twins()
            val vm = feeding(env)
            vm.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()

            env.activeBaby.select(SecondBabyId)
            runCurrent()
            assertThat(vm.state.value.running).isNull()
            vm.onAction(FeedingAction.Start(BreastSide.RIGHT))
            runCurrent()

            assertThat(env.feedings.observeRunning(FixtureBabyId).first()).isNotNull()
            assertThat(
                env.feedings
                    .observeRunning(SecondBabyId)
                    .first()
                    ?.activeSide,
            ).isEqualTo(BreastSide.RIGHT)
            assertThat(
                vm.state.value.running
                    ?.side,
            ).isEqualTo(BreastSide.RIGHT)
        }

    @Test
    fun notificationSync_tandemFeeds_namedNotificationPerBaby() =
        vmTest {
            val env = twins()
            env.notificationSync.start()
            env.feedingSession.start(FixtureBabyId, BreastSide.LEFT)
            env.feedingSession.start(SecondBabyId, null)
            runCurrent()
            env.feedingSession.stop(FixtureBabyId)
            runCurrent()

            val calls = env.notifier.calls
            assertThat(calls.filterIsInstance<FakeReminderNotifier.Call.ShowRunning>().map { it.babyName to it.babyId })
                .containsExactly("Mila" to FixtureBabyId, "Leo" to SecondBabyId)
            assertThat(calls.last()).isEqualTo(FakeReminderNotifier.Call.HideRunning(FixtureBabyId))
        }

    @Test
    fun timerNotification_tandemFeeds_opensCorrectBabyAndIgnoresFinishedSession() =
        vmTest {
            val env = twins()
            env.feedingSession.start(FixtureBabyId, null)
            val second = env.feedingSession.start(SecondBabyId, BreastSide.LEFT)
            try {
                env.notificationSync.openTimer(second.id.value)
                assertThat(env.activeBaby.activeBabyId()).isEqualTo(SecondBabyId)
                assertThat(PendingAppIntent.openFeedingTimer.value).isTrue()
                PendingAppIntent.feedingTimerOpened()

                env.feedingSession.stop(SecondBabyId)
                env.activeBaby.select(FixtureBabyId)
                env.notificationSync.openTimer(second.id.value)
                assertThat(env.activeBaby.activeBabyId()).isEqualTo(FixtureBabyId)
                assertThat(PendingAppIntent.openFeedingTimer.value).isFalse()
            } finally {
                PendingAppIntent.feedingTimerOpened()
            }
        }

    @Test
    fun liveActivity_hidesAndRestoresNameDuringSameFeeding() =
        vmTest {
            val env = twins()
            val feeding = env.feedingSession.start(SecondBabyId, BreastSide.RIGHT)
            val sessions = env.notificationSync.observeSessions(forLockScreen = true)
            assertThat(sessions.first().single().babyName).isEqualTo("Leo")
            env.settings.update { it.copy(showBabyNameOnLockScreen = false) }
            val hidden = sessions.first().single()
            assertThat(hidden.babyName).isNull()
            assertThat(hidden.timer.sessionId).isEqualTo(feeding.id)
            assertThat(
                env.notificationSync
                    .observeSessions()
                    .first()
                    .single()
                    .babyName,
            ).isEqualTo("Leo")
            env.settings.update { it.copy(showBabyNameOnLockScreen = true) }
            assertThat(sessions.first().single().babyName).isEqualTo("Leo")
        }

    @Test
    fun notificationClock_excludesTimePaused() =
        vmTest {
            val env = twins()
            val start = env.feedingSession.start(FixtureBabyId, BreastSide.LEFT).startedAt
            env.clock.advanceBy(2.minutes)
            env.feedingSession.switchSide(FixtureBabyId)
            env.clock.advanceBy(3.minutes)
            env.feedingSession.pauseSide(FixtureBabyId)
            env.clock.advanceBy(4.minutes)
            assertThat(
                env.notificationSync
                    .observeSessions()
                    .first()
                    .single()
                    .timer.pausedDuration,
            ).isEqualTo(5.minutes)

            env.feedingSession.resumeSide(FixtureBabyId)
            val timer =
                env.notificationSync
                    .observeSessions()
                    .first()
                    .single()
                    .timer
            assertThat(timer.pausedDuration).isNull()
            assertThat(timer.timerStart).isEqualTo(start + 4.minutes)
        }

    @Test
    fun diaperLog_logsForTheActiveBaby() =
        vmTest {
            val env = twins()
            env.activeBaby.select(SecondBabyId)
            val vm = DiaperLogViewModel(env.activeBaby, env.diapers, env.clock, env.timeZone, env.ticks.ticks)
            keepCollecting(vm.state)

            vm.onAction(DiaperLogAction.Log(DiaperKind.DIRTY))
            runCurrent()

            assertThat(
                env.diapers.current
                    .single()
                    .babyId,
            ).isEqualTo(SecondBabyId)
        }

    // --- Reminder alarm names and acts on its baby ---

    @Test
    fun alarm_forSecondBaby_namesItAndStartsItsFeed() =
        vmTest {
            val env = twins()
            val theme = BabyTheme(VisualDesign.FELT_COVE, ThemeMode.NIGHT)
            env.settings.update { it.withBabyTheme(SecondBabyId, theme) }
            val actions = FakeReminderActions()
            val requests = FakeAlarmScreenRequests(open = true, babyId = SecondBabyId.value)
            val vm =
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
            keepCollecting(vm.state)
            assertThat(vm.state.value.babyName).isEqualTo("Leo")
            assertThat(vm.state.value.theme).isEqualTo(theme)

            vm.onAction(ReminderAlarmAction.StartFeeding(BreastSide.LEFT))
            runCurrent()

            assertThat(actions.startedBabies).containsExactly(SecondBabyId)
            assertThat(env.activeBaby.activeBabyId()).isEqualTo(SecondBabyId)
            assertThat(env.notifier.calls.last()).isEqualTo(FakeReminderNotifier.Call.CancelReminder(SecondBabyId))
        }

    @Test
    fun alarm_forDeletedBaby_closesInsteadOfActingOnAnotherBaby() =
        vmTest {
            val env = twins()
            val requests = FakeAlarmScreenRequests(open = true, babyId = "deleted-baby")
            val vm =
                ReminderAlarmViewModel(
                    requests,
                    FakeReminderActions(),
                    env.notifier,
                    env.activeBaby,
                    env.feedingSession,
                    env.feedings,
                    env.clock,
                    env.timeZone,
                    env.settings,
                    env.ticks.ticks,
                )
            keepCollecting(vm.state)
            runCurrent()

            assertThat(requests.closedCount).isEqualTo(1)
            assertThat(vm.state.value.open).isFalse()
        }

    @Test
    fun feedingNote_typedThenBabySwitched_isSavedOnTheOriginalFeed() =
        vmTest {
            val env = twins()
            val vm = feeding(env)
            vm.onAction(FeedingAction.Start(BreastSide.LEFT))
            runCurrent()

            vm.onAction(FeedingAction.NoteChanged("hiccups"))
            env.activeBaby.select(SecondBabyId)
            runCurrent()
            testScheduler.advanceTimeBy(2_000)
            runCurrent()

            assertThat(
                env.feedings
                    .observeRunning(FixtureBabyId)
                    .first()
                    ?.note,
            ).isEqualTo("hiccups")
        }

    // --- Settings → Babies ---

    private fun TestScope.babiesVm(env: TeamBEnv) =
        BabiesViewModel(
            env.babies,
            env.activeBaby,
            BabyManager(env.babies, env.activeBaby, env.clock),
            env.clock,
            env.timeZone,
        ).also { keepCollecting(it.state) }

    @Test
    fun babies_archive_movesBabyToArchivedAndRefusesLastOne() =
        vmTest {
            val env = twins()
            val vm = babiesVm(env)

            vm.onAction(BabiesAction.Archive(SecondBabyId.value))
            runCurrent()
            assertThat(
                vm.state.value.shown
                    .map { it.name },
            ).containsExactly("Mila")
            assertThat(
                vm.state.value.archived
                    .map { it.name },
            ).containsExactly("Leo")
            assertThat(vm.state.value.message).isEqualTo(BabiesMessage.Archived("Leo"))

            vm.onAction(BabiesAction.Archive(FixtureBabyId.value))
            runCurrent()
            assertThat(
                vm.state.value.shown
                    .map { it.name },
            ).containsExactly("Mila")
            assertThat(vm.state.value.message).isEqualTo(BabiesMessage.LastActive)
        }

    @Test
    fun babies_delete_needsTheNameTyped() =
        vmTest {
            val env = twins()
            val vm = babiesVm(env)

            vm.onAction(BabiesAction.RequestDelete(SecondBabyId.value))
            vm.onAction(BabiesAction.DeleteConfirmationChanged("Le"))
            assertThat(vm.state.value.deleteEnabled).isFalse()
            vm.onAction(BabiesAction.ConfirmDelete)
            runCurrent()
            assertThat(env.babies.deletedWithRecords).isEqualTo(emptyList<RecordId>())

            vm.onAction(BabiesAction.DeleteConfirmationChanged(" leo "))
            assertThat(vm.state.value.deleteEnabled).isTrue()
            vm.onAction(BabiesAction.ConfirmDelete)
            runCurrent()

            assertThat(env.babies.deletedWithRecords).containsExactly(SecondBabyId)
            assertThat(vm.state.value.deleteTarget).isNull()
            assertThat(vm.state.value.message).isEqualTo(BabiesMessage.Deleted("Leo"))
        }

    @Test
    fun babies_moveDown_reorders() =
        vmTest {
            val env = twins()
            val vm = babiesVm(env)

            vm.onAction(BabiesAction.MoveDown(FixtureBabyId.value))
            runCurrent()

            assertThat(
                vm.state.value.shown
                    .map { it.name },
            ).containsExactly("Leo", "Mila")
        }
}
