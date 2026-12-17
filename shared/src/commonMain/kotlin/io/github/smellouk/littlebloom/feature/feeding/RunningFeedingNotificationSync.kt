package io.github.smellouk.littlebloom.feature.feeding

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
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
    private val sleeps: SleepSessionUseCases,
) {
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job =
            scope.launch {
                var shown = emptyMap<Pair<RecordId, Boolean>, Session>()
                observeSessions()
                    .map { sessions -> sessions.associateBy { it.timer.babyId to it.timer.sleeping } }
                    .distinctUntilChanged()
                    .collect { wanted ->
                        (shown.keys - wanted.keys).forEach { (id, sleeping) ->
                            if (sleeping) notifier.hideRunningSleep(id) else notifier.hideRunningFeeding(id)
                        }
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
        val sleep = sleeps.observeRunningAllBabies().first().firstOrNull { it.id.value == sessionId }
        if (sleep != null) {
            activeBaby.select(sleep.babyId)
            PendingAppIntent.requestSleepTimer()
            return
        }
        val feeding =
            feedingSession.observeRunningAllBabies().first().firstOrNull { it.id.value == sessionId } ?: return
        activeBaby.select(feeding.babyId)
        PendingAppIntent.requestFeedingTimer()
    }

    internal data class Session(val timer: RunningFeedingTimer, val babyName: String?, val theme: BabyTheme)

    internal fun observeSessions(forLockScreen: Boolean = false): Flow<List<Session>> =
        combine(
            feedingSession.observeRunningAllBabies(),
            activeBaby.observeBabies(),
            settings.observeSettings(),
            sleeps.observeRunningAllBabies(),
        ) {
            running,
            babies,
            settings,
            sleeping,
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
            } +
                sleeping.map { sleep ->
                    val anchor = sleep.pauseChanges.lastOrNull() ?: sleep.startedAt
                    val elapsed = sleep.duration(anchor)
                    val timer =
                        RunningFeedingTimer(
                            sleep.id,
                            sleep.babyId,
                            null,
                            sleep.startedAt,
                            anchor - elapsed,
                            elapsed.takeIf {
                                sleep.isPaused
                            },
                            sleeping = true,
                        )
                    val name =
                        babies.firstOrNull { it.id == sleep.babyId }?.name?.takeIf {
                            babies.size > 1 &&
                                (!forLockScreen || settings.showBabyNameOnLockScreen)
                        }
                    Session(timer, name, settings.themeFor(sleep.babyId))
                }
        }
}
