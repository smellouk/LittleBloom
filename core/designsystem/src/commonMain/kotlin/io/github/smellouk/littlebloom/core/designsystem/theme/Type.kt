package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.inter_medium
import io.github.smellouk.littlebloom.core.designsystem.resources.inter_regular
import io.github.smellouk.littlebloom.core.designsystem.resources.inter_semibold
import io.github.smellouk.littlebloom.core.designsystem.resources.nunito_bold
import io.github.smellouk.littlebloom.core.designsystem.resources.nunito_semibold
import org.jetbrains.compose.resources.Font

/** OpenType feature for tabular (fixed-width) figures: digits don't jitter while counting. */
public const val TABULAR_FIGURES: String = "tnum"

/**
 * Styles the Material 3 [Typography] has no slot for (DESIGN_SYSTEM.md §3.2). All use Inter with
 * tabular figures. Read them through `LittleBloomTheme.typography`.
 *
 * @property timerDisplay running feeding/sleep timer, 64/72 sp.
 * @property timerSide per-side times under the timer, 22/28 sp.
 * @property statValue the value line of a stat card, 22/28 sp.
 * @property timeLabel `HH:mm` and durations in lists, 14/20 sp.
 */
@Immutable
public data class LittleBloomTypography(
    val timerDisplay: TextStyle,
    val timerSide: TextStyle,
    val statValue: TextStyle,
    val timeLabel: TextStyle,
)

internal val LocalLittleBloomTypography =
    staticCompositionLocalOf {
        LittleBloomTypography(TextStyle.Default, TextStyle.Default, TextStyle.Default, TextStyle.Default)
    }

@Composable
internal fun nunitoFontFamily(): FontFamily {
    val semiBold = Font(Res.font.nunito_semibold, FontWeight.SemiBold)
    val bold = Font(Res.font.nunito_bold, FontWeight.Bold)
    return remember(semiBold, bold) { FontFamily(semiBold, bold) }
}

@Composable
internal fun interFontFamily(): FontFamily {
    val regular = Font(Res.font.inter_regular, FontWeight.Normal)
    val medium = Font(Res.font.inter_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.inter_semibold, FontWeight.SemiBold)
    return remember(regular, medium, semiBold) { FontFamily(regular, medium, semiBold) }
}

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: TextUnit,
    lineHeight: TextUnit,
    tabular: Boolean = false,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
    letterSpacing = 0.sp,
    fontFeatureSettings = if (tabular) TABULAR_FIGURES else null,
)

internal fun littleBloomTypography(nunito: FontFamily, inter: FontFamily): Typography =
    Typography(
        displayLarge = style(inter, FontWeight.Medium, 64.sp, 72.sp, tabular = true),
        displayMedium = style(inter, FontWeight.Medium, 45.sp, 52.sp, tabular = true),
        displaySmall = style(nunito, FontWeight.Bold, 36.sp, 44.sp),
        headlineLarge = style(nunito, FontWeight.Bold, 32.sp, 40.sp),
        headlineMedium = style(nunito, FontWeight.Bold, 28.sp, 36.sp),
        headlineSmall = style(nunito, FontWeight.Bold, 24.sp, 32.sp),
        titleLarge = style(nunito, FontWeight.Bold, 22.sp, 28.sp),
        titleMedium = style(inter, FontWeight.SemiBold, 16.sp, 24.sp),
        titleSmall = style(inter, FontWeight.SemiBold, 14.sp, 20.sp),
        bodyLarge = style(inter, FontWeight.Normal, 16.sp, 24.sp),
        bodyMedium = style(inter, FontWeight.Normal, 14.sp, 20.sp),
        bodySmall = style(inter, FontWeight.Normal, 12.sp, 16.sp),
        labelLarge = style(inter, FontWeight.SemiBold, 16.sp, 24.sp),
        labelMedium = style(inter, FontWeight.Medium, 12.sp, 16.sp),
        labelSmall = style(inter, FontWeight.Medium, 11.sp, 16.sp),
    )

internal fun littleBloomExtendedTypography(inter: FontFamily): LittleBloomTypography =
    LittleBloomTypography(
        timerDisplay = style(inter, FontWeight.Medium, 64.sp, 72.sp, tabular = true),
        timerSide = style(inter, FontWeight.SemiBold, 22.sp, 28.sp, tabular = true),
        statValue = style(inter, FontWeight.SemiBold, 22.sp, 28.sp, tabular = true),
        timeLabel = style(inter, FontWeight.Normal, 14.sp, 20.sp, tabular = true),
    )
