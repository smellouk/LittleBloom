package io.github.smellouk.littlebloom.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.designsystem.component.LbLegalDocumentContainer
import io.github.smellouk.littlebloom.core.designsystem.component.lbLegalTextStyles
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.AppLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.BundledContent
import io.github.smellouk.littlebloom.feature.legal.LegalLoadFailed
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.navigation.MainScreenScaffold
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.about_whats_new
import io.github.smellouk.littlebloom.resources.about_whats_new_version
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.stringResource

/** One entry of the bundled `files/whatsnew/{lang}.json` (ARCHITECTURE.md §7). */
@Serializable
data class WhatsNewEntry(
    val versionCode: Int,
    val versionName: String,
    val date: String,
    val items: List<String>,
)

object WhatsNewParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** Entries newest first; empty for malformed input. */
    fun parse(text: String): List<WhatsNewEntry> =
        runCatching { json.decodeFromString<List<WhatsNewEntry>>(text) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.versionCode }

    fun path(language: AppLanguage): String = "files/whatsnew/${language.tag}.json"
}

data class WhatsNewHistoryUiState(
    val entries: List<WhatsNewEntry> = emptyList(),
    val language: AppLanguage = AppLanguage.EN,
    val isLoading: Boolean = true,
)

/** Full What's new history (SCREENS.md §14b). */
class WhatsNewHistoryViewModel(
    private val content: BundledContent,
    languageProvider: AppLanguageProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(WhatsNewHistoryUiState(language = languageProvider.current()))
    val state: StateFlow<WhatsNewHistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val language = _state.value.language
            val text = content.read(WhatsNewParser.path(language)) ?: content.read(WhatsNewParser.path(AppLanguage.EN))
            _state.update { it.copy(entries = text?.let(WhatsNewParser::parse).orEmpty(), isLoading = false) }
        }
    }
}

/** Versions newest first: header "0.1.0 · 25 Nov 2026" and bullet items, in legal reader typography. */
@Composable
fun WhatsNewHistoryScreen(
    state: WhatsNewHistoryUiState,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val styles = lbLegalTextStyles()
    MainScreenScaffold(
        title = stringResource(Res.string.about_whats_new),
        onEmergency = onEmergency,
        onBack = onBack,
        modifier = modifier.testTag("whats_new_history"),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(LbSpacing.s4),
        ) {
            LbLegalDocumentContainer {
                if (!state.isLoading && state.entries.isEmpty()) LegalLoadFailed()
                state.entries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                        val date = runCatching { LocalDate.parse(entry.date) }.getOrNull()
                        Text(
                            if (date != null) {
                                stringResource(
                                    Res.string.about_whats_new_version,
                                    entry.versionName,
                                    formatDate(date, state.language),
                                )
                            } else {
                                entry.versionName
                            },
                            style = styles.heading,
                            modifier = Modifier.semantics { heading() },
                        )
                        entry.items.forEach { item ->
                            Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                                Text("•", style = styles.body)
                                Text(item, style = styles.body)
                            }
                        }
                    }
                }
            }
        }
    }
}
