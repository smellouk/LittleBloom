package io.github.smellouk.littlebloom.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.feature.legal.titleRes
import io.github.smellouk.littlebloom.feature.settings.SettingsGroupHeader
import io.github.smellouk.littlebloom.feature.settings.SettingsInfoRow
import io.github.smellouk.littlebloom.feature.settings.SettingsNavRow
import io.github.smellouk.littlebloom.feature.settings.flavorLabel
import io.github.smellouk.littlebloom.navigation.MainScreenScaffold
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.about_accepted_on
import io.github.smellouk.littlebloom.resources.about_app_name
import io.github.smellouk.littlebloom.resources.about_free_software
import io.github.smellouk.littlebloom.resources.about_group_legal
import io.github.smellouk.littlebloom.resources.about_group_open_source
import io.github.smellouk.littlebloom.resources.about_licenses
import io.github.smellouk.littlebloom.resources.about_report_problem
import io.github.smellouk.littlebloom.resources.about_source_code
import io.github.smellouk.littlebloom.resources.about_title
import io.github.smellouk.littlebloom.resources.about_version_line
import io.github.smellouk.littlebloom.resources.about_whats_new
import org.jetbrains.compose.resources.stringResource

/** Navigation targets of the About & legal hub. */
data class AboutLegalNavigation(
    val onBack: () -> Unit = {},
    val onEmergency: () -> Unit = {},
    val onWhatsNew: () -> Unit = {},
    val onDocument: (LegalDocument) -> Unit = {},
    val onLicenses: () -> Unit = {},
    /** External links; the caller confirms before opening the browser. */
    val onExternalLink: (String) -> Unit = {},
)

/** Settings → About & legal hub (SCREENS.md §16). */
@Composable
fun AboutLegalScreen(
    state: AboutLegalUiState,
    navigation: AboutLegalNavigation,
    modifier: Modifier = Modifier,
) {
    MainScreenScaffold(
        title = stringResource(Res.string.about_title),
        onEmergency = navigation.onEmergency,
        onBack = navigation.onBack,
        modifier = modifier.testTag("about_screen"),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = LbSpacing.s6),
        ) {
            Row(
                Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                LbIconBubble(
                    Icons.Rounded.Spa,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 48.dp,
                )
                Column {
                    Text(stringResource(Res.string.about_app_name), style = MaterialTheme.typography.titleLarge)
                    // Selectable so the version can be copied into a bug report.
                    SelectionContainer {
                        Text(
                            stringResource(
                                Res.string.about_version_line,
                                state.versionName,
                                state.versionCode,
                                flavorLabel(state.flavor),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("about_version"),
                        )
                    }
                }
            }
            SettingsNavRow(
                title = stringResource(Res.string.about_whats_new),
                icon = LbIcons.WhatsNew,
                onClick = navigation.onWhatsNew,
                modifier = Modifier.testTag("about_whats_new"),
            )

            SettingsGroupHeader(stringResource(Res.string.about_group_legal))
            LegalDocument.entries.forEach { document ->
                SettingsNavRow(
                    title = stringResource(document.titleRes()),
                    icon = document.icon(),
                    onClick = { navigation.onDocument(document) },
                    modifier = Modifier.testTag("about_${document.name.lowercase()}"),
                )
            }
            if (state.acceptedOn != null) {
                SettingsInfoRow(
                    stringResource(
                        Res.string.about_accepted_on,
                        formatDate(state.acceptedOn, state.language),
                        state.acceptedVersions.joinToString("/") { it?.let { v -> "v$v" } ?: "–" },
                    ),
                )
            }

            SettingsGroupHeader(stringResource(Res.string.about_group_open_source))
            SettingsNavRow(
                title = stringResource(Res.string.about_licenses),
                icon = Icons.Rounded.Description,
                onClick = navigation.onLicenses,
                modifier = Modifier.testTag("about_licenses"),
            )
            SettingsNavRow(
                title = stringResource(Res.string.about_source_code),
                icon = LbIcons.Source,
                external = true,
                onClick = { navigation.onExternalLink(state.sourceCodeUrl) },
            )
            SettingsNavRow(
                title = stringResource(Res.string.about_report_problem),
                icon = Icons.Rounded.BugReport,
                external = true,
                onClick = { navigation.onExternalLink(state.issuesUrl) },
            )
            Text(
                stringResource(Res.string.about_free_software),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
            )
        }
    }
}

private fun LegalDocument.icon() =
    when (this) {
        LegalDocument.DISCLAIMER -> LbIcons.Info
        LegalDocument.TERMS -> LbIcons.Terms
        LegalDocument.PRIVACY -> LbIcons.Privacy
    }
