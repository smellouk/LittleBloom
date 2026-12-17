package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Feeding notifications. On Android the reminder alert is posted by the alarm receiver itself;
 * the app uses this for the ongoing "feeding in progress" notification and to clear an alert that
 * was handled inside the app. Every notification belongs to one baby (at most one of each kind
 * per baby).
 */
public interface ReminderNotifier {
    /**
     * Posts the feeding reminder alert of `babyId`, naming [babyName]. With [suggestedSide] null
     * the alert offers "Start left" and "Start right" instead of a single "Start feeding · side"
     * action (never invent a side).
     */
    public fun showReminder(babyId: RecordId, babyName: String, suggestedSide: BreastSide?)

    /** Reapply the current privacy choice to already posted notifications, without sound. */
    public fun refreshLockScreenPrivacy(): Unit = Unit

    public fun cancelReminder(babyId: RecordId)

    /** A silent notification that follows the session across side changes, pauses and resumes. */
    public fun showRunningFeeding(timer: RunningFeedingTimer, babyName: String?)

    public fun hideRunningSleep(babyId: RecordId): Unit = Unit

    public fun hideRunningFeeding(babyId: RecordId)
}

/** The system clock counts from [timerStart] while recording and shows [pausedDuration] while paused. */
public data class RunningFeedingTimer(
    val sessionId: RecordId,
    val babyId: RecordId,
    val side: BreastSide?,
    val startedAt: Instant,
    val timerStart: Instant,
    val pausedDuration: Duration?,
    val sleeping: Boolean = false,
)
