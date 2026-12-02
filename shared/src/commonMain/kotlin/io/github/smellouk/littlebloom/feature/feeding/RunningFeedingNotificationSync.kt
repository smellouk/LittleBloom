package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
    private val settings: SettingsRepository,
) {
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job =
            scope.launch {
                var shown = emptyMap<RecordId, Session>()
                observeSessions()
                    .map { sessions -> sessions.associateBy { it.timer.babyId } }
                    .distinctUntilChanged()
                    .collect { wanted ->
                        (shown.keys - wanted.keys).forEach { notifier.hideRunningFeeding(it) }
                        wanted.forEach { (babyId, item) ->
                            if (shown[babyId] != item) {
                                notifier.showRunningFeeding(item.timer, item.babyName)
                            }
                        }
                        shown = wanted
                    }
            }
    }

    suspend fun openTimer(sessionId: String) {
        val feeding =
            feedingSession.observeRunningAllBabies().first().firstOrNull { it.id.value == sessionId } ?: return
        activeBaby.select(feeding.babyId)
        PendingAppIntent.requestFeedingTimer()
    }

    internal data class Session(val timer: RunningFeedingTimer, val babyName: String?, val theme: BabyTheme)

    internal fun observeSessions(forLockScreen: Boolean = false): Flow<List<Session>> =
        combine(feedingSession.observeRunningAllBabies(), activeBaby.observeBabies(), settings.observeSettings()) {
            running,
            babies,
            settings,
            ->
            running.map { feeding ->
                val name =
                    babies
                        .firstOrNull { it.id == feeding.babyId }
                        ?.name
                        ?.takeIf { babies.size > 1 && (!forLockScreen || settings.showBabyNameOnLockScreen) }
                val accumulated = feeding.leftDuration + feeding.rightDuration
                val timer =
                    RunningFeedingTimer(
                        sessionId = feeding.id,
                        babyId = feeding.babyId,
                        side = feeding.activeSide,
                        startedAt = feeding.startedAt,
                        timerStart = feeding.activeSideStartedAt?.minus(accumulated) ?: feeding.startedAt,
                        pausedDuration = accumulated.takeIf { feeding.isPaused },
                    )
                Session(timer, name, settings.themeFor(feeding.babyId))
            }
        }
}
