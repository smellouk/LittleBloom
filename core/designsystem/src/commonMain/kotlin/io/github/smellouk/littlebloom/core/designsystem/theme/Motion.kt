package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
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

    public val emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    public val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
}

/**
 * True when the platform asks for reduced motion (Android: animator or transition scale 0;
 * iOS: Reduce Motion) or animations are off in Settings. Provided by `LittleBloomTheme` and kept up to date while the app runs.
 *
 * When true nothing moves: changes are instant.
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
): FiniteAnimationSpec<T> = if (LocalReducedMotion.current) snap() else tween(durationMillis, easing = easing)
