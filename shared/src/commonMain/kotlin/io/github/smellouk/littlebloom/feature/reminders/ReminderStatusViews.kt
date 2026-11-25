package io.github.smellouk.littlebloom.feature.reminders

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionBanner
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionBannerCompact
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionProblem
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderState
import io.github.smellouk.littlebloom.core.domain.reminder.NoReminderReason
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import io.github.smellouk.littlebloom.feature.feeding.dateTimeText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.reminders_action_add_time
import io.github.smellouk.littlebloom.resources.reminders_action_resume
import io.github.smellouk.littlebloom.resources.reminders_action_set_up
import io.github.smellouk.littlebloom.resources.reminders_action_turn_on
import io.github.smellouk.littlebloom.resources.reminders_banner_check
import io.github.smellouk.littlebloom.resources.reminders_banner_footnote
import io.github.smellouk.littlebloom.resources.reminders_banner_open_settings
import io.github.smellouk.littlebloom.resources.reminders_banner_summary
import io.github.smellouk.littlebloom.resources.reminders_banner_title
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
import io.github.smellouk.littlebloom.resources.reminders_line_snoozed
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the card's inline action does; the caller maps it to navigation or a view-model action. */
enum class ReminderCardAction { SetUp, TurnOn, Resume, AddTime }

/**
 * The reminder card for [status] (schedule state only). Tapping the card opens Reminder settings
 * via [onOpenSettings]; the inline action goes to [onAction].
 */
@Composable
fun ReminderStatusCard(
    status: ReminderStatus,
    today: LocalDate,
    onAction: (ReminderCardAction) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val line = status.line
    val state =
        when (line) {
            ReminderLine.NotSetUp -> LbReminderState.NotSetUp
            ReminderLine.Off -> LbReminderState.Off
            is ReminderLine.Paused -> LbReminderState.Paused
            is ReminderLine.Scheduled -> LbReminderState.Scheduled
            is ReminderLine.NoneScheduled -> LbReminderState.NoneScheduled
        }
    val text =
        when (line) {
            ReminderLine.NotSetUp -> stringResource(Res.string.reminders_line_not_set_up)
            ReminderLine.Off -> stringResource(Res.string.reminders_line_off)
            is ReminderLine.Paused -> stringResource(Res.string.reminders_line_paused, dateTimeText(line.until, today))
            is ReminderLine.Scheduled ->
                stringResource(
                    Res.string.reminders_line_scheduled,
                    dateTimeText(line.at, today),
                )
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
    val action =
        when (line) {
            ReminderLine.NotSetUp -> ReminderCardAction.SetUp
            ReminderLine.Off -> ReminderCardAction.TurnOn
            is ReminderLine.Paused -> ReminderCardAction.Resume
            is ReminderLine.NoneScheduled -> if (line.fixedTimesMode) ReminderCardAction.AddTime else null
            is ReminderLine.Scheduled -> null
        }
    LbReminderCard(
        state = state,
        text = text,
        modifier = modifier,
        actionLabel = action?.let { stringResource(it.label()) },
        onAction = action?.let { { onAction(it) } },
        snoozedText =
            status.snoozedUntil?.let {
                stringResource(
                    Res.string.reminders_line_snoozed,
                    dateTimeText(it, today),
                )
            },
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

/** Compact delivery banner for Home: title + "2 settings to check" + [Check]. */
@Composable
fun ReminderDeliveryBannerCompact(
    issues: List<ReminderIssue>,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LbPermissionBannerCompact(
        title = stringResource(Res.string.reminders_banner_title),
        summary = pluralStringResource(Res.plurals.reminders_banner_summary, issues.size, issues.size),
        actionLabel = stringResource(Res.string.reminders_banner_check),
        onAction = onCheck,
        modifier = modifier,
    )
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
