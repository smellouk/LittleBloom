package io.github.smellouk.littlebloom.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.domain.summary.WidgetDay
import io.github.smellouk.littlebloom.core.platform.AppIntents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Home-screen widget: today's counts, and buttons that start a timer without opening the app. */
class DayWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_START && intent.action != AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            super.onReceive(context, intent)
            return
        }
        val pending = goAsync()
        DayWidgetUpdates.scope.launch {
            try {
                DayWidgetUpdates.observe(context)
                val widget = KoinPlatform.getKoin().get<DayWidget>()
                val target = intent.data?.pathSegments.orEmpty()
                if (intent.action == ACTION_START && target.size == 2) widget.start(target[0], target[1])
                DayWidgetUpdates.render(context, widget.observe().first())
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) = DayWidgetUpdates.observe(context)

    override fun onDisabled(context: Context) = DayWidgetUpdates.stop()
}

private const val ACTION_START = "io.github.smellouk.littlebloom.WIDGET_START"

/** Keeps placed widgets in step with the records while the app's process lives. */
internal object DayWidgetUpdates {
    val scope by lazy {
        CoroutineScope(SupervisorJob() + KoinPlatform.getKoin().get<DispatcherProvider>().main)
    }
    private var observer: Job? = null

    fun observe(context: Context) {
        val app = context.applicationContext
        if (observer?.isActive == true || widgetIds(app).isEmpty()) return
        observer =
            scope.launch {
                KoinPlatform
                    .getKoin()
                    .get<DayWidget>()
                    .observe()
                    .collect { render(app, it) }
            }
    }

    fun stop() {
        observer?.cancel()
        observer = null
    }

    fun render(context: Context, day: WidgetDay?) {
        val ids = widgetIds(context)
        if (ids.isNotEmpty()) AppWidgetManager.getInstance(context).updateAppWidget(ids, views(context, day))
    }

    private fun widgetIds(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, DayWidgetProvider::class.java))

    private fun views(context: Context, day: WidgetDay?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.day_widget)
        views.setTextViewText(R.id.day_summary, summary(context, day))
        val status =
            when {
                day?.feeding == true -> R.string.widget_feeding_now
                day?.sleeping == true -> R.string.widget_sleeping_now
                else -> null
            }
        views.setViewVisibility(R.id.widget_status, if (status == null) View.GONE else View.VISIBLE)
        status?.let { views.setTextViewText(R.id.widget_status, context.getString(it)) }
        views.setOnClickPendingIntent(
            R.id.day_widget,
            PendingIntent.getActivity(context, 0, AppIntents.openApp(context), PendingIntent.FLAG_IMMUTABLE),
        )
        val canFeed = day != null && !day.feeding
        val canSleep = canFeed && !day.sleeping
        views.bindStart(context, R.id.widget_left, day.takeIf { canFeed }, "left")
        views.bindStart(context, R.id.widget_right, day.takeIf { canFeed }, "right")
        views.bindStart(context, R.id.widget_sleep, day.takeIf { canSleep }, "sleep")
        return views
    }

    private fun summary(context: Context, day: WidgetDay?): String {
        if (day == null) return context.getString(R.string.widget_empty)
        val hours = day.sleepMinutes / MINUTES_PER_HOUR
        val minutes = day.sleepMinutes % MINUTES_PER_HOUR
        val counts = context.getString(R.string.widget_summary, day.feeds, day.diapers, hours, minutes)
        return listOfNotNull(day.babyName, counts).joinToString(" · ")
    }

    /** A null [day] disables the button. */
    private fun RemoteViews.bindStart(context: Context, viewId: Int, day: WidgetDay?, action: String) {
        setBoolean(viewId, "setEnabled", day != null)
        setOnClickPendingIntent(viewId, day?.let { startIntent(context, it.babyId, action) })
    }

    private fun startIntent(context: Context, babyId: String, action: String): PendingIntent {
        val target =
            Uri
                .Builder()
                .scheme("littlebloom")
                .authority("widget")
                .appendPath(babyId)
                .appendPath(action)
                .build()
        return PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, DayWidgetProvider::class.java).setAction(ACTION_START).setData(target),
            PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

private const val MINUTES_PER_HOUR = 60
