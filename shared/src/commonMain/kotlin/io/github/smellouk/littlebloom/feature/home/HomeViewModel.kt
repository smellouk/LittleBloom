package io.github.smellouk.littlebloom.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.latestFinished
import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.ObservationRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.DailySummary
import io.github.smellouk.littlebloom.core.domain.summary.ObserveDailySummary
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.feeding.FeedingSaved
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.feeding.SnackbarMessage
import io.github.smellouk.littlebloom.feature.feeding.durationTextSuspend
import io.github.smellouk.littlebloom.feature.feeding.everySecond
import io.github.smellouk.littlebloom.feature.feeding.stopAndSave
import io.github.smellouk.littlebloom.feature.feeding.switchOrSelect
import io.github.smellouk.littlebloom.feature.feeding.undoStop
import io.github.smellouk.littlebloom.feature.reminders.ReminderCardAction
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatus
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatusProvider
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.home_sleep_saved
import io.github.smellouk.littlebloom.resources.home_sleep_started
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

enum class AgeUnit { DAYS, WEEKS, MONTHS }

data class BabyAge(
    val value: Int,
    val unit: AgeUnit,
)

data class LastFeedingUi(
    val startedAt: LocalDateTime,
    /** Counted from the start, matching the reminder default ("Started 2 h 10 min ago"). */
    val sinceStart: Duration,
    val left: Duration,
    val right: Duration,
    val total: Duration,
    /** The side the feeding ended on, if known. */
    val finishingSide: BreastSide? = null,
)

data class TodayStatsUi(
    val feedings: Int = 0,
    val feedingTotal: Duration = Duration.ZERO,
    val wet: Int = 0,
    val dirty: Int = 0,
    val sleep: Duration = Duration.ZERO,
    val weightGrams: Int? = null,
    /** Day of the latest weight (it may be older than today). */
    val weightDate: LocalDate? = null,
)

data class RecentObservationUi(
    val id: String,
    val category: ObservationCategory,
    val at: LocalDateTime,
)

data class HomeUiState(
    val today: LocalDate,
    val babyName: String? = null,
    val babyAge: BabyAge? = null,
    val isNight: Boolean = false,
    val lastFeeding: LastFeedingUi? = null,
    val running: RunningFeedingUi? = null,
    val suggestedSide: BreastSide? = null,
    val reminder: ReminderStatus = ReminderStatus.Initial,
    val stats: TodayStatsUi = TodayStatsUi(),
    /** Elapsed time of a running sleep session. */
    val sleepRunning: Duration? = null,
    val recentObservations: List<RecentObservationUi> = emptyList(),
    /** Version codes with What's new entries to show (newest first); empty = no card. */
    val whatsNewVersions: List<Int> = emptyList(),
    /** The dismissible "Keep a spare copy" card (PRD FR-14). */
    val showBackupTip: Boolean = false,
)

sealed interface HomeAction {
    data class StartFeeding(
        val side: BreastSide,
    ) : HomeAction

    data object SwitchSide : HomeAction

    data object StopFeeding : HomeAction

    data object StartSleep : HomeAction

    data object StopSleep : HomeAction

    data object DismissBackupTip : HomeAction

    data object ToggleNight : HomeAction

    data class Reminder(
        val action: ReminderCardAction,
    ) : HomeAction

    data object DismissWhatsNew : HomeAction

    data object Resumed : HomeAction

    // Navigation and sheet, handled by the route.
    data object OpenDiaperSheet : HomeAction

    data object OpenFeeding : HomeAction

    data object OpenFeedingHistory : HomeAction

    data object OpenReminderSettings : HomeAction

    data object AddObservation : HomeAction

    data class OpenObservation(
        val id: String,
    ) : HomeAction

    data object SeeAllObservations : HomeAction

    data object OpenDiaperHistory : HomeAction

    data object OpenSleepHistory : HomeAction

    data object OpenBackup : HomeAction

    data object OpenGrowth : HomeAction

    data object OpenWhatsNewHistory : HomeAction

    data object OpenEmergency : HomeAction

    data object OpenDisclaimer : HomeAction
}

