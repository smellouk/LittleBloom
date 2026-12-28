package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbDayHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbExtendedFab
import io.github.smellouk.littlebloom.core.designsystem.component.LbListRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_add_past
import io.github.smellouk.littlebloom.resources.feeding_common_cancel
import io.github.smellouk.littlebloom.resources.feeding_common_delete
import io.github.smellouk.littlebloom.resources.feeding_common_ok
import io.github.smellouk.littlebloom.resources.feeding_day_totals
import io.github.smellouk.littlebloom.resources.feeding_edit
import io.github.smellouk.littlebloom.resources.feeding_filter_custom
import io.github.smellouk.littlebloom.resources.feeding_filter_custom_range
import io.github.smellouk.littlebloom.resources.feeding_filter_today
import io.github.smellouk.littlebloom.resources.feeding_filter_week
import io.github.smellouk.littlebloom.resources.feeding_history_empty
import io.github.smellouk.littlebloom.resources.feeding_history_empty_body
import io.github.smellouk.littlebloom.resources.feeding_history_title
import io.github.smellouk.littlebloom.resources.feeding_pick_range
import io.github.smellouk.littlebloom.resources.feeding_row_in_progress
import io.github.smellouk.littlebloom.resources.feeding_row_no_side
import io.github.smellouk.littlebloom.resources.feeding_row_options_date
import io.github.smellouk.littlebloom.resources.feeding_row_options_today
import io.github.smellouk.littlebloom.resources.feeding_row_options_yesterday
import io.github.smellouk.littlebloom.resources.feeding_row_side_left
import io.github.smellouk.littlebloom.resources.feeding_row_side_right
import io.github.smellouk.littlebloom.resources.feeding_row_sides_both
import io.github.smellouk.littlebloom.resources.feeding_row_since_previous
import io.github.smellouk.littlebloom.resources.feeding_summary_title
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant

