package io.github.smellouk.littlebloom

import androidx.compose.ui.Modifier

/** Exposes Compose test tags as Android resource ids so Maestro/UiAutomator can find them (no-op on iOS). */
internal expect fun Modifier.testTagsAsResourceIds(): Modifier
