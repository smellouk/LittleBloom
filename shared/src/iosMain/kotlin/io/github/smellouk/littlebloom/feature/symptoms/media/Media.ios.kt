package io.github.smellouk.littlebloom.feature.symptoms.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberShareFileLauncher
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.AVFAudio.AVAudioRecorder
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.AVFAudio.setActive
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual fun symptomsMediaModule(): Module =
    module {
        factory<AudioRecorder> { IosAudioRecorder() }
        factory<AudioPlayer> { IosAudioPlayer() }
    }

@OptIn(ExperimentalForeignApi::class)
internal class IosAudioRecorder : AudioRecorder {
    private var recorder: AVAudioRecorder? = null

    override fun start(outputPath: String) {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayAndRecord, error = null)
        session.setActive(true, error = null)
        val settings: Map<Any?, Any?> =
            mapOf(
                AVFormatIDKey to NSNumber(unsignedInt = kAudioFormatMPEG4AAC),
                AVSampleRateKey to NSNumber(double = SAMPLE_RATE),
                AVNumberOfChannelsKey to NSNumber(int = 1),
            )
        val r = AVAudioRecorder(uRL = NSURL.fileURLWithPath(outputPath), settings = settings, error = null)
        check(r.record()) { "Recorder did not start" }
        recorder = r
    }

    override fun stop(): Boolean {
        val r = recorder ?: return false
        recorder = null
        val duration = r.currentTime
        r.stop()
        return duration > 0.0
    }

    override fun cancel() {
        stop()
    }

    private companion object {
        const val SAMPLE_RATE = 44_100.0
    }
}

@OptIn(ExperimentalForeignApi::class)
internal class IosAudioPlayer : AudioPlayer {
    private val _playing = MutableStateFlow<String?>(null)
    override val playing: StateFlow<String?> = _playing.asStateFlow()
    private var player: AVAudioPlayer? = null

    private val delegate =
        object : NSObject(), AVAudioPlayerDelegateProtocol {
            override fun audioPlayerDidFinishPlaying(
                player: AVAudioPlayer,
                successfully: Boolean,
            ) {
                stop()
            }
        }

    override fun play(path: String) {
        stop()
        val p = AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path), error = null)
        p.delegate = delegate
        if (p.play()) {
            player = p
            _playing.value = path
        }
    }

    override fun stop() {
        player?.stop()
        player = null
        _playing.value = null
    }
}

@Composable
actual fun rememberMediaOpener(): MediaOpener {
    // iOS: hand the decrypted copy to the share sheet (Save to Files, AirDrop, Photos…).
    val share = rememberShareFileLauncher()
    return remember(share) { MediaOpener { path, _ -> share.launch(PlatformFile(path)) } }
}

@Composable
actual fun rememberMicPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val callback by rememberUpdatedState(onResult)
    return remember {
        {
            val session = AVAudioSession.sharedInstance()
            if (session.recordPermission == AVAudioSessionRecordPermissionGranted) {
                callback(true)
            } else {
                session.requestRecordPermission { granted ->
                    dispatch_async(dispatch_get_main_queue()) { callback(granted) }
                }
            }
        }
    }
}

@Composable
actual fun rememberOpenAppSettings(): () -> Unit =
    remember {
        {
            NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                UIApplication.sharedApplication.openURL(it, options = emptyMap<Any?, Any>(), completionHandler = null)
            }
        }
    }
