package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignMasthead
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbRunningChip
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimerDisplay
import io.github.smellouk.littlebloom.core.designsystem.component.keepMastheadAttached
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.babies.babyAwareTitle
import io.github.smellouk.littlebloom.feature.reminders.ReminderDeliveryBanner
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatusCard
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_add_note
import io.github.smellouk.littlebloom.resources.feeding_add_past
import io.github.smellouk.littlebloom.resources.feeding_common_note
import io.github.smellouk.littlebloom.resources.feeding_long_running
import io.github.smellouk.littlebloom.resources.feeding_note_saved_hint
import io.github.smellouk.littlebloom.resources.feeding_open_history
import io.github.smellouk.littlebloom.resources.feeding_started_at
import io.github.smellouk.littlebloom.resources.feeding_status_paused
import io.github.smellouk.littlebloom.resources.feeding_status_running
import io.github.smellouk.littlebloom.resources.feeding_status_running_no_side
import io.github.smellouk.littlebloom.resources.feeding_summary_today
import io.github.smellouk.littlebloom.resources.feeding_timer_description
import io.github.smellouk.littlebloom.resources.feeding_timer_description_no_side
import io.github.smellouk.littlebloom.resources.feeding_timer_description_paused
import io.github.smellouk.littlebloom.resources.feeding_title
import io.github.smellouk.littlebloom.resources.feeding_total_time
import io.github.smellouk.littlebloom.resources.redesign_feeding_intro
import io.github.smellouk.littlebloom.resources.redesign_hide_summary
import io.github.smellouk.littlebloom.resources.redesign_show_summary
import org.jetbrains.compose.resources.stringResource

/** Feeding tab: the running timer while a feeding runs, otherwise the idle overview (SCREENS.md §3). */
@Composable
fun FeedingScreen(
    state: FeedingUiState,
    onAction: (FeedingAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val running = state.running
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = null,
                artwork = DesignArt.Night,
                artworkScrollState = scrollState,
                onEmergency = { onAction(FeedingAction.OpenEmergency) },
            )
        },
        bottomBar = {
            if (running != null) {
                FeedingControlsBar(
                    side = running.side,
                    paused = running.paused,
                    onSwitch = { onAction(FeedingAction.SwitchSide) },
                    onPauseResume = { onAction(FeedingAction.PauseResume) },
                    onStop = { onAction(FeedingAction.Stop) },
                )
            } else {
                FeedingStartBar(state.suggestedSide?.opposite, onStart = { onAction(FeedingAction.Start(it)) })
            }
        },
        snackbarHost = { LbSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .keepMastheadAttached()
                .verticalScroll(scrollState),
        ) {
            val title = stringResource(Res.string.feeding_title)
            DesignMasthead(
                title = title,
                art = DesignArt.Night,
                titleContent = babyAwareTitle(title, BabyHeaderMode.SWITCH),
            )
            Column(
                Modifier.padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s4),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap),
            ) {
                if (running != null) {
                    RunningTimerContent(running, state.note, onAction)
                } else {
                    Text(stringResource(Res.string.redesign_feeding_intro), style = MaterialTheme.typography.bodyLarge)
                    IdleContent(state, onAction)
                }
            }
        }
    }
}

@Composable
private fun RunningTimerContent(
    running: RunningFeedingUi,
    note: String,
    onAction: (FeedingAction) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow,
                MaterialTheme.shapes.large,
            ).padding(LbSpacing.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
    ) {
        val side = running.side
        val status =
            when {
                running.paused -> stringResource(Res.string.feeding_status_paused)
                side == null -> stringResource(Res.string.feeding_status_running_no_side)
                else -> stringResource(Res.string.feeding_status_running, sideText(side))
            }
        LbRunningChip(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        val totalText = spokenDurationText(running.total)
        LbTimerDisplay(
            elapsed = running.total,
            contentDescription =
                when {
                    running.paused ->
                        stringResource(Res.string.feeding_timer_description_paused, totalText)
                    side == null -> stringResource(Res.string.feeding_timer_description_no_side, totalText)
                    else -> stringResource(Res.string.feeding_timer_description, sideText(side), totalText)
                },
        )
        Text(
            stringResource(Res.string.feeding_total_time),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FeedingSideButtons(running, onSelectSide = { onAction(FeedingAction.SelectSide(it)) })
        Text(
            stringResource(Res.string.feeding_started_at, timeText(running.startedAt)),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth(),
        )
        if (running.longRunning && !running.paused) {
            Text(
                stringResource(Res.string.feeding_long_running),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // The note stays out of the way while holding the baby; it opens on demand.
        var noteOpen by rememberSaveable { mutableStateOf(false) }
        if (noteOpen || note.isNotEmpty()) {
            LbTextField(
                value = note,
                onValueChange = { onAction(FeedingAction.NoteChanged(it)) },
                label = stringResource(Res.string.feeding_common_note),
                supportingText = stringResource(Res.string.feeding_note_saved_hint),
                singleLine = false,
                modifier = Modifier.testTag(FeedingTestTags.NOTE),
            )
        } else {
            Box(Modifier.fillMaxWidth()) {
                LbTextButton(
                    stringResource(Res.string.feeding_add_note),
                    onClick = { noteOpen = true },
                    icon = LbIcons.Observation,
                    modifier = Modifier.testTag(FeedingTestTags.ADD_NOTE),
                )
            }
        }
    }
}

/**
 * Idle Feeding tab (SCREENS.md §3). The Start left / Start right controls with "Last finished" are
 * pinned at the bottom, visible on arrival; above them: the suggested-side explanation with
 * today's numbers, the reminder state with exactly one delivery warning, then history and
 * "Add past feeding".
 */
@Composable
private fun IdleContent(
    state: FeedingUiState,
    onAction: (FeedingAction) -> Unit,
) {
    var summaryExpanded by rememberSaveable { mutableStateOf(false) }
    if (summaryExpanded) {
        FeedingSummaryCard(
            title = stringResource(Res.string.feeding_summary_today),
            modifier = Modifier.testTag("feeding_summary"),
            count = state.summary.count,
            total = state.summary.total,
            average = state.summary.average,
            lastAt = state.summary.lastAt,
            suggestedSide = state.suggestedSide,
        )
    }
    LbTextButton(
        stringResource(if (summaryExpanded) Res.string.redesign_hide_summary else Res.string.redesign_show_summary),
        onClick = { summaryExpanded = !summaryExpanded },
        modifier = Modifier.testTag("feeding_summary_toggle"),
    )
    // One delivery warning: the full banner (a link per problem) replaces the card's qualifier.
    if (state.reminder.showDeliveryProblems) {
        ReminderDeliveryBanner(
            issues = state.reminder.issues,
            onOpenSettings = { onAction(FeedingAction.OpenIssueSettings(it)) },
        )
    }
    ReminderStatusCard(
        status = state.reminder,
        today = state.today,
        onAction = { onAction(FeedingAction.Reminder(it)) },
        onOpenSettings = { onAction(FeedingAction.OpenReminderSettings) },
        showQualifier = false,
    )
    LbNavigationRow(
        label = stringResource(Res.string.feeding_open_history),
        icon = LbIcons.Timer,
        onClick = { onAction(FeedingAction.OpenHistory) },
        modifier = Modifier.testTag(FeedingTestTags.OPEN_HISTORY),
    )
    LbNavigationRow(
        label = stringResource(Res.string.feeding_add_past),
        icon = LbIcons.Observation,
        onClick = { onAction(FeedingAction.AddPastFeeding) },
        modifier = Modifier.testTag(FeedingTestTags.ADD_PAST),
    )
}
