package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing

/**
 * Two equal-width children side by side with an 8 dp gap, or stacked vertically when any of
 * [texts] (each measured in its own style) would need more than [maxLines] lines at half width (DESIGN_SYSTEM.md §8.3, §8.6).
 *
 * @param chrome horizontal space inside each child that isn't available to the label (padding,
 *   glyphs).
 */
@Composable
internal fun LbAdaptivePair(
    texts: List<Pair<String, TextStyle>>,
    chrome: Dp,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = LbSpacing.s2
        val labelWidthPx = with(density) { ((maxWidth - gap) / 2 - chrome).roundToPx() }.coerceAtLeast(1)
        val stack =
            texts.any { (label, labelStyle) ->
                val tooManyLines =
                    measurer.measure(label, labelStyle, constraints = Constraints(maxWidth = labelWidthPx)).lineCount >
                        maxLines
                // A word wider than the slot would be broken mid-word ("Vorschla/g"): stack instead.
                tooManyLines ||
                    label.split(' ').any { word -> measurer.measure(word, labelStyle).size.width > labelWidthPx }
            }
        if (stack) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                first(Modifier.weight(1f).fillMaxHeight())
                second(Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}
