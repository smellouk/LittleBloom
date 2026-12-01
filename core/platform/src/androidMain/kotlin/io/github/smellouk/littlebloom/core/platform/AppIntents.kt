package io.github.smellouk.littlebloom.core.platform

import android.content.Context
import android.content.Intent

/**
 * Intents into the app's activity. core:platform does not know `MainActivity`; it opens the app
 * through its launcher intent, and the alarm screen through a non-exported activity alias that
 * androidApp declares (see androidApp's AndroidManifest.xml).
 */
public object AppIntents {
    /** Boolean extra: the app was opened from a reminder alert and should show the alarm screen. */
    public const val EXTRA_OPEN_ALARM: String = "io.github.smellouk.littlebloom.extra.OPEN_ALARM"

    /** String extra: the baby whose reminder opened the alarm screen. */
    public const val EXTRA_ALARM_BABY_ID: String = "io.github.smellouk.littlebloom.extra.ALARM_BABY_ID"

    /**
     * Non-exported `<activity-alias>` targeting MainActivity. Only this app can start it, so the
     * activity can trust it before showing itself over the lock screen.
     */
    public const val ALARM_ENTRY_ACTIVITY: String = "io.github.smellouk.littlebloom.android.ReminderAlarmEntry"

    public const val EXTRA_FEEDING_SESSION_ID: String = "io.github.smellouk.littlebloom.extra.FEEDING_SESSION_ID"

    public fun openFeedingTimer(context: Context, sessionId: String): Intent =
        openApp(context).putExtra(EXTRA_FEEDING_SESSION_ID, sessionId)

    /** Opens the app like the launcher does. */
    public fun openApp(context: Context): Intent =
        (
            context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent().setPackage(context.packageName)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    /** Opens [babyId]'s alarm screen (full-screen intent and reminder notification tap). */
    public fun openAlarm(
        context: Context,
        babyId: String,
    ): Intent {
        val alias =
            Intent()
                .setClassName(context.packageName, ALARM_ENTRY_ACTIVITY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val target = if (alias.resolveActivity(context.packageManager) != null) alias else openApp(context)
        return target.putExtra(EXTRA_OPEN_ALARM, true).putExtra(EXTRA_ALARM_BABY_ID, babyId)
    }
}