@Composable
fun FeedingHistoryScreen(
    state: FeedingHistoryUiState,
    onAction: (FeedingHistoryAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var showRangePicker by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = stringResource(Res.string.feeding_history_title),
                onEmergency = { onAction(FeedingHistoryAction.OpenEmergency) },
                onBack = { onAction(FeedingHistoryAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
        floatingActionButton = {
            if (!lbIsLargeFontScale()) {
                LbExtendedFab(
                    label = stringResource(Res.string.feeding_add_past),
                    icon = LbIcons.Feeding,
                    onClick = { onAction(FeedingHistoryAction.Add) },
                    modifier = Modifier.testTag(FeedingTestTags.HISTORY_ADD),
                )
            }
        },
        bottomBar = {
            if (lbIsLargeFontScale()) {
                LbPinnedBottomBar {
                    LbPrimaryButton(
                        text = stringResource(Res.string.feeding_add_past),
                        icon = LbIcons.Feeding,
                        onClick = { onAction(FeedingHistoryAction.Add) },
                        modifier = Modifier.testTag(FeedingTestTags.HISTORY_ADD),
                    )
                }
            }
        },
        snackbarHost = { LbSnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag(FeedingTestTags.HISTORY_LIST),
            contentPadding =
                PaddingValues(
                    start = LbSpacing.screenPaddingCompact,
                    end = LbSpacing.screenPaddingCompact,
                    top = LbSpacing.s2,
                    // The FAB grows with the font scale; leave room so the last row and its menu
                    // scroll fully above it.
                    bottom =
                        LbSpacing.fabListBottomPadding *
                            LocalDensity.current.fontScale.coerceAtLeast(
                                1f,
                            ) + LbSpacing.s4,
                ),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            item(key = "filter") {
                FilterChips(state, onSelect = { filter ->
                    if (filter == FeedingHistoryFilter.CUSTOM) {
                        showRangePicker = true
                    } else {
                        onAction(FeedingHistoryAction.SelectFilter(filter))
                    }
                })
            }
            item(key = "summary") {
                FeedingSummaryCard(
                    title = stringResource(Res.string.feeding_summary_title, periodText(state)),
                    count = state.count,
                    total = state.total,
                    average = state.average,
                    lastAt = state.lastAt?.time,
                    lastAtText = state.lastAt?.let { dateTimeText(it, state.today) },
                    // The suggested side lives on the Feeding tab only; history just records.
                    suggestedSide = null,
                    bottleMl = state.bottleMl,
                )
            }
            if (state.loading) item { LbLoadingState() }
            if (!state.loading && state.days.isEmpty()) {
                item(key = "empty") {
                    LbEmptyState(
                        title = stringResource(Res.string.feeding_history_empty),
                        body = stringResource(Res.string.feeding_history_empty_body),
                    )
                }
            }
            state.days.forEach { day ->
                item(key = "day-${day.date}") {
                    LbDayHeader(
                        stringResource(Res.string.feeding_day_totals, dayText(day.date, state.today), dayTotals(day)),
                        Modifier.padding(top = LbSpacing.s2),
                    )
                }
                items(day.entries, key = { it.id }) { entry ->
                    LbListRow {
                        FeedingHistoryRow(
                            entry = entry,
                            date = day.date,
                            today = state.today,
                            onEdit = { onAction(FeedingHistoryAction.Edit(entry.id)) },
                            onDelete = { onAction(FeedingHistoryAction.Delete(entry.id)) },
                        )
                    }
                }
            }
        }
    }
    if (showRangePicker) {
        RangePickerDialog(
            initialFrom = state.from,
            initialTo = state.to,
            onDismiss = { showRangePicker = false },
            onConfirm = { from, to ->
                showRangePicker = false
                onAction(FeedingHistoryAction.SetCustomRange(from, to))
            },
        )
    }
}

@Composable
private fun dayTotals(day: FeedingHistoryDayUi): String {
    val ml = day.entries.sumOf { it.bottle?.milliliters ?: 0.0 }
    return buildList {
        add(day.count.toString())
        if (day.entries.any { it.bottle == null }) add(durationText(day.total))
        if (ml > 0) add(bottleTotalText(ml))
    }.joinToString(" · ")
}

@Composable
private fun periodText(state: FeedingHistoryUiState): String =
    when (state.filter) {
        FeedingHistoryFilter.TODAY -> stringResource(Res.string.feeding_filter_today)
        FeedingHistoryFilter.WEEK -> stringResource(Res.string.feeding_filter_week)
        FeedingHistoryFilter.CUSTOM ->
            stringResource(Res.string.feeding_filter_custom_range, dateText(state.from), dateText(state.to))
    }

@Composable
private fun FilterChips(
    state: FeedingHistoryUiState,
    onSelect: (FeedingHistoryFilter) -> Unit,
) {
    val customLabel =
        if (state.filter == FeedingHistoryFilter.CUSTOM) {
            stringResource(Res.string.feeding_filter_custom_range, dateText(state.from), dateText(state.to))
        } else {
            stringResource(Res.string.feeding_filter_custom)
        }
    LbChipSet(
        options =
            listOf(
                LbChipOption(FeedingHistoryFilter.TODAY, stringResource(Res.string.feeding_filter_today)),
                LbChipOption(FeedingHistoryFilter.WEEK, stringResource(Res.string.feeding_filter_week)),
                LbChipOption(FeedingHistoryFilter.CUSTOM, customLabel),
            ),
        selected = setOf(state.filter),
        onToggle = onSelect,
    )
}

@Composable
private fun FeedingHistoryRow(
    entry: FeedingHistoryEntryUi,
    date: LocalDate,
    today: LocalDate,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val time = timeText(entry.startedAt)
    // Lead with when the feeding started, then the sides, then the start-to-start interval.
    val supporting =
        buildList {
            add(
                if (entry.bottle != null) {
                    bottleText(entry.bottle)
                } else if (entry.running) {
                    stringResource(
                        Res.string.feeding_row_in_progress,
                    )
                } else {
                    sidesText(entry.left, entry.right)
                },
            )
            entry.sincePrevious?.let { add(stringResource(Res.string.feeding_row_since_previous, durationText(it))) }
        }.joinToString("\n")
    val menuDescription =
        when (date) {
            today -> stringResource(Res.string.feeding_row_options_today, time)
            today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.feeding_row_options_yesterday, time)
            else -> stringResource(Res.string.feeding_row_options_date, dateText(date), time)
        }
    Box {
        LbTimelineRow(
            headline = time,
            time = null,
            type = LbRecordType.Feeding,
            onClick = onEdit,
            supporting = supporting,
            onMoreClick = { menuOpen = true },
            moreContentDescription = menuDescription,
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.feeding_edit)) },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            if (!entry.running) {
                DropdownMenuItem(
                    text = {
                        Text(stringResource(Res.string.feeding_common_delete), color = MaterialTheme.colorScheme.error)
                    },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

/** "L 12 min · R 8 min", "L 12 min", or "No side recorded". */
@Composable
internal fun sidesText(
    left: Duration,
    right: Duration,
): String =
    when {
        left > Duration.ZERO && right > Duration.ZERO ->
            stringResource(Res.string.feeding_row_sides_both, durationText(left), durationText(right))
        left > Duration.ZERO -> stringResource(Res.string.feeding_row_side_left, durationText(left))
        right > Duration.ZERO -> stringResource(Res.string.feeding_row_side_right, durationText(right))
        else -> stringResource(Res.string.feeding_row_no_side)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangePickerDialog(
    initialFrom: LocalDate,
    initialTo: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
) {
    val pickerState =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialFrom.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            initialSelectedEndDateMillis = initialTo.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            LbTextButton(
                stringResource(Res.string.feeding_common_ok),
                onClick = {
                    val start = pickerState.selectedStartDateMillis
                    if (start != null) {
                        val end = pickerState.selectedEndDateMillis ?: start
                        onConfirm(start.toUtcDate(), end.toUtcDate())
                    } else {
                        onDismiss()
                    }
                },
            )
        },
        dismissButton = { LbTextButton(stringResource(Res.string.feeding_common_cancel), onClick = onDismiss) },
    ) {
        DateRangePicker(
            state = pickerState,
            title = {
                Text(
                    stringResource(Res.string.feeding_pick_range),
                    modifier = Modifier.padding(start = LbSpacing.s6, top = LbSpacing.s4),
                )
            },
            modifier = Modifier.weight(1f),
        )
    }
}

/** Date pickers work in UTC midnight millis. */
internal fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
