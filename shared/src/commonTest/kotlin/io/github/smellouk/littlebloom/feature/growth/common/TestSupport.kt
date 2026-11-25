package io.github.smellouk.littlebloom.feature.growth.common

import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.feature.backup.RestoreUndo
import io.github.smellouk.littlebloom.feature.symptoms.media.AudioPlayer
import io.github.smellouk.littlebloom.feature.symptoms.media.AudioRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Instant

/** Runs `viewModelScope` on a test dispatcher; pass [dispatcher] to `runTest`. */
abstract class ViewModelTest {
    val dispatcher: TestDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }
}

class FakeTempFiles : TempFiles {
    private var counter = 0
    val created = mutableListOf<String>()
    val deleted = mutableListOf<String>()

    override fun newTempPath(extension: String): String = "cache/import/${counter++}.$extension".also { created += it }

    override fun delete(path: String) {
        deleted += path
    }
}

class FakeAudioRecorder(
    var failOnStart: Boolean = false,
    var stopResult: Boolean = true,
) : AudioRecorder {
    var recordingTo: String? = null
        private set
    var cancelled = 0
        private set

    override fun start(outputPath: String) {
        if (failOnStart) error("mic busy")
        recordingTo = outputPath
    }

    override fun stop(): Boolean {
        recordingTo = null
        return stopResult
    }

    override fun cancel() {
        recordingTo = null
        cancelled++
    }
}

class FakeAudioPlayer : AudioPlayer {
    private val _playing = MutableStateFlow<String?>(null)
    override val playing: StateFlow<String?> = _playing

    override fun play(path: String) {
        _playing.value = path
    }

    override fun stop() {
        _playing.value = null
    }
}

class FakeRestoreUndo(
    var snapshotAt: Instant? = null,
    var result: RestoreResult = RestoreResult.Success,
) : RestoreUndo {
    var undoCount = 0
        private set

    override suspend fun lastSnapshotAt(): Instant? = snapshotAt

    override suspend fun undoLastRestore(): RestoreResult {
        undoCount++
        if (result == RestoreResult.Success) snapshotAt = null
        return result
    }
}
