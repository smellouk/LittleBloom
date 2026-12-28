package io.github.smellouk.littlebloom.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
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
    /** Adding a new baby ("Add baby") rather than editing one. */
    val isNew: Boolean = false,
    /** The colour picker is offered once there is (or will be) more than one baby. */
    val showColor: Boolean = false,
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

/** What the profile form edits (see `BabyProfileRoute`). */
data class BabyProfileTarget(
    /** The baby to edit; null = the active baby, unless [addNew]. */
    val babyId: String? = null,
    val addNew: Boolean = false,
    /** Show the new baby once saved (added from the switcher). */
    val makeActive: Boolean = false,
)

/**
 * Settings → Baby profile (PRD FR-01, FR-25): edit name, date of birth, birth weight and length
 * (and the colour once there are two babies), or add a new baby.
 */
class BabyProfileViewModel(
    private val target: BabyProfileTarget,
    private val babyRepository: BabyRepository,
    private val activeBaby: ActiveBabyProvider,
    private val babyManager: BabyManager,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    languageProvider: AppLanguageProvider,
    private val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
) : ViewModel() {
    private val language = languageProvider.current()
    private var existing: Baby? = null

    private val _state =
        MutableStateFlow(
            BabyProfileUiState(today = clock.today(timeZoneProvider), language = language, isNew = target.addNew),
        )
    val state: StateFlow<BabyProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val baby =
                when {
                    target.addNew -> null
                    target.babyId != null -> babyRepository.get(RecordId(target.babyId))
                    else -> activeBaby.activeBaby()
                }
            existing = baby
            val babies = babyRepository.observeBabies().first()
            val form =
                if (baby == null) {
                    BabyProfileFormState(color = babyManager.suggestedColor(), measurementSystem = measurementSystem)
                } else {
                    BabyProfileFormState.from(baby, language.decimalSeparator(), measurementSystem)
                }
            _state.update {
                it.copy(
                    form = form,
                    showColor = target.addNew || babies.size > 1,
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
        if (_state.value.isSaving || _state.value.isLoading) return
        val today = clock.today(timeZoneProvider)
        val form = _state.value.form.copy(showAllErrors = true)
        val baby = form.toBaby(existing?.id ?: RecordId.random(), today)
        _state.update { it.copy(form = form, today = today) }
        if (baby == null) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            existing = babyManager.save(baby, makeActive = target.makeActive && existing == null)
            _state.update { it.copy(isSaving = false, saved = true) }
        }
    }
}

fun AppLanguage.decimalSeparator(): Char =
    when (this) {
        AppLanguage.DE, AppLanguage.FR -> ','
        AppLanguage.AR -> '٫'
        AppLanguage.EN -> '.'
    }
