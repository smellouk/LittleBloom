package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import io.github.smellouk.littlebloom.core.model.VisualDesign

public val LocalVisualDesign: ProvidableCompositionLocal<VisualDesign> =
    staticCompositionLocalOf { VisualDesign.OTTER_TIDE }

private data class Inks(val ink: Color, val tint: Color, val pastel: Color, val paper: Color)

private val tide = Inks(Color(0xFF46345E), Color(0xFFD5BDDF), Color(0xFFEBE0F4), Color(0xFFFCF9FD))
private val felt = Inks(Color(0xFF773F51), Color(0xFFECBCCE), Color(0xFFF5DEDF), Color(0xFFFFF8F3))
private val birch = Inks(Color(0xFF234E46), Color(0xFFB1D8C3), Color(0xFFE1EBD9), Color(0xFFFFFBF2))
private val pearl = Inks(Color(0xFF22535E), Color(0xFFB1DBD7), Color(0xFFDDF0EC), Color(0xFFFAFDFB))

internal fun VisualDesign.scheme(base: ColorScheme, mode: LbResolvedTheme): ColorScheme {
    val palette = baseScheme(base, mode)
    if (mode == LbResolvedTheme.Light) return palette

    // In dim rooms use filled silhouettes for actions and quieter, distinct surfaces for cards.
    fun tone(amount: Float): Color = palette.primary.copy(alpha = amount).compositeOver(palette.surface)
    val action = tone(if (mode == LbResolvedTheme.Night) 0.48f else 0.46f)
    val label = palette.primary.copy(alpha = 0.10f).compositeOver(Color(0xFFFFF5ED))
    return palette.copy(
        primaryContainer = action,
        onPrimaryContainer = label,
        secondaryContainer = action,
        onSecondaryContainer = label,
        surfaceContainerLow = tone(0.13f),
        surfaceContainer = tone(0.16f),
        surfaceContainerHigh = tone(0.19f),
        surfaceContainerHighest = tone(0.22f),
        onSurfaceVariant = lerp(palette.onSurfaceVariant, label, 0.22f),
        outline = lerp(palette.outline, label, 0.18f),
    )
}

private fun VisualDesign.baseScheme(base: ColorScheme, mode: LbResolvedTheme): ColorScheme {
    if (this == VisualDesign.OTTER_TIDE) return lakeScheme(base, mode)
    if (mode == LbResolvedTheme.Night) return nightScheme(base)
    val inks =
        when (this) {
            VisualDesign.OTTER_TIDE -> tide
            VisualDesign.FELT_COVE -> felt
            VisualDesign.BIRCH_BAY -> birch
            VisualDesign.PEARL_POOL -> pearl
        }
    val light = mode == LbResolvedTheme.Light
    val surface = if (light) inks.paper else lerp(Color.Black, inks.ink, 0.29f)
    val container = if (light) inks.pastel else lerp(Color.Black, inks.ink, 0.78f)
    val primary = if (light) inks.ink else inks.tint
    return base.copy(
        primary = primary,
        onPrimary = if (light) Color.White else Color(0xFF201A20),
        primaryContainer = container,
        onPrimaryContainer = if (light) inks.ink else inks.pastel,
        secondary = primary,
        onSecondary = if (light) Color.White else Color(0xFF201A20),
        secondaryContainer = lerp(surface, container, 0.8f),
        onSecondaryContainer = if (light) inks.ink else inks.pastel,
        primaryFixed = inks.pastel,
        primaryFixedDim = inks.tint,
        onPrimaryFixed = inks.ink,
        onPrimaryFixedVariant = inks.ink,
        inversePrimary = if (light) inks.tint else inks.ink,
        background = surface,
        surface = surface,
        surfaceTint = primary,
        surfaceContainerLow = lerp(surface, container, 0.22f),
        surfaceContainer = lerp(surface, container, 0.38f),
        surfaceContainerHigh = lerp(surface, container, 0.52f),
        surfaceContainerHighest = lerp(surface, container, 0.65f),
    )
}

