package io.github.smellouk.littlebloom.feature.growth.common

import io.github.smellouk.littlebloom.core.domain.time.atTimeIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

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

/**
 * The instant to save for a date + time form field. Forms show minutes only, so [original] is kept
 * unless the user changed the date or the hour/minute; otherwise the entered time is used. Keeps
 * e.g. a note edit from silently truncating recorded timestamps.
 */
internal fun keptOrEntered(
    original: Instant?,
    date: LocalDate,
    time: LocalTime,
    zone: TimeZone,
): Instant {
    val local = original?.toLocalDateTime(zone)
    val unchanged = local != null && local.date == date && local.hour == time.hour && local.minute == time.minute
    return if (unchanged) original else date.atTimeIn(time, zone)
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
