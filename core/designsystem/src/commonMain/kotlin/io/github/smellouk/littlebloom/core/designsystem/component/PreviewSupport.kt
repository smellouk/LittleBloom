package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode

/** Renders [content] in Light, Dark and Night, stacked, for `@Preview`s. */
@Composable
internal fun LbPreviewThemes(content: @Composable () -> Unit) {
    Column {
        listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.NIGHT).forEach { mode ->
            LittleBloomTheme(themeMode = mode, reducedMotion = true) {
                Box(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) { content() }
            }
        }
    }
}
