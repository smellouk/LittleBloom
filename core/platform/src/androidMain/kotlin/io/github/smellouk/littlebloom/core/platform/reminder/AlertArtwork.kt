package io.github.smellouk.littlebloom.core.platform.reminder

import androidx.annotation.DrawableRes
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.core.platform.R

/** The small picture of the baby's collection for notifications and the home-screen widget. */
@DrawableRes
public fun BabyTheme.alertArtwork(): Int {
    val night = mode == ThemeMode.NIGHT
    return when (design) {
        VisualDesign.OTTER_TIDE -> if (night) R.drawable.alert_otter_tide_night else R.drawable.alert_otter_tide
        VisualDesign.FELT_COVE -> if (night) R.drawable.alert_felt_cove_night else R.drawable.alert_felt_cove
        VisualDesign.BIRCH_BAY -> if (night) R.drawable.alert_birch_bay_night else R.drawable.alert_birch_bay
        VisualDesign.PEARL_POOL -> if (night) R.drawable.alert_pearl_pool_night else R.drawable.alert_pearl_pool
    }
}
