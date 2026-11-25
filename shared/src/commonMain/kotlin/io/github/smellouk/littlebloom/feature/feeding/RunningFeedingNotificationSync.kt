package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Instant

/**
 * Keeps one ongoing "feeding in progress" notification per baby in sync with that baby's running
 * session, wherever it was started or stopped (Home, Feeding tab, reminder alert, undo). With two
 * or more babies the notification names the baby. Started lazily by the feeding view models; runs
 * in the app scope, so it keeps working after a screen is left.
 */
class RunningFeedingNotificationSync(
    private val feedingSession: FeedingSessionUseCases,
    private val activeBaby: ActiveBabyProvider,
    private val notifier: ReminderNotifier,
    private val scope: CoroutineScope,
) {
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job =
            scope.launch {
                var shown = emptyMap<RecordId, Shown>()
                combine(feedingSession.observeRunningAllBabies(), activeBaby.observeBabies()) { running, babies ->
                    val named = babies.size > 1
                    running.associate { feeding ->
                        feeding.babyId to
                            Shown(
                                startedAt = feeding.startedAt,
                                side = feeding.activeSide,
                                babyName = babies.firstOrNull { it.id == feeding.babyId }?.name?.takeIf { named },
                            )
                    }
                }.distinctUntilChanged()
                    .collect { wanted ->
                        (shown.keys - wanted.keys).forEach { notifier.hideRunningFeeding(it) }
                        wanted.forEach { (babyId, item) ->
                            if (shown[babyId] != item) {
                                notifier.showRunningFeeding(babyId, item.babyName, item.startedAt, item.side)
                            }
                        }
                        shown = wanted
                    }
            }
    }

    private data class Shown(
        val startedAt: Instant,
        val side: BreastSide?,
        val babyName: String?,
    )
}
