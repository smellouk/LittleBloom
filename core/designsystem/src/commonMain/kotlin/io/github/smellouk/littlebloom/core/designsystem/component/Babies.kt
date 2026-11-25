package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.theme.LbColorRole
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.BabyColor

/*
 * Baby identity (PRD FR-25, DESIGN_SYSTEM.md §8.20): a colour avatar with the baby's initial,
 * always next to the name — colour is a recognition aid, never the only cue.
 */

private class BabyTones(
    val accent: Long,
    val container: Long,
    val onContainer: Long,
)

private val LightTones =
    mapOf(
        BabyColor.LAVENDER to BabyTones(0xFF6750A4, 0xFFE9DDFF, 0xFF22005D),
        BabyColor.PEACH to BabyTones(0xFF9C4A1F, 0xFFFFDBCB, 0xFF341100),
        BabyColor.MINT to BabyTones(0xFF2D6A4F, 0xFFC2EFD9, 0xFF002116),
        BabyColor.SKY to BabyTones(0xFF1F628E, 0xFFCDE5FF, 0xFF001D32),
        BabyColor.ROSE to BabyTones(0xFFA0405E, 0xFFFFD9E2, 0xFF3E001D),
        BabyColor.SUN to BabyTones(0xFF6F5D00, 0xFFFFE07C, 0xFF231B00),
    )

private val DarkTones =
    mapOf(
        BabyColor.LAVENDER to BabyTones(0xFFCFBCFF, 0xFF4F378B, 0xFFE9DDFF),
        BabyColor.PEACH to BabyTones(0xFFFFB693, 0xFF7D3409, 0xFFFFDBCB),
        BabyColor.MINT to BabyTones(0xFF8DD5B4, 0xFF0E5139, 0xFFC2EFD9),
        BabyColor.SKY to BabyTones(0xFF94CCFF, 0xFF004A73, 0xFFCDE5FF),
        BabyColor.ROSE to BabyTones(0xFFFFB1C8, 0xFF7E2947, 0xFFFFD9E2),
        BabyColor.SUN to BabyTones(0xFFE0C440, 0xFF544600, 0xFFFFE07C),
    )

private const val DARK_SURFACE_LUMINANCE = 0.3f

/** The colour family of [color] for the current theme (dark tones on Dark and Night). */
@Composable
@ReadOnlyComposable
public fun lbBabyColorRole(color: BabyColor): LbColorRole {
    val dark = MaterialTheme.colorScheme.surface.luminance() < DARK_SURFACE_LUMINANCE
    val tones = (if (dark) DarkTones else LightTones).getValue(color)
    return LbColorRole(Color(tones.accent), Color(tones.container), Color(tones.onContainer))
}

/** Circle in the baby's colour with the initial. Decorative: the name is always shown next to it. */
@Composable
public fun LbBabyAvatar(
    initial: String,
    color: BabyColor,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val role = lbBabyColorRole(color)
    Box(
        modifier
            .size(size)
            .background(role.container, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        // The circle has a fixed size, so its letter must not grow with the font scale; the name
        // next to it carries the (scalable) information.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
            Text(
                initial,
                style =
                    if (size >=
                        40.dp
                    ) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                color = role.onContainer,
                maxLines = 1,
            )
        }
    }
}

/**
 * The active baby in a header: avatar, name (and optional [detail], e.g. the age) and, when
 * [onClick] is set, a drop-down arrow — the fast switcher's entry point. Without [onClick] it is a
 * plain label ("whose data is this").
 *
 * @param clickLabel spoken action, e.g. "Switch baby".
 */
@Composable
public fun LbBabyChip(
    name: String,
    initial: String,
    color: BabyColor,
    modifier: Modifier = Modifier,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
) {
    val text = if (detail != null) "$name · $detail" else name
    val content: @Composable () -> Unit = {
        Row(
            Modifier
                .heightIn(min = LbSizes.minTouchTarget)
                .padding(start = LbSpacing.s1, end = if (onClick != null) LbSpacing.s1 else LbSpacing.s3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            LbBabyAvatar(initial, color, size = 28.dp)
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 220.dp),
            )
            if (onClick != null) {
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
                modifier.semantics(mergeDescendants = true) {
                    role = Role.Button
                    if (clickLabel != null) contentDescription = "$text, $clickLabel"
                },
            content = content,
        )
    } else {
        Box(modifier.semantics(mergeDescendants = true) {}) { content() }
    }
}
