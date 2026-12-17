package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_side_glyph_left
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_side_glyph_right
import io.github.smellouk.littlebloom.core.designsystem.theme.LbMotion
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.lbTween
import io.github.smellouk.littlebloom.core.model.BreastSide
import org.jetbrains.compose.resources.stringResource

/**
 * Circular tinted icon bubble (record type colour). Decorative: hidden from screen readers; the
 * surrounding row/card carries the label.
 *
 * @param type record type; picks `{type}Container` / `on{Type}Container`.
 * @param icon defaults to the type's icon.
 * @param size 32 (stat card), 40 (timeline row, tiles).
 */
@Composable
public fun LbIconBubble(
    type: LbRecordType,
    modifier: Modifier = Modifier,
    icon: ImageVector = LbIcons.forType(type),
    size: Dp = 40.dp,
) {
    val role = LittleBloomTheme.colors.forType(type)
    LbIconBubble(icon, role.container, role.accent, modifier, size)
}

/** Icon bubble with explicit colours (e.g. `primaryContainer` on onboarding). Decorative. */
@Composable
public fun LbIconBubble(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Box(
        modifier
            .size(size)
            .background(containerColor, MaterialTheme.shapes.extraSmall)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(size * 0.55f))
    }
}

/**
 * The "L" / "R" glyph in a circle that stands for a breast side (same letters in EN and DE).
 * Decorative: the button around it carries the full label.
 */
@Composable
public fun LbSideGlyph(
    side: BreastSide,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val glyph =
        stringResource(
            if (side ==
                BreastSide.LEFT
            ) {
                Res.string.lb_side_glyph_left
            } else {
                Res.string.lb_side_glyph_right
            },
        )
    Box(
        modifier
            .size(size)
            .background(containerColor, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, style = MaterialTheme.typography.titleMedium, color = contentColor)
    }
}

/**
 * Primary action: filled, full width, min 56 dp tall; the label wraps (never truncated).
 *
 * @param icon decorative leading icon.
 * @param containerColor e.g. the feeding role for the timer's Stop & save, so it matches Home.
 */
@Composable
public fun LbPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.primaryButtonHeight),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = LbSpacing.s6, vertical = LbSpacing.s3),
    ) {
        ButtonContent(text, icon)
    }
}

/**
 * Secondary action: tonal fill, full width, min 56 dp tall; the label wraps. Pass a [border] on a
 * coloured card, whose container can equal the tonal fill in the dark themes.
 */
@Composable
public fun LbSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    border: BorderStroke? = null,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = LbSizes.primaryButtonHeight),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        border = border,
        colors =
            ButtonDefaults.filledTonalButtonColors(
                containerColor =
                    MaterialTheme.colorScheme.secondaryContainer,
                contentColor =
                    MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        contentPadding = PaddingValues(horizontal = LbSpacing.s6, vertical = LbSpacing.s3),
    ) {
        ButtonContent(text, icon)
    }
}

/** Low-emphasis action ("Later", "Set up"): min 48 dp tall, grows when the label wraps. */
@Composable
public fun LbTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.minTouchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        ButtonContent(text, icon)
    }
}

@Composable
private fun RowScope.ButtonContent(text: String, icon: ImageVector?) {
    if (icon != null) {
        // Pause and Resume swap their icon in place.
        Crossfade(icon, animationSpec = lbTween(LbMotion.SHORT_MILLIS), label = "icon") {
            Icon(it, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        Box(Modifier.size(LbSpacing.s2))
    }
    Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
}

/**
 * Pinned bottom area (feeding start bar, timer controls, onboarding button): `surfaceContainer`,
 * content-sized. Place it in a `Scaffold`'s `bottomBar` so the scrolling body is inset by its
 * measured height.
 */
@Composable
public fun LbPinnedBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(modifier = modifier.fillMaxWidth().imePadding(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            content()
        }
    }
}

/**
 * Section title (`titleLarge`, marked as a heading) with an optional trailing action.
 *
 * @param action e.g. an [LbTextButton] "See all".
 */
@Composable
public fun LbSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = LbSizes.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        action?.invoke()
    }
}

/** Sticky day header in timelines ("Today", "Yesterday", "Monday, 24 November"): `titleSmall`, heading. */
@Composable
public fun LbDayHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = LbSpacing.s2)
                .semantics { heading() },
    )
}

@Preview
@Composable
private fun BasicsPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LbSectionHeader("Today", action = { LbTextButton("See all", onClick = {}) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LbRecordType.entries.forEach { LbIconBubble(it) }
            }
            LbPrimaryButton("Stop & save", onClick = {}, icon = LbIcons.Stop)
            LbSecondaryButton("Pause", onClick = {}, icon = LbIcons.Pause)
        }
    }
}
