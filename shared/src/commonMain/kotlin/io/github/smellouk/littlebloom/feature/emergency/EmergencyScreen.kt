package io.github.smellouk.littlebloom.feature.emergency

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyCallButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbNotMedicalDeviceLink
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.CareCountry
import io.github.smellouk.littlebloom.feature.legal.EmergencyGuidance
import io.github.smellouk.littlebloom.feature.legal.LbMarkdown
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdown
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_close
import io.github.smellouk.littlebloom.resources.emergency_baby_line
import io.github.smellouk.littlebloom.resources.emergency_call
import io.github.smellouk.littlebloom.resources.emergency_call_description
import io.github.smellouk.littlebloom.resources.emergency_change_country
import io.github.smellouk.littlebloom.resources.emergency_de
import io.github.smellouk.littlebloom.resources.emergency_eu
import io.github.smellouk.littlebloom.resources.emergency_for_call
import io.github.smellouk.littlebloom.resources.emergency_fr
import io.github.smellouk.littlebloom.resources.emergency_lead_in
import io.github.smellouk.littlebloom.resources.emergency_local_contacts
import io.github.smellouk.littlebloom.resources.emergency_not_medical_device
import io.github.smellouk.littlebloom.resources.emergency_read_disclaimer
import io.github.smellouk.littlebloom.resources.emergency_service_de
import io.github.smellouk.littlebloom.resources.emergency_service_fr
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
                        .padding(start = LbSpacing.s1, end = LbSpacing.s4, bottom = LbSpacing.s6),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(LbSizes.minTouchTarget).testTag("emergency_close"),
                        ) {
                            Icon(LbIcons.Close, contentDescription = stringResource(Res.string.common_close))
                        }
                        Text(
                            stringResource(Res.string.emergency_title),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    Column(
                        Modifier.padding(start = LbSpacing.s3, top = LbSpacing.s2),
                        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                    ) {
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
                if (state.babyName != null && state.babyBirthDate != null) {
                    Text(
                        stringResource(Res.string.emergency_for_call),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.semantics { heading() },
                    )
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
                LocalEmergencyServices(state.country, onAction)
                Text(
                    stringResource(Res.string.emergency_not_medical_device),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LbNotMedicalDeviceLink(
                    label = stringResource(Res.string.emergency_read_disclaimer),
                    onClick = onReadDisclaimer,
                    modifier = Modifier.testTag("emergency_read_disclaimer"),
                )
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

@Composable
private fun LocalEmergencyServices(country: CareCountry, onAction: (EmergencyAction) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val countryName = stringResource(country.label())
    val service =
        when (country) {
            CareCountry.EU -> null
            CareCountry.GERMANY -> Res.string.emergency_service_de
            CareCountry.FRANCE -> Res.string.emergency_service_fr
        }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = LbSpacing.s2),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .testTag("emergency_local_contacts")
                    .semantics {
                        if (expanded) {
                            collapse {
                                expanded = false
                                true
                            }
                        } else {
                            expand {
                                expanded = true
                                true
                            }
                        }
                    }.clickable(role = Role.Button) { expanded = !expanded }
                    .padding(LbSpacing.s4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.emergency_local_contacts),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        countryName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                )
            }
            if (expanded) {
                HorizontalDivider(Modifier.padding(horizontal = LbSpacing.s4))
                val number = country.medicalService
                if (service != null && number != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .testTag("emergency_local_call")
                            .clickable(role = Role.Button) { onAction(EmergencyAction.CallLocalService(country)) }
                            .padding(LbSpacing.s4),
                        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(LbIcons.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(stringResource(service), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                number,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Box(Modifier.padding(horizontal = LbSpacing.s2)) {
                    TextButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("emergency_country")) {
                        Text(stringResource(Res.string.emergency_change_country))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        CareCountry.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(stringResource(option.label())) }, onClick = {
                                menuOpen = false
                                onAction(EmergencyAction.SetCountry(option))
                            })
                        }
                    }
                }
            }
        }
    }
}

private fun CareCountry.label() =
    when (this) {
        CareCountry.EU -> Res.string.emergency_eu
        CareCountry.GERMANY -> Res.string.emergency_de
        CareCountry.FRANCE -> Res.string.emergency_fr
    }
