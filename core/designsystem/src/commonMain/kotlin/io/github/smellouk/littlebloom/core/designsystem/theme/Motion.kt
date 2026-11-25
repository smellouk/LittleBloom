package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** Motion tokens (DESIGN_SYSTEM.md §5). */
public object LbMotion {
    /** Ripples, chip selection, check marks. */
    public const val SHORT_MILLIS: Int = 150

    /** Sheets, expanding cards. */
    public const val MEDIUM_MILLIS: Int = 250

    /** Screen transitions (fade-through). */
    public const val LONG_MILLIS: Int = 350

    /** Upper bound for the instant cross-fade used when reduced motion is on. */
    public const val REDUCED_MILLIS: Int = 100

    public val emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    public val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
}

/**
 * True when the platform asks for reduced motion (Android: animator or transition scale 0;
 * iOS: Reduce Motion). Provided by `LittleBloomTheme` and kept up to date while the app runs.
 *
 * When true: transitions become instant cross-fades ≤ 100 ms or none; no pulsing, no scale
 * effects, no chart draw-in animation.
 */
public val LocalReducedMotion: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/** Reads the platform's reduced-motion setting and recomposes when it changes. */
@Composable
internal expect fun rememberReducedMotion(): Boolean

/**
 * An animation spec that honours reduced motion: the token duration normally, [snap] when the
 * user asked for reduced motion.
 */
@Composable
@ReadOnlyComposable
public fun <T> lbTween(
    durationMillis: Int = LbMotion.MEDIUM_MILLIS,
    easing: Easing = LbMotion.emphasized,
): AnimationSpec<T> = if (LocalReducedMotion.current) snap() else tween(durationMillis, easing = easing)

/**
 * A cross-fade spec that honours reduced motion: ≤ 100 ms when reduced motion is on, otherwise
 * [durationMillis]. Use for content swaps where an instant change would be jarring.
 */
@Composable
@ReadOnlyComposable
public fun <T> lbFadeSpec(durationMillis: Int = LbMotion.MEDIUM_MILLIS): AnimationSpec<T> =
    if (LocalReducedMotion.current) {
        tween(LbMotion.REDUCED_MILLIS)
    } else {
        tween(durationMillis, easing = LbMotion.emphasized)
    }
