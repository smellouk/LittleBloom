package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Instant

/**
 * Keeps the ongoing "feeding in progress" notification in sync with the running session, wherever
 * it was started or stopped (Home, Feeding tab, reminder alert, undo). Started lazily by the
 * feeding view models; runs in the app scope, so it keeps working after a screen is left.
 */
class RunningFeedingNotificationSync(
    private val feedingSession: FeedingSessionUseCases,
    private val notifier: ReminderNotifier,
    private val scope: CoroutineScope,
) {
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job =
            scope.launch {
                feedingSession
                    .observeRunning()
                    .map { it?.toShown() }
                    .distinctUntilChanged()
                    .collect { shown ->
                        if (shown == null) {
                            notifier.hideRunningFeeding()
                        } else {
                            notifier.showRunningFeeding(shown.startedAt, shown.side)
                        }
                    }
            }
    }

    private data class Shown(
        val startedAt: Instant,
        val side: BreastSide?,
    )

    private fun Feeding.toShown() = Shown(startedAt, activeSide)
}
