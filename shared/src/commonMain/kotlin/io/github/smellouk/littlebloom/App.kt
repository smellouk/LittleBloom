package io.github.smellouk.littlebloom

import androidx.compose.runtime.Composable
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.navigation.LittleBloomNavHost

@Composable
fun App() {
    LittleBloomTheme {
        LittleBloomNavHost()
    }
}
