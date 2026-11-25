package io.github.smellouk.littlebloom.feature.babies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.feeding.everySecond
import io.github.smellouk.littlebloom.feature.home.BabyAge
import io.github.smellouk.littlebloom.feature.home.age
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration

/** One baby in the switcher (PRD FR-25, SCREENS.md §2 "Baby switcher"). */
data class BabyItemUi(
    val id: String,
    val name: String,
    val initial: String,
    val color: BabyColor,
    val age: BabyAge? = null,
    /** Elapsed time of the baby's running feed; null when none runs. */
    val feedingElapsed: Duration? = null,
    val sleeping: Boolean = false,
)

data class BabySwitcherUiState(
    /** Non-archived babies in display order. */
    val babies: List<BabyItemUi> = emptyList(),
    val activeId: String? = null,
    val sheetOpen: Boolean = false,
) {
    val active: BabyItemUi? get() = babies.firstOrNull { it.id == activeId } ?: babies.firstOrNull()

    /** The switcher (and every baby label) exists only with two or more babies. */
    val isMulti: Boolean get() = babies.size > 1

    /** With exactly two babies: the other one, for the one-tap swap. */
    val swapTarget: BabyItemUi? get() = if (babies.size == 2) babies.firstOrNull { it.id != active?.id } else null
}

sealed interface BabySwitcherAction {
    data object Open : BabySwitcherAction

    data object Dismiss : BabySwitcherAction

    data class Select(
        val id: String,
    ) : BabySwitcherAction

    /** Exactly two babies: show the other one. */
    data object Swap : BabySwitcherAction

    /** "Add baby" in the sheet; the host navigates to the new-baby form. */
    data object AddBaby : BabySwitcherAction
}

/**
 * The fast switcher shared by the main tabs' headers. One instance lives at the navigation root and
 * is handed down through [LocalBabySwitcher], so feature view models stay unaware of it.
 */
class BabySwitcherViewModel(
    private val activeBaby: ActiveBabyProvider,
    feedingSession: FeedingSessionUseCases,
    sleepSession: SleepSessionUseCases,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    ticks: Flow<Unit> = everySecond(),
) : ViewModel() {
    private val sheetOpen = MutableStateFlow(false)

    /** Running timers only tick while the sheet shows them. */
    private val sheetTicks = sheetOpen.flatMapLatest { open -> if (open) ticks else flowOf(Unit) }

    val state: StateFlow<BabySwitcherUiState> =
        combine(
            combine(activeBaby.observeBabies(), activeBaby.observeActiveBabyId()) { babies, id -> babies to id },
            feedingSession.observeRunningAllBabies(),
            sleepSession.observeRunningAllBabies(),
            sheetOpen,
            sheetTicks,
        ) { (babies, activeId), feedings, sleeps, open, _ ->
            val now = clock.now()
            val today = clock.today(timeZoneProvider.current())
            BabySwitcherUiState(
                babies =
                    babies.map { baby ->
                        baby.toItem(
                            age = baby.age(today),
                            feedingElapsed = feedings.firstOrNull { it.babyId == baby.id }?.recordedDuration(now),
                            sleeping = sleeps.any { it.babyId == baby.id },
                        )
                    },
                activeId = activeId?.value,
                sheetOpen = open,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BabySwitcherUiState())

    fun onAction(action: BabySwitcherAction) {
        when (action) {
            BabySwitcherAction.Open -> if (state.value.isMulti) sheetOpen.value = true
            BabySwitcherAction.Dismiss, BabySwitcherAction.AddBaby -> sheetOpen.value = false
            is BabySwitcherAction.Select -> {
                sheetOpen.value = false
                viewModelScope.launch { activeBaby.select(RecordId(action.id)) }
            }
            BabySwitcherAction.Swap -> {
                val target = state.value.swapTarget ?: return
                viewModelScope.launch { activeBaby.select(RecordId(target.id)) }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

internal fun Baby.toItem(
    age: BabyAge? = null,
    feedingElapsed: Duration? = null,
    sleeping: Boolean = false,
): BabyItemUi = BabyItemUi(id.value, name, initial, color, age, feedingElapsed, sleeping)
