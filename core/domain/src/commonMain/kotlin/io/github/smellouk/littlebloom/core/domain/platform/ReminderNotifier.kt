package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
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

    /**
     * Silent ongoing notification with a chronometer counting from [startedAt]. [babyName] is null
     * when there is only one baby (the text then stays as before).
     */
    public fun showRunningFeeding(babyId: RecordId, babyName: String?, startedAt: Instant, side: BreastSide?)

    public fun hideRunningFeeding(babyId: RecordId)
}
