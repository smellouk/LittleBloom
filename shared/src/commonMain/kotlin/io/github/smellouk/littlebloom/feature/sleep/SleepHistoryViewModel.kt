package io.github.smellouk.littlebloom.feature.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.domain.time.splitByLocalDay
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.feature.growth.common.ticker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration

data class SleepHistoryDay(
    val date: LocalDate,
    /** Sleep on this local day; sessions across midnight are split by overlap. */
    val total: Duration,
    /** Sessions that started on this day, newest first. */
    val sessions: List<SleepRow>,
)

data class SleepHistoryUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate(1970, 1, 1),
    val days: List<SleepHistoryDay> = emptyList(),
)

/** Every recorded sleep, grouped by day with daily totals. */
class SleepHistoryViewModel(
    activeBaby: ActiveBabyProvider,
    repository: SleepRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    val state: StateFlow<SleepHistoryUiState> =
        combine(activeBaby.flatMapActive(emptyList()) { repository.observeAll(it) }, ticker(MINUTE_MILLIS)) { all, _ ->
            val zone = timeZoneProvider.current()
            val now = clock.now()
            val totals = mutableMapOf<LocalDate, Duration>()
            all.forEach { sleep ->
                sleep
                    .recordedIntervals(now)
                    .flatMap { (start, end) ->
                        splitByLocalDay(start, end, zone)
                    }.forEach { slice ->
                        totals[slice.date] = (totals[slice.date] ?: Duration.ZERO) + slice.duration
                    }
            }
            val rows = all.map { it.toRow(zone, now) }.groupBy { it.start.date }
            val dates = (totals.keys + rows.keys).sortedDescending()
            SleepHistoryUiState(
                loading = false,
                today = clock.today(zone),
                days = dates.map { SleepHistoryDay(it, totals[it] ?: Duration.ZERO, rows[it].orEmpty()) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SleepHistoryUiState())

    private companion object {
        const val MINUTE_MILLIS = 60_000L
        const val STOP_TIMEOUT = 5_000L
    }
}
