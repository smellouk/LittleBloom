package io.github.smellouk.littlebloom.feature.growth.common

import androidx.compose.ui.Modifier

/** Exposes `testTag`s as Android resource ids so Maestro can find them (no-op on iOS). */
internal expect fun Modifier.exposeTestTags(): Modifier
