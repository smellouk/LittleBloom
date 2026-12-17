package io.github.smellouk.littlebloom.android

import android.app.PendingIntent
import android.content.Context
import android.graphics.Color
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.os.SystemClock
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.platform.reminder.RunningTimerCard
import kotlinx.coroutines.runBlocking

/**
 * The running timer's notification as the widget's card. Glance draws widgets only, so this fills
 * plain layouts with the same picture, clock and buttons.
 */
internal class TimerCard(
    private val context: Context,
    private val animations: () -> Boolean,
    private val theme: (RecordId) -> BabyTheme,
) : RunningTimerCard {
    private val motions = mutableMapOf<RecordId, CareCardMotion>()

    override fun draw(
        timer: RunningFeedingTimer,
        babyName: String?,
        control: (String) -> PendingIntent,
    ): RunningTimerCard.Views {
        // A small file from the app itself.
        val cover = runBlocking { loadCover(context, theme(timer.babyId), timer.sleeping) }
        val title = timerTitle(context, timer, babyName)
        val state = listOf(timer.sessionId, timer.side, timer.pausedDuration != null)
        val moves = motions.getOrPut(timer.babyId) { CareCardMotion(context) }.movesTo(state, animations())
        val closed =
            card(R.layout.timer_card_small, cover, title, clock(timer, CLOSED_CLOCK, moves), CLOSED_SIZE).apply {
                // One low line, so the title can't grow as far as elsewhere.
                val scale =
                    context.resources.configuration.fontScale
                        .coerceAtMost(MAX_CLOCK_SCALE)
                setTextViewTextSize(R.id.timer_title, TypedValue.COMPLEX_UNIT_DIP, CLOSED_TITLE * scale)
                if (timer.sleeping || timer.side != null) {
                    addView(R.id.timer_controls, pause(timer, R.layout.timer_button_small, cover.color, control))
                }
            }
        val opened =
            card(R.layout.timer_card, cover, title, clock(timer, OPENED_CLOCK, moves), OPENED_SIZE).apply {
                controls(timer, cover.color, control).forEach { addView(R.id.timer_controls, it) }
            }
        return RunningTimerCard.Views(closed, opened)
    }

    private fun clock(timer: RunningFeedingTimer, size: Float, moves: Boolean): RemoteViews {
        val clock = clock(context, timer, size)
        if (!moves) return clock
        return RemoteViews(
            context.packageName,
            R.layout.care_card_moving,
        ).apply { addView(R.id.care_card_moving, clock) }
    }

    private fun card(
        @LayoutRes layout: Int,
        cover: DayWidgetCover,
        title: String,
        clock: RemoteViews,
        size: Int,
    ) = RemoteViews(context.packageName, layout).apply {
        setImageViewResource(R.id.timer_background, R.drawable.timer_card_background)
        setInt(R.id.timer_background, "setColorFilter", cover.color)
        val art = cover.draw(context, DpSize(size.dp, size.dp), CORNER_DP, shadeButtons = layout == R.layout.timer_card)
        setImageViewBitmap(R.id.timer_art, art)
        setTextViewText(R.id.timer_title, title)
        addView(R.id.timer_clock, clock)
    }

    /** Like the widget: round Pause and Stop next to the sides of a feed, wide ones for a sleep. */
    private fun controls(
        timer: RunningFeedingTimer,
        color: Int,
        control: (String) -> PendingIntent,
    ): List<RemoteViews> {
        val wide = R.layout.timer_button
        val round = if (timer.sleeping) wide else R.layout.timer_button_round
        val sides =
            listOf(
                Triple(BreastSide.LEFT, R.drawable.ic_widget_feeding, R.string.widget_left),
                Triple(BreastSide.RIGHT, R.drawable.ic_widget_feeding_right, R.string.widget_right),
            ).map { (side, icon, label) ->
                val selected = timer.side == side
                button(wide, icon, label, sideDescription(context, side, selected)).apply {
                    if (selected) setImageViewResource(R.id.timer_button_shape, R.drawable.day_widget_pill_selected)
                    setOnClickPendingIntent(R.id.timer_button, control(side.name.lowercase()))
                }
            }
        val stop =
            button(
                round,
                R.drawable.ic_widget_stop,
                R.string.widget_stop,
                context.getString(R.string.widget_stop_action),
            )
        stop.setOnClickPendingIntent(R.id.timer_button, control("stop"))
        return (if (timer.sleeping) emptyList() else sides) + pause(timer, round, color, control) + stop
    }

    private fun pause(
        timer: RunningFeedingTimer,
        @LayoutRes layout: Int,
        color: Int,
        control: (String) -> PendingIntent,
    ): RemoteViews {
        val paused = timer.pausedDuration != null
        val label = if (paused) R.string.widget_resume else R.string.widget_pause
        val icon = if (paused) R.drawable.ic_widget_resume else R.drawable.ic_widget_pause
        return button(layout, icon, label, context.getString(label), color).apply {
            setImageViewResource(R.id.timer_button_shape, R.drawable.day_widget_pill_main)
            setOnClickPendingIntent(R.id.timer_button, control(if (paused) "resume" else "pause"))
        }
    }

    private fun button(
        @LayoutRes layout: Int,
        @DrawableRes icon: Int,
        @StringRes label: Int,
        description: String,
        color: Int = Color.WHITE,
    ) = RemoteViews(context.packageName, layout).apply {
        setImageViewResource(R.id.timer_button_shape, R.drawable.day_widget_pill)
        setImageViewResource(R.id.timer_button_icon, icon)
        setInt(R.id.timer_button_icon, "setColorFilter", color)
        setContentDescription(R.id.timer_button, description)
        if (layout == R.layout.timer_button) {
            setTextViewText(R.id.timer_button_label, context.getString(label))
            setTextColor(R.id.timer_button_label, color)
            // Large words need the whole button.
            if (context.resources.configuration.fontScale > MAX_ICON_SCALE) {
                setViewVisibility(R.id.timer_button_icon, View.GONE)
            }
        }
    }

    private companion object {
        const val CLOSED_SIZE = 40
        const val CLOSED_CLOCK = 22f
        const val CLOSED_TITLE = 14f
        const val OPENED_SIZE = 152
        const val OPENED_CLOCK = 40f
        const val CORNER_DP = 20f
    }
}

