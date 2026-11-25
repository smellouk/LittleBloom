package io.github.smellouk.littlebloom.feature.emergency

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyCallButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbNotMedicalDeviceLink
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.feature.legal.EmergencyGuidance
import io.github.smellouk.littlebloom.feature.legal.LbMarkdown
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdown
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_close
import io.github.smellouk.littlebloom.resources.emergency_baby_line
import io.github.smellouk.littlebloom.resources.emergency_call
import io.github.smellouk.littlebloom.resources.emergency_call_description
import io.github.smellouk.littlebloom.resources.emergency_lead_in
import io.github.smellouk.littlebloom.resources.emergency_not_medical_device
import io.github.smellouk.littlebloom.resources.emergency_read_disclaimer
import io.github.smellouk.littlebloom.resources.emergency_title
import org.jetbrains.compose.resources.stringResource

/** Test tag of the "Call 112" button. */
const val EMERGENCY_CALL_TAG: String = "emergency_call"

/**
 * Emergency screen (SCREENS.md §12): the only screen with an `emergencyContainer` header and the
 * filled emergency button. Close ✕ top-left, guidance from the bundled disclaimer, Call 112 pinned
 * at the bottom; screen-reader order heading → guidance → call → disclaimer statement.
 */
@Composable
fun EmergencyScreen(
    state: EmergencyUiState,
    onAction: (EmergencyAction) -> Unit,
    onClose: () -> Unit,
    onReadDisclaimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emergency = LittleBloomTheme.colors.emergency
    Scaffold(
        modifier = modifier.testTag("emergency_screen").semantics { isTraversalGroup = true },
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            Box(Modifier.semantics { traversalIndex = 1f }) {
                LbPinnedBottomBar {
                    val description = stringResource(Res.string.emergency_call_description)
                    LbEmergencyCallButton(
                        label = stringResource(Res.string.emergency_call),
                        onClick = { onAction(EmergencyAction.Call) },
                        modifier =
                            Modifier
                                .testTag(EMERGENCY_CALL_TAG)
                                .semantics { this.contentDescription = description },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            Surface(
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = 0f
                    },
                color = emergency.container,
                contentColor = emergency.onContainer,
            ) {
                Column(
                    Modifier
                        .statusBarsPadding()
                        .padding(start = LbSpacing.s1, end = LbSpacing.s4, bottom = LbSpacing.s6),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(LbSizes.minTouchTarget).testTag("emergency_close"),
                    ) {
                        Icon(LbIcons.Close, contentDescription = stringResource(Res.string.common_close))
                    }
                    Column(
                        Modifier.padding(start = LbSpacing.s3),
                        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                        ) {
                            Icon(LbIcons.Emergency, contentDescription = null, modifier = Modifier.size(32.dp))
                            Text(
                                stringResource(Res.string.emergency_title),
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                        val signs = state.signs
                        when {
                            signs != null -> WarningSigns(signs)
                            // Unexpected disclaimer shape: show the section exactly as written.
                            state.guidance != null ->
                                LbMarkdown(
                                    LegalMarkdown.stripPhoneEmoji(state.guidance.markdown),
                                    textColor = LocalContentColor.current,
                                )
                        }
                    }
                }
            }
            Column(
                Modifier
                    .padding(LbSpacing.s4)
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = 2f
                    },
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            ) {
                Text(
                    stringResource(Res.string.emergency_not_medical_device),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LbNotMedicalDeviceLink(
                    label = stringResource(Res.string.emergency_read_disclaimer),
                    onClick = onReadDisclaimer,
                    modifier = Modifier.testTag("emergency_read_disclaimer"),
                )
                if (state.babyName != null && state.babyBirthDate != null) {
                    // Context for the call (who the baby is); never shown before onboarding.
                    Text(
                        stringResource(
                            Res.string.emergency_baby_line,
                            state.babyName,
                            formatDate(state.babyBirthDate, state.language),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * "Call 112 immediately if your baby has:" + the warning signs as a list.
 *
 * SAFETY COPY — needs clinical review (FR-12). The signs and the note are taken word for word
 * from the bundled disclaimer (docs/legal, "In an emergency"); only the lead-in line is app copy.
 * This is a layout of the reviewed text, not new medical content: don't add or reword signs here.
 */
@Composable
private fun WarningSigns(guidance: EmergencyGuidance) {
    Text(
        stringResource(Res.string.emergency_lead_in),
        style = MaterialTheme.typography.titleMedium,
    )
    Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
        guidance.signs.forEach { sign ->
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                Text("•", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.clearAndSetSemantics {})
                Text(sign, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    guidance.note?.let { LbMarkdown(it, textColor = LocalContentColor.current) }
}
