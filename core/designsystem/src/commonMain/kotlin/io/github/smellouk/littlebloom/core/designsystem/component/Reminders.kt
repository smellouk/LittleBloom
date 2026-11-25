package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/** Schedule states of the reminder card (DESIGN_SYSTEM.md §8.7). Picks the icon and emphasis. */
public enum class LbReminderState {
    /** "Next feeding reminder · 14:30" — `alarm`. */
    Scheduled,

    /** "Reminders not set up · Set up" — `alarm`, with action. */
    NotSetUp,

    /** "Reminders are off · Turn on" — `alarm_off`, muted. */
    Off,

    /** "Paused until 06:00 · Resume" — `pause_circle`. */
    Paused,

    /** "No reminder scheduled · set after the next feeding" — `alarm_off`. */
    NoneScheduled,
}

/**
 * What the reminder card says. [lines] are the schedule, nearest alert first ("Snoozed alert:
 * today 14:40", "Scheduled reminder: tomorrow 01:30"). [qualifier] is the delivery caveat shown
 * right under them when the phone may not deliver ("Sound may be blocked"), with
 * [qualifierDetail] ("2 settings to check") and [qualifierActionLabel] ("Check settings"), as a
 * warning strip inside the card — this is the compact delivery banner, so nothing is repeated
 * elsewhere. Copy never says "due", "overdue" or "late".
 *
 * @param actionLabel e.g. "Set up", "Turn on", "Resume"; `null` hides the button.
 */
@Immutable
public data class LbReminderContent(
    val state: LbReminderState,
    val lines: List<String>,
    val qualifier: String? = null,
    val qualifierDetail: String? = null,
    val qualifierActionLabel: String? = null,
    val onQualifierAction: (() -> Unit)? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/**
 * The reminder content without its own card, e.g. as a row inside Home's feeding card. With
 * [onClick] the text part opens Reminder settings (chevron shown); the action buttons stay
 * separate controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun LbReminderRow(
    content: LbReminderContent,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val icon =
        when (content.state) {
            LbReminderState.Scheduled, LbReminderState.NotSetUp -> LbIcons.Reminder
            LbReminderState.Off, LbReminderState.NoneScheduled -> LbIcons.ReminderOff
            LbReminderState.Paused -> LbIcons.ReminderPaused
        }
    val iconTint =
        when (content.state) {
            LbReminderState.Scheduled, LbReminderState.Paused -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val warning = LittleBloomTheme.colors.warning
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = LbSizes.minTouchTarget + LbSpacing.s4)
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(start = LbSpacing.s4, end = LbSpacing.s3, top = LbSpacing.s3, bottom = LbSpacing.s3)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint)
            Column(Modifier.weight(1f)) {
                content.lines.forEachIndexed { index, line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyLarge,
                        color =
                            if (index == 0) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
            }
            if (onClick != null) LbChevron()
        }
        if (content.actionLabel != null && content.onAction != null) {
            Row(
                Modifier.fillMaxWidth().padding(
                    start = LbSpacing.s10 + LbSpacing.s1,
                    end = LbSpacing.s2,
                    bottom = LbSpacing.s2,
                ),
            ) {
                LbTextButton(content.actionLabel, onClick = content.onAction)
            }
        }
        if (content.qualifier != null) {
            Surface(
                Modifier.fillMaxWidth().padding(start = LbSpacing.s3, end = LbSpacing.s3, bottom = LbSpacing.s3),
                shape = MaterialTheme.shapes.medium,
                color = warning.container,
                contentColor = warning.onContainer,
            ) {
                FlowRow(
                    Modifier.padding(horizontal = LbSpacing.s3, vertical = LbSpacing.s2),
                    horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                    verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                    ) {
                        Icon(
                            LbIcons.Warning,
                            contentDescription = null,
                            tint = warning.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(content.qualifier, style = MaterialTheme.typography.titleSmall)
                            if (content.qualifierDetail != null) {
                                Text(content.qualifierDetail, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (content.qualifierActionLabel != null && content.onQualifierAction != null) {
                        WarningActionButton(
                            content.qualifierActionLabel,
                            warning.onContainer,
                            content.onQualifierAction,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reminder card: what the app has scheduled, with the delivery caveat inside it. Tappable cards
 * ([onClick]) get [lbInteractiveBorder] and a chevron.
 */
@Composable
public fun LbReminderCard(
    content: LbReminderContent,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (onClick != null) lbInteractiveBorder() else null,
    ) {
        LbReminderRow(content, onClick = onClick)
    }
}

/**
 * One delivery problem in the full [LbPermissionBanner], with its own deep link.
 *
 * @param description names the exact problem ("Exact alarms are not allowed").
 * @param actionLabel "Open settings" / "Einstellungen öffnen".
 */
@Immutable
public data class LbPermissionProblem(
    val description: String,
    val actionLabel: String,
    val onAction: () -> Unit,
)

/**
 * Delivery banner, full form (Feeding tab, Reminder settings): `warningContainer`, `warning` icon,
 * `large` shape, one row per problem. Not dismissible while the problem exists; never error red.
 *
 * @param title "Reminders may not ring" / "Erinnerungen klingeln eventuell nicht".
 * @param footnote e.g. the always-visible "Silent mode, Do Not Disturb…" note.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun LbPermissionBanner(
    title: String,
    problems: List<LbPermissionProblem>,
    modifier: Modifier = Modifier,
    footnote: String? = null,
) {
    val role = LittleBloomTheme.colors.warning
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
    ) {
        Column(Modifier.padding(LbSpacing.s4), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                Icon(LbIcons.Warning, contentDescription = null, tint = role.accent)
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            problems.forEachIndexed { index, problem ->
                if (index > 0) HorizontalDivider(color = role.onContainer.copy(alpha = 0.2f))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                    verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        problem.description,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    WarningActionButton(problem.actionLabel, role.onContainer, problem.onAction)
                }
            }
            if (footnote != null) {
                Text(footnote, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * Delivery banner, compact form (Home, placed after the feeding card): title + summary
 * ("2 settings to check") + one `[Check]` button (48 dp) to Reminder settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun LbPermissionBannerCompact(
    title: String,
    summary: String?,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val role = LittleBloomTheme.colors.warning
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = role.container,
        contentColor = role.onContainer,
    ) {
        FlowRow(
            Modifier.padding(LbSpacing.s4),
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                Icon(LbIcons.Warning, contentDescription = null, tint = role.accent)
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            WarningActionButton(actionLabel, role.onContainer, onAction)
        }
    }
}

@Composable
private fun WarningActionButton(label: String, color: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = LbSizes.minTouchTarget),
        border = BorderStroke(1.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Preview
@Composable
private fun RemindersPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            LbReminderCard(
                LbReminderContent(
                    LbReminderState.Scheduled,
                    listOf("Snoozed alert: today 14:40", "Scheduled reminder: tomorrow 01:30"),
                    qualifier = "Sound may be blocked",
                    qualifierActionLabel = "Check settings",
                    onQualifierAction = {},
                ),
                onClick = {},
            )
            LbPermissionBannerCompact("Reminders may not ring", "2 settings to check", "Check", onAction = {})
            LbPermissionBanner(
                "Reminders may not ring",
                listOf(LbPermissionProblem("Notifications are off", "Open settings") {}),
            )
        }
    }
}
