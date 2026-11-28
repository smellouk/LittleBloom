package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing

/**
 * One option of an [LbChipSet].
 *
 * @param key stable id.
 * @param label visible text (never truncated).
 * @param icon optional leading icon (decorative; replaced by a check mark when selected).
 */
@Immutable
public data class LbChipOption<K>(
    val key: K,
    val label: String,
    val icon: ImageVector? = null,
)

/**
 * Chip set for categories, filters and time shortcuts ("Now", "−15 min"): pill-shaped
 * `FilterChip`s in a wrapping `FlowRow` (never shrunk to fit). Each chip has a 48 dp hit region
 * and 8 dp spacing to its neighbours.
 *
 * @param selected keys currently selected.
 * @param onToggle called with the tapped key; the caller decides single vs multi selection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun <K> LbChipSet(
    options: List<LbChipOption<K>>,
    selected: Set<K>,
    onToggle: (K) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
    ) {
        options.forEach { option ->
            val isSelected = option.key in selected
            FilterChip(
                selected = isSelected,
                onClick = { onToggle(option.key) },
                label = { Text(option.label, style = MaterialTheme.typography.labelLarge) },
                // M3 chips already reserve an invisible 48 dp hit region (minimumInteractiveComponentSize).
                shape = MaterialTheme.shapes.small,
                leadingIcon =
                    when {
                        isSelected -> {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        }
                        option.icon != null -> {
                            { Icon(option.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        }
                        else -> null
                    },
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
            )
        }
    }
}

/**
 * Outlined text field with an always-visible label (no placeholder-only) and a validation
 * message below in `error` colour with an icon (DESIGN_SYSTEM.md §8.14).
 *
 * @param errorMessage plain-language validation text; `null` when valid.
 * @param keyboardType e.g. [KeyboardType.Decimal] for measurements (accept `,` and `.`).
 */
@Composable
public fun LbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    supportingText: String? = null,
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        isError = errorMessage != null,
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.small,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        suffix = suffix?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText =
            when {
                errorMessage != null -> {
                    {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s1),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(errorMessage)
                        }
                    }
                }
                supportingText != null -> {
                    { Text(supportingText) }
                }
                else -> null
            },
    )
}

/**
 * Bottom-sheet header (DESIGN_SYSTEM.md §8.13): title (heading) + explicit close ✕ (48 dp).
 * Sheets always also have an explicit Save button.
 *
 * @param closeContentDescription "Close" / "Schließen".
 */
@Composable
public fun LbSheetHeader(
    title: String,
    closeContentDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(start = LbSpacing.s4, end = LbSpacing.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onClose, modifier = Modifier.size(LbSizes.minTouchTarget)) {
            Icon(LbIcons.Close, contentDescription = closeContentDescription)
        }
    }
}

@Preview
@Composable
private fun InputsPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            LbChipSet(
                options =
                    listOf(
                        LbChipOption(1, "Noisy breathing", LbIcons.Symptom),
                        LbChipOption(2, "Spit-up"),
                        LbChipOption(3, "Other"),
                    ),
                selected = setOf(1),
                onToggle = {},
            )
            LbTextField("4,2", {}, label = "Weight", suffix = "kg", errorMessage = "Enter a number")
            LbSheetHeader("Diaper", "Close", onClose = {})
        }
    }
}
