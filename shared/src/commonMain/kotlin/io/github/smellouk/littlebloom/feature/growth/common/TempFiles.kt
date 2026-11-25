package io.github.smellouk.littlebloom.feature.growth.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/*
 * Small pieces shared by the team-C features (symptoms, growth, sleep, backup).
 */

/**
 * App-private scratch files (camera output, recordings, picked media, a picked backup) that live
 * only until they are encrypted or consumed. Implemented in DI on top of the app cache directory.
 */
interface TempFiles {
    /** A new, not yet existing path inside the app-private scratch directory. */
    fun newTempPath(extension: String): String

    /** Deletes [path] if it lies inside the app cache; other paths are ignored. */
    fun delete(path: String)
}

/** Emits immediately and then every [periodMillis]; runs on the collector's (test) dispatcher. */
internal fun ticker(periodMillis: Long): Flow<Unit> =
    flow {
        while (true) {
            emit(Unit)
            delay(periodMillis)
        }
    }

/** Undo window of delete snackbars (DESIGN_SYSTEM.md §8.12). */
internal const val UNDO_WINDOW_MILLIS: Long = 10_000
