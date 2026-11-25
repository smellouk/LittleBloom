package io.github.smellouk.littlebloom.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbChevron
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.lbInteractiveBorder
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.feature.feeding.dateTimeText
import io.github.smellouk.littlebloom.feature.feeding.dayText
import io.github.smellouk.littlebloom.feature.feeding.durationText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.home_backup_tip_action
import io.github.smellouk.littlebloom.resources.home_backup_tip_body
import io.github.smellouk.littlebloom.resources.home_backup_tip_dismiss
import io.github.smellouk.littlebloom.resources.home_backup_tip_title
import io.github.smellouk.littlebloom.resources.home_journal
import io.github.smellouk.littlebloom.resources.home_nothing_recorded
import io.github.smellouk.littlebloom.resources.home_observation_behaviour
import io.github.smellouk.littlebloom.resources.home_observation_breathing_effort
import io.github.smellouk.littlebloom.resources.home_observation_choking
import io.github.smellouk.littlebloom.resources.home_observation_coughing
import io.github.smellouk.littlebloom.resources.home_observation_feeding_difficulties
import io.github.smellouk.littlebloom.resources.home_observation_has_attachment
import io.github.smellouk.littlebloom.resources.home_observation_noisy_breathing
import io.github.smellouk.littlebloom.resources.home_observation_other
import io.github.smellouk.littlebloom.resources.home_observation_reflux
import io.github.smellouk.littlebloom.resources.home_observations_none
import io.github.smellouk.littlebloom.resources.home_recent_observations
import io.github.smellouk.littlebloom.resources.home_record_something
import io.github.smellouk.littlebloom.resources.home_row_feedings
import io.github.smellouk.littlebloom.resources.home_row_sleep
import io.github.smellouk.littlebloom.resources.home_start_feeding
import io.github.smellouk.littlebloom.resources.home_stat_diapers
import io.github.smellouk.littlebloom.resources.home_stat_diapers_value
import io.github.smellouk.littlebloom.resources.home_stat_weight
import io.github.smellouk.littlebloom.resources.home_stat_weight_value
import io.github.smellouk.littlebloom.resources.home_tile_diaper
import io.github.smellouk.littlebloom.resources.home_tile_observation
import io.github.smellouk.littlebloom.resources.home_tile_sleep_running
import io.github.smellouk.littlebloom.resources.home_tile_sleep_start
import io.github.smellouk.littlebloom.resources.home_tile_sleep_stop
import io.github.smellouk.littlebloom.resources.home_today
import io.github.smellouk.littlebloom.resources.home_weight_none_add
import io.github.smellouk.littlebloom.resources.home_weight_with_day
import io.github.smellouk.littlebloom.resources.home_whats_new_all
import io.github.smellouk.littlebloom.resources.home_whats_new_got_it
import io.github.smellouk.littlebloom.resources.home_whats_new_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

// --- Shared building blocks ------------------------------------------------------------------

/** Quiet section label ("TODAY"-style), marked as a heading, with an optional trailing link. */
@Composable
internal fun SectionLabel(
    text: String,
    action: (@Composable () -> Unit)? = null,
) {
    // Only a row with a link needs the 48 dp height; a plain label stays compact.
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (action != null) Modifier.heightIn(min = LbSizes.minTouchTarget) else Modifier)
            .padding(top = LbSpacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        action?.invoke()
    }
}

/** One outlined surface whose rows are separated by dividers (instead of a card per value). */
@Composable
internal fun RowGroup(
    modifier: Modifier = Modifier,
    rows: List<@Composable () -> Unit>,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = lbInteractiveBorder(),
    ) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                row()
            }
        }
    }
}

/**
 * Tappable "label … value ›" row, read as one sentence. At large font scale the value moves under
 * the label so neither truncates.
 */
@Composable
internal fun ValueRow(
    label: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    valueIsPlaceholder: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val valueStyle =
        if (valueIsPlaceholder) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium
    val valueColor =
        if (valueIsPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = LbSizes.primaryButtonHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(start = LbSpacing.s4, end = LbSpacing.s3, top = LbSpacing.s2, bottom = LbSpacing.s2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        if (lbIsLargeFontScale() || value == null) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                if (value != null) Text(value, style = valueStyle, color = valueColor)
            }
        } else {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(value, style = valueStyle, color = valueColor)
        }
        trailing?.invoke()
        LbChevron()
    }
}

// --- Record something ---------------------------------------------------------------------------

private class ActionCell(
    val label: String,
    val content: @Composable (Modifier) -> Unit,
)

/** Padding + icon + gap inside an action tile: what is left of half the width for the label. */
private val ACTION_CHROME = 68.dp

/**
 * Start feeding (primary; hidden while a feed runs, without leaving a gap), Log diaper, Start sleep
 * and Add observation. While sleep runs, its state and a separate Stop & save get their own block.
 */
