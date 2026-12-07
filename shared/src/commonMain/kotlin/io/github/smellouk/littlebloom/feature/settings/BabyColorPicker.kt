package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbBabyAvatar
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.profile_color
import io.github.smellouk.littlebloom.resources.profile_color_hint
import io.github.smellouk.littlebloom.resources.profile_color_lavender
import io.github.smellouk.littlebloom.resources.profile_color_mint
import io.github.smellouk.littlebloom.resources.profile_color_peach
import io.github.smellouk.littlebloom.resources.profile_color_rose
import io.github.smellouk.littlebloom.resources.profile_color_sky
import io.github.smellouk.littlebloom.resources.profile_color_sun
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The first letter of the typed name for the colour preview ("?" while empty). */
internal fun BabyProfileFormState.initialOrBlank(): String = name.trim().firstOrNull()?.uppercase() ?: "?"

/**
 * Six colour swatches, each previewing the avatar with the baby's initial. A radio group: one
 * colour is always selected and every swatch has a spoken name, so colour is never the only cue.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BabyColorPicker(
    initial: String,
    selected: BabyColor,
    onSelect: (BabyColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
        Text(
            stringResource(Res.string.profile_color),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s1),
        ) {
            BabyColor.entries.forEach { color ->
                val isSelected = color == selected
                val name = stringResource(color.label())
                Box(
                    Modifier
                        .size(LbSizes.minTouchTarget)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(color) })
                        .semantics { contentDescription = name }
                        .testTag(BabyProfileTags.COLOR_PREFIX + color.name.lowercase()),
                    contentAlignment = Alignment.Center,
                ) {
                    LbBabyAvatar(
                        initial,
                        color,
                        size = 36.dp,
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(18.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
                    }
                }
            }
        }
        Text(
            stringResource(Res.string.profile_color_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun BabyColor.label(): StringResource =
    when (this) {
        BabyColor.LAVENDER -> Res.string.profile_color_lavender
        BabyColor.PEACH -> Res.string.profile_color_peach
        BabyColor.MINT -> Res.string.profile_color_mint
        BabyColor.SKY -> Res.string.profile_color_sky
        BabyColor.ROSE -> Res.string.profile_color_rose
        BabyColor.SUN -> Res.string.profile_color_sun
    }
