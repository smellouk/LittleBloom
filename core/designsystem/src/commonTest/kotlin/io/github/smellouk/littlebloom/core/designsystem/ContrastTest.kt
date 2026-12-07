package io.github.smellouk.littlebloom.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.smellouk.littlebloom.core.designsystem.theme.DarkColorScheme
import io.github.smellouk.littlebloom.core.designsystem.theme.DarkExtendedColors
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LightColorScheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LightExtendedColors
import io.github.smellouk.littlebloom.core.designsystem.theme.NightColorScheme
import io.github.smellouk.littlebloom.core.designsystem.theme.NightExtendedColors
import io.github.smellouk.littlebloom.core.designsystem.theme.scheme
import io.github.smellouk.littlebloom.core.model.VisualDesign
import kotlin.test.Test
import kotlin.test.assertTrue

class ContrastTest {
    @Test
    fun themes_renderedTextAndControls_meetContrastThresholds() {
        listOf(
            LightColorScheme to LightExtendedColors,
            DarkColorScheme to DarkExtendedColors,
            NightColorScheme to NightExtendedColors,
        ).flatMapIndexed { index, (scheme, extended) ->
            VisualDesign.entries.map { it.scheme(scheme, LbResolvedTheme.entries[index]) to extended }
        }.forEach { (scheme, extended) ->
            val surfaces =
                listOf(
                    scheme.surface,
                    scheme.surfaceContainerLowest,
                    scheme.surfaceContainerLow,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHigh,
                    scheme.surfaceContainerHighest,
                )
            surfaces.forEach { surface ->
                checkContrast(scheme.onSurface, surface, 4.5f)
                checkContrast(scheme.onSurfaceVariant, surface, 4.5f)
                checkContrast(scheme.primary, surface, 4.5f)
                checkContrast(scheme.outline, surface, 3f)
                LbRecordType.entries.forEach { checkContrast(extended.forType(it).accent, surface, 3f) }
            }
            checkContrast(scheme.primary, scheme.primaryContainer, 3f)
            listOf(
                scheme.onPrimary to scheme.primary,
                scheme.onPrimaryContainer to scheme.primaryContainer,
                scheme.onSecondaryContainer to scheme.secondaryContainer,
                scheme.inverseOnSurface to scheme.inverseSurface,
                scheme.inversePrimary to scheme.inverseSurface,
                extended.onEmergency to extended.emergency.accent,
                extended.emergency.onContainer to extended.emergency.container,
                extended.warning.onContainer to extended.warning.container,
            ).forEach { (foreground, background) -> checkContrast(foreground, background, 4.5f) }
            LbRecordType.entries.forEach {
                val role = extended.forType(it)
                checkContrast(role.onContainer, role.container, 4.5f)
            }
        }
    }

    @Test
    fun darkAndNightActionFillsStandOutFromThePage() {
        for (design in VisualDesign.entries) {
            for ((base, mode) in listOf(
                DarkColorScheme to LbResolvedTheme.Dark,
                NightColorScheme to LbResolvedTheme.Night,
            )) {
                val scheme = design.scheme(base, mode)
                checkContrast(scheme.primaryContainer, scheme.surface, 3f)
                checkContrast(scheme.onPrimaryContainer, scheme.primaryContainer, 4.5f)
            }
        }
    }

    private fun checkContrast(foreground: Color, background: Color, minimum: Float) {
        val a = foreground.luminance()
        val b = background.luminance()
        val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
        assertTrue(ratio >= minimum, "Contrast $ratio below $minimum: $foreground on $background")
    }
}
