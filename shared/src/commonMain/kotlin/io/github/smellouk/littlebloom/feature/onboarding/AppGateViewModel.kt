package io.github.smellouk.littlebloom.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the app root shows. */
enum class AppGate { LOADING, ONBOARDING, REACCEPTANCE, MAIN }

data class AppUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val gate: AppGate = AppGate.LOADING,
    /** Main opens on the Feeding tab ("Record a feeding first" on re-acceptance). */
    val startOnFeeding: Boolean = false,
    /** Dot badges on the Feeding / Growth tabs while a timer runs (DESIGN_SYSTEM.md §8.2). */
    val feedingRunning: Boolean = false,
    val sleepRunning: Boolean = false,
)

sealed interface AppAction {
    /** Re-acceptance → "Record a feeding first": defer the legal step until the next feeding is stopped. */
    data object RecordFeedingFirst : AppAction
}

/**
 * App root state: theme and the gate (onboarding → re-acceptance → main). Re-acceptance is never
 * shown on top of a running feeding (SCREENS.md §13); it returns once the timer is stopped.
 * Also applies the secure-screen setting at startup.
 */
class AppGateViewModel(
    settingsRepository: SettingsRepository,
    requiredConsents: RequiredConsentsUseCase,
    feedingRepository: FeedingRepository,
    sleepRepository: SleepRepository,
    private val screenSecurity: ScreenSecurity,
) : ViewModel() {
    private val deferredForFeeding = MutableStateFlow(false)
    private var sawRunningWhileDeferred = false

    private val running = feedingRepository.observeRunning().map { it != null }.distinctUntilChanged()
    private val sleepRunning = sleepRepository.observeRunning().map { it != null }.distinctUntilChanged()

    val state: StateFlow<AppUiState> =
        combine(
            settingsRepository.observeSettings(),
            requiredConsents(),
            running,
            deferredForFeeding,
            sleepRunning,
        ) { settings, required, isRunning, deferred, isSleeping ->
            val gate =
                when {
                    !settings.onboardingCompleted -> AppGate.ONBOARDING
                    required.isNotEmpty() && !isRunning && !deferred -> AppGate.REACCEPTANCE
                    else -> AppGate.MAIN
                }
            AppUiState(
                themeMode = settings.themeMode,
                gate = gate,
                startOnFeeding = deferred,
                feedingRunning = isRunning,
                sleepRunning = isSleeping,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            settingsRepository
                .observeSettings()
                .map { it.secureScreenEnabled }
                .distinctUntilChanged()
                .collect { screenSecurity.setSecure(it) }
        }
        viewModelScope.launch {
            running.collect { isRunning ->
                if (!deferredForFeeding.value) return@collect
                if (isRunning) {
                    sawRunningWhileDeferred = true
                } else if (sawRunningWhileDeferred) {
                    sawRunningWhileDeferred = false
                    deferredForFeeding.value = false
                }
            }
        }
    }

    fun onAction(action: AppAction) {
        when (action) {
            AppAction.RecordFeedingFirst -> deferredForFeeding.value = true
        }
    }
}
