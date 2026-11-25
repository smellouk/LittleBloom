package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.runtime.Composable

/**
 * Closes the app ("Not now — close app" on re-acceptance), or `null` where apps can't close
 * themselves (iOS).
 */
@Composable
expect fun rememberCloseApp(): (() -> Unit)?