private fun VisualDesign.nightScheme(base: ColorScheme): ColorScheme {
    val accent = Color(nightAccentRgb or 0xFF000000.toInt())
    val surface =
        when (this) {
            VisualDesign.OTTER_TIDE -> Color(0xFF141017)
            VisualDesign.FELT_COVE -> Color(0xFF190F12)
            VisualDesign.BIRCH_BAY -> Color(0xFF15130D)
            VisualDesign.PEARL_POOL -> Color(0xFF0E1615)
        }
    val container = lerp(surface, accent, 0.12f)
    val text = lerp(accent, Color.White, 0.08f)
    return base.copy(
        primary = accent,
        onPrimary = surface,
        primaryContainer = container,
        onPrimaryContainer = text,
        surfaceTint = accent,
        background = surface,
        surface = surface,
        surfaceContainerLowest = lerp(surface, Color.Black, 0.4f),
        surfaceContainerLow = lerp(surface, accent, 0.04f),
        surfaceContainer = lerp(surface, accent, 0.06f),
        surfaceContainerHigh = lerp(surface, accent, 0.09f),
        surfaceContainerHighest = container,
        secondary = accent,
        onSecondary = surface,
        secondaryContainer = container,
        onSecondaryContainer = text,
    )
}

private fun lakeScheme(base: ColorScheme, mode: LbResolvedTheme): ColorScheme {
    val day = mode == LbResolvedTheme.Light
    val night = mode == LbResolvedTheme.Night
    val paper =
        if (day) {
            Color(0xFFF8EEEB)
        } else if (night) {
            Color(0xFF121222)
        } else {
            Color(0xFF202036)
        }
    val card =
        if (day) {
            Color(0xFFFFF8F3)
        } else if (night) {
            Color(0xFF1E1E31)
        } else {
            Color(0xFF2D2C43)
        }
    val ink =
        if (day) {
            Color(0xFF34243D)
        } else if (night) {
            Color(0xFFD8CCD8)
        } else {
            Color(0xFFF6EAF1)
        }
    val muted = if (day) Color(0xFF605261) else Color(0xFFBCB1C2)
    val plum = if (day) Color(0xFF664475) else Color(0xFFDEBEE5)
    val lilac = if (day) Color(0xFFEBD8EA) else Color(0xFF40334F)
    val water = if (day) Color(0xFF315574) else Color(0xFFB2CFE7)
    return base.copy(
        primary = plum,
        onPrimary = if (day) Color.White else Color(0xFF291B32),
        primaryContainer = lilac,
        onPrimaryContainer = ink,
        secondary = water,
        onSecondary = if (day) Color.White else Color(0xFF182A3A),
        secondaryContainer = if (day) Color(0xFFD8E8F2) else Color(0xFF29394B),
        onSecondaryContainer = if (day) Color(0xFF243E55) else Color(0xFFD1E2EF),
        surface = paper,
        background = paper,
        onSurface = ink,
        onBackground = ink,
        onSurfaceVariant = muted,
        surfaceTint = plum,
        surfaceContainerLowest = if (day) Color.White else paper,
        surfaceContainerLow = card,
        surfaceContainer = lerp(card, lilac, 0.15f),
        surfaceContainerHigh = lerp(card, lilac, 0.32f),
        surfaceContainerHighest = lerp(card, lilac, 0.55f),
        surfaceVariant = lerp(card, lilac, 0.4f),
        outline = if (day) Color(0xFF887788) else Color(0xFF9D8FA0),
        outlineVariant = if (day) Color(0xFFD7C7D1) else Color(0xFF51475B),
        inverseSurface = ink,
        inverseOnSurface = paper,
        inversePrimary = if (day) Color(0xFFE5C8EC) else Color(0xFF51325F),
    )
}
