package io.github.smellouk.littlebloom.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.LegalText
import io.github.smellouk.littlebloom.feature.legal.LegalTextLoader
import io.github.smellouk.littlebloom.feature.settings.BabyProfileFormState
import io.github.smellouk.littlebloom.feature.settings.decimalSeparator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    /** Visible steps in order (no crash step without crash reporting); never contains DONE. */
    val steps: List<OnboardingStep> = OnboardingSteps.visible(hasCrashReporting = false),
    val today: LocalDate,
    val language: AppLanguage = AppLanguage.EN,
    val disclaimer: LegalText? = null,
    val disclaimerLoadFailed: Boolean = false,
    val profile: BabyProfileFormState = BabyProfileFormState(),
    /** True after the first permission request (granted or denied); the button becomes Continue. */
    val notificationsRequested: Boolean = false,
    val notificationsGranted: Boolean = false,
    val crashReportingEnabled: Boolean = false,
    val isNight: Boolean = false,
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
) {
    /** 1-based position for "Step 2 of 7". */
    val stepNumber: Int get() = steps.indexOf(step).coerceAtLeast(0) + 1
    val totalSteps: Int get() = steps.size
    val canGoBack: Boolean get() = steps.indexOf(step) > 0
}

sealed interface OnboardingAction {
    /** The step's primary button. */
    data object Primary : OnboardingAction

    /** "Later" (notifications step). */
    data object Later : OnboardingAction

    data object Back : OnboardingAction

    data class UpdateProfile(
        val form: BabyProfileFormState,
    ) : OnboardingAction

    data class SetCrashReporting(
        val enabled: Boolean,
    ) : OnboardingAction

    data object ToggleNight : OnboardingAction
}

/** The onboarding step machine (SCREENS.md §1, PRD FR-14). */
object OnboardingSteps {
    fun visible(hasCrashReporting: Boolean): List<OnboardingStep> =
        OnboardingStep.entries.filter { step ->
            step != OnboardingStep.DONE && (hasCrashReporting || step != OnboardingStep.CRASH_REPORTING)
        }

    fun next(
        step: OnboardingStep,
        steps: List<OnboardingStep>,
    ): OnboardingStep = steps.getOrNull(steps.indexOf(step) + 1) ?: OnboardingStep.DONE

    fun previous(
        step: OnboardingStep,
        steps: List<OnboardingStep>,
    ): OnboardingStep = steps.getOrNull(steps.indexOf(step) - 1) ?: step

    /** A persisted step that isn't shown in this build (crash step in foss) resumes at the next one. */
    fun normalize(
        step: OnboardingStep,
        steps: List<OnboardingStep>,
    ): OnboardingStep =
        when {
            step == OnboardingStep.DONE || step in steps -> step
            else -> next(OnboardingStep.entries[step.ordinal - 1], steps)
        }
}

/**
 * Onboarding: one screen per step; the step index is persisted after each step so the flow
 * resumes after process death. Acceptance is recorded only when the step's button is pressed.
 */
