package io.github.smellouk.littlebloom.feature.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingOverview
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingOverview
import io.github.smellouk.littlebloom.core.domain.time.today
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class FeedingOverviewUiState(
    val today: LocalDate,
    /** Null while loading. */
    val overview: FeedingOverview? = null,
)

sealed interface FeedingOverviewAction {
    data object Back : FeedingOverviewAction

    data object OpenEmergency : FeedingOverviewAction
}

/** The last seven days of breastfeeds and bottles (SCREENS.md §4). Read-only. */
class FeedingOverviewViewModel(
    activeBaby: ActiveBabyProvider,
    observeOverview: ObserveFeedingOverview,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val minuteTicks = ticks.map { clock.now().epochSeconds / SECONDS_PER_MINUTE }.distinctUntilChanged().map { }

    val state: StateFlow<FeedingOverviewUiState> =
        activeBaby
            .flatMapActive(null) { observeOverview(it, minuteTicks) }
            .map { FeedingOverviewUiState(today = it?.days?.last()?.date ?: today(), overview = it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                FeedingOverviewUiState(today = today()),
            )

    private fun today(): LocalDate = clock.today(timeZoneProvider.current())

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SECONDS_PER_MINUTE = 60
    }
}
