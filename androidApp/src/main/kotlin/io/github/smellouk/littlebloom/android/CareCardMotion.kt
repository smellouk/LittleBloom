package io.github.smellouk.littlebloom.android

import android.content.Context
import android.os.SystemClock
import io.github.smellouk.littlebloom.core.designsystem.theme.isMotionReduced

/**
 * Decides when the widget or the notification may move. Both are drawn far more often than they
 * change, and the system would play the animation every time.
 */
internal class CareCardMotion(private val context: Context) {
    private var drawn: Any? = null
    private var changedAt = -AGAIN_MILLIS

    /** True for every new [content], but not for the first one after the process started. */
    @Synchronized
    fun movesTo(content: Any, allowed: Boolean): Boolean {
        val now = SystemClock.uptimeMillis()
        if (drawn != null && drawn != content) changedAt = now
        drawn = content
        // One tap often draws twice. Without the animation the second drawing would cut off the first.
        return allowed && now - changedAt < AGAIN_MILLIS && !context.contentResolver.isMotionReduced()
    }

    private companion object {
        const val AGAIN_MILLIS = 250L
    }
}
