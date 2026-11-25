package io.github.smellouk.littlebloom.feature.reminders

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionBanner
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionProblem
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderContent
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderState
import io.github.smellouk.littlebloom.core.domain.reminder.NoReminderReason
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.feature.feeding.dateTimeText
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.reminders_action_add_time
import io.github.smellouk.littlebloom.resources.reminders_action_resume
import io.github.smellouk.littlebloom.resources.reminders_action_set_up
import io.github.smellouk.littlebloom.resources.reminders_action_turn_on
import io.github.smellouk.littlebloom.resources.reminders_banner_footnote
import io.github.smellouk.littlebloom.resources.reminders_banner_open_settings
import io.github.smellouk.littlebloom.resources.reminders_banner_summary
import io.github.smellouk.littlebloom.resources.reminders_banner_title
import io.github.smellouk.littlebloom.resources.reminders_check_settings
import io.github.smellouk.littlebloom.resources.reminders_issue_battery
import io.github.smellouk.littlebloom.resources.reminders_issue_channel_muted
import io.github.smellouk.littlebloom.resources.reminders_issue_exact_alarms
import io.github.smellouk.littlebloom.resources.reminders_issue_full_screen
import io.github.smellouk.littlebloom.resources.reminders_issue_notifications
import io.github.smellouk.littlebloom.resources.reminders_line_after_this_feeding
import io.github.smellouk.littlebloom.resources.reminders_line_no_feeding_yet
import io.github.smellouk.littlebloom.resources.reminders_line_no_times
import io.github.smellouk.littlebloom.resources.reminders_line_none_scheduled
import io.github.smellouk.littlebloom.resources.reminders_line_not_set_up
import io.github.smellouk.littlebloom.resources.reminders_line_off
import io.github.smellouk.littlebloom.resources.reminders_line_paused
import io.github.smellouk.littlebloom.resources.reminders_line_scheduled
import io.github.smellouk.littlebloom.resources.reminders_line_scheduled_alongside
import io.github.smellouk.littlebloom.resources.reminders_line_snoozed
import io.github.smellouk.littlebloom.resources.reminders_qualifier_full_screen
import io.github.smellouk.littlebloom.resources.reminders_qualifier_late
import io.github.smellouk.littlebloom.resources.reminders_qualifier_notifications
import io.github.smellouk.littlebloom.resources.reminders_qualifier_sound
import io.github.smellouk.littlebloom.resources.reminders_when_today
import io.github.smellouk.littlebloom.resources.reminders_when_tomorrow
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the card's inline action does; the caller maps it to navigation or a view-model action. */
enum class ReminderCardAction { SetUp, TurnOn, Resume, AddTime }

/** "today 14:40", "tomorrow 01:30", otherwise "Tue 25 Nov, 14:30". */
@Composable
internal fun whenText(
    dateTime: LocalDateTime,
    today: LocalDate,
): String =
    when (dateTime.date) {
        today -> stringResource(Res.string.reminders_when_today, timeText(dateTime.time))
        today.plus(DatePeriod(days = 1)) -> stringResource(Res.string.reminders_when_tomorrow, timeText(dateTime.time))
        else -> dateTimeText(dateTime, today)
    }

/**
 * The reminder content for [status]: the schedule (nearest alert first), plus the delivery
 * qualifier ("May ring late") whenever reminders are on and the phone may not deliver them. With
 * [onCheckSettings] the qualifier is the compact banner ("2 settings to check" + "Check
 * settings"); pass `null` where the full banner with per-problem links is already shown.
 */