class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val babyRepository: BabyRepository,
    private val requiredConsents: RequiredConsentsUseCase,
    private val whatsNew: WhatsNewUseCase,
    private val permissionRequester: NotificationPermissionRequester,
    private val legalLoader: LegalTextLoader,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    buildInfo: BuildInfo,
    languageProvider: AppLanguageProvider,
) : ViewModel() {
    private val steps = OnboardingSteps.visible(buildInfo.hasCrashReporting)
    private var babyId: RecordId? = null

    private val _state =
        MutableStateFlow(
            OnboardingUiState(
                steps = steps,
                today = clock.today(timeZoneProvider),
                language = languageProvider.current(),
            ),
        )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.observeSettings().first()
            val baby = babyRepository.observeBaby().first()
            babyId = baby?.id
            _state.update {
                it.copy(
                    step = OnboardingSteps.normalize(settings.onboardingStep, steps),
                    crashReportingEnabled = settings.crashReportingEnabled,
                    profile = BabyProfileFormState.from(baby, it.language.decimalSeparator()),
                    isLoading = false,
                )
            }
        }
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                _state.update { it.copy(isNight = settings.themeMode == ThemeMode.NIGHT) }
            }
        }
        viewModelScope.launch {
            val text = legalLoader.load(LegalDocument.DISCLAIMER, _state.value.language)
            _state.update { it.copy(disclaimer = text, disclaimerLoadFailed = text == null) }
        }
        viewModelScope.launch {
            val granted = runCatching { permissionRequester.isGranted() }.getOrDefault(false)
            _state.update { it.copy(notificationsGranted = granted) }
        }
    }

    fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Primary -> primary()
            OnboardingAction.Later -> if (_state.value.step == OnboardingStep.NOTIFICATIONS) advance()
            OnboardingAction.Back -> back()
            is OnboardingAction.UpdateProfile -> _state.update { it.copy(profile = action.form) }
            is OnboardingAction.SetCrashReporting -> _state.update { it.copy(crashReportingEnabled = action.enabled) }
            OnboardingAction.ToggleNight -> toggleNight()
        }
    }

    private fun primary() {
        val current = _state.value
        if (current.isBusy || current.isLoading) return
        when (current.step) {
            OnboardingStep.WELCOME -> advance()
            OnboardingStep.DISCLAIMER ->
                if (current.disclaimer != null) busy { requiredConsents.accept(listOf(LegalDocument.DISCLAIMER)) }
            OnboardingStep.TERMS_PRIVACY ->
                busy { requiredConsents.accept(listOf(LegalDocument.TERMS, LegalDocument.PRIVACY)) }
            OnboardingStep.BABY_PROFILE -> saveProfile()
            OnboardingStep.NOTIFICATIONS -> if (current.notificationsRequested) advance() else requestNotifications()
            OnboardingStep.CRASH_REPORTING -> {
                val enabled = current.crashReportingEnabled
                busy { settingsRepository.update { it.copy(crashReportingEnabled = enabled) } }
            }
            OnboardingStep.BACKUP_TIP -> busy { whatsNew.markSeen() }
            OnboardingStep.DONE -> Unit
        }
    }

    private fun saveProfile() {
        val today = clock.today(timeZoneProvider)
        val form = _state.value.profile.copy(showAllErrors = true)
        _state.update { it.copy(profile = form, today = today) }
        val baby = form.toBaby(babyId ?: RecordId.random(), today) ?: return
        busy {
            babyRepository.save(baby)
            babyId = baby.id
        }
    }

    private fun requestNotifications() {
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val granted = runCatching { permissionRequester.request() }.getOrDefault(false)
            _state.update { it.copy(isBusy = false, notificationsRequested = true, notificationsGranted = granted) }
        }
    }

    /** Runs [work], then moves to the next step. */
    private fun busy(work: suspend () -> Unit) {
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            work()
            moveTo(OnboardingSteps.next(_state.value.step, steps))
            _state.update { it.copy(isBusy = false) }
        }
    }

    private fun advance() {
        viewModelScope.launch { moveTo(OnboardingSteps.next(_state.value.step, steps)) }
    }

    private fun back() {
        val current = _state.value
        if (!current.canGoBack || current.isBusy) return
        viewModelScope.launch { moveTo(OnboardingSteps.previous(current.step, steps)) }
    }

    private suspend fun moveTo(step: OnboardingStep) {
        _state.update { it.copy(step = step) }
        settingsRepository.update { it.copy(onboardingStep = step) }
    }

    private fun toggleNight() {
        viewModelScope.launch {
            settingsRepository.update {
                it.copy(themeMode = if (it.themeMode == ThemeMode.NIGHT) ThemeMode.SYSTEM else ThemeMode.NIGHT)
            }
        }
    }
}
