package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_brand_name
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LocalVisualDesign
import org.jetbrains.compose.resources.stringResource

/**
 * The emergency entry point in every main tab's top bar (DESIGN_SYSTEM.md §8.1): a tonal pill in
 * `emergencyContainer` with the `emergency` icon and an always-visible label. Calm on purpose —
 * the saturated red appears only on the Emergency screen itself.
 *
 * @param label "Emergency" / "Notfall".
 * @param contentDescription "Emergency information" / "Notfall-Informationen".
 * @param contentPadding inner padding; callers may tighten it (the 48 dp height is kept).
 */
@Composable
public fun LbEmergencyAction(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = LbEmergencyActionPadding,
) {
    val role = LittleBloomTheme.colors.emergency
    Button(
        onClick = onClick,
        modifier =
            modifier
                .heightIn(min = LbSizes.minTouchTarget)
                .semantics { this.contentDescription = contentDescription },
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = role.container, contentColor = role.onContainer),
        contentPadding = contentPadding,
    ) {
        Icon(LbIcons.Emergency, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = LbSpacing.s2),
        )
    }
}

private val LbEmergencyActionPadding =
    PaddingValues(start = LbSpacing.s3, end = LbSpacing.s4, top = LbSpacing.s2, bottom = LbSpacing.s2)

/**
 * Moon / sun quick toggle (Home and Feeding top bars, onboarding header). 48 dp icon button.
 *
 * @param isNight whether Night is active; shows the sun icon to switch back.
 * @param contentDescription e.g. "Night mode" / "Nachtmodus".
 */
@Composable
public fun LbNightModeToggle(
    isNight: Boolean,
    contentDescription: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onToggle, modifier = modifier.size(LbSizes.minTouchTarget)) {
        Icon(
            if (isNight) LbIcons.DayMode else LbIcons.NightMode,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Top app bar of the main tabs. The emergency action is always the right-most item.
 *
 * The actions row precedes a wrapping title. Both rows are content-sized, so large text
 * never creates a fixed-height toolbar or pushes Emergency out of the available width.
 *
 * @param centered retained for source compatibility; titles now consistently align to the start.
 * @param navigationIcon e.g. back button.
 * @param actions extra actions placed *before* the emergency action (e.g. [LbNightModeToggle]).
 * @param emergencyAction usually [LbEmergencyAction].
 * @param titleContent replaces the plain [title] text (e.g. the title plus the active baby's
 *   [LbBabyChip]); [title] is then unused.
 */
public val LocalHeaderProfile: androidx.compose.runtime.ProvidableCompositionLocal<(@Composable () -> Unit)?> =
    androidx.compose.runtime.compositionLocalOf { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LbTopAppBar(
    title: String?,
    emergencyAction: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") centered: Boolean = false,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null,
    artwork: DesignArt? = null,
    artworkScrollState: ScrollableState? = null,
) {
    val ground = studioCoverColor()
    val showArtwork = artwork != null && !lbIsLargeFontScale()
    val density = LocalDensity.current
    val daylight = LittleBloomTheme.resolvedTheme == LbResolvedTheme.Light
    val darkArtwork = showArtwork && daylight && artwork.isDarkInDaylight(LocalVisualDesign.current)
    // The artwork fades to the light ground on scroll, so the text turns dark again on the way.
    val onDarkCover by remember(darkArtwork, artworkScrollState, density) {
        derivedStateOf { darkArtwork && density.artworkAlpha(artworkScrollState) > DARK_COVER_MIN_ALPHA }
    }
    if (onDarkCover) ReportDarkCover()
    // Content-sized in every theme and locale: no fixed Material toolbar heights or hidden title.
    Box(modifier.fillMaxWidth().background(ground)) {
        if (showArtwork) {
            CoverArtwork(
                artwork,
                Modifier.matchParentSize().graphicsLayer { alpha = artworkAlpha(artworkScrollState) },
                toolbar = true,
            )
        }
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                navigationIcon()
                val profile = LocalHeaderProfile.current
                if (profile != null) {
                    Box(Modifier.weight(1f)) { profile() }
                } else {
                    Row(
                        Modifier.weight(1f).clearAndSetSemantics {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                    ) {
                        val ink =
                            when {
                                !daylight -> MaterialTheme.colorScheme.onSurface
                                onDarkCover -> Color.White
                                else -> coverInk
                            }
                        val accent = MaterialTheme.colorScheme.primary
                        val petal = if (onDarkCover) ink else accent
                        val centre = if (onDarkCover) accent else ground
                        Canvas(Modifier.size(21.dp)) {
                            val radius = size.minDimension * 0.21f
                            repeat(5) { index ->
                                rotate(
                                    index * 72f,
                                ) { drawCircle(petal, radius, center.copy(y = center.y - radius * 1.35f)) }
                            }
                            drawCircle(petal, radius * 1.05f)
                            drawCircle(centre, radius * 0.56f)
                        }
                        if (!lbIsLargeFontScale()) {
                            Text(
                                stringResource(Res.string.lb_brand_name),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = ink,
                                style =
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        letterSpacing = (-1).sp,
                                    ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) { actions() }
                emergencyAction()
            }
            if (title != null) {
                ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                    Box(Modifier.fillMaxWidth().padding(bottom = LbSpacing.s2).semantics { heading() }) {
                        if (titleContent != null) titleContent() else Text(title)
                    }
                }
            }
        }
    }
}

private const val DARK_COVER_MIN_ALPHA = 0.55f

/** How much of the toolbar artwork shows: it fades out over the first 64 dp of scrolling. */
private fun Density.artworkAlpha(scroll: ScrollableState?): Float {
    val indicator = scroll?.scrollIndicatorState ?: return 1f
    if (scroll is LazyListState && scroll.firstVisibleItemIndex > 0) return 0f
    val range = (indicator.contentSize - indicator.viewportSize).coerceAtLeast(1)
    val fadeDistance = minOf(64.dp.toPx(), range.toFloat())
    return 1f - (indicator.scrollOffset / fadeDistance).coerceIn(0f, 1f)
}

@Preview
@Composable
private fun TopBarPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
            LbTopAppBar(
                title = "Home",
                centered = true,
                emergencyAction = { LbEmergencyAction("Emergency", "Emergency information", onClick = {}) },
                actions = { LbNightModeToggle(isNight = false, contentDescription = "Night mode", onToggle = {}) },
            )
        }
    }
}
