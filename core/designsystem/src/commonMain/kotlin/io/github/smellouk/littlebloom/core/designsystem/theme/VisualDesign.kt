package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
        secondaryContainer = container,
        onSecondaryContainer = text,
    )
}
