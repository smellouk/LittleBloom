package io.github.smellouk.littlebloom.android

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Home-screen widget: today's counts, the running timer, and buttons that work without opening the app. */
class DayWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DayGlanceWidget()

    override fun onReceive(context: Context, intent: Intent) {
        DayWidgetUpdates.observe(context)
        super.onReceive(context, intent)
    }

    override fun onDisabled(context: Context) {
        DayWidgetUpdates.stop()
        super.onDisabled(context)
    }
}

internal class DayGlanceWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val days =
            combine(dayWidget().observe(), DayWidgetUpdates.configuration) { day, _ -> day to loadCover(context, day) }
        val current = days.first()
        provideContent {
            val (day, cover) = days.collectAsState(current).value
            var moves by remember(day) { mutableStateOf(DayWidgetUpdates.moves(context, id, day)) }
            if (moves) {
                LaunchedEffect(day) {
                    // The system keeps the last drawing and would play its animation again with it.
                    delay(MOTION_MILLIS)
                    moves = false
                }
            }
            // A new cover also means a new dark mode, language or font size for everything in it.
            key(cover) { DayWidgetContent(day, cover, moves) }
        }
    }
}

/** A widget button: starts, pauses, resumes or switches a timer without opening the app. */
internal class TimerAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val baby = parameters[Baby] ?: return
        val session = parameters[Session]
        val action = parameters[Action] ?: return
        if (session == null) {
            dayWidget().start(baby, action)
        } else {
            dayWidget().control(baby, session, action)
        }
        DayGlanceWidget().updateAll(context)
    }

    companion object {
        val Baby = ActionParameters.Key<String>("baby")
        val Action = ActionParameters.Key<String>("action")
        val Session = ActionParameters.Key<String>("session")
    }
}

/** Keeps placed widgets in step with the records while the app's process lives. */
internal object DayWidgetUpdates {
    private val scope by lazy {
        CoroutineScope(SupervisorJob() + KoinPlatform.getKoin().get<DispatcherProvider>().main)
    }
    private var observer: Job? = null

    /** Counts system changes the widget has to follow: dark mode, language, font size. */
    val configuration = MutableStateFlow(0)

    private val motions = mutableMapOf<GlanceId, CareCardMotion>()

    /** Not for the minutes of a sleep, which change all the time. */
    fun moves(context: Context, id: GlanceId, day: WidgetDay?): Boolean {
        val timer = day?.timer
        val content =
            listOf(day?.babyId, timer?.sessionId, timer?.side, timer?.pausedDuration != null, day?.feeds, day?.diapers)
        return motions
            .getOrPut(id) { CareCardMotion(context.applicationContext) }
            .movesTo(content, allowed = day?.animations == true)
    }

    fun observe(context: Context) {
        val app = context.applicationContext
        if (observer?.isActive == true) return
        observer =
            scope.launch {
                if (GlanceAppWidgetManager(app).getGlanceIds(DayGlanceWidget::class.java).isEmpty()) return@launch
                dayWidget().observe().collect { DayGlanceWidget().updateAll(app) }
            }
    }

    fun redraw(context: Context) {
        configuration.update { it + 1 }
        scope.launch { DayGlanceWidget().updateAll(context) }
    }

    fun stop() {
        observer?.cancel()
        observer = null
    }
}

/** Longer than care_card_enter.xml, which starts only when the launcher has the drawing. */
private const val MOTION_MILLIS = 600L

private fun dayWidget(): DayWidget = KoinPlatform.getKoin().get()
