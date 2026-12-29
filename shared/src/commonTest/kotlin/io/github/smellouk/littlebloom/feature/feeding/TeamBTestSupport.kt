package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingHistory
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingOverview
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderCoordinator
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.ObserveDailySummary
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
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
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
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

/** Records calls; the baby defaults to [FixtureBabyId] so single-baby tests stay short. */
class FakeReminderNotifier : ReminderNotifier {
    sealed interface Call {
        data class ShowReminder(
            val side: BreastSide?,
            val babyId: RecordId = FixtureBabyId,
        ) : Call

        data class CancelReminder(
            val babyId: RecordId = FixtureBabyId,
        ) : Call

        data class ShowRunning(
            val startedAt: Instant,
            val side: BreastSide?,
            val babyId: RecordId = FixtureBabyId,
            val babyName: String? = null,
        ) : Call

        data class HideRunning(
            val babyId: RecordId = FixtureBabyId,
        ) : Call
    }

    val calls = mutableListOf<Call>()

    override fun showReminder(
        babyId: RecordId,
        babyName: String,
        suggestedSide: BreastSide?,
    ) {
        calls += Call.ShowReminder(suggestedSide, babyId)
    }

    override fun cancelReminder(babyId: RecordId) {
        calls += Call.CancelReminder(babyId)
    }

    override fun showRunningFeeding(timer: RunningFeedingTimer, babyName: String?) {
        calls += Call.ShowRunning(timer.startedAt, timer.side, timer.babyId, babyName)
    }

    override fun hideRunningFeeding(babyId: RecordId) {
        calls += Call.HideRunning(babyId)
    }
}

class FakeReminderActions : ReminderActions {
    val started = mutableListOf<BreastSide?>()
    val startedBabies = mutableListOf<RecordId>()
    val snoozes = mutableListOf<Duration>()
    val snoozedBabies = mutableListOf<RecordId>()
    var reconcileCount = 0
        private set

    override suspend fun reconcile() {
        reconcileCount++
    }

    override suspend fun onAlarmFired(
        babyId: RecordId,
        slot: AlarmSlot,
    ): Boolean = true

    override suspend fun snooze(
        babyId: RecordId,
        duration: Duration,
    ) {
        snoozes += duration
        snoozedBabies += babyId
    }

    override suspend fun startFeedingFromReminder(
        babyId: RecordId,
        side: BreastSide?,
    ) {
        started += side
        startedBabies += babyId
    }

    override suspend fun babyName(babyId: RecordId): String? = null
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
    babyId: String? = null,
) : AlarmScreenRequests {
    private val state = MutableStateFlow(open)
    private val baby = MutableStateFlow(babyId)
    var closedCount = 0
        private set

    override val openAlarmScreen: StateFlow<Boolean> = state.asStateFlow()
    override val deviceLocked = MutableStateFlow(false)
    override val alarmBabyId: StateFlow<String?> = baby.asStateFlow()

    fun open(babyId: String? = null) {
        baby.value = babyId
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
    val babies = FakeBabyRepository(aBaby())
    val settings = FakeSettingsRepository()
    val activeBaby = ActiveBabyProvider(babies, settings)
    val reminders = FakeReminderRepository()
    val health = FakeReminderHealthProvider()
    val alarms = FakeAlarmScheduler()
    val notifier = FakeReminderNotifier()
    val ticks = TestTicks()

    val feedingSession = FeedingSessionUseCases(feedings, clock, sleeps)
    val sleepSession = SleepSessionUseCases(sleeps, clock, feedings)
    val dailySummary = ObserveDailySummary(feedings, diapers, sleeps, measurements, clock, timeZone)
    val feedingHistory = ObserveFeedingHistory(feedings, clock, timeZone)
    val feedingOverview = ObserveFeedingOverview(feedings, clock, timeZone)
    val coordinator = ReminderCoordinator(babies, feedings, sleeps, reminders, alarms, clock, timeZone, scope, settings)
    val reminderStatus = ReminderStatusProvider(activeBaby, coordinator, reminders, health, clock, timeZone)
    val notificationSync =
        RunningFeedingNotificationSync(feedingSession, activeBaby, notifier, scope, settings, sleepSession)

    fun whatsNew(
        current: Int = 100,
        entries: Set<Int> = setOf(100),
    ) = WhatsNewUseCase(current, entries, settings)
}
