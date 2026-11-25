package io.github.smellouk.littlebloom.feature.growth.common

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.sink
import io.github.vinceglb.filekit.source
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSink
import kotlinx.io.RawSource
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** Thrown when a picked file is bigger than the allowed size. */
internal class FileTooLargeException : IOException("File too large")

/**
 * Streams files between FileKit's [PlatformFile] (picker results, save destinations) and
 * app-private paths in 64 KiB chunks, so large videos and backups never sit in memory.
 */
internal object FileCopy {
    /**
     * Copies [source] into the app-private [targetPath]. On any failure (including
     * [FileTooLargeException] once more than [maxBytes] were read) the partial target is deleted.
     */
    suspend fun importToPath(
        source: PlatformFile,
        targetPath: String,
        dispatcher: CoroutineDispatcher,
        maxBytes: Long = Long.MAX_VALUE,
    ) = withContext(dispatcher) {
        val target = Path(targetPath)
        try {
            source.source().use { input ->
                SystemFileSystem.sink(target).use { output -> pump(input, output, maxBytes) }
            }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            SystemFileSystem.delete(target, mustExist = false)
            throw e
        }
    }

    /** Copies the app-private file at [path] to a user-chosen [destination]. */
    suspend fun exportPath(
        path: String,
        destination: PlatformFile,
        dispatcher: CoroutineDispatcher,
    ) = withContext(dispatcher) {
        SystemFileSystem.source(Path(path)).use { input ->
            destination.sink().use { output -> pump(input, output, Long.MAX_VALUE) }
        }
    }

    private fun pump(
        input: RawSource,
        output: RawSink,
        maxBytes: Long,
    ) {
        val buffer = Buffer()
        var total = 0L
        while (true) {
            val read = input.readAtMostTo(buffer, CHUNK)
            if (read == -1L) break
            total += read
            if (total > maxBytes) throw FileTooLargeException()
            output.write(buffer, read)
        }
        output.flush()
    }

    private const val CHUNK = 64L * 1024
}