/** Sleep start/stop confirmation (no undo; the tile toggles back). */
data class SleepMessage(
    val stoppedAfter: Duration?,
) : SnackbarMessage {
    override val undoable: Boolean get() = false

    override suspend fun text(): String =
        stoppedAfter?.let { getString(Res.string.home_sleep_saved, durationTextSuspend(it)) }
            ?: getString(Res.string.home_sleep_started)
}

/** Home dashboard (PRD FR-02, SCREENS.md §2). */
class HomeViewModel(
    babyRepository: BabyRepository,
    private val settingsRepository: SettingsRepository,
    private val feedingSession: FeedingSessionUseCases,
    feedingRepository: FeedingRepository,
    private val sleepSession: SleepSessionUseCases,
    observeDailySummary: ObserveDailySummary,
    private val reminderStatus: ReminderStatusProvider,
    observationRepository: ObservationRepository,
    private val whatsNew: WhatsNewUseCase,
    notificationSync: RunningFeedingNotificationSync,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val mutex = Mutex()
    private val _events = Channel<SnackbarMessage>(Channel.BUFFERED)
    val events: Flow<SnackbarMessage> = _events.receiveAsFlow()

    private val minuteTicks = ticks.map { clock.now().epochSeconds / SECONDS_PER_MINUTE }.distinctUntilChanged().map { }

    private val header =
        combine(babyRepository.observeBaby(), settingsRepository.observeSettings()) { baby, settings ->
            Header(baby, settings.themeMode == ThemeMode.NIGHT, settings)
        }

    private val feeding =
        combine(
            feedingSession.observeRunning(),
            feedingRepository.observeAll().map { it.latestFinished() },
            feedingSession.observeSuggestedNextSide(),
        ) { running, last, suggested -> Triple(running, last, suggested) }

    private val extras =
        combine(
            reminderStatus.observe(minuteTicks),
            sleepSession.observeRunning(),
            observationRepository.observeRecent(RECENT_OBSERVATIONS),
            whatsNew.observeVersionsToShow(),
        ) { reminder, sleep, observations, versions -> Extras(reminder, sleep?.startedAt, observations, versions) }

    val state: StateFlow<HomeUiState> =
        combine(
            header,
            feeding,
            observeDailySummary.today(minuteTicks),
            extras,
            ticks.onStart { emit(Unit) },
        ) { (baby, night, settings), (running, last, suggested), summary, extras, _ ->
            val now = clock.now()
            val timeZone = timeZoneProvider.current()
            val today = clock.today(timeZone)
            HomeUiState(
                today = today,
                babyName = baby?.name,
                babyAge = baby?.age(today),
                isNight = night,
                lastFeeding =
                    last?.let {
                        LastFeedingUi(
                            startedAt = it.startedAt.toLocalDateTime(timeZone),
                            sinceStart = now - it.startedAt,
                            left = it.durationOn(BreastSide.LEFT, now),
                            right = it.durationOn(BreastSide.RIGHT, now),
                            total = it.recordedDuration(now),
                            finishingSide = it.finishingSide,
                        )
                    },
                running = running?.let { RunningFeedingUi.of(it, now, timeZone) },
                suggestedSide = suggested,
                reminder = extras.reminder,
                stats = summary.toStats(timeZone),
                sleepRunning = extras.sleepStartedAt?.let { (now - it).coerceAtLeast(Duration.ZERO) },
                recentObservations =
                    extras.observations.map {
                        RecentObservationUi(
                            it.id.value,
                            it.category,
                            it.at.toLocalDateTime(timeZone),
                        )
                    },
                whatsNewVersions = extras.whatsNewVersions,
                showBackupTip = settings.shouldShowBackupTip(now),
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            HomeUiState(today = clock.today(timeZoneProvider.current())),
        )

    init {
        notificationSync.start()
        viewModelScope.launch {
            // Starts the 7 days before the backup tip; set once, on the first Home visit.
            if (settingsRepository.observeSettings().first().firstUseAt == null) {
                settingsRepository.update { if (it.firstUseAt == null) it.copy(firstUseAt = clock.now()) else it }
            }
        }
    }

    fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.StartFeeding -> launchLocked { feedingSession.start(action.side) }
            HomeAction.SwitchSide -> launchLocked { feedingSession.switchOrSelect() }
            HomeAction.StopFeeding -> launchLocked { feedingSession.stopAndSave()?.let { _events.send(it) } }
            HomeAction.StartSleep -> launchLocked { startSleep() }
            HomeAction.StopSleep -> launchLocked { stopSleep() }
            HomeAction.DismissBackupTip ->
                viewModelScope.launch { settingsRepository.update { it.copy(backupTipDismissed = true) } }
            HomeAction.ToggleNight ->
                viewModelScope.launch {
                    settingsRepository.update {
                        it.copy(themeMode = if (it.themeMode == ThemeMode.NIGHT) ThemeMode.SYSTEM else ThemeMode.NIGHT)
                    }
                }
            is HomeAction.Reminder ->
                when (action.action) {
                    ReminderCardAction.TurnOn -> viewModelScope.launch { reminderStatus.turnOn() }
                    ReminderCardAction.Resume -> viewModelScope.launch { reminderStatus.resume() }
                    ReminderCardAction.SetUp, ReminderCardAction.AddTime -> Unit
                }
            HomeAction.DismissWhatsNew -> viewModelScope.launch { whatsNew.markSeen() }
            HomeAction.Resumed -> reminderStatus.refreshHealth()
            else -> Unit
        }
    }

    fun undo(message: SnackbarMessage) {
        if (message is FeedingSaved) launchLocked { feedingSession.undoStop(message) }
    }

    /** For the Home banner: the issue list is in [HomeUiState.reminder]. */
    fun openSettingsFor(issue: ReminderIssue) = reminderStatus.openSettingsFor(issue)

    private suspend fun startSleep() {
        if (sleepSession.observeRunning().first() != null) return
        sleepSession.start()
        _events.send(SleepMessage(null))
    }

    private suspend fun stopSleep() {
        val stopped = sleepSession.stop() ?: return
        _events.send(SleepMessage(stopped.duration(clock.now())))
    }

    private fun launchLocked(block: suspend () -> Unit) {
        viewModelScope.launch { mutex.withLock { block() } }
    }

    private data class Header(
        val baby: Baby?,
        val night: Boolean,
        val settings: AppSettings,
    )

    private data class Extras(
        val reminder: ReminderStatus,
        val sleepStartedAt: kotlin.time.Instant?,
        val observations: List<io.github.smellouk.littlebloom.core.model.Observation>,
        val whatsNewVersions: List<Int>,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SECONDS_PER_MINUTE = 60
        const val RECENT_OBSERVATIONS = 2
    }
}

