package io.github.smellouk.littlebloom.core.designsystem.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale

/** The Robolectric device every golden is rendered on (docs/TESTING.md §4). */
const val LB_SCREENSHOT_QUALIFIERS: String = "w411dp-h891dp-xxhdpi"

/** The smallest supported phone (DESIGN_SYSTEM.md §10: 200 % font scale tested on 360 × 640 dp in DE). */
const val LB_SMALL_DEVICE_QUALIFIERS: String = "w360dp-h640dp-xxhdpi"

/**
 * Base class for screenshot tests: Robolectric runner, native graphics, the fixed device.
 *
 * ```
 * class HomeScreenScreenshotTest : LbScreenshotTest() {
 *     @Test
 *     fun home_default() = captureThemed("home/default") { HomeScreen(HomeFixtures.default, onAction = {}) }
 * }
 * ```
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = LB_SCREENSHOT_QUALIFIERS)
abstract class LbScreenshotTest

/** Themes of the screenshot matrix. */
enum class LbScreenshotTheme(val mode: ThemeMode, val suffix: String) {
    Light(ThemeMode.LIGHT, "light"),
    Dark(ThemeMode.DARK, "dark"),
    Night(ThemeMode.NIGHT, "night"),
}

/** Locales of the screenshot matrix. */
enum class LbScreenshotLocale(val tag: String) {
    EN("en"),
    DE("de"),
    FR("fr"),
    AR("ar"),
}

/** Every theme. */
val AllThemes: List<LbScreenshotTheme> = LbScreenshotTheme.entries

/** Default regression matrix. Translated emergency flows additionally cover French and Arabic. */
val AllLocales: List<LbScreenshotLocale> = listOf(LbScreenshotLocale.EN, LbScreenshotLocale.DE)

/** Directory the goldens live in (`<module>/src/androidHostTest/screenshots`), set by the convention plugin. */
private val screenshotDir: File
    get() = File(System.getProperty("littlebloom.screenshotDir") ?: "src/androidHostTest/screenshots")

/**
 * Captures [content] once per combination of [themes] × [locales] × [fontScales] into
 * `src/androidHostTest/screenshots/<name>_<theme>_<locale>[_fs<scale>].png`.
 *
 * Content is wrapped in [LittleBloomTheme] (reduced motion on, so nothing is mid-animation) on the
 * theme's `surface` colour with [padding]. Pass fixture state only — never ViewModels or real data.
 *
 * @param name file name stem; may contain `/` to group files, e.g. `"home/default"`.
 * @param fontScales e.g. `listOf(1f, 2f)` for key screens (Home, Feeding timer, Emergency, Alarm).
 * @param device Robolectric qualifiers; use [LB_SMALL_DEVICE_QUALIFIERS] to check the 360 × 640 dp
 *   worst case (DE, 200 %).
 */
fun captureThemed(
    name: String,
    themes: List<LbScreenshotTheme> = AllThemes,
    locales: List<LbScreenshotLocale> = AllLocales,
    fontScales: List<Float> = listOf(1f, 2f),
    padding: Int = 16,
    device: String = LB_SCREENSHOT_QUALIFIERS,
    visualDesign: VisualDesign = VisualDesign.OTTER_TIDE,
    options: RoborazziOptions = RoborazziOptions(),
    content: @Composable () -> Unit,
) {
    val originalLocale = Locale.getDefault()
    try {
        for (locale in locales) {
            Locale.setDefault(Locale.forLanguageTag(locale.tag))
            for (fontScale in fontScales) {
                val resolvedDevice =
                    if (fontScale >= 2f && device == LB_SCREENSHOT_QUALIFIERS) LB_SMALL_DEVICE_QUALIFIERS else device
                RuntimeEnvironment.setQualifiers("${locale.tag}-$resolvedDevice")
                for (theme in themes) {
                    val scaleSuffix = if (fontScale == 1f) "" else "_fs$fontScale"
                    val file = File(screenshotDir, "${name}_${theme.suffix}_${locale.tag}$scaleSuffix.png")
                    captureRoboImage(file.path, options) {
                        ThemedFrame(theme, fontScale, padding, visualDesign, content)
                    }
                }
            }
        }
    } finally {
        Locale.setDefault(originalLocale)
        RuntimeEnvironment.setQualifiers(LB_SCREENSHOT_QUALIFIERS)
    }
}

@Composable
private fun ThemedFrame(
    theme: LbScreenshotTheme,
    fontScale: Float,
    padding: Int,
    visualDesign: VisualDesign,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        LittleBloomTheme(themeMode = theme.mode, reducedMotion = true, visualDesign = visualDesign) {
            Box(Modifier.background(MaterialTheme.colorScheme.surface).padding(padding.dp)) {
                content()
            }
        }
    }
}
