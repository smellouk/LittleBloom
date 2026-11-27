package io.github.smellouk.littlebloom.feature.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LearnUiState(
    val content: LearnContent? = null,
    val failed: Boolean = false,
    val pending: LearnItem? = null,
)

sealed interface LearnAction {
    data class Select(val item: LearnItem) : LearnAction

    data object Confirm : LearnAction

    data object Cancel : LearnAction

    data object Retry : LearnAction
}

/** Koin singleton: consent lasts until the app process ends, including navigation away and back. */
class LearnBrowserSession {
    var confirmed: Boolean = false
        private set

    fun confirm() {
        confirmed = true
    }
}

class LearnViewModel(
    private val loader: LearnContentLoader,
    private val languageProvider: AppLanguageProvider,
    private val externalActions: ExternalActions,
    private val session: LearnBrowserSession,
) : ViewModel() {
    private val mutableState = MutableStateFlow(LearnUiState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun onAction(action: LearnAction) {
        when (action) {
            is LearnAction.Select -> {
                // Only links from the loaded, bundled catalogue can reach the platform port.
                if (state.value.content
                        ?.sections
                        ?.flatMap { it.items }
                        ?.contains(action.item) != true
                ) {
                    return
                }
                if (session.confirmed) {
                    externalActions.openUrl(action.item.url)
                } else {
                    mutableState.update { it.copy(pending = action.item) }
                }
            }
            LearnAction.Confirm -> {
                val item = state.value.pending ?: return
                mutableState.update { it.copy(pending = null) }
                session.confirm()
                externalActions.openUrl(item.url)
            }
            LearnAction.Cancel -> mutableState.update { it.copy(pending = null) }
            LearnAction.Retry -> load()
        }
    }

    private fun load() {
        viewModelScope.launch {
            mutableState.update { it.copy(failed = false) }
            try {
                val content = loader.load(languageProvider.current())
                mutableState.update { it.copy(content = content) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(failed = true) }
            }
        }
    }
}
