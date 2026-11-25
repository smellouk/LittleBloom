package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import io.github.smellouk.littlebloom.core.designsystem.component.LB_UNDO_SNACKBAR_MIN_MILLIS
import io.github.smellouk.littlebloom.core.designsystem.component.LbTopAppBar
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.babies.babyAwareTitle
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_common_back
import io.github.smellouk.littlebloom.resources.feeding_common_undo
import io.github.smellouk.littlebloom.resources.feeding_fmt_date_short
import io.github.smellouk.littlebloom.resources.feeding_fmt_date_time
import io.github.smellouk.littlebloom.resources.feeding_fmt_duration_hours
import io.github.smellouk.littlebloom.resources.feeding_fmt_duration_hours_minutes
import io.github.smellouk.littlebloom.resources.feeding_fmt_duration_minutes
import io.github.smellouk.littlebloom.resources.feeding_fmt_duration_seconds
import io.github.smellouk.littlebloom.resources.feeding_fmt_months_short
import io.github.smellouk.littlebloom.resources.feeding_fmt_today
import io.github.smellouk.littlebloom.resources.feeding_fmt_weekdays_short
import io.github.smellouk.littlebloom.resources.feeding_fmt_yesterday
import io.github.smellouk.littlebloom.resources.feeding_last_finished
import io.github.smellouk.littlebloom.resources.feeding_side_left
import io.github.smellouk.littlebloom.resources.feeding_side_right
import io.github.smellouk.littlebloom.resources.feeding_spoken_hours
import io.github.smellouk.littlebloom.resources.feeding_spoken_minutes
import io.github.smellouk.littlebloom.resources.feeding_spoken_seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/*
 * Small helpers shared by feature team B's screens (home, feeding, diaper, reminders).
 */

/** View-model level ticker: re-evaluates time-derived state. Never a source of elapsed time itself. */
internal fun everySecond(): Flow<Unit> =
    flow {
        while (true) {
            emit(Unit)
            delay(1.seconds)
        }
    }

/** Duration in words: "45 s", "20 min", "2 h", "1 h 05 min" (DE: "1 Std. 05 Min."). */
@Composable
internal fun durationText(duration: Duration): String {
    val clamped = if (duration.isNegative()) Duration.ZERO else duration
    val hours = clamped.inWholeHours
    val minutes = clamped.inWholeMinutes % 60
    return when {
        clamped < 1.minutes ->
            stringResource(
                Res.string.feeding_fmt_duration_seconds,
                clamped.inWholeSeconds.toString(),
            )
        hours == 0L -> stringResource(Res.string.feeding_fmt_duration_minutes, minutes.toString())
        minutes == 0L -> stringResource(Res.string.feeding_fmt_duration_hours, hours.toString())
        else ->
            stringResource(
                Res.string.feeding_fmt_duration_hours_minutes,
                hours.toString(),
                minutes.toString().padStart(2, '0'),
            )
    }
}

/** Non-composable variant for snackbars. */
internal suspend fun durationTextSuspend(duration: Duration): String {
    val clamped = if (duration.isNegative()) Duration.ZERO else duration
    val hours = clamped.inWholeHours
    val minutes = clamped.inWholeMinutes % 60
    return when {
        clamped < 1.minutes -> getString(Res.string.feeding_fmt_duration_seconds, clamped.inWholeSeconds.toString())
        hours == 0L -> getString(Res.string.feeding_fmt_duration_minutes, minutes.toString())
        minutes == 0L -> getString(Res.string.feeding_fmt_duration_hours, hours.toString())
        else ->
            getString(
                Res.string.feeding_fmt_duration_hours_minutes,
                hours.toString(),
                minutes.toString().padStart(2, '0'),
            )
    }
}

/**
 * Elapsed time for screen readers: "7 minutes 42 seconds", "1 hour 5 minutes 12 seconds", so a
 * timer value like "7:42" isn't read as a clock time.
 */
