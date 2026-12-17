package io.github.smellouk.littlebloom.feature.legal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.model.LegalDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One changed document on the re-acceptance screen. */
data class ChangedDocument(
    val document: LegalDocument,
    val version: Int?,
    /** What changed, from the document's front matter; null shows a generic line. */
    val changes: String? = null,
)

data class ReacceptanceUiState(
    val documents: List<ChangedDocument> = emptyList(),
    val isAccepting: Boolean = false,
    /** Shown when the platform can't close the app ("Not now" on iOS). */
    val showAcceptToContinue: Boolean = false,
) {
    val changed: Set<LegalDocument> get() = documents.map { it.document }.toSet()
}

sealed interface ReacceptanceAction {
    data object Accept : ReacceptanceAction

    /** "Not now" where the app can't close itself. */
    data object NotNow : ReacceptanceAction
}

/** Legal re-acceptance (SCREENS.md §13): lists only the outdated documents and records acceptance. */
class ReacceptanceViewModel(
    private val requiredConsents: RequiredConsentsUseCase,
    private val loader: LegalTextLoader,
    private val languageProvider: AppLanguageProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(ReacceptanceUiState())
    val state: StateFlow<ReacceptanceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val required = requiredConsents().first()
            val language = languageProvider.current()
            val documents =
                required.map { document ->
                    val text = loader.load(document, language)
                    ChangedDocument(document, text?.version, text?.changes)
                }
            _state.update { it.copy(documents = documents) }
        }
    }

    fun onAction(action: ReacceptanceAction) {
        when (action) {
            ReacceptanceAction.Accept -> accept()
            ReacceptanceAction.NotNow -> _state.update { it.copy(showAcceptToContinue = true) }
        }
    }

    private fun accept() {
        val documents = _state.value.changed
        if (documents.isEmpty() || _state.value.isAccepting) return
        _state.update { it.copy(isAccepting = true) }
        viewModelScope.launch {
            requiredConsents.accept(documents)
            _state.update { it.copy(isAccepting = false) }
        }
    }
}
