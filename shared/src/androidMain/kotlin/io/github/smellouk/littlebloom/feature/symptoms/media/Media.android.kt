package io.github.smellouk.littlebloom.feature.symptoms.media

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

actual fun symptomsMediaModule(): Module =
    module {
        factory<AudioRecorder> { AndroidAudioRecorder(androidContext()) }
        factory<AudioPlayer> { AndroidAudioPlayer() }
    }

internal class AndroidAudioRecorder(
    private val context: Context,
) : AudioRecorder {
    private var recorder: MediaRecorder? = null

    override fun start(outputPath: String) {
        release()
        val r =
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.S
            ) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(SAMPLE_RATE)
            r.setAudioEncodingBitRate(BIT_RATE)
            r.setOutputFile(outputPath)
            r.prepare()
            r.start()
            recorder = r
        } catch (e: Exception) {
            r.release()
            throw e
        }
    }

    override fun stop(): Boolean {
        val r = recorder ?: return false
        recorder = null
        return try {
            r.stop()
            true
        } catch (
            @Suppress("TooGenericExceptionCaught") e: RuntimeException,
        ) {
            // stop() right after start() throws: nothing was recorded.
            Logger.w { "Recorder stop failed: ${e::class.simpleName}" }
            false
        } finally {
            r.release()
        }
    }

    override fun cancel() {
        stop()
    }

    private fun release() {
        recorder?.release()
        recorder = null
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val BIT_RATE = 96_000
    }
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

@Composable
actual fun rememberMicPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { callback(it) }
    return remember(context, launcher) {
        {
            val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            if (granted) callback(true) else launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

@Composable
actual fun rememberOpenAppSettings(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        {
            val intent =
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }
}
