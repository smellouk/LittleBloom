package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.bottle_saved
import io.github.smellouk.littlebloom.resources.feeding_saved
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** A running session as the timer UI shows it, derived from stored timestamps at [now]. */
data class RunningFeedingUi(
    val id: String,
    val startedAt: kotlinx.datetime.LocalTime,
    val total: Duration,
    val left: Duration,
    val right: Duration,
    /** The chosen side (also while paused); null until a side is chosen. */
    val side: BreastSide?,
    val paused: Boolean,
    /** Recording sanity check (> 2 h), never a feeding threshold. */
    val longRunning: Boolean,
) {
    /** The side that is counting right now. */
    val countingSide: BreastSide? get() = if (paused) null else side

    companion object {
        private val LongRunning = 2.hours

        fun of(
            feeding: Feeding,
            now: Instant,
            timeZone: TimeZone,
        ): RunningFeedingUi =
            RunningFeedingUi(
                id = feeding.id.value,
                startedAt = feeding.startedAt.toLocalDateTime(timeZone).time,
                total = feeding.recordedDuration(now),
                left = feeding.durationOn(BreastSide.LEFT, now),
                right = feeding.durationOn(BreastSide.RIGHT, now),
                side = feeding.activeSide,
                paused = feeding.isPaused,
                longRunning = now - feeding.startedAt > LongRunning,
            )
    }
}

/** Something the Feeding view model saved in one tap, with Undo. */
sealed interface FeedingEvent : SnackbarMessage {
    override val undoable: Boolean get() = true
}

/** "Bottle saved [Undo]": the last bottle was logged again. Undo removes the new record. */
data class BottleSaved(
    val feeding: Feeding,
) : FeedingEvent {
    override suspend fun text(): String = getString(Res.string.bottle_saved)
}

/** "Feeding saved · 20 min [Undo]". Undo puts the session back to running as it was. */
data class FeedingSaved(
    val stopped: Feeding,
    val beforeStop: Feeding,
) : FeedingEvent {
    override suspend fun text(): String =
        getString(
            Res.string.feeding_saved,
            durationTextSuspend(stopped.recordedDuration(stopped.endedAt ?: stopped.startedAt)),
        )
}

/**
 * Stops and saves [babyId]'s running session (every session is saved). [note] replaces the stored
 * note.
 */
internal suspend fun FeedingSessionUseCases.stopAndSave(
    babyId: RecordId,
    note: String? = null,
): FeedingSaved? {
    val before = observeRunning(babyId).first() ?: return null
    val stopped = stop(babyId) ?: return null
    val wanted = note?.takeIf { it.isNotBlank() }
    val final =
        if (note != null && wanted != stopped.note) {
            (edit(stopped.copy(note = wanted)) as? SaveResult.Saved)?.value ?: stopped
        } else {
            stopped
        }
    return FeedingSaved(final, before)
}

/** Undo of [stopAndSave]: the session continues as if it had never been stopped. */
internal suspend fun FeedingSessionUseCases.undoStop(saved: FeedingSaved) {
    edit(saved.beforeStop.copy(note = saved.stopped.note))
}

/** Switches to the other side, or picks [fallback] when no side was chosen yet. */
internal suspend fun FeedingSessionUseCases.switchOrSelect(
    babyId: RecordId,
    fallback: BreastSide = BreastSide.LEFT,
) {
    val side = observeRunning(babyId).first()?.let { it.activeSide ?: fallback.opposite } ?: return
    selectSide(babyId, side.opposite)
}
