package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_diaper
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_diaper_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_family
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_family_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_growth
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_growth_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_library
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_library_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_note
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_note_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_settings
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_settings_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_sleep
import io.github.smellouk.littlebloom.core.designsystem.resources.lake_sleep_moon
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_diaper
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_family
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_growth
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_library
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_night
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_note
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_settings
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_birch_sleep
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_diaper
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_family
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_growth
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_library
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_night
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_note
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_settings
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_felt_sleep
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_diaper
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_family
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_growth
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_library
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_night
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_note
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_settings
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_pearl_sleep
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_diaper
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_family
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_growth
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_library
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_night
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_note
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_settings
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_tide_sleep
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LocalVisualDesign
import io.github.smellouk.littlebloom.core.model.VisualDesign
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource

public enum class DesignArt(internal val image: (VisualDesign) -> DrawableResource) {
    Family({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_family
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_family
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_family
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_family
        }
    }),
    Settings({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_settings
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_settings
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_settings
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_settings
        }
    }),
    Growth({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_growth
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_growth
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_growth
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_growth
        }
    }),
    Night({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_night
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_night
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_night
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_night
        }
    }),
    Library({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_library
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_library
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_library
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_library
        }
    }),
    Diaper({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_diaper
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_diaper
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_diaper
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_diaper
        }
    }),
    Sleep({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_sleep
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_sleep
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_sleep
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_sleep
        }
    }),
    Note({ design ->
        when (design) {
            VisualDesign.OTTER_TIDE -> Res.drawable.studio_tide_note
            VisualDesign.FELT_COVE -> Res.drawable.studio_felt_note
            VisualDesign.BIRCH_BAY -> Res.drawable.studio_birch_note
            VisualDesign.PEARL_POOL -> Res.drawable.studio_pearl_note
        }
    }),
}

/** Whether the daylight picture is dark where a header's title, wordmark and status bar sit. */
internal fun DesignArt.isDarkInDaylight(design: VisualDesign): Boolean =
    when (this) {
        DesignArt.Night -> design != VisualDesign.OTTER_TIDE
        DesignArt.Family -> design == VisualDesign.FELT_COVE
        else -> false
    }

internal fun DesignArt.lakeImage(moonlit: Boolean): DrawableResource =
    when (this) {
        DesignArt.Family, DesignArt.Night -> if (moonlit) Res.drawable.lake_family_moon else Res.drawable.lake_family
        DesignArt.Settings -> if (moonlit) Res.drawable.lake_settings_moon else Res.drawable.lake_settings
        DesignArt.Growth -> if (moonlit) Res.drawable.lake_growth_moon else Res.drawable.lake_growth
        DesignArt.Library -> if (moonlit) Res.drawable.lake_library_moon else Res.drawable.lake_library
        DesignArt.Diaper -> if (moonlit) Res.drawable.lake_diaper_moon else Res.drawable.lake_diaper
        DesignArt.Sleep -> if (moonlit) Res.drawable.lake_sleep_moon else Res.drawable.lake_sleep
        DesignArt.Note -> if (moonlit) Res.drawable.lake_note_moon else Res.drawable.lake_note
    }

public fun VisualDesign.label(): StringResource =
    when (this) {
        VisualDesign.OTTER_TIDE -> Res.string.studio_tide
        VisualDesign.FELT_COVE -> Res.string.studio_felt
        VisualDesign.BIRCH_BAY -> Res.string.studio_birch
        VisualDesign.PEARL_POOL -> Res.string.studio_pearl
    }

@Composable
public fun DesignImage(
    art: DesignArt,
    modifier: Modifier = Modifier,
    design: VisualDesign = LocalVisualDesign.current,
) {
    val theme = LittleBloomTheme.resolvedTheme
    val scene = if (theme == LbResolvedTheme.Night && art == DesignArt.Family) DesignArt.Night else art
    Image(
        painter =
            painterResource(
                if (design ==
                    VisualDesign.OTTER_TIDE
                ) {
                    art.lakeImage(theme != LbResolvedTheme.Light)
                } else {
                    scene.image(design)
                },
            ),
        contentDescription = null,
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
        alignment =
            if (design == VisualDesign.OTTER_TIDE &&
                art != DesignArt.Family &&
                art != DesignArt.Night
            ) {
                Alignment.CenterEnd
            } else {
                Alignment.Center
            },
        contentScale = ContentScale.Crop,
        alpha =
            when (theme) {
                LbResolvedTheme.Light -> 1f
                LbResolvedTheme.Dark -> 0.75f
                LbResolvedTheme.Night -> if (scene == DesignArt.Night) 0.72f else 0.45f
            },
    )
}
