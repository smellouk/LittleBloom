package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.smellouk.littlebloom.core.designsystem.component.LbFlowHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.legal_reaccept_accept_to_continue
import io.github.smellouk.littlebloom.resources.legal_reaccept_button_accept
import io.github.smellouk.littlebloom.resources.legal_reaccept_button_got_it
import io.github.smellouk.littlebloom.resources.legal_reaccept_button_understand
import io.github.smellouk.littlebloom.resources.legal_reaccept_button_understand_accept
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_d
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_dp
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_dt
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_dtp
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_p
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_t
import io.github.smellouk.littlebloom.resources.legal_reaccept_confirm_tp
import io.github.smellouk.littlebloom.resources.legal_reaccept_doc_version
import io.github.smellouk.littlebloom.resources.legal_reaccept_intro
import io.github.smellouk.littlebloom.resources.legal_reaccept_not_now
import io.github.smellouk.littlebloom.resources.legal_reaccept_read_full
import io.github.smellouk.littlebloom.resources.legal_reaccept_record_feeding
import io.github.smellouk.littlebloom.resources.legal_reaccept_records_untouched
import io.github.smellouk.littlebloom.resources.legal_reaccept_title
import io.github.smellouk.littlebloom.resources.legal_reaccept_what_changed
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Legal re-acceptance (SCREENS.md §13): one card per changed document, a primary button whose
 * label matches the changed combination, "Record a feeding first" (feeding is never gated) and
 * "Not now".
 *
 * @param canCloseApp false on iOS: "Not now" shows an info line instead of closing.
 */
@Composable
fun ReacceptanceScreen(
    state: ReacceptanceUiState,
    onAction: (ReacceptanceAction) -> Unit,
    onReadDocument: (LegalDocument) -> Unit,
    onRecordFeeding: () -> Unit,
    onCloseApp: () -> Unit,
    onEmergency: () -> Unit,
    canCloseApp: Boolean,
    modifier: Modifier = Modifier,
) {
    val labels = reacceptLabels(state.changed)
    Scaffold(
        modifier = modifier.testTag("reaccept_screen"),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LbFlowHeader(
                title = stringResource(Res.string.legal_reaccept_title),
                trailingActions = { EmergencyTopBarAction(onClick = onEmergency) },
            )
        },
        bottomBar = {
            LbPinnedBottomBar {
                Text(
                    stringResource(labels.second),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LbTextButton(
                    stringResource(Res.string.legal_reaccept_record_feeding),
                    onClick = onRecordFeeding,
                    modifier = Modifier.fillMaxWidth().testTag("reaccept_record_feeding"),
                )
                LbPrimaryButton(
                    stringResource(labels.first),
                    onClick = { onAction(ReacceptanceAction.Accept) },
                    enabled = state.documents.isNotEmpty() && !state.isAccepting,
                    modifier = Modifier.testTag("reaccept_accept"),
                )
                LbTextButton(
                    stringResource(Res.string.legal_reaccept_not_now),
                    onClick = { if (canCloseApp) onCloseApp() else onAction(ReacceptanceAction.NotNow) },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap),
        ) {
            Text(stringResource(Res.string.legal_reaccept_intro), style = MaterialTheme.typography.titleMedium)
            state.documents.forEach { changed ->
                ChangedDocumentCard(changed, onRead = { onReadDocument(changed.document) })
            }
            Text(
                stringResource(Res.string.legal_reaccept_records_untouched),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.showAcceptToContinue) {
                Text(
                    stringResource(Res.string.legal_reaccept_accept_to_continue),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ChangedDocumentCard(
    changed: ChangedDocument,
    onRead: () -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier.padding(start = LbSpacing.cardPadding, end = LbSpacing.s2, top = LbSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
        ) {
            val name = stringResource(changed.document.titleRes())
            Text(
                if (changed.version != null) {
                    stringResource(Res.string.legal_reaccept_doc_version, name, changed.version)
                } else {
                    name
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                changed.changes ?: stringResource(Res.string.legal_reaccept_what_changed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LbTextButton(stringResource(Res.string.legal_reaccept_read_full), onClick = onRead)
        }
    }
}

/** Primary button label and the confirmation line for a combination of changed documents. */
internal fun reacceptLabels(changed: Set<LegalDocument>): Pair<StringResource, StringResource> {
    val d = LegalDocument.DISCLAIMER in changed
    val t = LegalDocument.TERMS in changed
    val p = LegalDocument.PRIVACY in changed
    return when {
        d && t && p -> Res.string.legal_reaccept_button_understand_accept to Res.string.legal_reaccept_confirm_dtp
        d && t -> Res.string.legal_reaccept_button_understand_accept to Res.string.legal_reaccept_confirm_dt
        d && p -> Res.string.legal_reaccept_button_understand to Res.string.legal_reaccept_confirm_dp
        d -> Res.string.legal_reaccept_button_understand to Res.string.legal_reaccept_confirm_d
        t && p -> Res.string.legal_reaccept_button_accept to Res.string.legal_reaccept_confirm_tp
        t -> Res.string.legal_reaccept_button_accept to Res.string.legal_reaccept_confirm_t
        else -> Res.string.legal_reaccept_button_got_it to Res.string.legal_reaccept_confirm_p
    }
}
