package io.github.smellouk.littlebloom.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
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
    val today: LocalDate,
    val language: AppLanguage = AppLanguage.EN,
    val disclaimer: LegalText? = null,
    val disclaimerLoadFailed: Boolean = false,
    val profile: BabyProfileFormState = BabyProfileFormState(),
    val isNight: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    /** Names of the babies already saved in this step ("Twins or more?"), in order. */
    val addedBabies: List<String> = emptyList(),
) {
    /** 1-based position for "Step 2 of 4". */
    val stepNumber: Int get() = OnboardingSteps.visible.indexOf(step).coerceAtLeast(0) + 1
    val totalSteps: Int get() = OnboardingSteps.visible.size
    val canGoBack: Boolean get() = OnboardingSteps.visible.indexOf(step) > 0
}

sealed interface OnboardingAction {
    data class SetUnits(val system: MeasurementSystem) : OnboardingAction

    data class SetThemeMode(val mode: ThemeMode) : OnboardingAction

    data class SetDesign(val design: VisualDesign) : OnboardingAction

    /** The step's primary button. */
    data object Primary : OnboardingAction

    data object Back : OnboardingAction

    data class UpdateProfile(
        val form: BabyProfileFormState,
    ) : OnboardingAction

    data object ToggleNight : OnboardingAction

    /** "Twins or more? Add another baby": saves this baby and starts a blank form for the next. */
    data object AddAnotherBaby : OnboardingAction
}

/**
 * The onboarding step machine (SCREENS.md §1, PRD FR-14 v1.3): four steps. Notification permission,
 * crash reports and the backup tip are no longer asked here; they come up where they matter.
 */
object OnboardingSteps {
    /** Shown steps in order; never contains DONE. */
    val visible: List<OnboardingStep> = OnboardingStep.entries.filter { it != OnboardingStep.DONE }

    fun next(step: OnboardingStep): OnboardingStep =
        visible.getOrNull(visible.indexOf(step) + 1) ?: OnboardingStep.DONE

    fun previous(step: OnboardingStep): OnboardingStep = visible.getOrNull(visible.indexOf(step) - 1) ?: step
}

/**
 * Onboarding: one screen per step; the step index is persisted after each step so the flow
 * resumes after process death. Acceptance is recorded only when the step's button is pressed.
 * Saving the baby profile (the last step) completes onboarding.
 */
