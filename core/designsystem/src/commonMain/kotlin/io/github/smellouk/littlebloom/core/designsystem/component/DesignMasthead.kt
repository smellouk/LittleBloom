package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LocalVisualDesign
import io.github.smellouk.littlebloom.core.model.VisualDesign
import org.jetbrains.compose.resources.imageResource
import kotlin.math.roundToInt

/** Keeps a scrolling cover joined to its pinned toolbar when a drag crosses the top edge. */
public fun Modifier.keepMastheadAttached(): Modifier = nestedScroll(MastheadTopEdge)

private object MastheadTopEdge : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(0f, available.y.coerceAtLeast(0f))
}

/** Full-width illustrated heading below the fixed wordmark and Emergency action. */
@Composable
public fun DesignMasthead(
    title: String,
    art: DesignArt,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleContent: (@Composable () -> Unit)? = null,
    detail: (@Composable () -> Unit)? = null,
) {
    val large = lbIsLargeFontScale()
    val prominent = art == DesignArt.Family
    val mode = LittleBloomTheme.resolvedTheme
    val ground = studioCoverColor()
    val ink =
        when {
            mode != LbResolvedTheme.Light -> MaterialTheme.colorScheme.onPrimaryContainer
            !large && art.isDarkInDaylight(LocalVisualDesign.current) -> Color.White
            else -> coverInk
        }
    BoxWithConstraints(modifier.fillMaxWidth().background(ground), contentAlignment = Alignment.CenterStart) {
        val wide = maxWidth.coerceAtMost(480.dp)
        if (!large) CoverArtwork(art, Modifier.matchParentSize(), toolbar = false)
        val size =
            when {
                large -> 29.sp
                !prominent -> (wide.value * 0.079f).coerceIn(26f, 35f).sp
                else -> (wide.value * 0.15f).coerceIn(42f, 68f).sp
            }
        val coverHeight = if (large) 0.dp else coverBodyHeight(wide, prominent)
        Column(
            Modifier
                .fillMaxWidth(
                    if (large) {
                        1f
                    } else if (prominent) {
                        0.56f
                    } else {
                        0.66f
                    },
                ).heightIn(min = coverHeight)
                .padding(start = 20.dp, end = 4.dp, top = 12.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            val type =
                MaterialTheme.typography.bodyLarge.copy(
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = size,
                    lineHeight = size * 0.98f,
                    letterSpacing = size * (if (prominent && !large) -0.07f else -0.035f),
                )
            ProvideTextStyle(type) {
                Box(Modifier.semantics { heading() }) {
                    if (titleContent != null) titleContent() else Text(title, color = ink)
                }
            }
            if (detail != null) {
                detail()
            } else if (subtitle != null) {
                Text(
                    subtitle,
                    color = ink,
                    style = with(MaterialTheme.typography) { if (prominent) titleSmall else titleMedium },
                )
            }
        }
    }
}

/** Text on a light daylight cover. */
internal val coverInk: Color = Color(0xFF251E34)

private val coverToolbarHeight = LbSizes.minTouchTarget + LbSpacing.s2 * 2

// The reference's 682 × 495 cover includes the toolbar and title in a single scene.
private fun coverBodyHeight(width: Dp, home: Boolean): Dp =
    if (home) (width * (495f / 682f) - coverToolbarHeight).coerceAtLeast(0.dp) else width * 0.38f

/** The toolbar and title draw two adjoining parts of one illustration in screen coordinates. */
@Composable
internal fun CoverArtwork(art: DesignArt, modifier: Modifier, toolbar: Boolean) {
    val mode = LittleBloomTheme.resolvedTheme
    val design = LocalVisualDesign.current
    val home = art == DesignArt.Family
    val lake = design == VisualDesign.OTTER_TIDE
    val scene = if (home && mode == LbResolvedTheme.Night) DesignArt.Night else art
    val resource = if (lake) art.lakeImage(mode != LbResolvedTheme.Light) else scene.image(design)
    val image = imageResource(resource)
    val statusHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bar = statusHeight + coverToolbarHeight
    val opacity =
        when {
            mode == LbResolvedTheme.Light -> 1f
            lake -> if (mode == LbResolvedTheme.Night) 0.78f else 1f
            mode == LbResolvedTheme.Dark -> 0.65f
            scene == DesignArt.Night -> 0.72f
            else -> 0.45f
        }
    Canvas(modifier.clipToBounds()) {
        val width = size.width
        val body = coverBodyHeight(width.toDp().coerceAtMost(480.dp), home).toPx()
        val height = (body + bar.toPx()).roundToInt()
        val fullWidth = width.roundToInt()
        if (fullWidth < 2 || height < 1) return@Canvas
        val top = if (toolbar) 0 else -bar.roundToPx()
        if (lake) {
            val zoom = maxOf(width / image.width, height.toFloat() / image.height)
            val dest = IntSize((image.width * zoom).roundToInt(), (image.height * zoom).roundToInt())
            val extra = (dest.width - fullWidth).coerceAtLeast(0)
            val left = (-extra / 2 + if (home) (width * 0.23f).roundToInt() else 0).coerceIn(-extra, 0)
            drawImage(
                image,
                dstOffset = IntOffset(left, top + (height - dest.height) / 2),
                dstSize = dest,
                alpha = opacity,
                filterQuality = FilterQuality.High,
            )
        } else {
            // The portrait assets have space beside the subject. Widen that part for the
            // heading and keep the subject's proportions. Both panels sample the original art.
            val split = (image.width * 0.22f).roundToInt().coerceIn(1, image.width - 1)
            val subjectWidth =
                ((image.width - split) * height.toFloat() / image.height)
                    .roundToInt()
                    .coerceIn(1, fullWidth - 1)
            val leftWidth = fullWidth - subjectWidth
            drawImage(
                image,
                srcSize = IntSize(split, image.height),
                dstOffset = IntOffset(0, top),
                dstSize = IntSize(leftWidth, height),
                alpha = opacity,
                filterQuality = FilterQuality.High,
            )
            drawImage(
                image,
                srcOffset = IntOffset(split, 0),
                srcSize = IntSize(image.width - split, image.height),
                dstOffset = IntOffset(leftWidth, top),
                dstSize = IntSize(subjectWidth, height),
                alpha = opacity,
                filterQuality = FilterQuality.High,
            )
        }
    }
}

@Composable
internal fun studioCoverColor(): Color {
    if (LittleBloomTheme.resolvedTheme != LbResolvedTheme.Light) return MaterialTheme.colorScheme.surfaceContainerLow
    return when (LocalVisualDesign.current) {
        VisualDesign.OTTER_TIDE -> Color(0xFFF4D8D2)
        VisualDesign.FELT_COVE -> Color(0xFFECC3C1)
        VisualDesign.BIRCH_BAY -> Color(0xFFFFD1A5)
        VisualDesign.PEARL_POOL -> Color(0xFFDCE8E2)
    }
}
