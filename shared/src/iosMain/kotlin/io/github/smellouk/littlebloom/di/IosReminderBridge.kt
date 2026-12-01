package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.mp.KoinPlatform
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Lets Swift (notification delegate, AlarmKit App Intents, lifecycle observers) call
 * [ReminderActions] without dealing with coroutines.
 *
 * Calls are serialised on the main thread in arrival order. Every `completion` is invoked on the
 * main thread exactly once, also when the action fails or [ReminderActions] isn't in the graph yet
 * (then the call is logged and ignored), so Swift can always finish its system callback.
 *
 * Every alarm belongs to one baby; Swift passes the baby id it stored with the alarm. A null id
 * (an alarm of the single-baby version, or a Shortcut) means the active baby.
 */
object IosReminderBridge {
    // TODO(integration): read the parent's snooze length from settings once it's in the model.
    private fun theme(babyId: String): BabyTheme =
        KoinPlatform.getKoinOrNull()?.getOrNull<SettingsRepository>()?.observeSettings()?.value?.themeFor(
            RecordId(babyId),
        )
            ?: BabyTheme()

    fun notificationArtwork(babyId: String): String {
        val theme = theme(babyId)
        return "alert_" + theme.design.name.lowercase() + if (theme.mode == ThemeMode.NIGHT) "_night" else ""
    }

    fun notificationAccent(babyId: String): Int = theme(babyId).accentRgb

    private val defaultSnooze: Duration = 10.minutes

    private val scope = MainScope()
    private val mutex = Mutex()

    /** Recompute all alarms: app foreground, system clock or time-zone change. */
    fun reconcile() {
        run(name = "reconcile", completion = null) { it.reconcile() }
    }

    /**
     * The app was opened from a reminder (notification body tap, ringing AlarmKit alarm): show the
     * in-app alarm screen (SCREENS.md §6). Same signal as Android's MainActivity. Main thread only.
     */
    fun openAlarmScreen(babyId: String?) {
        PendingAppIntent.requestAlarmScreen(babyId)
    }

    /** [babyId]'s alarm in [slot] was delivered (seen in the foreground or interacted with). */
    fun onAlarmFired(babyId: String?, slot: AlarmSlot, completion: (() -> Unit)?) {
        run(name = "alarmFired", babyId = babyId, completion = completion) { actions, baby ->
            actions.onAlarmFired(baby, slot)
        }
    }

    /** "Start feeding" from [babyId]'s reminder. [firedSlot] is recorded as fired first, if known. */
    fun onStartFeeding(babyId: String?, firedSlot: AlarmSlot?, side: BreastSide?, completion: (() -> Unit)?) {
        run(name = "startFeeding", babyId = babyId, completion = completion) { actions, baby ->
            firedSlot?.let { actions.onAlarmFired(baby, it) }
            actions.startFeedingFromReminder(baby, side)
        }
    }

    /** "Snooze" from [babyId]'s reminder. [firedSlot] is recorded as fired first, if known. */
    fun onSnooze(babyId: String?, firedSlot: AlarmSlot?, completion: (() -> Unit)?) {
        run(name = "snooze", babyId = babyId, completion = completion) { actions, baby ->
            firedSlot?.let { actions.onAlarmFired(baby, it) }
            actions.snooze(baby, defaultSnooze)
        }
    }

    private fun run(
        name: String,
        babyId: String?,
        completion: (() -> Unit)?,
        block: suspend (ReminderActions, RecordId) -> Unit,
    ) {
        run(name, completion) { actions ->
            val baby =
                babyId?.let(::RecordId)
                    ?: KoinPlatform.getKoinOrNull()?.getOrNull<ActiveBabyProvider>()?.activeBabyId()
            if (baby == null) log("No baby for '$name'; ignoring") else block(actions, baby)
        }
    }

    private fun run(
        name: String,
        completion: (() -> Unit)?,
        block: suspend (ReminderActions) -> Unit,
    ) {
        scope.launch {
            try {
                val actions = KoinPlatform.getKoinOrNull()?.getOrNull<ReminderActions>()
                if (actions == null) {
                    // Expected until the reminder coordinator is wired into the graph.
                    log("ReminderActions not available; ignoring '$name'")
                } else {
                    mutex.withLock { block(actions) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Throwable,
            ) {
                // Only the action name is logged: exception messages could carry record data.
                log("'$name' failed: ${e::class.simpleName}")
                KoinPlatform.getKoinOrNull()?.getOrNull<CrashReporter>()?.recordNonFatal(e)
            } finally {
                completion?.invoke()
            }
        }
    }

    private fun log(message: String) {
        println("LittleBloom/IosReminderBridge: $message")
    }
}
