package io.github.smellouk.littlebloom.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignMasthead
import io.github.smellouk.littlebloom.core.designsystem.component.LbChevron
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbNotMedicalDeviceLink
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.RevealTarget
import io.github.smellouk.littlebloom.core.designsystem.component.formatTimer
import io.github.smellouk.littlebloom.core.designsystem.component.keepMastheadAttached
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.component.rememberRevealSource
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.feature.feeding.FeatureTopBar
import io.github.smellouk.littlebloom.feature.feeding.FeedingTimerCard
import io.github.smellouk.littlebloom.feature.feeding.dateTimeText
import io.github.smellouk.littlebloom.feature.feeding.durationText
import io.github.smellouk.littlebloom.feature.feeding.lastFinishedText
import io.github.smellouk.littlebloom.feature.feeding.sideText
import io.github.smellouk.littlebloom.feature.feeding.sidesText
import io.github.smellouk.littlebloom.feature.feeding.timeText
import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import io.github.smellouk.littlebloom.feature.reminders.reminderContent
import io.github.smellouk.littlebloom.feature.reminders.whenText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.home_age_days
import io.github.smellouk.littlebloom.resources.home_age_months
import io.github.smellouk.littlebloom.resources.home_age_weeks
import io.github.smellouk.littlebloom.resources.home_feeding_details
import io.github.smellouk.littlebloom.resources.home_feeding_no_previous
import io.github.smellouk.littlebloom.resources.home_feeding_none
import io.github.smellouk.littlebloom.resources.home_last_feed_started_ago
import io.github.smellouk.littlebloom.resources.home_last_feed_started_just_now
import io.github.smellouk.littlebloom.resources.home_not_medical_device
import io.github.smellouk.littlebloom.resources.home_previous_feed
import io.github.smellouk.littlebloom.resources.home_reminder_not_set_up
import io.github.smellouk.littlebloom.resources.home_reminder_off
import io.github.smellouk.littlebloom.resources.home_reminder_paused
import io.github.smellouk.littlebloom.resources.home_running_strip
import io.github.smellouk.littlebloom.resources.home_running_strip_baby
import io.github.smellouk.littlebloom.resources.home_running_strip_baby_no_side
import io.github.smellouk.littlebloom.resources.home_running_strip_baby_paused
import io.github.smellouk.littlebloom.resources.home_running_strip_no_side
import io.github.smellouk.littlebloom.resources.home_running_strip_paused
import io.github.smellouk.littlebloom.resources.home_title
import io.github.smellouk.littlebloom.resources.home_view_timer
import io.github.smellouk.littlebloom.resources.lake_last_question
import io.github.smellouk.littlebloom.resources.lake_last_time
import io.github.smellouk.littlebloom.resources.studio_age_old
import io.github.smellouk.littlebloom.resources.studio_baby_day
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes

/** Test tags used by Maestro flows. */
object HomeTestTags {
    const val START_FEEDING = "home_start_feeding"
    const val DIAPER = "home_diaper"
    const val SLEEP = "home_sleep"
    const val SLEEP_STOP = "home_sleep_stop"
    const val OBSERVATION = "home_observation"
    const val FEEDINGS_TODAY = "home_feedings_today"
    const val DIAPERS_TODAY = "home_diapers_today"
    const val SLEEP_TODAY = "home_sleep_today"
    const val WEIGHT = "home_weight"
    const val FEEDING_CARD = "home_feeding_card"
    const val REMINDER_ROW = "home_reminder_row"
    const val RUNNING_STRIP = "home_running_strip"
    const val JOURNAL = "home_journal"
    const val BACKUP_TIP = "home_backup_tip"
    const val DISCLAIMER = "home_disclaimer"
}

