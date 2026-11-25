package io.github.smellouk.littlebloom.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.latestFinished
import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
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
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.feeding.SnackbarMessage
import io.github.smellouk.littlebloom.feature.feeding.durationTextSuspend
import io.github.smellouk.littlebloom.feature.feeding.everySecond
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
    /** Record id: the summary opens this feeding. */
    val id: String = "",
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
    val hasAttachments: Boolean = false,
)

/**
 * A running feed in Home's status strip. Every baby's running feed gets a strip (tandem feeding);
 * [babyName] is null with a single baby, so the strip reads as before.
 */
data class HomeRunningUi(
    val babyId: String,
    val babyName: String?,
    val running: RunningFeedingUi,
)

data class HomeUiState(
    val today: LocalDate,
    val babyName: String? = null,
    val babyAge: BabyAge? = null,
    val isNight: Boolean = false,
    val lastFeeding: LastFeedingUi? = null,
    /** The active baby's running feeding (the last-feed card reads it). */
    val running: RunningFeedingUi? = null,
    /** Running feeds of every baby, active baby first: the status strips above the navigation. */
    val runningStrips: List<HomeRunningUi> = running?.let { listOf(HomeRunningUi("", null, it)) }.orEmpty(),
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

    /** "Start feeding": opens the Feeding root with its start controls (two taps to a feed). */
    data object StartFeeding : HomeAction

    /** The running strip: opens the Feeding timer. */
    data object OpenFeeding : HomeAction

    /** A running strip of [babyId]: shows that baby, then opens the Feeding timer. */
    data class OpenRunningFeeding(
        val babyId: String,
    ) : HomeAction

    data class OpenLastFeeding(
        val id: String,
    ) : HomeAction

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

    data object AddWeight : HomeAction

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
    private val activeBaby: ActiveBabyProvider,
    private val settingsRepository: SettingsRepository,
    feedingSession: FeedingSessionUseCases,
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
        combine(
            activeBaby.observeActiveBaby(),
            activeBaby.observeBabies(),
            settingsRepository.observeSettings(),
        ) { baby, babies, settings ->
            Header(baby, babies, settings.themeMode == ThemeMode.NIGHT, settings)
        }

    private val feeding =
        combine(
            feedingSession.observeRunningAllBabies(),
            activeBaby.flatMapActive(null) { id -> feedingRepository.observeAll(id).map { it.latestFinished() } },
        ) { running, last -> running to last }

    private val extras =
        combine(
            reminderStatus.observe(minuteTicks),
            activeBaby.flatMapActive(null) { sleepSession.observeRunning(it) },
            activeBaby.flatMapActive(emptyList()) { observationRepository.observeRecent(it, RECENT_OBSERVATIONS) },
            whatsNew.observeVersionsToShow(),
        ) { reminder, sleep, observations, versions -> Extras(reminder, sleep?.startedAt, observations, versions) }

    val state: StateFlow<HomeUiState> =
        combine(
            header,
            feeding,
            activeBaby.flatMapActive(null) { observeDailySummary.today(it, minuteTicks) },
            extras,
            ticks.onStart { emit(Unit) },
        ) { (baby, babies, night, settings), (runningAll, last), summary, extras, _ ->
            val now = clock.now()
            val timeZone = timeZoneProvider.current()
            val today = clock.today(timeZone)
            val running = runningAll.firstOrNull { it.babyId == baby?.id }
            HomeUiState(
                today = today,
                babyName = baby?.name,
                babyAge = baby?.age(today),
                isNight = night,
                lastFeeding =
                    last?.let {
                        LastFeedingUi(
                            id = it.id.value,
                            startedAt = it.startedAt.toLocalDateTime(timeZone),
                            sinceStart = now - it.startedAt,
                            left = it.durationOn(BreastSide.LEFT, now),
                            right = it.durationOn(BreastSide.RIGHT, now),
                            total = it.recordedDuration(now),
                            finishingSide = it.finishingSide,
                        )
                    },
                running = running?.let { RunningFeedingUi.of(it, now, timeZone) },
                runningStrips = runningStrips(runningAll, babies, baby?.id, now, timeZone),
                reminder = extras.reminder,
                stats = summary?.toStats(timeZone) ?: TodayStatsUi(),
                sleepRunning = extras.sleepStartedAt?.let { (now - it).coerceAtLeast(Duration.ZERO) },
                recentObservations =
                    extras.observations.map {
                        RecentObservationUi(
                            it.id.value,
                            it.category,
                            it.at.toLocalDateTime(timeZone),
                            hasAttachments = it.attachments.isNotEmpty(),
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
    }

    fun onAction(action: HomeAction) {
        when (action) {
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
            is HomeAction.OpenRunningFeeding -> viewModelScope.launch { activeBaby.select(RecordId(action.babyId)) }
            else -> Unit
        }
    }

    /** For the Home banner: the issue list is in [HomeUiState.reminder]. */
    fun openSettingsFor(issue: ReminderIssue) = reminderStatus.openSettingsFor(issue)

    private suspend fun startSleep() {
        val babyId = activeBaby.activeBabyId() ?: return
        if (sleepSession.observeRunning(babyId).first() != null) return
        sleepSession.start(babyId)
        _events.send(SleepMessage(null))
    }

    private suspend fun stopSleep() {
        val babyId = activeBaby.activeBabyId() ?: return
        val stopped = sleepSession.stop(babyId) ?: return
        _events.send(SleepMessage(stopped.duration(clock.now())))
    }

    /** Active baby first, then the others in display order; names only with two or more babies. */
    private fun runningStrips(
        running: List<Feeding>,
        babies: List<Baby>,
        activeId: RecordId?,
        now: Instant,
        timeZone: TimeZone,
    ): List<HomeRunningUi> {
        val named = babies.size > 1
        return running
            .filter { feeding -> babies.any { it.id == feeding.babyId } }
            .sortedWith(
                compareBy<Feeding>(
                    { it.babyId != activeId },
                    { feeding -> babies.indexOfFirst { it.id == feeding.babyId } },
                ),
            ).map { feeding ->
                HomeRunningUi(
                    babyId = feeding.babyId.value,
                    babyName = babies.firstOrNull { it.id == feeding.babyId }?.name?.takeIf { named },
                    running = RunningFeedingUi.of(feeding, now, timeZone),
                )
            }
    }

    private fun launchLocked(block: suspend () -> Unit) {
        viewModelScope.launch { mutex.withLock { block() } }
    }

    private data class Header(
        val baby: Baby?,
        val babies: List<Baby>,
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
        wet = wetCount,
        dirty = dirtyCount,
        sleep = sleepDuration,
        weightGrams = latestWeight?.weightGrams,
        weightDate = latestWeight?.at?.toLocalDateTime(timeZone)?.date,
    )
