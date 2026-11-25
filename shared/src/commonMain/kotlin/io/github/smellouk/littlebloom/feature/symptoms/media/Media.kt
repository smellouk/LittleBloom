package io.github.smellouk.littlebloom.feature.symptoms.media

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.module.Module

/** Records microphone audio (AAC in an MPEG-4 container) into an app-private file. */
interface AudioRecorder {
    /** Starts recording into [outputPath]; throws if the recorder can't start. */
    fun start(outputPath: String)

    /** Stops and finalises the file. Returns false if nothing usable was recorded. */
    fun stop(): Boolean

    /** Stops without keeping the file (the caller deletes it). */
    fun cancel()
}

/** Plays one decrypted audio file at a time. */
interface AudioPlayer {
    /** Path currently playing, or null. */
    val playing: StateFlow<String?>

    fun play(path: String)

    fun stop()
}

/** MIME type of recordings made by [AudioRecorder]. */
const val RECORDING_MIME: String = "audio/mp4"

/** File extension of recordings made by [AudioRecorder]. */
const val RECORDING_EXTENSION: String = "m4a"

/** Platform bindings for [AudioRecorder] and [AudioPlayer]. */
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

/**
 * Asks for the microphone permission in context. [onResult] gets `true` when recording may start.
 * Returns the function that starts the request.
 */
@Composable
expect fun rememberMicPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit

/** Opens the app's system settings page (e.g. after the microphone permission was denied). */
@Composable
expect fun rememberOpenAppSettings(): () -> Unit
