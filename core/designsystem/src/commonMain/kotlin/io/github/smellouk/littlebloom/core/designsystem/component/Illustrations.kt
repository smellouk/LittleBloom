package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.empty_growth_booties
import io.github.smellouk.littlebloom.core.designsystem.resources.empty_journal_bird
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_backup
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_backup_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_backup_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_disclaimer
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_disclaimer_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_disclaimer_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_feeding
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_feeding_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_feeding_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_growth
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_growth_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_growth_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_symptoms
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_symptoms_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_symptoms_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_notifications
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_notifications_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_notifications_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_welcome
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_welcome_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_welcome_night
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_whats_new
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_whats_new_dark
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_whats_new_night
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The app's spot illustrations (art/README.md). Each one has a Light, Dark and Night variant with
 * the same composition; only the colours differ. Pick the variant with [lbIllustrationPainter] or
 * draw it with [LbIllustrationImage].
 */
public enum class LbIllustration(
    internal val light: DrawableResource,
    internal val dark: DrawableResource,
    internal val night: DrawableResource,
) {
    Welcome(Res.drawable.illus_welcome, Res.drawable.illus_welcome_dark, Res.drawable.illus_welcome_night),
    Disclaimer(Res.drawable.illus_disclaimer, Res.drawable.illus_disclaimer_dark, Res.drawable.illus_disclaimer_night),
    Notifications(
        Res.drawable.illus_notifications,
        Res.drawable.illus_notifications_dark,
        Res.drawable.illus_notifications_night,
    ),
    Backup(Res.drawable.illus_backup, Res.drawable.illus_backup_dark, Res.drawable.illus_backup_night),
    EmptyFeeding(
        Res.drawable.illus_empty_feeding,
        Res.drawable.illus_empty_feeding_dark,
        Res.drawable.illus_empty_feeding_night,
    ),
    EmptySymptoms(
        Res.drawable.illus_empty_symptoms,
        Res.drawable.illus_empty_symptoms_dark,
        Res.drawable.illus_empty_symptoms_night,
    ),
    EmptyGrowth(
        Res.drawable.illus_empty_growth,
        Res.drawable.illus_empty_growth_dark,
        Res.drawable.illus_empty_growth_night,
    ),
    WhatsNew(Res.drawable.illus_whats_new, Res.drawable.illus_whats_new_dark, Res.drawable.illus_whats_new_night),
}

/** The variant of a three-way resource for [theme]. Pure, so it can be unit-tested. */
public fun <T> illustrationVariant(theme: LbResolvedTheme, light: T, dark: T, night: T): T =
    when (theme) {
        LbResolvedTheme.Light -> light
        LbResolvedTheme.Dark -> dark
        LbResolvedTheme.Night -> night
    }

/**
 * Painter for the variant matching the APP theme ([LittleBloomTheme.resolvedTheme], which follows
 * the user's ThemeMode and Night schedule), not the system dark setting. That is why this does not
 * use Compose resource `-dark` qualifiers.
 */
@Composable
public fun lbIllustrationPainter(light: DrawableResource, dark: DrawableResource, night: DrawableResource): Painter =
    rememberVectorPainter(vectorResource(illustrationVariant(LittleBloomTheme.resolvedTheme, light, dark, night)))

/** Painter for [illustration] in the current app theme. */
@Composable
public fun lbIllustrationPainter(illustration: LbIllustration): Painter =
    lbIllustrationPainter(illustration.light, illustration.dark, illustration.night)

/**
 * Draws [illustration] in its full colours for the current app theme. Decorative: no content
 * description, removed from the semantics tree, and never tinted (do not draw illustrations with
 * `Icon`, which tints them with the content colour).
 */
@Composable
public fun LbIllustrationImage(
    illustration: LbIllustration,
    modifier: Modifier = Modifier,
) {
    when (illustration) {
        LbIllustration.EmptyGrowth, LbIllustration.EmptySymptoms ->
            Image(
                painter =
                    painterResource(
                        if (illustration ==
                            LbIllustration.EmptyGrowth
                        ) {
                            Res.drawable.empty_growth_booties
                        } else {
                            Res.drawable.empty_journal_bird
                        },
                    ),
                contentDescription = null,
                modifier = modifier,
                alpha = illustrationVariant(LittleBloomTheme.resolvedTheme, 1f, 0.88f, 0.72f),
            )
        LbIllustration.Welcome, LbIllustration.EmptyFeeding -> DesignImage(DesignArt.Family, modifier)
        LbIllustration.Disclaimer, LbIllustration.WhatsNew -> DesignImage(DesignArt.Library, modifier)
        LbIllustration.Notifications, LbIllustration.Backup -> DesignImage(DesignArt.Settings, modifier)
    }
}
