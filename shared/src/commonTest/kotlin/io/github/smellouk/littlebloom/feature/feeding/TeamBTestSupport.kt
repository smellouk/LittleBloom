package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingHistory
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderCoordinator
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.ObserveDailySummary
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.testing.FakeAlarmScheduler
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeDiaperRepository
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeMeasurementRepository
import io.github.smellouk.littlebloom.core.testing.FakeObservationRepository
import io.github.smellouk.littlebloom.core.testing.FakeReminderHealthProvider
import io.github.smellouk.littlebloom.core.testing.FakeReminderRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.feature.reminders.AlarmScreenRequests
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatusProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Runs a view-model test with Dispatchers.Main on the test scheduler (virtual time). Main is reset
 * only after runTest finished, so view-model scopes winding down at the end still find it.
 */
fun vmTest(block: suspend TestScope.() -> Unit): TestResult {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
        return runTest { block() }
    } finally {
        Dispatchers.resetMain()
    }
}

/** Keeps a WhileSubscribed state flow active for the rest of the test. */
fun <T> TestScope.keepCollecting(flow: Flow<T>) {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect { } }
    runCurrent()
}

/** Manual ticker: the view models re-evaluate time on every [tick]. */
class TestTicks {
    private val flow = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    val ticks: Flow<Unit> get() = flow

    fun tick() {
        flow.tryEmit(Unit)
    }
}

class FakeReminderNotifier : ReminderNotifier {
    sealed interface Call {
        data class ShowReminder(
            val side: BreastSide?,
        ) : Call

        data object CancelReminder : Call

        data class ShowRunning(
            val startedAt: Instant,
            val side: BreastSide?,
        ) : Call

        data object HideRunning : Call
    }

    val calls = mutableListOf<Call>()

    override fun showReminder(suggestedSide: BreastSide?) {
        calls += Call.ShowReminder(suggestedSide)
    }

    override fun cancelReminder() {
        calls += Call.CancelReminder
    }

    override fun showRunningFeeding(
        startedAt: Instant,
        side: BreastSide?,
    ) {
        calls += Call.ShowRunning(startedAt, side)
    }

    override fun hideRunningFeeding() {
        calls += Call.HideRunning
    }
}

class FakeReminderActions : ReminderActions {
    val started = mutableListOf<BreastSide?>()
    val snoozes = mutableListOf<Duration>()
    var reconcileCount = 0
        private set

    override suspend fun reconcile() {
        reconcileCount++
    }

    override suspend fun onAlarmFired(slot: AlarmSlot): Boolean = true

    override suspend fun snooze(duration: Duration) {
        snoozes += duration
    }

    override suspend fun startFeedingFromReminder(side: BreastSide?) {
        started += side
    }
}

class FakeNotificationPermissionRequester(
    var granted: Boolean = true,
    private val grantOnRequest: Boolean = true,
) : NotificationPermissionRequester {
    var requestCount = 0
        private set

    override suspend fun isGranted(): Boolean = granted

    override suspend fun request(): Boolean {
        requestCount++
        if (grantOnRequest) granted = true
        return granted
    }
}

class FakeAlarmScreenRequests(
    open: Boolean = false,
) : AlarmScreenRequests {
    private val state = MutableStateFlow(open)
    var closedCount = 0
        private set

    override val openAlarmScreen: StateFlow<Boolean> = state.asStateFlow()

    fun open() {
        state.value = true
    }

    override fun alarmScreenClosed() {
        closedCount++
        state.value = false
    }
}

/** All fakes and real domain use cases wired the way DI does it. */
class TeamBEnv(
    scope: CoroutineScope,
) {
    val clock = TestClock()
    val timeZone = TestTimeZoneProvider()
    val feedings = FakeFeedingRepository()
    val diapers = FakeDiaperRepository()
    val sleeps = FakeSleepRepository()
    val measurements = FakeMeasurementRepository()
    val observations = FakeObservationRepository()
    val babies = FakeBabyRepository()
    val settings = FakeSettingsRepository()
    val reminders = FakeReminderRepository()
    val health = FakeReminderHealthProvider()
    val alarms = FakeAlarmScheduler()
    val notifier = FakeReminderNotifier()
    val ticks = TestTicks()

    val feedingSession = FeedingSessionUseCases(feedings, clock)
    val sleepSession = SleepSessionUseCases(sleeps, clock)
    val dailySummary = ObserveDailySummary(feedings, diapers, sleeps, measurements, clock, timeZone)
    val feedingHistory = ObserveFeedingHistory(feedings, clock, timeZone)
    val coordinator = ReminderCoordinator(feedings, reminders, alarms, clock, timeZone, scope)
    val reminderStatus = ReminderStatusProvider(coordinator, reminders, health, clock, timeZone)
    val notificationSync = RunningFeedingNotificationSync(feedingSession, notifier, scope)

    fun whatsNew(
        current: Int = 100,
        entries: Set<Int> = setOf(100),
    ) = WhatsNewUseCase(current, entries, settings)
}
