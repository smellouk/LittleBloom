package io.github.smellouk.littlebloom.android

import android.app.Application
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import io.github.smellouk.littlebloom.core.domain.platform.RunningFeedingTimer
import io.github.smellouk.littlebloom.core.domain.summary.LastFeed
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Draws the widget as a launcher does. If that fails, the launcher says "Problem loading widget". */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 36], application = Application::class)
class DayWidgetContentTest {
    private val context = RuntimeEnvironment.getApplication()
    private val cover = DayWidgetCover(createBitmap(8, 8), Color.BLUE)

    @Test
    fun draw_noTimer_showsDayAndStartButtons() =
        assertTexts(day(timer = null), "Today", "Feeds: 2", "Diapers: 1", "Left", "Right", "Sleep")

    @Test
    fun draw_runningFeed_showsClockAndSides() =
        assertTexts(day(timer(sleeping = false)), "Feeding · Left", "Feeds: 2", "Left", "Right")

    @Test
    fun draw_pausedFeed_showsSides() =
        assertTexts(day(timer(sleeping = false, paused = true)), "Feeds: 2", "Left", "Right")

    @Test
    fun draw_runningSleep_showsPauseAndStop() =
        assertTexts(day(timer(sleeping = true)), "Feeds: 2", "Pause", "Stop")

    @Test
    fun draw_noBaby_showsHint() = assertTexts(null, context.getString(R.string.widget_empty))

    private companion object {
        val SIZES =
            listOf(
                DpSize(240.dp, 110.dp),
                DpSize(320.dp, 140.dp),
                DpSize(360.dp, 190.dp),
                DpSize(368.dp, 287.dp),
                DpSize(600.dp, 500.dp),
            )
    }

    private fun assertTexts(day: WidgetDay?, vararg expected: String) {
        for (size in SIZES) {
            val still = draw(day, size, moves = false)
            assertEquals(still.sorted(), draw(day, size, moves = true).sorted(), "moving at $size")
            if (size.height >= 190.dp) assertEquals(emptyList(), expected.toList() - still.toSet(), "missing in $still")
        }
    }

    private fun draw(day: WidgetDay?, size: DpSize, moves: Boolean): List<String> =
        runBlocking {
            val views =
                GlanceRemoteViews().compose(context, size) { DayWidgetContent(day, cover, moves) }.remoteViews
            val parent = FrameLayout(context)
            val drawn = views.apply(context, parent)
            // The launcher draws a change onto the views it already has.
            views.reapply(context, drawn)
            texts(drawn)
        }

    private fun texts(view: View): List<String> =
        when (view) {
            is Chronometer -> emptyList() // runs on between two drawings
            is TextView -> listOf(view.text.toString())
            is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
            else -> emptyList()
        }

    private fun day(timer: RunningFeedingTimer?) =
        WidgetDay(
            babyId = "baby",
            babyName = null,
            date = "2026-01-01",
            feeds = 2,
            diapers = 1,
            sleepMinutes = 30,
            lastFeed = LastFeed(Instant.fromEpochMilliseconds(0), BreastSide.LEFT),
            timer = timer,
            theme = BabyTheme(),
            animations = true,
        )

    private fun timer(sleeping: Boolean, paused: Boolean = false) =
        RunningFeedingTimer(
            sessionId = RecordId("session"),
            babyId = RecordId("baby"),
            side = BreastSide.LEFT.takeUnless { sleeping },
            startedAt = Instant.fromEpochMilliseconds(0),
            timerStart = Instant.fromEpochMilliseconds(0),
            pausedDuration = 5.minutes.takeIf { paused },
            sleeping = sleeping,
        )
}
