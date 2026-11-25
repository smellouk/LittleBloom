package io.github.smellouk.littlebloom.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbChevron
import io.github.smellouk.littlebloom.core.designsystem.component.LbCompactFeedingCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbNightModeToggle
import io.github.smellouk.littlebloom.core.designsystem.component.LbNotMedicalDeviceLink
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbQuickActionTile
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSectionHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbStatCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbWhatsNewCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbWhatsNewItem
import io.github.smellouk.littlebloom.core.designsystem.component.lbInteractiveBorder
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.feature.feeding.FeatureTopBar
import io.github.smellouk.littlebloom.feature.feeding.FeedingStartBar
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.feeding.dateTimeText
import io.github.smellouk.littlebloom.feature.feeding.dayText
import io.github.smellouk.littlebloom.feature.feeding.durationText
import io.github.smellouk.littlebloom.feature.feeding.lastFinishedText
import io.github.smellouk.littlebloom.feature.feeding.sideText
import io.github.smellouk.littlebloom.feature.feeding.sidesText
import io.github.smellouk.littlebloom.feature.feeding.spokenDurationText
import io.github.smellouk.littlebloom.feature.feeding.switchToText
import io.github.smellouk.littlebloom.feature.reminders.reminderContent
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_common_close
import io.github.smellouk.littlebloom.resources.feeding_running_title
import io.github.smellouk.littlebloom.resources.feeding_running_title_no_side
import io.github.smellouk.littlebloom.resources.feeding_running_title_paused
import io.github.smellouk.littlebloom.resources.feeding_stop_and_save
import io.github.smellouk.littlebloom.resources.home_age_days
import io.github.smellouk.littlebloom.resources.home_age_months
import io.github.smellouk.littlebloom.resources.home_age_weeks
import io.github.smellouk.littlebloom.resources.home_backup_tip_action
import io.github.smellouk.littlebloom.resources.home_backup_tip_body
import io.github.smellouk.littlebloom.resources.home_backup_tip_dismiss
import io.github.smellouk.littlebloom.resources.home_backup_tip_title
import io.github.smellouk.littlebloom.resources.home_emergency_entry
import io.github.smellouk.littlebloom.resources.home_feeding_card_title
import io.github.smellouk.littlebloom.resources.home_feeding_details
import io.github.smellouk.littlebloom.resources.home_feeding_no_previous
import io.github.smellouk.littlebloom.resources.home_feeding_none
import io.github.smellouk.littlebloom.resources.home_feeding_previous_title
import io.github.smellouk.littlebloom.resources.home_feeding_started_ago
import io.github.smellouk.littlebloom.resources.home_feeding_started_just_now
import io.github.smellouk.littlebloom.resources.home_night_mode_off
import io.github.smellouk.littlebloom.resources.home_night_mode_on
import io.github.smellouk.littlebloom.resources.home_not_medical_device
import io.github.smellouk.littlebloom.resources.home_observation_behaviour
import io.github.smellouk.littlebloom.resources.home_observation_breathing_effort
import io.github.smellouk.littlebloom.resources.home_observation_choking
import io.github.smellouk.littlebloom.resources.home_observation_coughing
import io.github.smellouk.littlebloom.resources.home_observation_feeding_difficulties
import io.github.smellouk.littlebloom.resources.home_observation_noisy_breathing
import io.github.smellouk.littlebloom.resources.home_observation_other
import io.github.smellouk.littlebloom.resources.home_observation_reflux
import io.github.smellouk.littlebloom.resources.home_recent_observations
import io.github.smellouk.littlebloom.resources.home_see_all
import io.github.smellouk.littlebloom.resources.home_stat_diapers
import io.github.smellouk.littlebloom.resources.home_stat_diapers_value
import io.github.smellouk.littlebloom.resources.home_stat_feedings
import io.github.smellouk.littlebloom.resources.home_stat_feedings_meta
import io.github.smellouk.littlebloom.resources.home_stat_sleep
import io.github.smellouk.littlebloom.resources.home_stat_sleep_none
import io.github.smellouk.littlebloom.resources.home_stat_weight
import io.github.smellouk.littlebloom.resources.home_stat_weight_none
import io.github.smellouk.littlebloom.resources.home_stat_weight_value
import io.github.smellouk.littlebloom.resources.home_tile_diaper
import io.github.smellouk.littlebloom.resources.home_tile_feeding_history
import io.github.smellouk.littlebloom.resources.home_tile_observation
import io.github.smellouk.littlebloom.resources.home_tile_sleep_running
import io.github.smellouk.littlebloom.resources.home_tile_sleep_start
import io.github.smellouk.littlebloom.resources.home_tile_sleep_stop
import io.github.smellouk.littlebloom.resources.home_tile_sleep_stop_description
import io.github.smellouk.littlebloom.resources.home_title
import io.github.smellouk.littlebloom.resources.home_title_baby
import io.github.smellouk.littlebloom.resources.home_today
import io.github.smellouk.littlebloom.resources.home_view_timer
import io.github.smellouk.littlebloom.resources.home_whats_new_all
import io.github.smellouk.littlebloom.resources.home_whats_new_got_it
import io.github.smellouk.littlebloom.resources.home_whats_new_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Test tags used by Maestro flows. */
object HomeTestTags {
    const val DIAPER = "home_diaper"
    const val SLEEP = "home_sleep"
    const val SLEEP_STOP = "home_sleep_stop"
    const val OBSERVATION = "home_observation"
    const val FEEDING_HISTORY = "home_feeding_history"
    const val FEEDINGS_TODAY = "home_feedings_today"
    const val DIAPERS_TODAY = "home_diapers_today"
    const val SLEEP_TODAY = "home_sleep_today"
    const val WEIGHT = "home_weight"
    const val FEEDING_CARD = "home_feeding_card"
    const val REMINDER_ROW = "home_reminder_row"
    const val RUNNING_BAR = "home_running_bar"
    const val VIEW_TIMER = "home_view_timer"
    const val BACKUP_TIP = "home_backup_tip"
    const val EMERGENCY_ROW = "home_emergency_row"
    const val DISCLAIMER = "home_disclaimer"
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    whatsNew: WhatsNewCardUi? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = homeTitle(state),
                onEmergency = { onAction(HomeAction.OpenEmergency) },
                centered = true,
                actions = {
                    LbNightModeToggle(
                        isNight = state.isNight,
                        contentDescription =
                            stringResource(
                                if (state.isNight) Res.string.home_night_mode_off else Res.string.home_night_mode_on,
                            ),
                        onToggle = { onAction(HomeAction.ToggleNight) },
                    )
                },
            )
        },
        bottomBar = {
            val running = state.running
            if (running != null) {
                RunningBar(running, onAction)
            } else {
                FeedingStartBar(state.suggestedSide?.opposite, onStart = { onAction(HomeAction.StartFeeding(it)) })
            }
        },
        snackbarHost = { LbSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap),
        ) {
            // The compact delivery banner lives inside this card, next to the time it qualifies.
            FeedingAndReminderCard(state, onAction)
            if (state.showBackupTip) BackupTipCard(onAction)
            if (whatsNew != null && state.whatsNewVersions.isNotEmpty()) {
                LbWhatsNewCard(
                    title = stringResource(Res.string.home_whats_new_title, whatsNew.versionName),
                    items =
                        whatsNew.items.map { item ->
                            val (title, body) = splitWhatsNewItem(item)
                            LbWhatsNewItem(LbIcons.WhatsNew, title, body)
                        },
                    allUpdatesLabel = stringResource(Res.string.home_whats_new_all),
                    onAllUpdates = { onAction(HomeAction.OpenWhatsNewHistory) },
                    gotItLabel = stringResource(Res.string.home_whats_new_got_it),
                    onGotIt = { onAction(HomeAction.DismissWhatsNew) },
                    closeContentDescription = stringResource(Res.string.feeding_common_close),
                    onClose = { onAction(HomeAction.DismissWhatsNew) },
                )
            }
            QuickActions(state, onAction)
            LbSectionHeader(stringResource(Res.string.home_today))
            TodayStats(state, onAction)
            if (state.recentObservations.isNotEmpty()) {
                LbSectionHeader(
                    stringResource(Res.string.home_recent_observations),
                    action = {
                        LbTextButton(
                            stringResource(Res.string.home_see_all),
                            onClick = { onAction(HomeAction.SeeAllObservations) },
                        )
                    },
                )
                state.recentObservations.forEach { observation ->
                    LbTimelineRow(
                        headline = stringResource(observation.category.label()),
                        time = dateTimeText(observation.at, state.today),
                        type = LbRecordType.Symptom,
                        onClick = { onAction(HomeAction.OpenObservation(observation.id)) },
                    )
                }
            }
            // A calm link; the labelled Emergency action in the top bar stays the loud one.
            LbNavigationRow(
                stringResource(Res.string.home_emergency_entry),
                LbIcons.Emergency,
                onClick = { onAction(HomeAction.OpenEmergency) },
                modifier = Modifier.padding(top = LbSpacing.s2).testTag(HomeTestTags.EMERGENCY_ROW),
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LbNotMedicalDeviceLink(
                    stringResource(Res.string.home_not_medical_device),
                    onClick = { onAction(HomeAction.OpenDisclaimer) },
                    modifier = Modifier.testTag(HomeTestTags.DISCLAIMER),
                )
            }
        }
    }
}