@Composable
internal fun spokenDurationText(duration: Duration): String {
    val total = duration.inWholeSeconds.coerceAtLeast(0)
    val h = (total / SECONDS_PER_HOUR).toInt()
    val m = ((total % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE).toInt()
    val s = (total % SECONDS_PER_MINUTE).toInt()
    return buildList {
        if (h > 0) add(pluralStringResource(Res.plurals.feeding_spoken_hours, h, h))
        if (h > 0 || m > 0) add(pluralStringResource(Res.plurals.feeding_spoken_minutes, m, m))
        add(pluralStringResource(Res.plurals.feeding_spoken_seconds, s, s))
    }.joinToString(" ")
}

private const val SECONDS_PER_HOUR = 3600L
private const val SECONDS_PER_MINUTE = 60L

/** "Last finished: Left" — neutral context beside equal start choices. */
@Composable
internal fun lastFinishedText(side: BreastSide): String =
    stringResource(Res.string.feeding_last_finished, sideText(side))

/** 24 h clock in both languages: "14:30". */
internal fun timeText(time: LocalTime): String =
    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

/** "Tue 25 Nov" / "Di., 25. Nov.". */
@Composable
internal fun dateText(date: LocalDate): String {
    val weekdays = stringArrayResource(Res.array.feeding_fmt_weekdays_short)
    val months = stringArrayResource(Res.array.feeding_fmt_months_short)
    return stringResource(
        Res.string.feeding_fmt_date_short,
        weekdays.getOrElse(date.dayOfWeek.ordinal) { "" },
        date.day.toString(),
        months.getOrElse(date.month.ordinal) { "" },
    )
}

/** "Today" / "Yesterday" / "Tue 25 Nov". */
@Composable
internal fun dayText(
    date: LocalDate,
    today: LocalDate,
): String =
    when (date) {
        today -> stringResource(Res.string.feeding_fmt_today)
        today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.feeding_fmt_yesterday)
        else -> dateText(date)
    }

/** "14:30" when [dateTime] is today, otherwise "Tue 25 Nov, 14:30". */
@Composable
internal fun dateTimeText(
    dateTime: LocalDateTime,
    today: LocalDate,
): String =
    if (dateTime.date == today) {
        timeText(dateTime.time)
    } else {
        stringResource(Res.string.feeding_fmt_date_time, dateText(dateTime.date), timeText(dateTime.time))
    }

@Composable
internal fun sideText(side: BreastSide): String =
    stringResource(if (side == BreastSide.LEFT) Res.string.feeding_side_left else Res.string.feeding_side_right)

/**
 * The screens of team B live inside the main NavHost scaffold, which already pads its content for the
 * system bars (and the bottom navigation). Consume those insets so nested scaffolds don't add them
 * twice. Kept in one place so the app root can change without touching every screen.
 */
@Composable
internal fun Modifier.insetsHandledByHost(): Modifier = consumeWindowInsets(WindowInsets.systemBars)

/**
 * Top bar with the emergency action as the right-most item. Temporary until the shared top-bar
 * scaffold from the navigation package is available; keep all call sites going through here.
 */
@Composable
internal fun FeatureTopBar(
    title: String,
    onEmergency: () -> Unit,
    onBack: (() -> Unit)? = null,
    centered: Boolean = false,
    baby: BabyHeaderMode = BabyHeaderMode.NONE,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    LbTopAppBar(
        title = title,
        titleContent = titleContent ?: babyAwareTitle(title, baby),
        centered = centered,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(LbIcons.Back, contentDescription = stringResource(Res.string.feeding_common_back))
                }
            }
        },
        actions = { actions() },
        emergencyAction = { EmergencyTopBarAction(onClick = onEmergency) },
    )
}

/** A one-shot message for a snackbar, optionally with Undo. */
interface SnackbarMessage {
    /** Resolves the localized message text. */
    suspend fun text(): String

    val undoable: Boolean
}

/**
 * Shows [events] as snackbars on [hostState]. Undo snackbars stay at least
 * [LB_UNDO_SNACKBAR_MIN_MILLIS]; [onUndo] is called when the action is tapped.
 */
@Composable
internal fun <E : SnackbarMessage> SnackbarEvents(
    events: Flow<E>,
    hostState: SnackbarHostState,
    onUndo: (E) -> Unit,
) {
    val currentOnUndo by rememberUpdatedState(onUndo)
    LaunchedEffect(events, hostState) {
        events.collectLatest { event ->
            val message = event.text()
            if (event.undoable) {
                val undoLabel = getString(Res.string.feeding_common_undo)
                val result =
                    withTimeoutOrNull(LB_UNDO_SNACKBAR_MIN_MILLIS) {
                        hostState.showSnackbar(message, undoLabel, duration = SnackbarDuration.Indefinite)
                    }
                if (result == SnackbarResult.ActionPerformed) currentOnUndo(event)
            } else {
                hostState.showSnackbar(message, duration = SnackbarDuration.Short)
            }
        }
    }
}
