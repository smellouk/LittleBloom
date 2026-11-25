package io.github.smellouk.littlebloom.feature.legal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.model.LegalDocument
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LegalDocumentUiState(
    val document: LegalDocument,
    val language: AppLanguage,
    val text: LegalText? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val comfortableReading: Boolean = false,
)

sealed interface LegalDocumentAction {
    data class SwitchLanguage(
        val language: AppLanguage,
    ) : LegalDocumentAction

    data object ToggleComfortableReading : LegalDocumentAction
}

/** Legal reader (SCREENS.md §15): loads the bundled document in the app language (EN fallback). */
class LegalDocumentViewModel(
    document: LegalDocument,
    private val loader: LegalTextLoader,
    languageProvider: AppLanguageProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(LegalDocumentUiState(document, languageProvider.current()))
    val state: StateFlow<LegalDocumentUiState> = _state.asStateFlow()

    init {
        load(_state.value.language)
    }

    fun onAction(action: LegalDocumentAction) {
        when (action) {
            is LegalDocumentAction.SwitchLanguage -> if (action.language != _state.value.language) load(action.language)
            LegalDocumentAction.ToggleComfortableReading ->
                _state.update { it.copy(comfortableReading = !it.comfortableReading) }
        }
    }

    private var loadJob: Job? = null

    private fun load(language: AppLanguage) {
        // A slower earlier load must never overwrite the newer selection.
        loadJob?.cancel()
        _state.update { it.copy(language = language, isLoading = true) }
        loadJob =
            viewModelScope.launch {
                val text = loader.load(_state.value.document, language)
                _state.update { it.copy(text = text, isLoading = false, loadFailed = text == null) }
            }
    }
}
