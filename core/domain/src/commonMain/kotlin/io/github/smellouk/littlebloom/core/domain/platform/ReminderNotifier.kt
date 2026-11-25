package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.BreastSide
import kotlin.time.Instant

/**
 * Feeding notifications. On Android the reminder alert is posted by the alarm receiver itself;
 * the app uses this for the ongoing "feeding in progress" notification and to clear an alert that
 * was handled inside the app.
 */
public interface ReminderNotifier {
    /**
     * Posts the feeding reminder alert. With [suggestedSide] null the alert offers "Start left" and
     * "Start right" instead of a single "Start feeding · side" action (never invent a side).
     */
    public fun showReminder(suggestedSide: BreastSide?)

    public fun cancelReminder()

    /** Silent ongoing notification with a chronometer counting from [startedAt]. */
    public fun showRunningFeeding(startedAt: Instant, side: BreastSide?)

    public fun hideRunningFeeding()
}
