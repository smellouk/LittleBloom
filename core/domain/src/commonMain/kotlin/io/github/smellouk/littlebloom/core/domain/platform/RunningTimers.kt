package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Sleep

/** The clock of a running feed for notifications, Live Activities and widgets. */
public fun Feeding.runningTimer(): RunningFeedingTimer {
    val accumulated = leftDuration + rightDuration
    return RunningFeedingTimer(
        sessionId = id,
        babyId = babyId,
        side = activeSide,
        startedAt = startedAt,
        timerStart = activeSideStartedAt?.minus(accumulated) ?: startedAt,
        pausedDuration = accumulated.takeIf { isPaused },
    )
}

/** The clock of a running sleep for notifications, Live Activities and widgets. */
public fun Sleep.runningTimer(): RunningFeedingTimer {
    val anchor = pauseChanges.lastOrNull() ?: startedAt
    val elapsed = duration(anchor)
    return RunningFeedingTimer(
        sessionId = id,
        babyId = babyId,
        side = null,
        startedAt = startedAt,
        timerStart = anchor - elapsed,
        pausedDuration = elapsed.takeIf { isPaused },
        sleeping = true,
    )
}