private const val DAYS_SHOWN_AS_DAYS = 14
private const val DAYS_SHOWN_AS_WEEKS = 92
private const val DAYS_PER_WEEK = 7

internal fun Baby.age(today: LocalDate): BabyAge? {
    val days = birthDate.daysUntil(today)
    if (days < 0) return null
    return when {
        days < DAYS_SHOWN_AS_DAYS -> BabyAge(days, AgeUnit.DAYS)
        days < DAYS_SHOWN_AS_WEEKS -> BabyAge(days / DAYS_PER_WEEK, AgeUnit.WEEKS)
        else -> BabyAge(birthDate.monthsUntil(today), AgeUnit.MONTHS)
    }
}

/** Days of use before Home suggests a first backup (PRD FR-14). */
internal val BACKUP_TIP_AFTER: Duration = 7.days

/**
 * The backup tip shows once the app has been used for [BACKUP_TIP_AFTER] and there's no recent
 * backup: none yet, or older than the backup reminder interval. Dismissing hides it for good.
 */
internal fun AppSettings.shouldShowBackupTip(now: Instant): Boolean {
    val firstUse = firstUseAt ?: return false
    if (backupTipDismissed || now - firstUse < BACKUP_TIP_AFTER) return false
    val last = lastBackupAt ?: return true
    val interval = backupReminderInterval ?: return false
    return now - last >= interval
}

private fun DailySummary.toStats(timeZone: TimeZone): TodayStatsUi =
    TodayStatsUi(
        feedings = feedingCount,
        feedingTotal = totalFeedingDuration,
        wet = wetCount,
        dirty = dirtyCount,
        sleep = sleepDuration,
        weightGrams = latestWeight?.weightGrams,
        weightDate = latestWeight?.at?.toLocalDateTime(timeZone)?.date,
    )
