package io.github.smellouk.littlebloom.core.platform.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.domain.platform.ReminderNotifier
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/*
 * Broadcast receivers for the reminder engine (docs/REMINDERS.md §3–4). Each one hands its work to
 * ReminderActions (provided by core:domain via Koin) on a background coroutine while goAsync()
 * keeps the process alive. The OS allows ~10 s, so work is bounded by RECEIVER_TIMEOUT.
 */

private val receiverScope = CoroutineScope(SupervisorJob())
private val RECEIVER_TIMEOUT = 9.seconds

private fun <T> T.runAsync(block: suspend T.() -> Unit) where T : BroadcastReceiver, T : KoinComponent {
    val pending: BroadcastReceiver.PendingResult? = goAsync()
    receiverScope.launch {
        try {
            withTimeout(RECEIVER_TIMEOUT) { block() }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            // Includes the timeout. Never let a receiver crash the app; report without user data.
            getKoin().getOrNull<CrashReporter>()?.recordNonFatal(e)
        } finally {
            pending?.finish()
        }
    }
}

/**
 * The baby an alarm or notification action belongs to. Intents from the single-baby version have
 * no baby id; they belong to the only baby there was, which is the active one after the update.
 */
private suspend fun KoinComponent.babyOf(intent: Intent): RecordId? =
    intent.getStringExtra(AndroidAlarmScheduler.EXTRA_BABY_ID)?.let(::RecordId)
        ?: getKoin().getOrNull<ActiveBabyProvider>()?.activeBabyId()

/** Fired by [AndroidAlarmScheduler]. Posts the reminder unless the domain says the alarm is stale. */
public class ReminderAlarmReceiver :
    BroadcastReceiver(),
    KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AndroidAlarmScheduler.ACTION_ALARM_FIRED) return
        val slot = intent.getStringExtra(AndroidAlarmScheduler.EXTRA_SLOT)?.let(::slotOrNull) ?: return
        runAsync { babyOf(intent)?.let { handle(it, slot) } }
    }

    internal suspend fun handle(
        babyId: RecordId,
        slot: AlarmSlot,
    ) {
        val actions = get<ReminderActions>()
        if (actions.onAlarmFired(babyId, slot)) {
            val name = actions.babyName(babyId) ?: return
            // ReminderActions doesn't expose a suggested side yet, so offer both (never invent one).
            get<ReminderNotifier>().showReminder(babyId, name, suggestedSide = null)
        }
    }

    private fun slotOrNull(name: String): AlarmSlot? = AlarmSlot.entries.firstOrNull { it.name == name }
}

/** Notification actions on the reminder alert: Start feeding (left/right/suggested) and Snooze. */
public class ReminderActionReceiver :
    BroadcastReceiver(),
    KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TIMER -> runAsync { handleTimer(intent) }
            ACTION_START_FEEDING, ACTION_SNOOZE -> runAsync { handle(intent) }
        }
    }

    private suspend fun handleTimer(intent: Intent) {
        val parts = intent.data?.pathSegments ?: return
        if (parts.size != 4) return
        val baby = RecordId(parts[0])
        val session = RecordId(parts[1])
        val pause = parts[3] == "pause"
        if (parts[2] == "sleep") {
            get<SleepSessionUseCases>().setPaused(baby, session, pause)
        } else if (pause) {
            get<FeedingSessionUseCases>().pauseSide(baby, session)
        } else {
            get<FeedingSessionUseCases>().resumeSide(baby, sessionId = session)
        }
    }

    internal suspend fun handle(intent: Intent) {
        val babyId = babyOf(intent) ?: return
        val actions = get<ReminderActions>()
        get<ReminderNotifier>().cancelReminder(babyId)
        when (intent.action) {
            ACTION_START_FEEDING -> {
                val side =
                    intent.getStringExtra(EXTRA_SIDE)?.let { name ->
                        BreastSide.entries.firstOrNull {
                            it.name ==
                                name
                        }
                    }
                actions.startFeedingFromReminder(babyId, side)
            }
            ACTION_SNOOZE -> {
                val minutes =
                    intent
                        .getIntExtra(
                            EXTRA_SNOOZE_MINUTES,
                            DEFAULT_SNOOZE_MINUTES,
                        ).coerceIn(1, MAX_SNOOZE_MINUTES)
                actions.snooze(babyId, minutes.minutes)
            }
        }
    }

    public companion object {
        public const val DEFAULT_SNOOZE_MINUTES: Int = 10
        internal const val MAX_SNOOZE_MINUTES = 120
        internal const val ACTION_TIMER = "io.github.smellouk.littlebloom.action.TIMER"
        internal const val ACTION_START_FEEDING = "io.github.smellouk.littlebloom.action.START_FEEDING"
        internal const val ACTION_SNOOZE = "io.github.smellouk.littlebloom.action.SNOOZE"
        internal const val EXTRA_SIDE = "io.github.smellouk.littlebloom.extra.SIDE"
        internal const val EXTRA_SNOOZE_MINUTES = "io.github.smellouk.littlebloom.extra.SNOOZE_MINUTES"

        /** [side] null = let the app pick the suggested side. */
        internal fun startFeedingIntent(context: Context, babyId: RecordId, side: BreastSide?): Intent =
            Intent(context, ReminderActionReceiver::class.java)
                .setAction(ACTION_START_FEEDING)
                .putExtra(AndroidAlarmScheduler.EXTRA_BABY_ID, babyId.value)
                .apply { if (side != null) putExtra(EXTRA_SIDE, side.name) }

        internal fun snoozeIntent(context: Context, babyId: RecordId, minutes: Int): Intent =
            Intent(context, ReminderActionReceiver::class.java)
                .setAction(ACTION_SNOOZE)
                .putExtra(AndroidAlarmScheduler.EXTRA_BABY_ID, babyId.value)
                .putExtra(EXTRA_SNOOZE_MINUTES, minutes)
    }
}

/** Alarms don't survive reboot, and wall-clock alarms drift on time/zone changes: recompute. */
public class RescheduleReceiver :
    BroadcastReceiver(),
    KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in HANDLED_ACTIONS) runAsync { handle() }
    }

    internal suspend fun handle() {
        get<ReminderActions>().reconcile()
        getKoin().getOrNull<ReminderHealthProvider>()?.refresh()
    }

    internal companion object {
        val HANDLED_ACTIONS =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            )
    }
}