@Composable
private fun homeTitle(state: HomeUiState): String {
    val name = state.babyName ?: return stringResource(Res.string.home_title)
    val age = state.babyAge ?: return name
    val ageText =
        when (age.unit) {
            AgeUnit.DAYS -> pluralStringResource(Res.plurals.home_age_days, age.value, age.value)
            AgeUnit.WEEKS -> pluralStringResource(Res.plurals.home_age_weeks, age.value, age.value)
            AgeUnit.MONTHS -> pluralStringResource(Res.plurals.home_age_months, age.value, age.value)
        }
    return stringResource(Res.string.home_title_baby, name, ageText)
}

/** Pinned bar while a feeding runs: describes the current feeding only. */
@Composable
private fun RunningBar(
    running: RunningFeedingUi,
    onAction: (HomeAction) -> Unit,
) {
    val side = running.side
    val title =
        when {
            running.paused -> stringResource(Res.string.feeding_running_title_paused)
            side == null -> stringResource(Res.string.feeding_running_title_no_side)
            else -> stringResource(Res.string.feeding_running_title, sideText(side))
        }
    LbPinnedBottomBar {
        LbCompactFeedingCard(
            title = title,
            elapsed = running.total,
            elapsedDescription = spokenDurationText(running.total),
            viewLabel = stringResource(Res.string.home_view_timer),
            onView = { onAction(HomeAction.OpenFeeding) },
            switchLabel = side?.let { switchToText(it) },
            stopLabel = stringResource(Res.string.feeding_stop_and_save),
            onSwitch = { onAction(HomeAction.SwitchSide) },
            onStop = { onAction(HomeAction.StopFeeding) },
            modifier = Modifier.testTag(HomeTestTags.RUNNING_BAR),
        )
    }
}

