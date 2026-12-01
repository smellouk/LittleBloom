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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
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
    val ink = if (mode == LbResolvedTheme.Light) Color(0xFF251E34) else MaterialTheme.colorScheme.onPrimaryContainer
    BoxWithConstraints(modifier.fillMaxWidth().background(ground), contentAlignment = Alignment.CenterStart) {
        val wide = maxWidth.coerceAtMost(480.dp)
        if (!large) CoverArtwork(art, Modifier.matchParentSize(), toolbar = false)
        val size =
            when {
                large -> 29.sp
                prominent -> (wide.value * 0.15f).coerceIn(42f, 68f).sp
                else -> (wide.value * 0.1f).coerceIn(33f, 46f).sp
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
                    letterSpacing = size * -0.07f,
                )
            ProvideTextStyle(type) {
                Box(Modifier.semantics { heading() }) {
                    if (titleContent != null) titleContent() else Text(title, color = ink)
                }
            }
            if (detail != null) {
                detail()
            } else if (subtitle != null) {
                Text(subtitle, color = ink, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

private val coverToolbarHeight = LbSizes.minTouchTarget + LbSpacing.s2 * 2

// The reference's 682 × 495 cover includes the toolbar and title in a single scene.
private fun coverBodyHeight(width: Dp, home: Boolean): Dp =
    if (home) (width * (495f / 682f) - coverToolbarHeight).coerceAtLeast(0.dp) else width * 0.38f

/**
 * The pinned toolbar and scrolling title show adjoining slices of the same photograph.
 * Positions are relative to its original bounds, so the edge blend never crosses the subject.
 */
@Composable
internal fun CoverArtwork(art: DesignArt, modifier: Modifier, toolbar: Boolean) {
    val mode = LittleBloomTheme.resolvedTheme
    val design = LocalVisualDesign.current
    val home = art == DesignArt.Family
    val materialDay = home && mode == LbResolvedTheme.Light && design != VisualDesign.OTTER_TIDE
    val scene = if (home && mode == LbResolvedTheme.Night) DesignArt.Night else art
    val bitmap = imageResource(scene.image(design))
    val statusHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val toolbarHeight = coverToolbarHeight + statusHeight
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.TopEnd) {
        val width = maxWidth.coerceAtMost(480.dp)
        val bodyHeight = if (toolbar) coverBodyHeight(width, home) else maxHeight
        val coverHeight = bodyHeight + coverToolbarHeight
        val bottomOverhang = if (home && !materialDay) width * (20f / 682f) else 0.dp
        val photoHeight =
            when {
                materialDay -> coverHeight
                home -> coverHeight * 0.95f
                else -> bodyHeight + 20.dp
            }
        val photoTop = coverHeight - photoHeight + bottomOverhang
        val bleed = if (statusHeight > 0.dp) statusHeight + photoTop else 0.dp
        val origin = statusHeight + photoTop - bleed - (if (toolbar) 0.dp else toolbarHeight)
        val widthFraction =
            when {
                !home -> 0.62f
                design == VisualDesign.OTTER_TIDE -> 0.76f
                design == VisualDesign.BIRCH_BAY -> 0.65f
                else -> 0.69f
            }
        val opacity =
            when (mode) {
                LbResolvedTheme.Light -> 1f
                LbResolvedTheme.Dark -> 0.65f
                LbResolvedTheme.Night -> if (scene == DesignArt.Night) 0.72f else 0.45f
            }
        Canvas(
            Modifier
                .fillMaxWidth(widthFraction)
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .offset(y = origin)
                .height(photoHeight + bleed)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache {
                    val edge = listOf(Color.Transparent, Color.Black)
                    val sideStop =
                        when {
                            materialDay -> 0.40f
                            home -> 0.27f
                            else -> 0.16f
                        }
                    val side = Brush.horizontalGradient(edge, endX = size.width * sideStop)
                    val top =
                        if (materialDay || bleed > 0.dp) {
                            null
                        } else {
                            Brush.verticalGradient(edge, endY = size.height * if (home) 0.20f else 0.12f)
                        }
                    onDrawWithContent {
                        drawContent()
                        drawRect(side, blendMode = BlendMode.DstIn)
                        if (top != null) drawRect(top, blendMode = BlendMode.DstIn)
                    }
                },
        ) {
            val bleedPx = bleed.roundToPx()
            val photoSize = IntSize(size.width.roundToInt(), size.height.roundToInt() - bleedPx)
            if (photoSize.width <= 0 || photoSize.height <= 0) return@Canvas
            val cropScale = maxOf(photoSize.width.toFloat() / bitmap.width, photoSize.height.toFloat() / bitmap.height)
            val crop =
                IntSize(
                    (photoSize.width / cropScale).roundToInt().coerceIn(1, bitmap.width),
                    (photoSize.height / cropScale).roundToInt().coerceIn(1, bitmap.height),
                )
            val alignment = if (materialDay) BiasAlignment(0f, -0.06f) else Alignment.CenterEnd
            val source = alignment.align(crop, IntSize(bitmap.width, bitmap.height), layoutDirection)
            if (bleedPx > 0) {
                // The top 17% of the Otter Tide photograph contains only water. Reflect its ripples at
                // the crop edge so the clock sits over real water without moving the family below it.
                val tideWater = scene == DesignArt.Family && design == VisualDesign.OTTER_TIDE
                val reflect = tideWater || source.y == 0
                val edgeDepth =
                    if (tideWater) {
                        (bitmap.height * 0.17f).roundToInt() - source.y
                    } else {
                        (crop.height * 0.05f).roundToInt()
                    }
                val bandHeight =
                    if (reflect) {
                        (bleedPx / cropScale).roundToInt().coerceIn(1, edgeDepth.coerceIn(1, crop.height))
                    } else {
                        source.y
                    }
                scale(1f, if (reflect) -1f else 1f, pivot = Offset(0f, bleedPx / 2f)) {
                    drawImage(
                        bitmap,
                        srcOffset = IntOffset(source.x, if (reflect) source.y else 0),
                        srcSize = IntSize(crop.width, bandHeight),
                        dstSize = IntSize(photoSize.width, bleedPx),
                        alpha = opacity,
                        filterQuality = FilterQuality.High,
                    )
                }
            }
            drawImage(
                bitmap,
                srcOffset = source,
                srcSize = crop,
                dstOffset = IntOffset(0, bleedPx),
                dstSize = photoSize,
                alpha = opacity,
                filterQuality = FilterQuality.High,
            )
        }
    }
}

@Composable
internal fun studioCoverColor(): Color {
    if (LittleBloomTheme.resolvedTheme != LbResolvedTheme.Light) return MaterialTheme.colorScheme.primaryContainer
    return when (LocalVisualDesign.current) {
        VisualDesign.OTTER_TIDE -> Color(0xFFC3ACDF)
        VisualDesign.FELT_COVE -> Color(0xFFECC3C1)
        VisualDesign.BIRCH_BAY -> Color(0xFFFFD1A5)
        VisualDesign.PEARL_POOL -> Color(0xFFDCE8E2)
    }
}
