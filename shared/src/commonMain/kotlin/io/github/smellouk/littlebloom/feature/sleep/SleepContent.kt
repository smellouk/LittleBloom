package io.github.smellouk.littlebloom.feature.sleep

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbDayHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbListRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSectionHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.InsetListContent
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.insetItem
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_edit
import io.github.smellouk.littlebloom.resources.c_more_options_for
import io.github.smellouk.littlebloom.resources.feeding_pause
import io.github.smellouk.littlebloom.resources.feeding_resume
import io.github.smellouk.littlebloom.resources.sleep_bars_caption
import io.github.smellouk.littlebloom.resources.sleep_day_total
import io.github.smellouk.littlebloom.resources.sleep_during_feed
import io.github.smellouk.littlebloom.resources.sleep_elapsed_hms
import io.github.smellouk.littlebloom.resources.sleep_elapsed_ms
import io.github.smellouk.littlebloom.resources.sleep_empty_day
import io.github.smellouk.littlebloom.resources.sleep_last_7_days
import io.github.smellouk.littlebloom.resources.sleep_running_since
import io.github.smellouk.littlebloom.resources.sleep_see_all
import io.github.smellouk.littlebloom.resources.sleep_sleeping_now
import io.github.smellouk.littlebloom.resources.sleep_start
import io.github.smellouk.littlebloom.resources.sleep_stop
import io.github.smellouk.littlebloom.resources.sleep_timer_description
import io.github.smellouk.littlebloom.resources.sleep_timer_paused
import io.github.smellouk.littlebloom.resources.sleep_today
import io.github.smellouk.littlebloom.resources.sleep_today_running
import io.github.smellouk.littlebloom.resources.sleep_week_bar_description
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** Sleep section of the Growth tab (SCREENS.md §9b). */
internal fun LazyListScope.sleepContent(
    state: SleepUiState,
    onAction: (SleepAction) -> Unit,
    formats: LbFormats,
    onEdit: (RecordId) -> Unit,
    onHistory: () -> Unit,
) {
    if (state.loading) {
        insetItem { LbLoadingState() }
        return
    }
    insetItem(key = "sleep-timer") { SleepTimerCard(state, onAction, formats) }
    insetItem(key = "sleep-summary") {
        Text(
            fill(
                stringResource(
                    if (state.runningSince != null) Res.string.sleep_today_running else Res.string.sleep_today,
                ),
                formats.duration(state.todayTotal),
            ),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(vertical = LbSpacing.s2),
        )
    }
    insetItem(key = "sleep-week") {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            LbSectionHeader(stringResource(Res.string.sleep_last_7_days))
            Text(
                stringResource(Res.string.sleep_bars_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WeekBars(state.week, state.selectedDay, formats) { onAction(SleepAction.SelectDay(it)) }
        }
    }
    insetItem(key = "sleep-day-header") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                LbDayHeader(formats.dayHeader(state.selectedDay, state.today))
                Text(
                    fill(stringResource(Res.string.sleep_day_total), formats.duration(state.selectedTotal)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LbTextButton(stringResource(Res.string.sleep_see_all), onClick = onHistory)
        }
    }
    if (state.sessions.isEmpty()) {
        insetItem(key = "sleep-empty") {
            Text(
                stringResource(Res.string.sleep_empty_day),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = LbSpacing.s3),
            )
        }
    } else {
        items(state.sessions, key = { "sleep-${it.id.value}" }) { row ->
            LbListRow {
                InsetListContent {
                    SleepSessionRow(
                        row,
                        formats,
                        onClick = { onEdit(row.id) },
                        onDelete = { onAction(SleepAction.Delete(row.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepTimerCard(
    state: SleepUiState,
    onAction: (SleepAction) -> Unit,
    formats: LbFormats,
) {
    val role = LittleBloomTheme.colors.sleep
    val since = state.runningSince
    val sleepingFor = stringResource(Res.string.sleep_timer_description)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (since != null) role.container else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (since != null) role.onContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (since != null) {
                Text(
                    stringResource(
                        if (state.paused) Res.string.sleep_timer_paused else Res.string.sleep_sleeping_now,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                // Units in words ("42 min 10 sec"), never a bare "42:10" that could mean hours.
                val elapsed = elapsedWithUnits(state.runningElapsed)
                Text(
                    elapsed,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier.testTag("sleep_elapsed").clearAndSetSemantics {
                            contentDescription = fill(sleepingFor, elapsed)
                        },
                )
                Text(
                    fill(stringResource(Res.string.sleep_running_since), formats.time(since.time)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                LbSecondaryButton(
                    stringResource(if (state.paused) Res.string.feeding_resume else Res.string.feeding_pause),
                    onClick = { onAction(SleepAction.SetPaused(!state.paused)) },
                    icon = if (state.paused) LbIcons.Resume else LbIcons.Pause,
                    enabled = !state.paused || !state.feedingRunning,
                    border = BorderStroke(1.dp, role.onContainer),
                    modifier = Modifier.testTag("sleep_pause_resume"),
                )
                LbPrimaryButton(
                    stringResource(Res.string.sleep_stop),
                    onClick = { onAction(SleepAction.Stop) },
                    icon = LbIcons.Stop,
                    modifier = Modifier.testTag("sleep_stop"),
                )
            } else {
                LbPrimaryButton(
                    stringResource(Res.string.sleep_start),
                    onClick = { onAction(SleepAction.Start) },
                    icon = LbIcons.Sleep,
                    enabled = !state.feedingRunning,
                    modifier = Modifier.testTag("sleep_start"),
                )
                if (state.feedingRunning) Text(stringResource(Res.string.sleep_during_feed))
            }
        }
    }
}

/** One bar per day with its value written above (never colour-only); tap selects the day. */
@Composable
private fun WeekBars(
    week: List<SleepDayTotal>,
    selected: kotlinx.datetime.LocalDate,
    formats: LbFormats,
    onSelect: (kotlinx.datetime.LocalDate) -> Unit,
) {
    val role = LittleBloomTheme.colors.sleep
    val colors = MaterialTheme.colorScheme
    // Whole minutes, like the labels: a few seconds must not draw a full bar labelled "0:00".
    val maxMinutes = week.maxOfOrNull { it.duration.inWholeMinutes } ?: 0L
    val description = stringResource(Res.string.sleep_week_bar_description)
    // Seven "14:20" labels must fit one line each: cap their growth at large font sizes. The full
    // value is in each bar's description and in the selected day's total below.
    val fontScale = LocalDensity.current.fontScale
    val small = MaterialTheme.typography.labelSmall
    val barLabelStyle = small.copy(fontSize = small.fontSize * (minOf(fontScale, MAX_BAR_LABEL_SCALE) / fontScale))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
        week.forEach { day ->
            val isSelected = day.date == selected
            val fraction = if (maxMinutes > 0) day.duration.inWholeMinutes.toFloat() / maxMinutes else 0f
            Column(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(day.date) })
                    .background(
                        if (isSelected) colors.surfaceContainerHigh else colors.surface,
                    ).padding(vertical = LbSpacing.s2)
                    .clearAndSetSemantics {
                        contentDescription =
                            fill(
                                description,
                                formats.weekdayShort(day.date),
                                formats.dateShort(day.date),
                                formats.duration(day.duration),
                            )
                        this.selected = isSelected
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
            ) {
                Text(
                    compact(day.duration),
                    style = barLabelStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
                Box(Modifier.height(BAR_MAX), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth(BAR_WIDTH_FRACTION)
                            .heightIn(min = 2.dp)
                            .height(BAR_MAX * fraction)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(
                                if (isSelected) role.accent else role.accent.copy(alpha = UNSELECTED_BAR_ALPHA),
                            ),
                    )
                }
                Text(
                    formats.weekdayShort(day.date),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** "42 min 10 sec" or "1 h 02 min 10 sec" for the running timer. */
@Composable
private fun elapsedWithUnits(elapsed: Duration): String {
    val total = elapsed.inWholeSeconds.coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) {
        fill(stringResource(Res.string.sleep_elapsed_hms), h.toString(), m.toString().padStart(2, '0'), s)
    } else {
        fill(stringResource(Res.string.sleep_elapsed_ms), m.toString(), s)
    }
}

/** "9:20" (h:mm) for bar labels where a full duration doesn't fit. */
private fun compact(duration: Duration): String {
    val minutes = duration.inWholeMinutes
    return "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
}

@Composable
internal fun SleepSessionRow(
    row: SleepRow,
    formats: LbFormats,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    var menu by remember { mutableStateOf(false) }
    val end = row.end
    val range =
        if (end != null) {
            "${formats.time(row.start.time)}–${formats.time(end.time)}"
        } else {
            fill(stringResource(Res.string.sleep_running_since), formats.time(row.start.time))
        }
    Box {
        LbTimelineRow(
            headline = formats.duration(row.duration),
            time = range,
            type = LbRecordType.Sleep,
            onClick = onClick,
            supporting = row.note,
            onMoreClick = onDelete?.let { { menu = true } },
            moreContentDescription =
                fill(stringResource(Res.string.c_more_options_for), "${formats.duration(row.duration)}, $range"),
        )
        if (onDelete != null) {
            Box(Modifier.align(Alignment.TopEnd)) {
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.c_edit)) }, onClick = {
                        menu = false
                        onClick()
                    })
                    DropdownMenuItem(text = { Text(stringResource(Res.string.c_delete)) }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
    }
}

private val BAR_MAX = 96.dp
private const val MAX_BAR_LABEL_SCALE = 1.3f
private const val BAR_WIDTH_FRACTION = 0.6f
private const val UNSELECTED_BAR_ALPHA = 0.55f