/**
 * The finished feeding ("Last feeding", or "Previous feeding" while one runs — the running one is
 * only described by the pinned bar) and the reminder, as two labelled rows of one card.
 */
@Composable
private fun FeedingAndReminderCard(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = lbInteractiveBorder(),
    ) {
        Column {
            FeedingSection(state, onAction)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LbReminderRow(
                reminderContent(
                    status = state.reminder,
                    today = state.today,
                    onAction = { onAction(HomeAction.Reminder(it)) },
                    onCheckSettings = { onAction(HomeAction.OpenReminderSettings) },
                ),
                onClick = { onAction(HomeAction.OpenReminderSettings) },
                modifier = Modifier.testTag(HomeTestTags.REMINDER_ROW),
            )
        }
    }
}

@Composable
private fun FeedingSection(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val running = state.running != null
    val last = state.lastFeeding
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onAction(HomeAction.OpenFeeding) }
            .semantics(mergeDescendants = true) {}
            .testTag(HomeTestTags.FEEDING_CARD)
            .padding(LbSpacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
    ) {
        // Icon beside the heading, details at full width: no indented column at 200 %.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            LbIconBubble(LbRecordType.Feeding, size = 32.dp)
            Text(
                stringResource(
                    if (running) Res.string.home_feeding_previous_title else Res.string.home_feeding_card_title,
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            LbChevron()
        }
        when {
            last == null ->
                Text(
                    stringResource(if (running) Res.string.home_feeding_no_previous else Res.string.home_feeding_none),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            else -> {
                if (!running) {
                    Text(
                        if (last.sinceStart < 1.minutes) {
                            stringResource(Res.string.home_feeding_started_just_now)
                        } else {
                            stringResource(Res.string.home_feeding_started_ago, durationText(last.sinceStart))
                        },
                        style = LittleBloomTheme.typography.statValue,
                    )
                }
                Text(
                    stringResource(
                        Res.string.home_feeding_details,
                        dateTimeText(last.startedAt, state.today),
                        sidesText(last.left, last.right),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // The start bar shows "Last finished" beside the buttons, except at large font
                // scale (compact bar) and while a feeding runs (no start bar).
                val finishing = last.finishingSide
                if (finishing != null && (running || lbIsLargeFontScale())) {
                    Text(lastFinishedText(finishing), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun BackupTipCard(onAction: (HomeAction) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag(HomeTestTags.BACKUP_TIP),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.padding(start = LbSpacing.s4, end = LbSpacing.s2, top = LbSpacing.s4, bottom = LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            Row(
                Modifier.padding(end = LbSpacing.s2).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                LbIconBubble(
                    LbIcons.Backup,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 32.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
                    Text(
                        stringResource(Res.string.home_backup_tip_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(stringResource(Res.string.home_backup_tip_body), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                LbTextButton(
                    stringResource(Res.string.home_backup_tip_dismiss),
                    onClick = { onAction(HomeAction.DismissBackupTip) },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LbTextButton(
                    stringResource(Res.string.home_backup_tip_action),
                    onClick = { onAction(HomeAction.OpenBackup) },
                    icon = LbIcons.Backup,
                )
            }
        }
    }
}

/**
 * Two equal tiles per row; one per row when a [labels] entry wouldn't fit half the width (more than
 * two lines or a word that would break) or at large font scale, so labels never truncate or split.
 */
@Composable
private fun TwoByTwo(
    cells: List<@Composable (Modifier) -> Unit>,
    labels: List<Pair<String, Dp>> = emptyList(),
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.titleMedium
    BoxWithConstraints {
        val tooWide =
            labels.any { (label, chrome) ->
                val slotPx =
                    with(
                        density,
                    ) { ((maxWidth - LbSpacing.cardGap) / 2 - chrome).roundToPx() }.coerceAtLeast(1)
                measurer.measure(label, style, constraints = Constraints(maxWidth = slotPx)).lineCount > 2 ||
                    label.split(' ', '-').any { word -> measurer.measure(word, style).size.width > slotPx }
            }
        val perRow = if (tooWide || density.fontScale >= 1.5f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            cells.chunked(perRow).forEach { row ->
                Row(
                    Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(LbSpacing.cardGap),
                ) {
                    row.forEach { cell -> cell(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}

private val TILE_CHROME = 84.dp
private val TILE_CHROME_CHEVRON = 112.dp

@Composable
private fun QuickActions(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val sleeping = state.sleepRunning
    val diaperLabel = stringResource(Res.string.home_tile_diaper)
    val sleepLabel =
        if (sleeping != null) {
            stringResource(Res.string.home_tile_sleep_running, durationText(sleeping))
        } else {
            stringResource(Res.string.home_tile_sleep_start)
        }
    val observationLabel = stringResource(Res.string.home_tile_observation)
    val historyLabel = stringResource(Res.string.home_tile_feeding_history)
    val stopSleepDescription = stringResource(Res.string.home_tile_sleep_stop_description)
    val diaperCell: @Composable (Modifier) -> Unit = { m ->
        LbQuickActionTile(
            diaperLabel,
            LbRecordType.DiaperWet,
            onClick = { onAction(HomeAction.OpenDiaperSheet) },
            modifier = m.testTag(HomeTestTags.DIAPER),
            icon = LbIcons.Diaper,
        )
    }
    val startSleepCell: @Composable (Modifier) -> Unit = { m ->
        LbQuickActionTile(
            sleepLabel,
            LbRecordType.Sleep,
            onClick = { onAction(HomeAction.StartSleep) },
            modifier = m.testTag(HomeTestTags.SLEEP),
        )
    }
    val observationCell: @Composable (Modifier) -> Unit = { m ->
        LbQuickActionTile(
            observationLabel,
            LbRecordType.Symptom,
            onClick = { onAction(HomeAction.AddObservation) },
            modifier = m.testTag(HomeTestTags.OBSERVATION),
            icon = LbIcons.Observation,
        )
    }
    val historyCell: @Composable (Modifier) -> Unit = { m ->
        LbQuickActionTile(
            historyLabel,
            LbRecordType.Feeding,
            onClick = { onAction(HomeAction.OpenFeedingHistory) },
            modifier = m.testTag(HomeTestTags.FEEDING_HISTORY),
            icon = LbIcons.Timer,
            showChevron = true,
        )
    }
    // Space in a tile that isn't label: padding + icon bubble + gap (+ chevron and its gap).
    if (sleeping == null) {
        TwoByTwo(
            labels =
                listOf(
                    diaperLabel to TILE_CHROME,
                    sleepLabel to TILE_CHROME,
                    observationLabel to TILE_CHROME,
                    historyLabel to TILE_CHROME_CHEVRON,
                ),
            cells = listOf(diaperCell, startSleepCell, observationCell, historyCell),
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            // While sleep runs it gets a full row: state on top (opens sleep details), a separate
            // Stop & save below, so the two can't be mixed up.
            LbQuickActionTile(
                sleepLabel,
                LbRecordType.Sleep,
                onClick = { onAction(HomeAction.OpenSleepHistory) },
                modifier = Modifier.fillMaxWidth().testTag(HomeTestTags.SLEEP),
                showChevron = true,
                action = {
                    LbSecondaryButton(
                        stringResource(Res.string.home_tile_sleep_stop),
                        onClick = { onAction(HomeAction.StopSleep) },
                        icon = LbIcons.Stop,
                        modifier =
                            Modifier
                                .testTag(HomeTestTags.SLEEP_STOP)
                                .semantics { contentDescription = stopSleepDescription },
                    )
                },
            )
            TwoByTwo(
                labels =
                    listOf(
                        diaperLabel to TILE_CHROME,
                        observationLabel to TILE_CHROME,
                        historyLabel to TILE_CHROME_CHEVRON,
                    ),
                cells = listOf(diaperCell, observationCell, historyCell),
            )
        }
    }
}

@Composable
private fun TodayStats(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val stats = state.stats
    TwoByTwo(
        listOf(
            { m ->
                LbStatCard(
                    stringResource(Res.string.home_stat_feedings),
                    stats.feedings.toString(),
                    LbRecordType.Feeding,
                    onClick = { onAction(HomeAction.OpenFeedingHistory) },
                    modifier = m.testTag(HomeTestTags.FEEDINGS_TODAY),
                    meta =
                        if (stats.feedings > 0) {
                            stringResource(Res.string.home_stat_feedings_meta, durationText(stats.feedingTotal))
                        } else {
                            null
                        },
                )
            },
            { m ->
                LbStatCard(
                    stringResource(Res.string.home_stat_diapers),
                    stringResource(Res.string.home_stat_diapers_value, stats.wet.toString(), stats.dirty.toString()),
                    LbRecordType.DiaperWet,
                    onClick = { onAction(HomeAction.OpenDiaperHistory) },
                    modifier = m.testTag(HomeTestTags.DIAPERS_TODAY),
                    icon = LbIcons.Diaper,
                )
            },
            { m ->
                val hasSleep = stats.sleep > Duration.ZERO
                LbStatCard(
                    stringResource(Res.string.home_stat_sleep),
                    if (hasSleep) durationText(stats.sleep) else stringResource(Res.string.home_stat_sleep_none),
                    LbRecordType.Sleep,
                    onClick = { onAction(HomeAction.OpenSleepHistory) },
                    modifier = m.testTag(HomeTestTags.SLEEP_TODAY),
                    valueIsPlaceholder = !hasSleep,
                )
            },
            { m ->
                val grams = stats.weightGrams
                LbStatCard(
                    stringResource(Res.string.home_stat_weight),
                    grams?.let { weightText(it) } ?: stringResource(Res.string.home_stat_weight_none),
                    LbRecordType.Growth,
                    onClick = { onAction(HomeAction.OpenGrowth) },
                    modifier = m.testTag(HomeTestTags.WEIGHT),
                    meta = stats.weightDate?.takeIf { grams != null }?.let { dayText(it, state.today) },
                    valueIsPlaceholder = grams == null,
                )
            },
        ),
    )
}

/** "4.21 kg" / "4,21 kg" (rounded to 10 g). */
@Composable
private fun weightText(grams: Int): String {
    val tens = (grams + 5) / 10
    return stringResource(
        Res.string.home_stat_weight_value,
        (tens / 100).toString(),
        (tens % 100).toString().padStart(2, '0'),
    )
}

private fun ObservationCategory.label(): StringResource =
    when (this) {
        ObservationCategory.NOISY_BREATHING -> Res.string.home_observation_noisy_breathing
        ObservationCategory.FEEDING_DIFFICULTIES -> Res.string.home_observation_feeding_difficulties
        ObservationCategory.COUGHING_DURING_FEEDING -> Res.string.home_observation_coughing
        ObservationCategory.CHOKING -> Res.string.home_observation_choking
        ObservationCategory.REFLUX_VOMITING -> Res.string.home_observation_reflux
        ObservationCategory.BREATHING_EFFORT -> Res.string.home_observation_breathing_effort
        ObservationCategory.BEHAVIOUR_ALERTNESS -> Res.string.home_observation_behaviour
        ObservationCategory.OTHER -> Res.string.home_observation_other
    }
