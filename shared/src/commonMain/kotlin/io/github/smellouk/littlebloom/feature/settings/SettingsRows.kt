package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbSwitchIndicator
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_off
import io.github.smellouk.littlebloom.resources.common_on
import org.jetbrains.compose.resources.stringResource

/*
 * Grouped list rows for Settings and the About hub (SCREENS.md §10): 56 dp rows, group headers
 * marked as headings, switches with a spoken on/off state.
 */

@Composable
fun SettingsGroupHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = LbSpacing.s4, end = LbSpacing.s4, top = LbSpacing.s6, bottom = LbSpacing.s1)
                .semantics { heading() },
    )
}

/**
 * Row that opens another screen (chevron) or an external page ([external] → open-in-new icon).
 *
 * @param titleColor e.g. `error` for "Delete all data".
 */
@Composable
fun SettingsNavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    icon: ImageVector? = null,
    external: Boolean = false,
    titleColor: Color = Color.Unspecified,
) {
    PreferenceRow(
        title,
        supporting,
        icon,
        titleColor,
        modifier.clickable(role = Role.Button, onClick = onClick),
        trailing = {
            Icon(
                if (external) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

/** Informational row without action (e.g. "Accepted on 25.11.2026"). */
@Composable
fun SettingsInfoRow(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2),
    )
}

/** Row with a trailing switch; the whole row toggles and screen readers hear "On"/"Off". */
@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    icon: ImageVector? = null,
) {
    val state = stringResource(if (checked) Res.string.common_on else Res.string.common_off)
    PreferenceRow(
        title,
        supporting,
        icon,
        Color.Unspecified,
        modifier
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { stateDescription = state },
        stackTrailing = lbIsLargeFontScale(),
        trailing = { LbSwitchIndicator(checked) },
    )
}

@Composable
private fun PreferenceRow(
    title: String,
    supporting: String?,
    icon: ImageVector?,
    titleColor: Color,
    modifier: Modifier,
    stackTrailing: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s1).fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier.heightIn(min = LbSizes.primaryButtonHeight).padding(LbSpacing.s4)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                if (icon != null) {
                    LbIconBubble(
                        icon,
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primary,
                        size = 32.dp,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
                    if (supporting != null) {
                        Text(
                            supporting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!stackTrailing) trailing()
            }
            if (stackTrailing) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { trailing() }
        }
    }
}
