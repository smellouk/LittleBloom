package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing

/** A labelled value button (date or time) that opens a picker. */
@Composable
public fun LbPickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.primaryButtonHeight),
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
        Icon(LbIcons.Chevron, contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

/** Decorative check; the containing choice exposes its selection state. */
@Composable
public fun LbSelectionCheck() {
    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
}

/** Stack long, scaled labels so a choice never has to break a word between columns. */
@Composable
public fun LbSegmentGroup(
    modifier: Modifier = Modifier,
    choices: @Composable (Modifier) -> Unit,
) {
    val group = modifier.fillMaxWidth().selectableGroup()
    if (lbIsLargeFontScale()) {
        Column(group, verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
            choices(Modifier.fillMaxWidth())
        }
    } else {
        Row(group, horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            choices(Modifier.weight(1f))
        }
    }
}

/** Filled selection used by tab and reminder schedule groups. */
@Composable
public fun LbSegment(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.minTouchTarget),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) colors.primary else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        ) {
            if (selected) LbSelectionCheck()
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
public fun lbFieldColors(): TextFieldColors =
    TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        errorContainerColor = MaterialTheme.colorScheme.errorContainer,
        unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
        disabledIndicatorColor = Color.Transparent,
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun lbDatePickerColors(): DatePickerColors =
    DatePickerDefaults.colors(
        todayDateBorderColor = Color.Transparent,
        dateTextFieldColors =
            TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                errorContainerColor = MaterialTheme.colorScheme.errorContainer,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun lbTimePickerColors(): TimePickerColors =
    TimePickerDefaults.colors(
        periodSelectorBorderColor = Color.Transparent,
        periodSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )

@Composable
public fun LbSwitchIndicator(checked: Boolean) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(uncheckedBorderColor = Color.Transparent),
    )
}

@Composable
public fun lbChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    )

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
                            { LbSelectionCheck() }
                        }
                        option.icon != null -> {
                            { Icon(option.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        }
                        else -> null
                    },
                colors = lbChipColors(),
                border = null,
            )
        }
    }
}

/**
 * Filled text field with an always-visible label (no placeholder-only) and a validation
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
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        isError = errorMessage != null,
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.small,
        colors = lbFieldColors(),
        trailingIcon = {
            Icon(
                Icons.Rounded.Edit,
                contentDescription = null,
                tint = if (errorMessage == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
        },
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
