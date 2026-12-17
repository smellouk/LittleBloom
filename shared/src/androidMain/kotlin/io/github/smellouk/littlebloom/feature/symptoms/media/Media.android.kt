package io.github.smellouk.littlebloom.feature.symptoms.media

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

actual fun symptomsMediaModule(): Module =
    module {
        factory<AudioPlayer> { AndroidAudioPlayer() }
    }

internal class AndroidAudioPlayer : AudioPlayer {
    private val _playing = MutableStateFlow<String?>(null)
    override val playing: StateFlow<String?> = _playing.asStateFlow()
    private var player: MediaPlayer? = null

    override fun play(path: String) {
        stop()
        val p = MediaPlayer()
        try {
            p.setDataSource(path)
            p.setOnCompletionListener { stop() }
            p.prepare()
            p.start()
            player = p
            _playing.value = path
        } catch (e: Exception) {
            p.release()
            Logger.w { "Playback failed: ${e::class.simpleName}" }
        }
    }

    override fun stop() {
        player?.let {
            runCatching { it.stop() }
            it.release()
        }
        player = null
        _playing.value = null
    }
}

@Composable
actual fun rememberMediaOpener(): MediaOpener {
    val context = LocalContext.current
    return remember(context) {
        MediaOpener { path, mimeType ->
            // FileKit's FileProvider (authority "<applicationId>.FileKitFileProvider") already covers
            // the cache directory; the grant is temporary and limited to the receiving app.
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.FileKitFileProvider", File(path))
            val view =
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, mimeType)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(view)
            } catch (_: ActivityNotFoundException) {
                Logger.w { "No viewer for media" }
            }
        }
    }
}
