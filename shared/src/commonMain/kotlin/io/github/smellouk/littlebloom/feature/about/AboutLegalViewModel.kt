package io.github.smellouk.littlebloom.feature.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.LegalConsentRepository
import io.github.smellouk.littlebloom.core.domain.time.localDate
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

data class AboutLegalUiState(
    val versionName: String,
    val versionCode: Int,
    val flavor: String,
    val sourceCodeUrl: String,
    val language: AppLanguage = AppLanguage.EN,
    /** Date of the most recent acceptance, null if nothing was accepted (shouldn't happen after onboarding). */
    val acceptedOn: LocalDate? = null,
    /** Accepted versions in disclaimer / terms / privacy order; null where not accepted. */
    val acceptedVersions: List<Int?> = emptyList(),
) {
    val issuesUrl: String get() = sourceCodeUrl.trimEnd('/') + "/issues"
}

/** Settings → About & legal hub (SCREENS.md §16). */
class AboutLegalViewModel(
    buildInfo: BuildInfo,
    consentRepository: LegalConsentRepository,
    timeZoneProvider: TimeZoneProvider,
    languageProvider: AppLanguageProvider,
) : ViewModel() {
    private val initial =
        AboutLegalUiState(
            versionName = buildInfo.versionName,
            versionCode = buildInfo.versionCode,
            flavor = buildInfo.flavor,
            sourceCodeUrl = buildInfo.sourceCodeUrl,
            language = languageProvider.current(),
        )

    val state: StateFlow<AboutLegalUiState> =
        consentRepository
            .observeConsents()
            .map { consents ->
                val latest = consents.maxOfOrNull { it.acceptedAt }
                initial.copy(
                    acceptedOn = latest?.localDate(timeZoneProvider.current()),
                    acceptedVersions =
                        LegalDocument.entries.map { doc ->
                            consents.filter { it.document == doc }.maxOfOrNull { it.version }
                        },
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
