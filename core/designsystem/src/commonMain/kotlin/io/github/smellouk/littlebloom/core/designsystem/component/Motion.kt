package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import io.github.smellouk.littlebloom.core.designsystem.theme.LbMotion
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.lbTween

// The app's motions (DESIGN_SYSTEM.md §5). Each runs once, after something the parent did, and none
// runs with reduced motion.

/** A count that rolls to its new value. Not for values that change by themselves, such as a clock. */
@Composable
public fun LbRollingValue(
    value: String,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit,
) {
    if (LittleBloomTheme.reducedMotion) {
        Box(modifier) { content(value) }
        return
    }
    val fade = lbTween<Float>()
    val slide = lbTween<IntOffset>()
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            (slideInVertically(slide) { it / 2 } + fadeIn(fade))
                .togetherWith(slideOutVertically(slide) { -it / 2 } + fadeOut(fade))
                .using(SizeTransform(clip = false))
        },
        label = "value",
    ) { content(it) }
}

/**
 * Shows [content] while [value] is set, opening and closing in height. While closing it keeps the
 * last value. With [animate] false it appears and disappears at once.
 */
@Composable
public fun <T : Any> LbExpandable(
    value: T?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    content: @Composable (T) -> Unit,
) {
    val last = remember { LastValue<T>() }
    if (value != null) last.value = value
    val moves = animate && !LittleBloomTheme.reducedMotion
    AnimatedVisibility(
        visible = value != null,
        modifier = modifier,
        enter = if (moves) expandVertically(lbTween()) + fadeIn(lbTween()) else EnterTransition.None,
        exit =
            if (moves) {
                shrinkVertically(lbTween(LbMotion.SHORT_MILLIS)) + fadeOut(lbTween(LbMotion.SHORT_MILLIS))
            } else {
                ExitTransition.None
            },
        label = "expandable",
    ) { last.value?.let { content(it) } }
}

private class LastValue<T> {
    var value: T? = null
}

/** A list row that fades in and out, while the rows below it move to their new place. */
@Composable
public fun LazyItemScope.LbListRow(content: @Composable () -> Unit) {
    val modifier =
        if (LittleBloomTheme.reducedMotion) {
            Modifier
        } else {
            Modifier.animateItem(lbTween(), lbTween(), lbTween(LbMotion.SHORT_MILLIS))
        }
    Box(modifier, propagateMinConstraints = true) { content() }
}

/** Gives a tile a little under the finger. Pass the same [interactions] to its click handler. */
@Composable
public fun Modifier.lbPressScale(interactions: InteractionSource): Modifier {
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !LittleBloomTheme.reducedMotion) PRESSED_SCALE else 1f,
        lbTween(LbMotion.SHORT_MILLIS),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private const val PRESSED_SCALE = 0.96f
