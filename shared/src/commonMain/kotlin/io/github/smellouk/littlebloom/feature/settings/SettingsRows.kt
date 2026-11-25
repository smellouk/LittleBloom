package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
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
        style = MaterialTheme.typography.titleSmall,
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
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor) },
        supportingContent = supporting?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
        trailingContent = {
            Icon(
                if (external) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
            )
        },
        colors = rowColors(),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LbSizes.primaryButtonHeight)
                .clickable(role = Role.Button, onClick = onClick),
    )
}

/** Informational row without action (e.g. "Accepted on 25.11.2026"). */
@Composable
fun SettingsInfoRow(
    text: String,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headlineContent = {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        colors = rowColors(),
        modifier = modifier.fillMaxWidth(),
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
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = supporting?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = rowColors(),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = LbSizes.primaryButtonHeight)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .semantics { stateDescription = state },
    )
}

@Composable
private fun rowColors() = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
