package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbElevation
import io.github.smellouk.littlebloom.core.designsystem.theme.LbMotion
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/** One item of the [LbWhatsNewCard]. */
@Immutable
public data class LbWhatsNewItem(
    val icon: ImageVector,
    val title: String,
    val body: String,
)

/**
 * Non-modal, dismissible What's new card on Home (DESIGN_SYSTEM.md §8.18): up to 4 items (icon +
 * `titleMedium` + one `bodyMedium` sentence), "All updates →", close ✕ (48 dp) and "Got it".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun LbWhatsNewCard(
    title: String,
    items: List<LbWhatsNewItem>,
    allUpdatesLabel: String,
    onAllUpdates: () -> Unit,
    gotItLabel: String,
    onGotIt: () -> Unit,
    closeContentDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(start = LbSpacing.s4, end = LbSpacing.s1, top = LbSpacing.s1, bottom = LbSpacing.s3)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = onClose, modifier = Modifier.size(LbSizes.minTouchTarget)) {
                    Icon(LbIcons.Close, contentDescription = closeContentDescription)
                }
            }
            Column(Modifier.padding(end = LbSpacing.s3), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                items.take(MAX_WHATS_NEW_ITEMS).forEach { item ->
                    Row(
                        Modifier.semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                    ) {
                        LbIconBubble(
                            item.icon,
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.primary,
                            size = 32.dp,
                        )
                        Column {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                item.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(end = LbSpacing.s3),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LbTextButton(allUpdatesLabel, onClick = onAllUpdates)
                LbTextButton(gotItLabel, onClick = onGotIt)
            }
        }
    }
}

private const val MAX_WHATS_NEW_ITEMS = 4

/**
 * Extended FAB with an always-visible label (Symptoms, Growth, Feeding history; never Home or
 * Feeding). Collapse to icon-only on scroll only when reduced motion is off — [expanded] is
 * forced to true otherwise. 3 dp shadow, none in Night.
 */
@Composable
public fun LbExtendedFab(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
) {
    val shadow = if (LittleBloomTheme.colors.isNight) LbElevation.level0 else LbElevation.fabShadow
    ExtendedFloatingActionButton(
        text = { Text(label, style = MaterialTheme.typography.labelLarge) },
        icon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        modifier = modifier.widthIn(max = 320.dp).semantics { contentDescription = label },
        expanded = expanded || LittleBloomTheme.reducedMotion,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        elevation = FloatingActionButtonDefaults.elevation(shadow, shadow, shadow, shadow),
    )
}

/** A point of an [LbLineChart] in data units. */
@Immutable
public data class LbChartPoint(val x: Float, val y: Float)

/**
 * Minimal line chart (DESIGN_SYSTEM.md §8.19): 2 dp line in the `growth` accent, 6 dp points,
 * grid lines `outlineVariant`, optional dashed 1 dp `outline` reference lines. No shaded zones,
 * no colour-coded "normal". Hidden from screen readers: pair it with a "Show as table" toggle.
 *
 * @param gridLines number of horizontal grid lines.
 * @param references optional reference curves (e.g. WHO, labelled in text by the caller).
 */
@Composable
public fun LbLineChart(
    points: List<LbChartPoint>,
    modifier: Modifier = Modifier,
    references: List<List<LbChartPoint>> = emptyList(),
    gridLines: Int = 4,
    height: Dp = 200.dp,
) {
    val line = LittleBloomTheme.colors.growth.accent
    val grid = MaterialTheme.colorScheme.outlineVariant
    val reference = MaterialTheme.colorScheme.outline
    val all = points + references.flatten()
    // Draws the line once, when the chart first appears. At night nothing starts moving by itself.
    val still = LittleBloomTheme.reducedMotion || LittleBloomTheme.resolvedTheme == LbResolvedTheme.Night
    var drawn by rememberSaveable { mutableStateOf(still) }
    val progress by animateFloatAsState(
        if (drawn) 1f else 0f,
        if (still) snap() else tween(LbMotion.LONG_MILLIS, easing = LbMotion.emphasized),
        label = "chart",
    )
    LaunchedEffect(Unit) { drawn = true }
    Canvas(modifier.fillMaxWidth().height(height).clearAndSetSemantics {}) {
        if (all.isEmpty()) return@Canvas
        val minX = all.minOf { it.x }
        val maxX = all.maxOf { it.x }
        val minY = all.minOf { it.y }
        val maxY = all.maxOf { it.y }
        val pad = 6.dp.toPx()

        fun map(p: LbChartPoint) =
            Offset(
                pad + (p.x - minX) / (maxX - minX).coerceAtLeast(1e-6f) * (size.width - 2 * pad),
                size.height - pad - (p.y - minY) / (maxY - minY).coerceAtLeast(1e-6f) * (size.height - 2 * pad),
            )
        for (i in 0..gridLines) {
            val y = pad + i * (size.height - 2 * pad) / gridLines
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        references.forEach { ref ->
            drawPath(
                ref.toPath(::map),
                reference,
                style =
                    Stroke(
                        1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                    ),
            )
        }
        clipRect(right = size.width * progress) {
            drawPath(
                points.toPath(::map),
                line,
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            points.forEach { drawCircle(line, radius = 3.dp.toPx(), center = map(it)) }
        }
    }
}

private fun List<LbChartPoint>.toPath(map: (LbChartPoint) -> Offset): Path =
    Path().apply {
        forEachIndexed { i, p ->
            val o = map(p)
            if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
        }
    }

@Preview
@Composable
private fun ExtrasPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            LbWhatsNewCard(
                "What's new",
                listOf(LbWhatsNewItem(LbIcons.NightMode, "Night theme", "Warm, dim colours for night feeds.")),
                "All updates",
                {},
                "Got it",
                {},
                "Close",
                {},
            )
            LbExtendedFab("Add observation", LbIcons.Symptom, onClick = {})
            LbLineChart(listOf(LbChartPoint(0f, 3.4f), LbChartPoint(1f, 3.9f), LbChartPoint(2f, 4.2f)))
        }
    }
}
