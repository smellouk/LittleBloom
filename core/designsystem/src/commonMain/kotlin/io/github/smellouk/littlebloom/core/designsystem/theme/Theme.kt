package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign

/** The palette actually in use after resolving [ThemeMode] against the system and the Night schedule. */
public enum class LbResolvedTheme { Light, Dark, Night }

/**
 * Resolves the user's [mode] to a concrete palette (DESIGN_SYSTEM.md §11.2).
 *
 * @param systemDark whether the platform is in dark mode; only used for [ThemeMode.SYSTEM].
 * @param nightScheduleActive true while a user-defined Night schedule is active; wins over [mode].
 */
public fun resolveTheme(mode: ThemeMode, systemDark: Boolean, nightScheduleActive: Boolean = false): LbResolvedTheme =
    when {
        nightScheduleActive || mode == ThemeMode.NIGHT -> LbResolvedTheme.Night
        mode == ThemeMode.DARK || (mode == ThemeMode.SYSTEM && systemDark) -> LbResolvedTheme.Dark
        else -> LbResolvedTheme.Light
    }

/** The resolved palette, e.g. to pick light or dark system-bar icons (Night and Dark → light icons). */
public val LocalLbResolvedTheme: ProvidableCompositionLocal<LbResolvedTheme> =
    staticCompositionLocalOf { LbResolvedTheme.Light }

/**
 * The app theme: Material 3 colour scheme, typography (Nunito + Inter), shapes, extended semantic
 * colours and the reduced-motion flag.
 *
 * - [ThemeMode.SYSTEM] follows the platform dark setting (Light or Dark).
 * - [ThemeMode.NIGHT] (or an active Night schedule) uses the warm, dim Night palette.
 * - Tonal elevation is disabled: surfaces use explicit `surfaceContainer*` colours so no tint
 *   overlay ever lightens Night surfaces. No dynamic colour.
 * - Explicit theme selections reveal the new palette from the control when motion is enabled.
 *
 * @param themeMode the user's choice from settings.
 * @param nightScheduleActive true while the user's Night schedule is active (computed by the caller
 *   from schedule + clock, before the first frame).
 * @param reducedMotion overrides the platform reduced-motion setting; `null` reads the platform.
 */
@Composable
public fun LittleBloomTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    nightScheduleActive: Boolean = false,
    reducedMotion: Boolean = false,
    visualDesign: VisualDesign = VisualDesign.OTTER_TIDE,
    content: @Composable () -> Unit,
) {
    val resolved = resolveTheme(themeMode, isSystemInDarkTheme(), nightScheduleActive)
    val (scheme, extended) =
        when (resolved) {
            LbResolvedTheme.Light -> LightColorScheme to LightExtendedColors
            LbResolvedTheme.Dark -> DarkColorScheme to DarkExtendedColors
            LbResolvedTheme.Night -> NightColorScheme to NightExtendedColors
        }
    val nunito = nunitoFontFamily()
    val inter = interFontFamily()
    val typography = remember(nunito, inter) { littleBloomTypography(nunito, inter) }
    val extendedTypography = remember(inter) { littleBloomExtendedTypography(inter) }
    val platformReducedMotion = rememberReducedMotion()

    val palette = remember(visualDesign, resolved) { visualDesign.scheme(scheme, resolved) }
    val colors =
        remember(palette, extended) {
            val accent = LbColorRole(palette.primary, palette.primaryContainer, palette.onPrimaryContainer)
            extended.copy(
                feeding = accent,
                diaperWet = accent,
                diaperDirty = accent,
                sleep = accent,
                symptom = accent,
                growth = accent,
            )
        }
    CompositionLocalProvider(
        LocalVisualDesign provides visualDesign,
        LocalLittleBloomColors provides colors,
        LocalLittleBloomTypography provides extendedTypography,
        LocalLbResolvedTheme provides resolved,
        LocalReducedMotion provides (reducedMotion || platformReducedMotion),
        LocalTonalElevationEnabled provides false,
    ) {
        MaterialTheme(
            colorScheme = palette,
            typography = typography,
            shapes = LittleBloomShapes,
            content = content,
        )
    }
}

/** Accessors for the tokens Material 3 has no slot for. */
public object LittleBloomTheme {
    /** Extended semantic colours (record types, emergency, warning). */
    public val colors: LittleBloomColors
        @Composable @ReadOnlyComposable
        get() = LocalLittleBloomColors.current

    /** Extra text styles (timer, stat value, time labels), all with tabular figures. */
    public val typography: LittleBloomTypography
        @Composable @ReadOnlyComposable
        get() = LocalLittleBloomTypography.current

    public val cardElevation: Dp
        @Composable @ReadOnlyComposable
        get() = if (resolvedTheme == LbResolvedTheme.Light) 2.dp else 0.dp

    /** The resolved palette. */
    public val resolvedTheme: LbResolvedTheme
        @Composable @ReadOnlyComposable
        get() = LocalLbResolvedTheme.current

    /** True when the user turned animations off, in the app or for the whole phone. */
    public val reducedMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReducedMotion.current
}
