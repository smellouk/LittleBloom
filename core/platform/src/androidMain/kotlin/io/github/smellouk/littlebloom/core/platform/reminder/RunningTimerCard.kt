package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.PendingIntent
import android.widget.RemoteViews
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer

/**
 * Draws the running timer's notification in the style of the Home Screen widget. Implemented in
 * androidApp, which owns the widget and its artwork. Without it the standard notification is shown.
 */
public interface RunningTimerCard {
    /** [control] gives the intent for `left`, `right`, `pause`, `resume` and `stop`. */
    public fun draw(
        timer: RunningFeedingTimer,
        babyName: String?,
        control: (String) -> PendingIntent,
    ): Views

    public class Views(
        public val closed: RemoteViews,
        public val opened: RemoteViews,
    )
}
