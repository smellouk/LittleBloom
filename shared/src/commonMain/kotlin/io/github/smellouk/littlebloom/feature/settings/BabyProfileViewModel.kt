package io.github.smellouk.littlebloom.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class BabyProfileUiState(
    val form: BabyProfileFormState = BabyProfileFormState(),
    val today: LocalDate,
    val language: AppLanguage = AppLanguage.EN,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    /** One-shot: the profile was saved; the route navigates back. */
    val saved: Boolean = false,
)

sealed interface BabyProfileAction {
    data class Update(
        val form: BabyProfileFormState,
    ) : BabyProfileAction

    data object Save : BabyProfileAction
}

/** Settings → Baby profile (PRD FR-01): edit name, date of birth, birth weight and length. */
class BabyProfileViewModel(
    private val babyRepository: BabyRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    languageProvider: AppLanguageProvider,
) : ViewModel() {
    private val language = languageProvider.current()
    private var babyId: RecordId? = null

    private val _state =
        MutableStateFlow(BabyProfileUiState(today = clock.today(timeZoneProvider), language = language))
    val state: StateFlow<BabyProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val baby = babyRepository.observeBaby().first()
            babyId = baby?.id
            _state.update {
                it.copy(
                    form = BabyProfileFormState.from(baby, language.decimalSeparator()),
                    isLoading = false,
                )
            }
        }
    }

    fun onAction(action: BabyProfileAction) {
        when (action) {
            is BabyProfileAction.Update -> _state.update { it.copy(form = action.form) }
            BabyProfileAction.Save -> save()
        }
    }

    private fun save() {
        if (_state.value.isSaving) return
        val today = clock.today(timeZoneProvider)
        val form = _state.value.form.copy(showAllErrors = true)
        val baby = form.toBaby(babyId ?: RecordId.random(), today)
        _state.update { it.copy(form = form, today = today) }
        if (baby == null) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            babyRepository.save(baby)
            babyId = baby.id
            _state.update { it.copy(isSaving = false, saved = true) }
        }
    }
}

fun AppLanguage.decimalSeparator(): Char = if (this == AppLanguage.DE) ',' else '.'
