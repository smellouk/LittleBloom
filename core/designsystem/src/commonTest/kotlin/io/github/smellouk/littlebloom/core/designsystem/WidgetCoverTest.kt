package io.github.smellouk.littlebloom.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.allDrawableResources
import io.github.smellouk.littlebloom.core.designsystem.theme.widgetCover
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WidgetCoverTest {
    private val covers =
        VisualDesign.entries.flatMap { design ->
            listOf(false, true).flatMap { sleeping ->
                listOf(false, true).map { dark -> BabyTheme(design).widgetCover(sleeping, dark) }
            }
        }

    @Test
    fun widgetCover_everyTheme_hasAPicture() {
        covers.forEach { assertTrue(it.art in Res.allDrawableResources, it.art) }
    }

    @Test
    fun widgetCover_labels_areReadable() {
        covers.forEach { cover ->
            // The brightest picture still shows through the shade behind the buttons a little.
            val shade = Color(cover.color).copy(alpha = SHADE_ALPHA).compositeOver(Color.White)
            listOf(0f, PILL_ALPHA, SELECTED_PILL_ALPHA).forEach { alpha ->
                val background = Color.White.copy(alpha = alpha).compositeOver(shade)
                val contrast = CONTRAST_WHITE / (background.luminance() + CONTRAST_OFFSET)
                assertTrue(contrast >= MIN_CONTRAST, "${cover.art} at $alpha: $contrast")
            }
        }
    }

    @Test
    fun widgetCover_nightMode_staysDarkInALightSystem() {
        val cover = BabyTheme(VisualDesign.FELT_COVE, ThemeMode.NIGHT).widgetCover(sleeping = false, systemDark = false)

        assertEquals("studio_felt_night", cover.art)
    }

    private companion object {
        const val SHADE_ALPHA = 0.9f
        const val PILL_ALPHA = 0.16f
        const val SELECTED_PILL_ALPHA = 0.2f
        const val CONTRAST_WHITE = 1.05f
        const val CONTRAST_OFFSET = 0.05f
        const val MIN_CONTRAST = 4.5f
    }
}
