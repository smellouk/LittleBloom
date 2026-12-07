package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbFlowHeader
import io.github.smellouk.littlebloom.core.designsystem.component.lbLegalTextStyles
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_back
import io.github.smellouk.littlebloom.resources.legal_comfortable_reading
import io.github.smellouk.littlebloom.resources.legal_language_label
import io.github.smellouk.littlebloom.resources.legal_language_name_de
import io.github.smellouk.littlebloom.resources.legal_language_name_en
import io.github.smellouk.littlebloom.resources.legal_load_failed
import io.github.smellouk.littlebloom.resources.legal_title_disclaimer
import io.github.smellouk.littlebloom.resources.legal_title_privacy
import io.github.smellouk.littlebloom.resources.legal_title_terms
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Legal document reader (SCREENS.md §15): content-sized header (Back · `Aa` · Emergency, then the
 * wrapping document title), the rendered document and a language switch for this document.
 */
@Composable
fun LegalDocumentScreen(
    state: LegalDocumentUiState,
    onAction: (LegalDocumentAction) -> Unit,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.testTag("legal_document"),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LbFlowHeader(
                title = state.text?.title ?: stringResource(state.document.titleRes()),
                onBack = onBack,
                backContentDescription = stringResource(Res.string.common_back),
                trailingActions = {
                    IconToggleButton(
                        checked = state.comfortableReading,
                        onCheckedChange = { onAction(LegalDocumentAction.ToggleComfortableReading) },
                        modifier = Modifier.size(LbSizes.minTouchTarget),
                    ) {
                        Icon(
                            Icons.Rounded.FormatSize,
                            contentDescription = stringResource(Res.string.legal_comfortable_reading),
                        )
                    }
                    EmergencyTopBarAction(onClick = onEmergency)
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            val text = state.text
            when {
                text != null ->
                    LegalMarkdownBody(text, onLink = onLink, comfortableReading = state.comfortableReading)
                state.loadFailed -> LegalLoadFailed()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(stringResource(Res.string.legal_language_label), style = lbLegalTextStyles().meta)
            LbChipSet(
                options =
                    listOf(
                        LbChipOption(AppLanguage.DE, stringResource(Res.string.legal_language_name_de)),
                        LbChipOption(AppLanguage.EN, stringResource(Res.string.legal_language_name_en)),
                        LbChipOption(AppLanguage.FR, "Français"),
                        LbChipOption(AppLanguage.AR, "العربية"),
                    ),
                selected = setOf(state.text?.language ?: state.language),
                onToggle = { onAction(LegalDocumentAction.SwitchLanguage(it)) },
            )
        }
    }
}

/** Fallback when a bundled legal file is missing or unreadable (a build error; never blank). */
@Composable
fun LegalLoadFailed(modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.legal_load_failed),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

fun LegalDocument.titleRes(): StringResource =
    when (this) {
        LegalDocument.DISCLAIMER -> Res.string.legal_title_disclaimer
        LegalDocument.TERMS -> Res.string.legal_title_terms
        LegalDocument.PRIVACY -> Res.string.legal_title_privacy
    }
