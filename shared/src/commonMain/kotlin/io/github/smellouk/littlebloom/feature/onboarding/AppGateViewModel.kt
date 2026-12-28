package io.github.smellouk.littlebloom.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** What the app root shows. */
enum class AppGate { LOADING, ONBOARDING, REACCEPTANCE, MAIN }

data class AppUiState(
    val visualDesign: VisualDesign = VisualDesign.OTTER_TIDE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val gate: AppGate = AppGate.LOADING,
    /**
     * The tab main opens on when it is composed afresh ([mainStartPage]). The nav host reads it
     * once per fresh launch, so changing the setting never navigates away from the current screen.
     */
    val startPage: StartPage = StartPage.HOME,
    /** Dot badges on the Feeding / Growth tabs while a timer runs (DESIGN_SYSTEM.md §8.2). */
    val feedingRunning: Boolean = false,
    val sleepRunning: Boolean = false,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
    val keepScreenOn: Boolean = false,
    val animationsEnabled: Boolean = true,
)

sealed interface AppAction {
    /** Re-acceptance → "Record a feeding first": defer the legal step until the next feeding is stopped. */
    data object RecordFeedingFirst : AppAction
}

/**
 * Where main opens when it is composed afresh (SCREENS.md §2 "Start page" table). The onboarding
 * and re-acceptance gates are decided before this; the reminder alarm overlays whatever is shown.
 *
 * @param deferredForFeeding re-acceptance → "Record a feeding first": open Feeding.
 * @param onboardedThisLaunch onboarding was completed in this launch: first completion lands on Home.
 */
internal fun mainStartPage(
    settings: AppSettings,
    deferredForFeeding: Boolean,
    onboardedThisLaunch: Boolean,
): StartPage =
    when {
        deferredForFeeding -> StartPage.FEEDING
        onboardedThisLaunch -> StartPage.HOME
        else -> settings.startPage
    }

/**
 * App root state: theme and the gate (onboarding → re-acceptance → main). Re-acceptance is never
 * shown on top of a running feeding (SCREENS.md §13); it returns once the timer is stopped.
 * Also applies the secure-screen setting at startup and records the app-wide first use (the clock
 * of the deferred backup tip, PRD FR-14) once onboarding is done, whatever the start page.
 */
class AppGateViewModel(
    settingsRepository: SettingsRepository,
    requiredConsents: RequiredConsentsUseCase,
    feedingRepository: FeedingRepository,
    sleepRepository: SleepRepository,
    activeBaby: ActiveBabyProvider,
    private val screenSecurity: ScreenSecurity,
    private val clock: Clock,
) : ViewModel() {
    private val deferredForFeeding = MutableStateFlow(false)
    private var sawRunningWhileDeferred = false

    /** Onboarding was shown in this launch (so its completion lands on Home). */
    private var sawOnboarding = false

    // Any baby's timer counts: re-acceptance must never cover a running feed (tandem included).
    private val runningFeeds = feedingRepository.observeRunningAllBabies()
    private val sleepRunning = sleepRepository.observeRunningAllBabies().map { it.isNotEmpty() }.distinctUntilChanged()

    val state: StateFlow<AppUiState> =
        combine(
            combine(settingsRepository.observeSettings(), activeBaby.observeActiveBabyId()) { settings, baby ->
                settings to settings.themeFor(baby.takeIf { settings.onboardingCompleted })
            },
            requiredConsents(),
            runningFeeds,
            deferredForFeeding,
            sleepRunning,
        ) { (settings, theme), required, feeds, deferred, isSleeping ->
            val isRunning = feeds.isNotEmpty()
            if (!settings.onboardingCompleted) sawOnboarding = true
            val gate =
                when {
                    !settings.onboardingCompleted -> AppGate.ONBOARDING
                    required.isNotEmpty() && !isRunning && !deferred -> AppGate.REACCEPTANCE
                    else -> AppGate.MAIN
                }
            AppUiState(
                themeMode = theme.mode,
                visualDesign = theme.design,
                gate = gate,
                startPage = mainStartPage(settings, deferred, sawOnboarding),
                feedingRunning = isRunning,
                sleepRunning = isSleeping,
                measurementSystem = settings.measurementSystem,
                keepScreenOn = settings.keepScreenOnWhileFeeding && feeds.any { !it.isPaused },
                animationsEnabled = settings.animationsEnabled,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            // Starts the 7 days before the backup tip; set once, when the main app is first reached.
            // Collected (not taken once) so it also restarts after "Delete all data" and a new onboarding.
            settingsRepository
                .observeSettings()
                .map { it.onboardingCompleted && it.firstUseAt == null }
                .distinctUntilChanged()
                .collect { missing ->
                    if (missing) {
                        settingsRepository.update {
                            if (it.firstUseAt ==
                                null
                            ) {
                                it.copy(firstUseAt = clock.now())
                            } else {
                                it
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            settingsRepository
                .observeSettings()
                .map { it.secureScreenEnabled }
                .distinctUntilChanged()
                .collect { screenSecurity.setSecure(it) }
        }
        viewModelScope.launch {
            runningFeeds.map { it.isNotEmpty() }.distinctUntilChanged().collect { isRunning ->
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
