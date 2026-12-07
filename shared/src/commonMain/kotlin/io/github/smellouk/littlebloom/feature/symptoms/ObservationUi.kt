package io.github.smellouk.littlebloom.feature.symptoms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbSheetHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.symptoms_category_close
import io.github.smellouk.littlebloom.resources.symptoms_category_noisy_breathing_hint
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Supporting text under a category name; only "Noisy breathing" has one ("Also called stridor"). */
internal val ObservationCategory.hint: StringResource?
    get() = if (this == ObservationCategory.NOISY_BREATHING) Res.string.symptoms_category_noisy_breathing_hint else null

/**
 * A labelled, field-like button that shows the current choice and opens a picker sheet. Used for
 * the observation category (form) and the category filter (list).
 */
@Composable
internal fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    valueIsPlaceholder: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.primaryButtonHeight),
        shape = MaterialTheme.shapes.extraSmall,
        colors =
            ButtonDefaults.filledTonalButtonColors(
                containerColor = if (isError) colors.errorContainer else colors.surfaceContainerHigh,
            ),
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) colors.error else colors.onSurfaceVariant,
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (valueIsPlaceholder) colors.onSurfaceVariant else colors.onSurface,
            )
        }
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

/** One choice of [CategorySheet]: [key] is null for "All" in the filter. */
internal data class CategoryChoice(
    val key: ObservationCategory?,
    val label: String,
    val hint: String? = null,
)

/** A bottom sheet with one radio row per choice (56 dp rows, whole row tappable). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategorySheet(
    title: String,
    choices: List<CategoryChoice>,
    selected: ObservationCategory?,
    onSelect: (ObservationCategory?) -> Unit,
    onDismiss: () -> Unit,
    tagPrefix: String,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        CategorySheetContent(title, choices, selected, onSelect, onDismiss, tagPrefix)
    }
}

@Composable
internal fun CategorySheetContent(
    title: String,
    choices: List<CategoryChoice>,
    selected: ObservationCategory?,
    onSelect: (ObservationCategory?) -> Unit,
    onDismiss: () -> Unit,
    tagPrefix: String,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .exposeTestTags()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = LbSpacing.s4),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            LbSheetHeader(
                title = title,
                closeContentDescription = stringResource(Res.string.symptoms_category_close),
                onClose = onDismiss,
            )
        }
        Column(Modifier.selectableGroup()) {
            choices.forEach { choice ->
                val isSelected = choice.key == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(choice.key) },
                        ).padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2)
                        .testTag("${tagPrefix}_${choice.key?.name ?: "ALL"}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                ) {
                    RadioButton(selected = isSelected, onClick = null)
                    Column(Modifier.weight(1f)) {
                        Text(
                            choice.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (choice.hint != null) {
                            Text(
                                choice.hint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** All eight categories as sheet choices, with "Also called stridor" under noisy breathing. */
@Composable
internal fun categoryChoices(): List<CategoryChoice> =
    ObservationCategory.entries.map {
        CategoryChoice(
            it,
            stringResource(it.label),
            it.hint?.let { h ->
                stringResource(h)
            },
        )
    }

/** A compact, dismissible info row ("Your own notes… [Got it]"); text wraps at large font sizes. */
@Composable
internal fun CompactInfoRow(
    text: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        // "Got it" sits beside the text; at large font sizes it moves below instead of squeezing it.
        val stacked = LocalDensity.current.fontScale > STACK_FONT_SCALE
        val message: @Composable (Modifier) -> Unit = { m ->
            Row(m.padding(vertical = LbSpacing.s2), horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                Icon(LbIcons.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
        val button: @Composable () -> Unit = {
            LbTextButton(dismissLabel, onClick = onDismiss, modifier = Modifier.testTag("observation_info_dismiss"))
        }
        if (stacked) {
            Column(Modifier.padding(start = LbSpacing.s3, end = LbSpacing.s1), horizontalAlignment = Alignment.End) {
                message(Modifier.fillMaxWidth())
                button()
            }
        } else {
            Row(
                Modifier.padding(start = LbSpacing.s3, end = LbSpacing.s1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            ) {
                message(Modifier.weight(1f))
                button()
            }
        }
    }
}

private const val STACK_FONT_SCALE = 1.3f
