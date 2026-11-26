package io.github.smellouk.littlebloom.feature.emergency

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.EmergencyGuidance
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdown
import io.github.smellouk.littlebloom.feature.legal.LegalTextLoader
import io.github.smellouk.littlebloom.feature.legal.MarkdownSection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class EmergencyUiState(
    /** The disclaimer's "In an emergency" section (bundled, offline); null until loaded or if missing. */
    val guidance: MarkdownSection? = null,
    /** [guidance] as warning signs for the list layout; null → show [guidance] as written. */
    val signs: EmergencyGuidance? = null,
    val language: AppLanguage = AppLanguage.EN,
    /** Only shown once onboarding is complete (SCREENS.md §12). */
    val babyName: String? = null,
    val babyBirthDate: LocalDate? = null,
)

sealed interface EmergencyAction {
    data object Call : EmergencyAction
}

/** Emergency screen (SCREENS.md §12). Static, bundled content; the call opens the dialer only. */
class EmergencyViewModel(
    activeBaby: ActiveBabyProvider,
    settingsRepository: SettingsRepository,
    private val loader: LegalTextLoader,
    languageProvider: AppLanguageProvider,
    private val externalActions: ExternalActions,
) : ViewModel() {
    private val guidance = MutableStateFlow<MarkdownSection?>(null)
    private val language = languageProvider.current()

    val state: StateFlow<EmergencyUiState> =
        combine(
            guidance,
            activeBaby.observeActiveBaby(),
            settingsRepository.observeSettings(),
        ) { section, baby, settings ->
            val showBaby = settings.onboardingCompleted && baby != null
            EmergencyUiState(
                guidance = section,
                signs = section?.let { LegalMarkdown.emergencyGuidance(it) },
                language = language,
                babyName = baby?.name?.takeIf { showBaby },
                babyBirthDate = baby?.birthDate?.takeIf { showBaby },
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            EmergencyUiState(language = language),
        )

    init {
        viewModelScope.launch {
            guidance.value =
                loader.load(LegalDocument.DISCLAIMER, language)?.body?.let { LegalMarkdown.emergencySection(it) }
        }
    }

    fun onAction(action: EmergencyAction) {
        when (action) {
            EmergencyAction.Call -> externalActions.dial(EMERGENCY_NUMBER)
        }
    }

    companion object {
        /** Germany / EU emergency number (PRD FR-12). */
        const val EMERGENCY_NUMBER: String = "112"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