@Composable
internal fun RecordSomething(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    SectionLabel(stringResource(Res.string.home_record_something))
    val sleeping = state.sleepRunning
    if (sleeping != null) SleepRunningBlock(sleeping, onAction)
    val cells =
        buildList {
            if (state.running == null) {
                val label = stringResource(Res.string.home_start_feeding)
                add(
                    ActionCell(label) { m ->
                        ActionTile(
                            label,
                            LbIcons.Feeding,
                            onClick = { onAction(HomeAction.StartFeeding) },
                            modifier = m.testTag(HomeTestTags.START_FEEDING),
                            primary = true,
                        )
                    },
                )
            }
            val diaper = stringResource(Res.string.home_tile_diaper)
            add(
                ActionCell(diaper) { m ->
                    ActionTile(
                        diaper,
                        LbIcons.Diaper,
                        onClick = { onAction(HomeAction.OpenDiaperSheet) },
                        modifier = m.testTag(HomeTestTags.DIAPER),
                    )
                },
            )
            if (sleeping == null) {
                val sleep = stringResource(Res.string.home_tile_sleep_start)
                add(
                    ActionCell(sleep) { m ->
                        ActionTile(
                            sleep,
                            LbIcons.Sleep,
                            onClick = { onAction(HomeAction.StartSleep) },
                            modifier = m.testTag(HomeTestTags.SLEEP),
                        )
                    },
                )
            }
            val observation = stringResource(Res.string.home_tile_observation)
            add(
                ActionCell(observation) { m ->
                    ActionTile(
                        observation,
                        LbIcons.Observation,
                        onClick = { onAction(HomeAction.AddObservation) },
                        modifier = m.testTag(HomeTestTags.OBSERVATION),
                    )
                },
            )
        }
    ActionGrid(cells)
}

/**
 * Two cells per row, or one per row when a label would need more than two lines or break a word
 * at half width, or at large font scale. A last cell on its own takes the full width.
 */