/**
 * Home (PRD FR-02, SCREENS.md §2): see the day and record the next thing. Feeding controls live on
 * the Feeding tab; Home has one "Start feeding" shortcut and, while a feed runs, a small status
 * strip above the navigation.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    whatsNew: WhatsNewCardUi? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = null,
                artwork = DesignArt.Family,
                artworkScrollState = scrollState,
                onEmergency = { onAction(HomeAction.OpenEmergency) },
            )
        },
        bottomBar = {
            if (state.runningStrips.isNotEmpty()) {
                Column {
                    state.runningStrips.forEachIndexed { index, strip ->
                        RunningStrip(
                            strip,
                            // The first strip is the active baby's; more babies get numbered tags.
                            tag =
                                if (index ==
                                    0
                                ) {
                                    HomeTestTags.RUNNING_STRIP
                                } else {
                                    "${HomeTestTags.RUNNING_STRIP}_${index + 1}"
                                },
                            onClick = {
                                onAction(
                                    if (strip.babyName == null) {
                                        HomeAction.OpenFeeding
                                    } else {
                                        HomeAction.OpenRunningFeeding(strip.babyId)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        },
        snackbarHost = { LbSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .then(
                    if (LittleBloomTheme.resolvedTheme == LbResolvedTheme.Light) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface),
                            ),
                        )
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.surface)
                    },
                ).keepMastheadAttached()
                .verticalScroll(scrollState),
        ) {
            val baby = state.babyName
            val age = state.babyAge?.let { stringResource(Res.string.studio_age_old, ageText(it)) }
            Column(verticalArrangement = Arrangement.spacedBy(if (!lbIsLargeFontScale()) (-18).dp else 0.dp)) {
                DesignMasthead(
                    art = DesignArt.Family,
                    title =
                        baby?.let { stringResource(Res.string.studio_baby_day, it) }
                            ?: stringResource(Res.string.home_title),
                    subtitle = age,
                )
                Surface(
                    Modifier.fillMaxWidth().padding(horizontal = LbSpacing.s4),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = LittleBloomTheme.cardElevation,
                ) {
                    Column(Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2)) {
                        LastFeed(state, onAction)
                    }
                }
            }
            Column(
                Modifier.padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s3),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                if (state.running != null) {
                    FeedingTimerCard(state.running, onAction = { onAction(HomeAction.Timer(it)) })
                } else {
                    FeedingShortcut(onAction)
                }
                RecordSomething(state, onAction)
                HomeReminderRow(state, onAction)
                TodaySummary(state, onAction)
                LatestWeight(state, onAction)
                RecentObservations(state, onAction)
                // Housekeeping comes after the parent's own records and actions.
                if (state.showBackupTip) BackupTip(onAction)
                if (whatsNew != null && state.whatsNewVersions.isNotEmpty()) WhatsNewNotice(whatsNew, onAction)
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
}

/** "3 weeks" / "3 Wochen". */
@Composable
internal fun ageText(age: BabyAge): String =
    when (age.unit) {
        AgeUnit.DAYS -> pluralStringResource(Res.plurals.home_age_days, age.value, age.value)
        AgeUnit.WEEKS -> pluralStringResource(Res.plurals.home_age_weeks, age.value, age.value)
        AgeUnit.MONTHS -> pluralStringResource(Res.plurals.home_age_months, age.value, age.value)
    }

/**
 * The running feed as a status line, not a control panel: "Feeding · Left · 7:42  View timer ›",
 * with two or more babies "Feeding · Mila · Left 7:42" (one strip per baby feeding right now).
 * Switch, pause and stop live on the Feeding timer, which this opens. Content-sized, so it grows
 * at large font scale and Home's content is inset by its measured height.
 */
