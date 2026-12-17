package io.github.smellouk.littlebloom.feature.symptoms.media

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.module.Module

/** Plays one decrypted audio file at a time. */
interface AudioPlayer {
    /** Path currently playing, or null. */
    val playing: StateFlow<String?>

    fun play(path: String)

    fun stop()
}

/** Platform binding for [AudioPlayer]. */
expect fun symptomsMediaModule(): Module

/** Opens a decrypted media file in the system viewer with a temporary read grant (or shares it). */
fun interface MediaOpener {
    fun open(
        path: String,
        mimeType: String,
    )
}

@Composable
expect fun rememberMediaOpener(): MediaOpener