@Composable
private fun ActionGrid(cells: List<ActionCell>) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.titleMedium
    BoxWithConstraints {
        val slotPx =
            with(density) { ((maxWidth - LbSpacing.s2) / 2 - ACTION_CHROME).roundToPx() }.coerceAtLeast(1)
        val tooWide =
            cells.any { cell ->
                measurer.measure(cell.label, style, constraints = Constraints(maxWidth = slotPx)).lineCount > 2 ||
                    cell.label.split(' ', '-').any { word -> measurer.measure(word, style).size.width > slotPx }
            }
        val perRow = if (tooWide || lbIsLargeFontScale()) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            cells.chunked(perRow).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                    row.forEach { cell -> cell.content(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}

/** A recording action: filled in the feeding colour when [primary], otherwise outlined and quiet. */
@Composable
private fun ActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val feeding = LittleBloomTheme.colors.feeding
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = LbSizes.primaryButtonHeight),
        shape = MaterialTheme.shapes.medium,
        color = if (primary) feeding.container else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (primary) feeding.onContainer else MaterialTheme.colorScheme.onSurface,
        border = if (primary) null else lbInteractiveBorder(),
    ) {
        Row(
            Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (primary) feeding.onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** "Sleeping · 42 min ›" (opens the sleep log) with a separate "Stop & save sleep" below. */
@Composable
private fun SleepRunningBlock(
    elapsed: Duration,
    onAction: (HomeAction) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = lbInteractiveBorder(),
    ) {
        Column(Modifier.padding(bottom = LbSpacing.s3)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = LbSizes.primaryButtonHeight)
                    .clickable(role = Role.Button) { onAction(HomeAction.OpenSleepHistory) }
                    .semantics(mergeDescendants = true) {}
                    .testTag(HomeTestTags.SLEEP)
                    .padding(start = LbSpacing.s4, end = LbSpacing.s3, top = LbSpacing.s2, bottom = LbSpacing.s2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                Icon(LbIcons.Sleep, contentDescription = null, tint = LittleBloomTheme.colors.sleep.accent)
                Text(
                    stringResource(Res.string.home_tile_sleep_running, durationText(elapsed)),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                LbChevron()
            }
            LbSecondaryButton(
                stringResource(Res.string.home_tile_sleep_stop),
                onClick = { onAction(HomeAction.StopSleep) },
                icon = LbIcons.Stop,
                modifier = Modifier.padding(horizontal = LbSpacing.s3).testTag(HomeTestTags.SLEEP_STOP),
            )
        }
    }
}

// --- Today, weight, observations ------------------------------------------------------------

/** Feedings (count only), diapers and sleep, each opening its history. */
@Composable
internal fun TodaySummary(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val stats = state.stats
    SectionLabel(stringResource(Res.string.home_today))
    val hasSleep = stats.sleep > Duration.ZERO
    RowGroup(
        rows =
            listOf(
                {
                    ValueRow(
                        stringResource(Res.string.home_row_feedings),
                        stats.feedings.toString(),
                        onClick = { onAction(HomeAction.OpenFeedingHistory) },
                        modifier = Modifier.testTag(HomeTestTags.FEEDINGS_TODAY),
                    )
                },
                {
                    ValueRow(
                        stringResource(Res.string.home_stat_diapers),
                        stringResource(
                            Res.string.home_stat_diapers_value,
                            stats.wet.toString(),
                            stats.dirty.toString(),
                        ),
                        onClick = { onAction(HomeAction.OpenDiaperHistory) },
                        modifier = Modifier.testTag(HomeTestTags.DIAPERS_TODAY),
                    )
                },
                {
                    ValueRow(
                        stringResource(Res.string.home_row_sleep),
                        if (hasSleep) durationText(stats.sleep) else stringResource(Res.string.home_nothing_recorded),
                        onClick = { onAction(HomeAction.OpenSleepHistory) },
                        modifier = Modifier.testTag(HomeTestTags.SLEEP_TODAY),
                        valueIsPlaceholder = !hasSleep,
                    )
                },
            ),
    )
}

/** Its own row outside "Today": the measurement may be older, so it always carries its day. */
@Composable
internal fun LatestWeight(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val grams = state.stats.weightGrams
    val date = state.stats.weightDate
    RowGroup(
        modifier = Modifier.padding(top = LbSpacing.s2),
        rows =
            listOf {
                if (grams == null) {
                    ValueRow(
                        stringResource(Res.string.home_weight_none_add),
                        value = null,
                        onClick = { onAction(HomeAction.AddWeight) },
                        modifier = Modifier.testTag(HomeTestTags.WEIGHT),
                    )
                } else {
                    val weight = weightText(grams)
                    ValueRow(
                        stringResource(Res.string.home_stat_weight),
                        if (date != null) {
                            stringResource(Res.string.home_weight_with_day, weight, dayText(date, state.today))
                        } else {
                            weight
                        },
                        onClick = { onAction(HomeAction.OpenGrowth) },
                        modifier = Modifier.testTag(HomeTestTags.WEIGHT),
                    )
                }
            },
    )
}

/** Two latest observations (category, time, attachment marker) and a link to the Journal. */
@Composable
internal fun RecentObservations(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    SectionLabel(
        stringResource(Res.string.home_recent_observations),
        action =
            if (state.recentObservations.isNotEmpty()) {
                {
                    LbTextButton(
                        stringResource(Res.string.home_journal),
                        onClick = { onAction(HomeAction.SeeAllObservations) },
                        modifier = Modifier.testTag(HomeTestTags.JOURNAL),
                    )
                }
            } else {
                null
            },
    )
    if (state.recentObservations.isEmpty()) {
        Text(
            stringResource(Res.string.home_observations_none),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val attachment = stringResource(Res.string.home_observation_has_attachment)
    RowGroup(
        rows =
            state.recentObservations.map { observation ->
                {
                    ValueRow(
                        stringResource(observation.category.label()),
                        dateTimeText(observation.at, state.today),
                        onClick = { onAction(HomeAction.OpenObservation(observation.id)) },
                        valueIsPlaceholder = true,
                        trailing =
                            if (observation.hasAttachments) {
                                {
                                    Icon(
                                        LbIcons.Attachment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp).semantics { contentDescription = attachment },
                                    )
                                }
                            } else {
                                null
                            },
                    )
                }
            },
    )
}

// --- Housekeeping -------------------------------------------------------------------------------

/** The deferred "Keep a spare copy" tip (PRD FR-14), kept below the parent's own records. */
@Composable
internal fun BackupTip(onAction: (HomeAction) -> Unit) {
    HousekeepingNotice(
        title = stringResource(Res.string.home_backup_tip_title),
        body = stringResource(Res.string.home_backup_tip_body),
        modifier = Modifier.padding(top = LbSpacing.s2).testTag(HomeTestTags.BACKUP_TIP),
    ) {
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

/** Compact, dismissible update notice; the details are one tap away. */
@Composable
internal fun WhatsNewNotice(
    whatsNew: WhatsNewCardUi,
    onAction: (HomeAction) -> Unit,
) {
    HousekeepingNotice(
        title = stringResource(Res.string.home_whats_new_title, whatsNew.versionName),
        body = whatsNew.items.firstOrNull()?.let { splitWhatsNewItem(it).first },
        modifier = Modifier.padding(top = LbSpacing.s2),
    ) {
        LbTextButton(
            stringResource(Res.string.home_whats_new_got_it),
            onClick = { onAction(HomeAction.DismissWhatsNew) },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LbTextButton(
            stringResource(Res.string.home_whats_new_all),
            onClick = { onAction(HomeAction.OpenWhatsNewHistory) },
        )
    }
}

@Composable
private fun HousekeepingNotice(
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(start = LbSpacing.s4, end = LbSpacing.s2, top = LbSpacing.s3, bottom = LbSpacing.s1)) {
            NoticeText(title, body)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { actions() }
        }
    }
}

@Composable
private fun ColumnScope.NoticeText(
    title: String,
    body: String?,
) {
    Column(Modifier.padding(end = LbSpacing.s2).semantics(mergeDescendants = true) {}) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        if (!body.isNullOrBlank()) {
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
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