@Composable
private fun RunningStrip(
    strip: HomeRunningUi,
    tag: String,
    onClick: () -> Unit,
) {
    val running = strip.running
    val feeding = LittleBloomTheme.colors.feeding
    val elapsed = formatTimer(running.total)
    val side = running.side
    val name = strip.babyName
    val status =
        when {
            name != null && running.paused -> stringResource(Res.string.home_running_strip_baby_paused, name, elapsed)
            name != null && side == null -> stringResource(Res.string.home_running_strip_baby_no_side, name, elapsed)
            name != null -> stringResource(Res.string.home_running_strip_baby, name, sideText(side!!), elapsed)
            running.paused -> stringResource(Res.string.home_running_strip_paused, elapsed)
            side == null -> stringResource(Res.string.home_running_strip_no_side, elapsed)
            else -> stringResource(Res.string.home_running_strip, sideText(side), elapsed)
        }
    val large = lbIsLargeFontScale()
    val source = rememberRevealSource()
    Surface(
        onClick = { source.switchTo(RevealTarget.Baby(strip.babyId), onClick) },
        modifier = source.modifier.fillMaxWidth().testTag(tag),
        color = feeding.container,
        contentColor = feeding.onContainer,
    ) {
        val statusText: @Composable (Modifier) -> Unit = { m ->
            Text(status, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), modifier = m)
        }
        val viewTimer: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.home_view_timer), style = MaterialTheme.typography.labelLarge)
                Icon(LbIcons.Chevron, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        if (large && name != null) {
            // Several babies' strips at large font: keep each one short (chevron only).
            Row(
                Modifier.padding(start = LbSpacing.s4, end = LbSpacing.s2, top = LbSpacing.s2, bottom = LbSpacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                statusText(Modifier.weight(1f))
                Icon(LbIcons.Chevron, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        } else if (large) {
            Column(
                Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
            ) {
                statusText(Modifier)
                viewTimer()
            }
        } else {
            Row(
                Modifier
                    .heightIn(min = LbSizes.primaryButtonHeight)
                    .padding(start = LbSpacing.s4, end = LbSpacing.s2, top = LbSpacing.s2, bottom = LbSpacing.s2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                statusText(Modifier.weight(1f))
                viewTimer()
            }
        }
    }
}

@Composable
private fun LastFeed(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val running = state.running != null
    val last = state.lastFeeding
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (last != null) {
                    Modifier.clickable(role = Role.Button) { onAction(HomeAction.OpenLastFeeding(last.id)) }
                } else {
                    Modifier
                },
            ).semantics(mergeDescendants = true) {}
            .testTag(HomeTestTags.FEEDING_CARD)
            .padding(vertical = LbSpacing.s3),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
    ) {
        Text(stringResource(Res.string.lake_last_question), style = MaterialTheme.typography.titleLarge)
        if (last == null) {
            Text(
                stringResource(if (running) Res.string.home_feeding_no_previous else Res.string.home_feeding_none),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        // While a feed runs the strip describes the present; this card stays the factual past.
        val headline =
            when {
                last.sinceStart >= 1.minutes ->
                    stringResource(
                        Res.string.lake_last_time,
                        timeText(last.startedAt.time),
                        durationText(last.sinceStart),
                    )
                running -> stringResource(Res.string.home_previous_feed, dateTimeText(last.startedAt, state.today))
                last.sinceStart < 1.minutes -> stringResource(Res.string.home_last_feed_started_just_now)
                else -> stringResource(Res.string.home_last_feed_started_ago, durationText(last.sinceStart))
            }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            LbIconBubble(LbRecordType.Feeding, size = 32.dp)
            Text(
                headline,
                // titleMedium keeps "Last feed started 2 h 10 min ago" on one line at 360 dp.
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            LbChevron()
        }
        Text(
            if (running) {
                sidesText(last.left, last.right)
            } else {
                stringResource(
                    Res.string.home_feeding_details,
                    dateTimeText(last.startedAt, state.today),
                    sidesText(last.left, last.right),
                )
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        last.finishingSide?.let {
            Text(
                lastFinishedText(it),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The reminder as one row that opens Reminder settings ("Reminders off ›", "Next reminder: today
 * 14:30 ›"), plus at most one compact delivery warning with "Check settings".
 */
@Composable
private fun HomeReminderRow(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
) {
    val status = state.reminder
    val content =
        reminderContent(
            status = status,
            today = state.today,
            onAction = {},
            onCheckSettings = { onAction(HomeAction.OpenReminderSettings) },
        )
    val line = status.line
    val lines =
        when (line) {
            ReminderLine.NotSetUp -> listOf(stringResource(Res.string.home_reminder_not_set_up))
            ReminderLine.Off -> listOf(stringResource(Res.string.home_reminder_off))
            is ReminderLine.Paused ->
                listOf(stringResource(Res.string.home_reminder_paused, whenText(line.until, state.today)))
            else -> content.lines
        }
    LbReminderCard(
        content.copy(lines = lines, actionLabel = null, onAction = null),
        onClick = { onAction(HomeAction.OpenReminderSettings) },
        modifier = Modifier.testTag(HomeTestTags.REMINDER_ROW),
    )
}