class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val babyRepository: BabyRepository,
    private val babyManager: BabyManager,
    private val requiredConsents: RequiredConsentsUseCase,
    private val whatsNew: WhatsNewUseCase,
    private val legalLoader: LegalTextLoader,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    languageProvider: AppLanguageProvider,
) : ViewModel() {
    private var babyId: RecordId? = null

    private val _state =
        MutableStateFlow(
            OnboardingUiState(
                today = clock.today(timeZoneProvider),
                language = languageProvider.current(),
            ),
        )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.observeSettings().first()
            val babies = babyRepository.observeBabies().first()
            // A saved theme marks a completed profile. Resume the sibling draft after "Add another baby".
            val baby = babies.lastOrNull()?.takeUnless { it.id in settings.babyThemes }
            val adding = baby == null && babies.isNotEmpty()
            val nextColor = if (adding) babyManager.suggestedColor() else null
            babyId = baby?.id
            _state.update {
                it.copy(
                    step = settings.onboardingStep,
                    profile =
                        nextColor?.let { color ->
                            BabyProfileFormState(color = color, measurementSystem = settings.measurementSystem)
                        }
                            ?: BabyProfileFormState.from(
                                baby,
                                it.language.decimalSeparator(),
                                settings.measurementSystem,
                            ),
                    addedBabies = babies.filter { b -> b.id != baby?.id }.map { b -> b.name },
                    isLoading = false,
                )
            }
        }
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                _state.update {
                    it.copy(
                        isNight = settings.themeMode == ThemeMode.NIGHT,
                        themeMode = settings.themeMode,
                    )
                }
            }
        }
        viewModelScope.launch {
            val text = legalLoader.load(LegalDocument.DISCLAIMER, _state.value.language)
            _state.update { it.copy(disclaimer = text, disclaimerLoadFailed = text == null) }
        }
    }

    fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Primary -> primary()
            OnboardingAction.Back -> back()
            is OnboardingAction.UpdateProfile -> _state.update { it.copy(profile = action.form) }
            is OnboardingAction.SetUnits -> {
                _state.update { it.copy(profile = it.profile.inSystem(action.system, it.language.decimalSeparator())) }
                viewModelScope.launch { settingsRepository.update { it.copy(measurementSystem = action.system) } }
            }
            is OnboardingAction.SetThemeMode ->
                viewModelScope.launch {
                    settingsRepository.update { it.copy(themeMode = action.mode) }
                }
            is OnboardingAction.SetDesign ->
                viewModelScope.launch {
                    settingsRepository.update { it.copy(visualDesign = action.design) }
                }
            OnboardingAction.ToggleNight -> toggleNight()
            OnboardingAction.AddAnotherBaby -> addAnotherBaby()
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
            OnboardingStep.DONE -> Unit
        }
    }

    private fun saveProfile() {
        val current = _state.value
        // After "Add another baby" an untouched blank form just finishes.
        if (current.addedBabies.isNotEmpty() && babyId == null && current.profile.isBlank()) {
            busy { whatsNew.markSeen() }
            return
        }
        val today = clock.today(timeZoneProvider)
        val form = current.profile.copy(showAllErrors = true)
        _state.update { it.copy(profile = form, today = today) }
        val baby = form.toBaby(babyId ?: RecordId.random(), today) ?: return
        busy {
            babyManager.save(baby)
            settingsRepository.update { it.withBabyTheme(baby.id, it.themeFor(null)) }
            babyId = baby.id
            // Completing onboarding on a fresh install: nothing is "new" yet (FR-16).
            whatsNew.markSeen()
        }
    }

    private fun addAnotherBaby() {
        val current = _state.value
        if (current.isBusy || current.isLoading || current.step != OnboardingStep.BABY_PROFILE) return
        val today = clock.today(timeZoneProvider)
        val form = current.profile.copy(showAllErrors = true)
        _state.update { it.copy(profile = form, today = today) }
        val baby = form.toBaby(babyId ?: RecordId.random(), today) ?: return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            babyManager.save(baby)
            settingsRepository.update { settings ->
                settings
                    .withBabyTheme(
                        baby.id,
                        settings.themeFor(null),
                    ).copy(visualDesign = VisualDesign.OTTER_TIDE, themeMode = ThemeMode.SYSTEM)
            }
            babyId = null
            val nextColor = babyManager.suggestedColor()
            _state.update {
                it.copy(
                    isBusy = false,
                    addedBabies = it.addedBabies + baby.name,
                    profile = BabyProfileFormState(color = nextColor, measurementSystem = it.profile.measurementSystem),
                )
            }
        }
    }

    /** Runs [work], then moves to the next step. */
    private fun busy(work: suspend () -> Unit) {
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            work()
            moveTo(OnboardingSteps.next(_state.value.step))
            _state.update { it.copy(isBusy = false) }
        }
    }

    private fun advance() {
        viewModelScope.launch { moveTo(OnboardingSteps.next(_state.value.step)) }
    }

    private fun back() {
        val current = _state.value
        if (!current.canGoBack || current.isBusy) return
        viewModelScope.launch { moveTo(OnboardingSteps.previous(current.step)) }
    }

    private suspend fun moveTo(step: OnboardingStep) {
        _state.update { it.copy(step = step) }
        val first =
            if (step == OnboardingStep.DONE) {
                babyRepository
                    .observeBabies()
                    .first()
                    .firstOrNull()
                    ?.id
            } else {
                null
            }
        settingsRepository.update { settings ->
            val next = settings.copy(onboardingStep = step)
            if (first == null) {
                next
            } else {
                next.copy(
                    activeBabyId = first,
                    visualDesign = VisualDesign.OTTER_TIDE,
                    themeMode = ThemeMode.SYSTEM,
                )
            }
        }
    }

    private fun toggleNight() {
        viewModelScope.launch {
            settingsRepository.update {
                it.copy(themeMode = if (it.themeMode == ThemeMode.NIGHT) ThemeMode.SYSTEM else ThemeMode.NIGHT)
            }
        }
    }
}
