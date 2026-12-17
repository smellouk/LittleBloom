package io.github.smellouk.littlebloom.android

import android.content.Context
import android.text.format.DateFormat
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.platform.AppIntents
import java.util.Date

/**
 * Laid out like a music player: the baby's artwork as the cover, the day or the running timer as the
 * title, and the controls in one row at the bottom. [day] is null until there is a baby.
 * With [moves] the text slides in.
 */
@Composable
internal fun DayWidgetContent(day: WidgetDay?, cover: DayWidgetCover, moves: Boolean = false) {
    val context = LocalContext.current
    val size = LocalSize.current
    val picture = remember(cover, size) { ImageProvider(cover.draw(context, size)) }
    val low = size.height < LOW_HEIGHT
    // The text has to stay last: Glance numbers the views in a moving container from zero again, and
    // whatever is drawn after it would change the views in there instead of its own. That is also why
    // the picture opens the app and not the box: Glance adds a ripple after all the box holds.
    Box(GlanceModifier.fillMaxSize()) {
        Image(
            picture,
            contentDescription = context.getString(R.string.app_name),
            GlanceModifier.fillMaxSize().clickable(actionStartActivity(AppIntents.openApp(context))),
            ContentScale.FillBounds,
        )
        Box(GlanceModifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.BottomStart) {
            if (day != null) Row(GlanceModifier.fillMaxWidth()) { Controls(day, Color(cover.color)) }
            val top = if (low) 0.dp else 4.dp
            val bottom = if (day == null) 0.dp else BUTTON_SIZE
            Column(GlanceModifier.fillMaxSize().padding(start = 4.dp, top = top, bottom = bottom)) {
                if (moves) {
                    val container = RemoteViews(context.packageName, R.layout.care_card_moving)
                    AndroidRemoteViews(container, R.id.care_card_moving) { Column { Day(day, low) } }
                } else {
                    Day(day, low)
                }
            }
        }
    }
}

/** The title or the running clock, and as many lines of the day as fit. */
@Composable
private fun Day(day: WidgetDay?, low: Boolean) {
    val context = LocalContext.current
    val timer = day?.timer
    val clock = if (low) 28.dp else 44.dp
    val scale = context.resources.configuration.fontScale
    val heading = if (timer == null) 32 * scale else 20 * scale + clock.value * CLOCK_LINE
    val room = (LocalSize.current.height.value - AROUND_TEXT - heading) / (LINE * scale)
    val lines = day?.let { summary(context, it) }.orEmpty()
    if (timer == null) {
        // A low widget has room for one line only: then the counts are the title.
        val size = if (low) 16.sp else 22.sp
        if (day == null || room >= 1) {
            Label(title(context, day), size, FontWeight.Medium, maxLines = if (day == null) 2 else 1)
        } else {
            SummaryLine(lines.first(), size, FontWeight.Medium)
        }
    } else {
        Label(title(context, day), 14.sp, FontWeight.Medium)
        AndroidRemoteViews(clock(context, timer, clock.value))
    }
    lines.take(room.toInt().coerceAtLeast(0)).forEach {
        SummaryLine(it, 14.sp, modifier = GlanceModifier.padding(top = 1.dp))
    }
}

private class SummaryItem(
    @DrawableRes val icon: Int,
    val text: String,
)

@Composable
private fun SummaryLine(
    items: List<SummaryItem>,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    modifier: GlanceModifier = GlanceModifier,
) {
    if (!roomForIcons()) {
        val separator = LocalContext.current.getString(R.string.widget_separator)
        Label(items.joinToString(separator) { it.text }, size, weight, modifier = modifier)
        return
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { index, item ->
            if (index > 0) Spacer(GlanceModifier.width(12.dp))
            Icon(item.icon, 16.dp)
            Spacer(GlanceModifier.width(6.dp))
            Label(item.text, size, weight)
        }
    }
}

/** At large font sizes and in narrow widgets the words need the whole width. */
@Composable
private fun roomForIcons(): Boolean =
    LocalContext.current.resources.configuration.fontScale <= MAX_ICON_SCALE && LocalSize.current.width >= ICON_WIDTH

/** The day in lines: counts, sleep and the last feed. */
private fun summary(context: Context, day: WidgetDay): List<List<SummaryItem>> {
    val hours = day.sleepMinutes / MINUTES_PER_HOUR
    val minutes = day.sleepMinutes % MINUTES_PER_HOUR
    val sleep =
        if (hours > 0) {
            context.getString(R.string.widget_hours, hours, minutes)
        } else {
            context.getString(R.string.widget_minutes, minutes)
        }
    val last =
        day.lastFeed?.let { feed ->
            val time = DateFormat.getTimeFormat(context).format(Date(feed.startedAt.toEpochMilliseconds()))
            val side =
                when (feed.side) {
                    BreastSide.LEFT -> context.getString(R.string.widget_left)
                    BreastSide.RIGHT -> context.getString(R.string.widget_right)
                    null -> null
                }
            val text = listOfNotNull(time, side).joinToString(context.getString(R.string.widget_separator))
            listOf(SummaryItem(R.drawable.ic_widget_last_feed, context.getString(R.string.widget_last_feed, text)))
        }
    return listOfNotNull(
        listOf(
            SummaryItem(R.drawable.ic_widget_feeding, context.getString(R.string.widget_feeds, day.feeds)),
            SummaryItem(R.drawable.ic_widget_diaper, context.getString(R.string.widget_diapers, day.diapers)),
        ),
        listOf(SummaryItem(R.drawable.ic_widget_sleep, context.getString(R.string.widget_sleep_total, sleep))),
        last,
    )
}

