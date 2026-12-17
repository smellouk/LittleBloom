package io.github.smellouk.littlebloom.feature.symptoms.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.Foundation.NSURL
import platform.darwin.NSObject

actual fun symptomsMediaModule(): Module =
    module {
        factory<AudioPlayer> { IosAudioPlayer() }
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
        // Play through the speaker even with the ring/silent switch off: the user asked to listen.
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, error = null)
        session.setActive(true, error = null)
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