/**
 * The running clock, which the launcher or the system keeps counting without the app. A screen
 * reader gets the time in words, not as digits.
 */
internal fun clock(context: Context, timer: RunningFeedingTimer, sizeDp: Float): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.day_widget_clock)
    val paused = timer.pausedDuration
    if (paused == null) {
        val elapsed = (System.currentTimeMillis() - timer.timerStart.toEpochMilliseconds()).coerceAtLeast(0)
        views.setChronometer(R.id.widget_clock, SystemClock.elapsedRealtime() - elapsed, null, true)
    } else {
        val digits = DateUtils.formatElapsedTime(paused.inWholeSeconds)
        views.setTextViewText(R.id.widget_clock_paused, digits)
        views.setContentDescription(
            R.id.widget_clock_paused,
            context.getString(R.string.widget_clock_paused, spokenDuration(context, paused.inWholeSeconds)),
        )
    }
    views.setViewVisibility(R.id.widget_clock, if (paused == null) View.VISIBLE else View.GONE)
    views.setViewVisibility(R.id.widget_clock_paused, if (paused == null) View.GONE else View.VISIBLE)
    // The digits are large already, so they leave the room at large font sizes to the labels.
    val scale =
        context.resources.configuration.fontScale
            .coerceAtMost(MAX_CLOCK_SCALE)
    listOf(R.id.widget_clock, R.id.widget_clock_paused).forEach {
        views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, sizeDp * scale)
    }
    return views
}

/** "7 minutes, 5 seconds" in the app's language. */
private fun spokenDuration(context: Context, seconds: Long): String {
    val format = MeasureFormat.getInstance(context.resources.configuration.locales[0], MeasureFormat.FormatWidth.WIDE)
    val parts =
        listOf(
            Measure(seconds / SECONDS_PER_HOUR, MeasureUnit.HOUR),
            Measure(seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE, MeasureUnit.MINUTE),
            Measure(seconds % SECONDS_PER_MINUTE, MeasureUnit.SECOND),
        ).filter { it.number.toLong() > 0 }
    return format.formatMeasures(*parts.ifEmpty { listOf(Measure(0, MeasureUnit.SECOND)) }.toTypedArray())
}

internal fun sideDescription(context: Context, side: BreastSide, selected: Boolean): String {
    val action =
        context.getString(if (side == BreastSide.LEFT) R.string.widget_left_action else R.string.widget_right_action)
    return if (selected) context.getString(R.string.widget_side_selected, action) else action
}

internal fun timerTitle(context: Context, timer: RunningFeedingTimer, babyName: String?): String {
    val paused = timer.pausedDuration != null
    val text =
        when {
            timer.sleeping && paused -> R.string.widget_sleep_paused
            timer.sleeping -> R.string.widget_sleeping
            paused -> R.string.widget_feeding_paused
            timer.side == BreastSide.LEFT -> R.string.widget_feeding_left
            timer.side == BreastSide.RIGHT -> R.string.widget_feeding_right
            else -> R.string.widget_feeding
        }
    return listOfNotNull(babyName, context.getString(text)).joinToString(" · ")
}

/** From this font size on, buttons and summaries show words without icons. */
internal const val MAX_ICON_SCALE = 1.3f
private const val MAX_CLOCK_SCALE = 1.2f
private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3600