/** Left, Right and Sleep. A feed keeps the sides to switch them, next to Pause and Stop. */
@Composable
private fun RowScope.Controls(day: WidgetDay, color: Color) {
    val timer = day.timer
    val session = timer?.sessionId?.value
    if (timer?.sleeping != true) {
        val left = timer?.side == BreastSide.LEFT
        Control(LEFT, timerAction(day, "left", session), side = BreastSide.LEFT, selected = left)
        Gap()
        val right = timer?.side == BreastSide.RIGHT
        Control(RIGHT, timerAction(day, "right", session), side = BreastSide.RIGHT, selected = right)
        Gap()
    }
    if (timer == null) {
        Control(SLEEP, timerAction(day, "sleep"))
    } else {
        val paused = timer.pausedDuration != null
        // Next to the sides there is only room for round buttons, like in a player.
        val round = !timer.sleeping
        Control(
            if (paused) RESUME else PAUSE,
            timerAction(day, if (paused) "resume" else "pause", session),
            round = round,
            main = color,
        )
        Gap()
        Control(STOP, timerAction(day, "stop", session), round = round)
    }
}

@Composable
private fun Gap() = Spacer(GlanceModifier.width(8.dp))

private class ControlLook(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    @StringRes val description: Int = label,
)

private val LEFT = ControlLook(R.drawable.ic_widget_feeding, R.string.widget_left)
private val RIGHT = ControlLook(R.drawable.ic_widget_feeding_right, R.string.widget_right)
private val SLEEP = ControlLook(R.drawable.ic_widget_sleep, R.string.widget_sleep, R.string.widget_sleep_action)
private val PAUSE = ControlLook(R.drawable.ic_widget_pause, R.string.widget_pause)
private val RESUME = ControlLook(R.drawable.ic_widget_resume, R.string.widget_resume)
private val STOP = ControlLook(R.drawable.ic_widget_stop, R.string.widget_stop, R.string.widget_stop_action)

/**
 * With [main], the colour of its content, the button is filled white like a player's play button.
 * A [round] button shows only its icon.
 */
@Composable
private fun RowScope.Control(
    look: ControlLook,
    action: Action,
    side: BreastSide? = null,
    selected: Boolean = false,
    round: Boolean = false,
    main: Color? = null,
) {
    val context = LocalContext.current
    val shape =
        when {
            main != null -> R.drawable.day_widget_pill_main
            selected -> R.drawable.day_widget_pill_selected
            else -> R.drawable.day_widget_pill
        }
    val description =
        side?.let { sideDescription(context, it, selected) } ?: context.getString(look.description)
    Row(
        (if (round) GlanceModifier.width(BUTTON_SIZE) else GlanceModifier.defaultWeight())
            .height(BUTTON_SIZE)
            .background(ImageProvider(shape), ContentScale.FillBounds)
            .clickable(action, R.drawable.day_widget_ripple)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val color = main ?: Color.White
        val roomForBoth = roomForIcons()
        if (round || roomForBoth) Icon(look.icon, if (round) 26.dp else 22.dp, color)
        if (!round) {
            if (roomForBoth) Spacer(GlanceModifier.width(6.dp))
            Label(context.getString(look.label), 14.sp, FontWeight.Medium, color)
        }
    }
}

@Composable
private fun Icon(
    @DrawableRes icon: Int,
    size: Dp,
    color: Color = Color.White,
) =
    Image(
        ImageProvider(icon),
        contentDescription = null,
        GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(ColorProvider(color)),
    )

@Composable
private fun Label(
    text: String,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.White,
    maxLines: Int = 1,
    modifier: GlanceModifier = GlanceModifier,
) = Text(text, modifier, TextStyle(ColorProvider(color), size, weight), maxLines)

/** Without a [session] the action starts a timer. */
private fun timerAction(day: WidgetDay, action: String, session: String? = null): Action {
    val target =
        listOfNotNull(
            TimerAction.Baby to day.babyId,
            TimerAction.Action to action,
            session?.let { TimerAction.Session to it },
        )
    return actionRunCallback<TimerAction>(actionParametersOf(*target.toTypedArray()))
}

private fun title(context: Context, day: WidgetDay?): String {
    if (day == null) return context.getString(R.string.widget_empty)
    day.timer?.let { return timerTitle(context, it, day.babyName) }
    return listOfNotNull(day.babyName, context.getString(R.string.widget_today)).joinToString(" · ")
}

private const val MINUTES_PER_HOUR = 60
private val BUTTON_SIZE = 52.dp
private val ICON_WIDTH = 300.dp
private val LOW_HEIGHT = 150.dp

/** Heights in dp for working out how many summary lines fit: paddings and buttons, one line, the clock. */
private const val AROUND_TEXT = 82
private const val LINE = 20
private const val CLOCK_LINE = 1.2f
