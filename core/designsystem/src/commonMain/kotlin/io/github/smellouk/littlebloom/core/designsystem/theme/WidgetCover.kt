package io.github.smellouk.littlebloom.core.designsystem.theme

import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.VisualDesign

/**
 * The picture that fills the home-screen widget, like the cover in a music player. [art] is the name
 * of a picture in this module's resources. [color] (ARGB) is a deep shade of its backdrop: the picture
 * fades into it behind the white text and buttons, so it must stay dark (see WidgetCoverTest).
 */
public data class WidgetCover(val art: String, val color: Int)

/** The cover of the baby's collection: the family, the moon while [sleeping], the night scene in the dark. */
public fun BabyTheme.widgetCover(sleeping: Boolean, systemDark: Boolean): WidgetCover {
    val dark = resolveTheme(mode, systemDark) != LbResolvedTheme.Light

    fun pick(collection: String, family: Long, sleep: Long, night: Long): WidgetCover =
        when {
            dark -> WidgetCover("studio_${collection}_night", night.toInt())
            sleeping -> WidgetCover("studio_${collection}_sleep", sleep.toInt())
            else -> WidgetCover("studio_${collection}_family", family.toInt())
        }
    return when (design) {
        VisualDesign.OTTER_TIDE -> pick("tide", 0xFF46337E, 0xFF423576, 0xFF1B1C4A)
        VisualDesign.FELT_COVE -> pick("felt", 0xFF5E2637, 0xFF55344A, 0xFF310D17)
        VisualDesign.BIRCH_BAY -> pick("birch", 0xFF6E2E16, 0xFF533743, 0xFF0A2023)
        VisualDesign.PEARL_POOL -> pick("pearl", 0xFF1D4641, 0xFF4B394F, 0xFF062A35)
    }
}
