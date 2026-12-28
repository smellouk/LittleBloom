package io.github.smellouk.littlebloom.feature.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingHistory
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingHistory
import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_deleted
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

enum class FeedingHistoryFilter { TODAY, WEEK, CUSTOM }

data class FeedingHistoryEntryUi(
    val id: String,
    val startedAt: LocalTime,
    val left: Duration,
    val right: Duration,
    val total: Duration,
    /** Start-to-start interval to the previous session. */
    val sincePrevious: Duration?,
    val running: Boolean,
    val note: String? = null,
    val bottle: Bottle? = null,
)

data class FeedingHistoryDayUi(
    val date: LocalDate,
    val count: Int,
    val total: Duration,
    val entries: List<FeedingHistoryEntryUi>,
)

data class FeedingHistoryUiState(
    val today: LocalDate,
    val filter: FeedingHistoryFilter = FeedingHistoryFilter.TODAY,
    val from: LocalDate = today,
    val to: LocalDate = today,
    val days: List<FeedingHistoryDayUi> = emptyList(),
    val count: Int = 0,
    val total: Duration = Duration.ZERO,
    val average: Duration? = null,
    val lastAt: LocalDateTime? = null,
    val suggestedSide: BreastSide? = null,
    val loading: Boolean = true,
    val bottleMl: Double = 0.0,
)

sealed interface FeedingHistoryAction {
    data class SelectFilter(
        val filter: FeedingHistoryFilter,
    ) : FeedingHistoryAction

    data class SetCustomRange(
        val from: LocalDate,
        val to: LocalDate,
    ) : FeedingHistoryAction

    data class Delete(
        val id: String,
    ) : FeedingHistoryAction

    // Navigation, handled by the route.
    data class Edit(
        val id: String,
    ) : FeedingHistoryAction

    data object Add : FeedingHistoryAction

    data object Back : FeedingHistoryAction

    data object OpenEmergency : FeedingHistoryAction
}

/** "Feeding deleted [Undo]". */
data class FeedingDeleted(
    val feeding: Feeding,
) : SnackbarMessage {
    override val undoable: Boolean get() = true

    override suspend fun text(): String = getString(Res.string.feeding_deleted)
}

/** Feeding history grouped by day, with filter, summary and undoable delete (SCREENS.md §4). */
class FeedingHistoryViewModel(
    private val activeBaby: ActiveBabyProvider,
    private val observeHistory: ObserveFeedingHistory,
    private val feedingSession: FeedingSessionUseCases,
    private val feedingRepository: FeedingRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val selection = MutableStateFlow(Selection(FeedingHistoryFilter.TODAY, null))
    private val _events = Channel<FeedingDeleted>(Channel.BUFFERED)
    val events: Flow<FeedingDeleted> = _events.receiveAsFlow()

    private val minuteTicks = ticks.map { clock.now().epochSeconds / SECONDS_PER_MINUTE }.distinctUntilChanged().map { }

    val state: StateFlow<FeedingHistoryUiState> =
        // Relative filters (Today, 7 days) follow the date: re-resolved whenever the local day changes.
        combine(
            activeBaby.observeActiveBabyId(),
            selection,
            minuteTicks.map { today() }.onStart { emit(today()) }.distinctUntilChanged(),
        ) { babyId, sel, today -> babyId to rangeFor(sel.filter, sel.custom, today) }
            .distinctUntilChanged()
            .flatMapLatest { (babyId, r) ->
                if (babyId == null) {
                    flowOf(FeedingHistoryUiState(today = today()))
                } else {
                    observeHistory(babyId, r.from, r.to, minuteTicks).map { history -> history.toUi(r) }
                }
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                FeedingHistoryUiState(today = today()),
            )

    fun onAction(action: FeedingHistoryAction) {
        when (action) {
            is FeedingHistoryAction.SelectFilter ->
                if (action.filter != FeedingHistoryFilter.CUSTOM) selection.value = Selection(action.filter, null)
            is FeedingHistoryAction.SetCustomRange -> {
                val (from, to) = if (action.from <= action.to) action.from to action.to else action.to to action.from
                selection.value = Selection(FeedingHistoryFilter.CUSTOM, from to to)
            }
            is FeedingHistoryAction.Delete -> delete(RecordId(action.id))
            is FeedingHistoryAction.Edit, FeedingHistoryAction.Add, FeedingHistoryAction.Back,
            FeedingHistoryAction.OpenEmergency,
            -> Unit
        }
    }

    fun undo(event: FeedingDeleted) {
        viewModelScope.launch { feedingRepository.upsert(event.feeding) }
    }

    private fun delete(id: RecordId) {
        viewModelScope.launch {
            val feeding = feedingRepository.get(id) ?: return@launch
            feedingSession.delete(id)
            _events.send(FeedingDeleted(feeding))
        }
    }

    private fun today(): LocalDate = clock.today(timeZoneProvider.current())

    private fun rangeFor(
        filter: FeedingHistoryFilter,
        custom: Pair<LocalDate, LocalDate>?,
        today: LocalDate,
    ): Range =
        when (filter) {
            FeedingHistoryFilter.TODAY -> Range(filter, today, today)
            FeedingHistoryFilter.WEEK -> Range(filter, today.minus(DatePeriod(days = WEEK_DAYS - 1)), today)
            FeedingHistoryFilter.CUSTOM -> Range(filter, custom?.first ?: today, custom?.second ?: today)
        }

    private fun FeedingHistory.toUi(range: Range): FeedingHistoryUiState {
        val timeZone = timeZoneProvider.current()
        val now = clock.now()
        return FeedingHistoryUiState(
            today = clock.today(timeZone),
            filter = range.filter,
            from = range.from,
            to = range.to,
            days =
                days.map { day ->
                    FeedingHistoryDayUi(
                        date = day.date,
                        count = day.count,
                        total = day.totalDuration,
                        entries = day.entries.map { it.feeding.toEntryUi(it.sincePrevious, now, timeZone) },
                    )
                },
            count = stats.count,
            bottleMl = stats.bottleMl,
            total = stats.totalDuration,
            average = stats.averageDuration,
            lastAt = stats.lastFeedingAt?.toLocalDateTime(timeZone),
            suggestedSide = suggestedNextSide,
            loading = false,
        )
    }

    private data class Selection(
        val filter: FeedingHistoryFilter,
        val custom: Pair<LocalDate, LocalDate>?,
    )

    private data class Range(
        val filter: FeedingHistoryFilter,
        val from: LocalDate,
        val to: LocalDate,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SECONDS_PER_MINUTE = 60
        const val WEEK_DAYS = 7
    }
}

internal fun Feeding.toEntryUi(
    sincePrevious: Duration?,
    now: Instant,
    timeZone: TimeZone,
): FeedingHistoryEntryUi =
    FeedingHistoryEntryUi(
        id = id.value,
        startedAt = startedAt.toLocalDateTime(timeZone).time,
        left = durationOn(BreastSide.LEFT, now),
        right = durationOn(BreastSide.RIGHT, now),
        total = recordedDuration(now),
        sincePrevious = sincePrevious,
        running = isRunning,
        note = note,
        bottle = bottle,
    )