@Composable
fun reminderContent(
    status: ReminderStatus,
    today: LocalDate,
    onAction: (ReminderCardAction) -> Unit,
    onCheckSettings: (() -> Unit)?,
    showQualifier: Boolean = true,
): LbReminderContent {
    val line = status.line
    val state =
        when (line) {
            ReminderLine.NotSetUp -> LbReminderState.NotSetUp
            ReminderLine.Off -> LbReminderState.Off
            is ReminderLine.Paused -> LbReminderState.Paused
            is ReminderLine.Scheduled -> LbReminderState.Scheduled
            is ReminderLine.NoneScheduled -> LbReminderState.NoneScheduled
        }
    val snoozed = status.snoozedUntil
    // A snoozed alert and the planned reminder are two different alerts: label each, nearest first.
    val timed: List<Pair<LocalDateTime, String>> =
        buildList {
            if (snoozed != null) {
                add(snoozed to stringResource(Res.string.reminders_line_snoozed, whenText(snoozed, today)))
            }
            if (line is ReminderLine.Scheduled) {
                val label =
                    if (snoozed !=
                        null
                    ) {
                        Res.string.reminders_line_scheduled_alongside
                    } else {
                        Res.string.reminders_line_scheduled
                    }
                add(line.at to stringResource(label, whenText(line.at, today)))
            }
        }.sortedBy { it.first }
    val stateText: String? =
        when (line) {
            ReminderLine.NotSetUp -> stringResource(Res.string.reminders_line_not_set_up)
            ReminderLine.Off -> stringResource(Res.string.reminders_line_off)
            is ReminderLine.Paused -> stringResource(Res.string.reminders_line_paused, whenText(line.until, today))
            is ReminderLine.Scheduled -> null
            is ReminderLine.NoneScheduled ->
                stringResource(
                    when {
                        line.fixedTimesMode -> Res.string.reminders_line_no_times
                        line.reason == NoReminderReason.NO_FEEDING_YET -> Res.string.reminders_line_no_feeding_yet
                        line.reason == NoReminderReason.FEEDING_RUNNING -> Res.string.reminders_line_after_this_feeding
                        else -> Res.string.reminders_line_none_scheduled
                    },
                )
        }
    val lines =
        if (line is ReminderLine.Scheduled) {
            timed.map { it.second }
        } else {
            listOfNotNull(stateText) + timed.map { it.second }
        }
    val action =
        when (line) {
            ReminderLine.NotSetUp -> ReminderCardAction.SetUp
            ReminderLine.Off -> ReminderCardAction.TurnOn
            is ReminderLine.Paused -> ReminderCardAction.Resume
            is ReminderLine.NoneScheduled -> if (line.fixedTimesMode) ReminderCardAction.AddTime else null
            is ReminderLine.Scheduled -> null
        }
    val qualifier = status.issues.takeIf { showQualifier && status.showDeliveryProblems }?.let { qualifierFor(it) }
    return LbReminderContent(
        state = state,
        lines = lines,
        qualifier = qualifier?.let { stringResource(it) },
        qualifierDetail =
            if (qualifier != null && onCheckSettings != null) {
                pluralStringResource(Res.plurals.reminders_banner_summary, status.issues.size, status.issues.size)
            } else {
                null
            },
        qualifierActionLabel =
            if (qualifier != null &&
                onCheckSettings != null
            ) {
                stringResource(Res.string.reminders_check_settings)
            } else {
                null
            },
        onQualifierAction = onCheckSettings.takeIf { qualifier != null },
        actionLabel = action?.let { stringResource(it.label()) },
        onAction = action?.let { { onAction(it) } },
    )
}

/** The one caveat that matters most for "will it ring?", in plain words. */
private fun qualifierFor(issues: List<ReminderIssue>): StringResource? =
    when {
        ReminderIssue.NOTIFICATIONS_DISABLED in issues -> Res.string.reminders_qualifier_notifications
        ReminderIssue.CHANNEL_MUTED in issues -> Res.string.reminders_qualifier_sound
        ReminderIssue.EXACT_ALARMS_DENIED in issues || ReminderIssue.BATTERY_OPTIMIZED in issues ->
            Res.string.reminders_qualifier_late
        ReminderIssue.FULL_SCREEN_DENIED in issues -> Res.string.reminders_qualifier_full_screen
        else -> null
    }

/**
 * The reminder card for [status]. Tapping the card opens Reminder settings via [onOpenSettings]
 * (also the target of "Check settings"); the inline action goes to [onAction]. Pass
 * `onOpenSettings = null` where the card is shown on Reminder settings itself.
 */
@Composable
fun ReminderStatusCard(
    status: ReminderStatus,
    today: LocalDate,
    onAction: (ReminderCardAction) -> Unit,
    onOpenSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onCheckSettings: (() -> Unit)? = null,
    showQualifier: Boolean = true,
) {
    LbReminderCard(
        content = reminderContent(status, today, onAction, onCheckSettings, showQualifier),
        modifier = modifier,
        onClick = onOpenSettings,
    )
}

private fun ReminderCardAction.label(): StringResource =
    when (this) {
        ReminderCardAction.SetUp -> Res.string.reminders_action_set_up
        ReminderCardAction.TurnOn -> Res.string.reminders_action_turn_on
        ReminderCardAction.Resume -> Res.string.reminders_action_resume
        ReminderCardAction.AddTime -> Res.string.reminders_action_add_time
    }

/** Full delivery banner (Feeding tab, Reminder settings): one row per problem with its own deep link. */
@Composable
fun ReminderDeliveryBanner(
    issues: List<ReminderIssue>,
    onOpenSettings: (ReminderIssue) -> Unit,
    modifier: Modifier = Modifier,
    showFootnote: Boolean = false,
) {
    val openLabel = stringResource(Res.string.reminders_banner_open_settings)
    LbPermissionBanner(
        title = stringResource(Res.string.reminders_banner_title),
        problems =
            issues.map { issue ->
                LbPermissionProblem(stringResource(issue.description()), openLabel) { onOpenSettings(issue) }
            },
        modifier = modifier,
        footnote = if (showFootnote) stringResource(Res.string.reminders_banner_footnote) else null,
    )
}

internal fun ReminderIssue.description(): StringResource =
    when (this) {
        ReminderIssue.NOTIFICATIONS_DISABLED -> Res.string.reminders_issue_notifications
        ReminderIssue.EXACT_ALARMS_DENIED -> Res.string.reminders_issue_exact_alarms
        ReminderIssue.CHANNEL_MUTED -> Res.string.reminders_issue_channel_muted
        ReminderIssue.FULL_SCREEN_DENIED -> Res.string.reminders_issue_full_screen
        ReminderIssue.BATTERY_OPTIMIZED -> Res.string.reminders_issue_battery
    }
