package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Tells the app root when dark artwork sits behind the status bar in the light theme, so the clock
 * and system icons can turn light. Counts, because two screens overlap during a transition.
 */
@Stable
public class DarkCovers {
    private var count by mutableIntStateOf(0)

    public val visible: Boolean get() = count > 0

    internal fun add() {
        count++
    }

    internal fun remove() {
        count--
    }
}

public val LocalDarkCovers: ProvidableCompositionLocal<DarkCovers?> = staticCompositionLocalOf { null }

@Composable
internal fun ReportDarkCover() {
    val covers = LocalDarkCovers.current ?: return
    DisposableEffect(covers) {
        covers.add()
        onDispose { covers.remove() }
    }
}
