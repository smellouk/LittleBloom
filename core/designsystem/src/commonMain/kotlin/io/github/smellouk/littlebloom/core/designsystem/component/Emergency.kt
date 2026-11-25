package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/**
 * "Call 112" button on the Emergency screen (DESIGN_SYSTEM.md §8.8): the only filled `emergency`
 * red in the app. Full width, min 72 dp (label wraps), `headlineSmall` label, leading `call` icon
 * (32). The caller opens the dialer with the number pre-filled — never auto-places the call.
 * No vibration, flashing or sound.
 *
 * @param label "Call 112" / "112 anrufen".
 */
@Composable
public fun LbEmergencyCallButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LittleBloomTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.emergencyCallButtonMinHeight),
        shape = MaterialTheme.shapes.large,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.emergency.accent,
                contentColor = colors.onEmergency,
            ),
        contentPadding = PaddingValues(horizontal = LbSpacing.s6, vertical = LbSpacing.s4),
    ) {
        Icon(LbIcons.Call, contentDescription = null, modifier = Modifier.size(32.dp))
        Text(
            label,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = LbSpacing.s3),
        )
    }
}

/**
 * Full-width tonal row at the bottom of Home leading to the Emergency screen
 * ("Emergency information" / "Notfall-Informationen"): `emergencyContainer`, never the full red.
 */
@Composable
public fun LbEmergencyEntryRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val role = LittleBloomTheme.colors.emergency
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.primaryButtonHeight),
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
    ) {
        Row(
            Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Icon(LbIcons.Emergency, contentDescription = null)
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * Container for safety-critical copy (the disclaimer's emergency section, Emergency screen
 * notes): `emergencyContainer` box, `large` shape.
 */
@Composable
public fun LbEmergencyCallout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val role = LittleBloomTheme.colors.emergency
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
    ) {
        Column(Modifier.padding(LbSpacing.s4), verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) { content() }
    }
}

/**
 * "Not a medical device" link (DESIGN_SYSTEM.md §8.17): small text button with `info` icon,
 * `bodyMedium`, `primary`, min 48 dp (grows when the label wraps). Calm, never red. Opens the
 * disclaimer in the legal reader.
 *
 * @param label "Not a medical device" / "Keine medizinische App".
 */
@Composable
public fun LbNotMedicalDeviceLink(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.minTouchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        Icon(LbIcons.Info, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = LbSpacing.s2))
    }
}

@Preview
@Composable
private fun EmergencyPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            LbEmergencyCallButton("Call 112", onClick = {})
            LbEmergencyEntryRow("Emergency information", onClick = {})
            LbNotMedicalDeviceLink("Not a medical device", onClick = {})
        }
    }
}
