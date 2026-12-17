package io.github.smellouk.littlebloom.feature.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.home.runningStrips
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

internal class FeedingBarViewModel(
    private val active: ActiveBabyProvider,
    feeding: FeedingRepository,
    clock: Clock,
    zone: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    val strips =
        combine(
            feeding.observeRunningAllBabies(),
            active.observeBabies(),
            active.observeActiveBabyId(),
            ticks.onStart { emit(Unit) },
        ) { feeds, babies, selected, _ ->
            runningStrips(feeds, babies, selected, clock.now(), zone.current())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    fun open(babyId: String, onSelected: () -> Unit) {
        viewModelScope.launch {
            active.select(RecordId(babyId))
            onSelected()
        }
    }
}
