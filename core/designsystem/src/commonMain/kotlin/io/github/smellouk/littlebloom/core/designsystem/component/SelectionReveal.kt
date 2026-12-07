package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

public sealed interface RevealTarget {
    public data class Baby(val id: String) : RevealTarget

    public data class Mode(val mode: ThemeMode) : RevealTarget

    public data class Design(val design: VisualDesign) : RevealTarget
}

private typealias SwitchRequest = (RevealTarget, Offset, () -> Unit) -> Unit

// A chooser dialog and the underlying page share the same reveal radius in screen coordinates.
private val LocalRevealRoot = compositionLocalOf<(() -> LayoutCoordinates?)?> { null }

private val LocalSwitchRequest = compositionLocalOf<SwitchRequest?> { null }

public class SelectionRevealSource internal constructor(
    public val modifier: Modifier,
    public val switchTo: (RevealTarget, () -> Unit) -> Unit,
)

@Composable
public fun rememberRevealSource(): SelectionRevealSource {
    val request = LocalSwitchRequest.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    return SelectionRevealSource(Modifier.onGloballyPositioned { coordinates = it }) { id, action ->
        val layout = coordinates
        if (request != null && layout != null && layout.isAttached) {
            val center = Offset(layout.size.width / 2f, layout.size.height / 2f)
            request(id, layout.localToScreen(center), action)
        } else {
            action()
        }
    }
}

private data class RevealFrame(
    val target: RevealTarget,
    val origin: Offset,
    val image: ImageBitmap,
    val radius: Float,
)

@Composable
public fun SelectionReveal(
    selected: Set<RevealTarget>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val parentRequest = LocalSwitchRequest.current
    val parentRoot = LocalRevealRoot.current
    val enabled = !LittleBloomTheme.reducedMotion
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var frame by remember { mutableStateOf<RevealFrame?>(null) }
    var capture by remember { mutableStateOf<Job?>(null) }
    val progress = remember { Animatable(0f) }
    val ready = frame?.target in selected
    LaunchedEffect(frame, ready, enabled) {
        if (frame == null) return@LaunchedEffect
        if (enabled && ready) {
            progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        } else if (enabled) {
            // Release the outgoing frame if selection fails or the target disappears.
            delay(1000)
        }
        frame = null
    }
    val request: SwitchRequest = { target, screenPoint, action ->
        val layout = root
        capture?.cancel()
        frame = null
        if (target in selected || layout == null || !layout.isAttached) {
            action()
        } else {
            val origin = layout.screenToLocal(screenPoint)
            capture =
                scope.launch {
                    try {
                        progress.snapTo(0f)
                        if (layer.size != IntSize.Zero && origin.x.isFinite() && origin.y.isFinite()) {
                            val bounds = parentRoot?.invoke()?.takeIf { it.isAttached } ?: layout
                            val point = bounds.screenToLocal(screenPoint)
                            val radius =
                                hypot(
                                    max(point.x, bounds.size.width - point.x),
                                    max(point.y, bounds.size.height - point.y),
                                )
                            frame = RevealFrame(target, origin, layer.toImageBitmap(), radius)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: IllegalStateException) {
                        // A detached rendering surface cannot supply a frame.
                    }
                    if (parentRequest != null) parentRequest(target, screenPoint, action) else action()
                }
        }
    }
    CompositionLocalProvider(
        LocalSwitchRequest provides if (enabled) request else null,
        LocalRevealRoot provides (parentRoot ?: { root }),
    ) {
        Box(
            modifier.onGloballyPositioned { root = it }.drawWithContent {
                if (!enabled) {
                    drawContent()
                    return@drawWithContent
                }
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
                frame?.let { old ->
                    val center = old.origin
                    val radius = progress.value * old.radius
                    val hole = Path().apply { addOval(Rect(center, radius)) }
                    clipPath(hole, ClipOp.Difference) { drawImage(old.image) }
                }
            },
        ) { content() }
    }
}
