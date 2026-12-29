package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingOverview
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingOverviewDay
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_history_empty_body
import io.github.smellouk.littlebloom.resources.feeding_overview_average
import io.github.smellouk.littlebloom.resources.feeding_overview_bottle_count
import io.github.smellouk.littlebloom.resources.feeding_overview_bottle_volume
import io.github.smellouk.littlebloom.resources.feeding_overview_bottles
import io.github.smellouk.littlebloom.resources.feeding_overview_breast_time
import io.github.smellouk.littlebloom.resources.feeding_overview_breastfeed_count
import io.github.smellouk.littlebloom.resources.feeding_overview_breastfeeds
import io.github.smellouk.littlebloom.resources.feeding_overview_by_day
import io.github.smellouk.littlebloom.resources.feeding_overview_day_night
import io.github.smellouk.littlebloom.resources.feeding_overview_empty
import io.github.smellouk.littlebloom.resources.feeding_overview_feed_count
import io.github.smellouk.littlebloom.resources.feeding_overview_gap_hint
import io.github.smellouk.littlebloom.resources.feeding_overview_gap_longest
import io.github.smellouk.littlebloom.resources.feeding_overview_gap_median
import io.github.smellouk.littlebloom.resources.feeding_overview_gaps
import io.github.smellouk.littlebloom.resources.feeding_overview_milk
import io.github.smellouk.littlebloom.resources.feeding_overview_milk_unknown
import io.github.smellouk.littlebloom.resources.feeding_overview_none
import io.github.smellouk.littlebloom.resources.feeding_overview_period
import io.github.smellouk.littlebloom.resources.feeding_overview_previous
import io.github.smellouk.littlebloom.resources.feeding_overview_recorded_only
import io.github.smellouk.littlebloom.resources.feeding_overview_title
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Seven days of breastfeeds and bottles as recorded facts (PRD FR-03). No targets, thresholds or
 * colours that judge a value.
 */
@Composable
fun FeedingOverviewScreen(
    state: FeedingOverviewUiState,
    onAction: (FeedingOverviewAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            FeatureTopBar(
                title = stringResource(Res.string.feeding_overview_title),
                onEmergency = { onAction(FeedingOverviewAction.OpenEmergency) },
                onBack = { onAction(FeedingOverviewAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag(FeedingTestTags.OVERVIEW_LIST),
            contentPadding = PaddingValues(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap),
        ) {
            val overview = state.overview
            when {
                overview == null -> item { LbLoadingState() }
                overview.count == 0 ->
                    item {
                        LbEmptyState(
                            title = stringResource(Res.string.feeding_overview_empty),
                            body = stringResource(Res.string.feeding_history_empty_body),
                        )
                    }
                else -> {
                    item(key = "totals") { TotalsCard(overview) }
                    item(key = "days") { DaysCard(overview, state.today) }
                    overview.typicalGap?.let { item(key = "gaps") { GapsCard(overview) } }
                    item(key = "day-night") { DayNightCard(overview) }
                    if (overview.milk.isNotEmpty()) item(key = "milk") { MilkCard(overview) }
                    item(key = "recorded-only") { Hint(stringResource(Res.string.feeding_overview_recorded_only)) }
                }
            }
        }
    }
}

@Composable
private fun TotalsCard(overview: FeedingOverview) {
    OverviewCard(stringResource(Res.string.feeding_overview_period)) {
        Values {
            if (overview.breastCount > 0) {
                SummaryValue(stringResource(Res.string.feeding_overview_breastfeeds), overview.breastCount.toString())
                SummaryValue(
                    stringResource(Res.string.feeding_overview_breast_time),
                    durationText(overview.breastDuration),
                )
                overview.averageBreastDuration?.let {
                    SummaryValue(stringResource(Res.string.feeding_overview_average), durationText(it))
                }
            }
            if (overview.bottleCount > 0) {
                SummaryValue(stringResource(Res.string.feeding_overview_bottles), overview.bottleCount.toString())
                SummaryValue(stringResource(Res.string.feeding_overview_bottle_volume), volumeText(overview.bottleMl))
            }
        }
        overview.previousCount?.let {
            Hint(pluralStringResource(Res.plurals.feeding_overview_previous, it, it))
        }
    }
}

@Composable
private fun DaysCard(
    overview: FeedingOverview,
    today: LocalDate,
) {
    val max = overview.days.maxOf { it.count }
    OverviewCard(stringResource(Res.string.feeding_overview_by_day)) {
        if (overview.breastCount > 0 && overview.bottleCount > 0) Legend()
        overview.days.asReversed().forEach { DayRow(it, today, max) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s4)) {
        LegendEntry(stringResource(Res.string.feeding_overview_breastfeeds), Modifier.breastFill())
        LegendEntry(stringResource(Res.string.feeding_overview_bottles), Modifier.bottleFill())
    }
}

@Composable
private fun LegendEntry(
    label: String,
    fill: Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
        Box(Modifier.size(BAR_HEIGHT).then(fill))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The bar shows how many feeds; the text below gives the exact numbers. */
@Composable
private fun DayRow(
    day: FeedingOverviewDay,
    today: LocalDate,
    max: Int,
) {
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
    ) {
        Text(dayText(day.date, today), style = MaterialTheme.typography.titleSmall)
        if (day.count > 0) {
            Row(Modifier.fillMaxWidth().height(BAR_HEIGHT), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (day.breastCount > 0) {
                    Box(Modifier.weight(day.breastCount.toFloat()).fillMaxHeight().breastFill())
                }
                if (day.bottleCount > 0) {
                    Box(Modifier.weight(day.bottleCount.toFloat()).fillMaxHeight().bottleFill())
                }
                if (day.count < max) Spacer(Modifier.weight((max - day.count).toFloat()))
            }
        }
        Text(
            dayDetails(day),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun dayDetails(day: FeedingOverviewDay): String {
    if (day.count == 0) return stringResource(Res.string.feeding_overview_none)
    return buildList {
        if (day.breastCount > 0) {
            val count = day.breastCount
            add(pluralStringResource(Res.plurals.feeding_overview_breastfeed_count, count, count))
            add(durationText(day.breastDuration))
        }
        if (day.bottleCount > 0) {
            val count = day.bottleCount
            add(pluralStringResource(Res.plurals.feeding_overview_bottle_count, count, count))
            add(volumeText(day.bottleMl))
        }
    }.joinToString(" · ")
}

@Composable
private fun GapsCard(overview: FeedingOverview) {
    OverviewCard(stringResource(Res.string.feeding_overview_gaps)) {
        Values {
            overview.typicalGap?.let {
                SummaryValue(stringResource(Res.string.feeding_overview_gap_median), durationText(it))
            }
            overview.longestGap?.let {
                SummaryValue(stringResource(Res.string.feeding_overview_gap_longest), durationText(it))
            }
        }
        Hint(stringResource(Res.string.feeding_overview_gap_hint))
    }
}

@Composable
private fun DayNightCard(overview: FeedingOverview) {
    val morning = timeText(LocalTime(FeedingOverview.DAY_START_HOUR, 0))
    val evening = timeText(LocalTime(FeedingOverview.NIGHT_START_HOUR, 0))
    OverviewCard(stringResource(Res.string.feeding_overview_day_night)) {
        Values {
            SummaryValue("$morning – $evening", feedCount(overview.daytimeCount))
            SummaryValue("$evening – $morning", feedCount(overview.nighttimeCount))
        }
    }
}

@Composable
private fun feedCount(count: Int): String =
    pluralStringResource(Res.plurals.feeding_overview_feed_count, count, count)

@Composable
private fun MilkCard(overview: FeedingOverview) {
    OverviewCard(stringResource(Res.string.feeding_overview_milk)) {
        overview.milk.forEach { total ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    total.milk?.let { milkText(it) } ?: stringResource(Res.string.feeding_overview_milk_unknown),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Hint(
                    pluralStringResource(Res.plurals.feeding_overview_bottle_count, total.count, total.count) +
                        " · " + volumeText(total.milliliters),
                )
            }
        }
    }
}

@Composable
private fun OverviewCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
    ) {
        Column(Modifier.padding(LbSpacing.cardPadding), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Values(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s6),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) { content() }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/*
 * Themes give every record type the same hue, so the two kinds differ in form: solid for
 * breastfeeds, outlined for bottles.
 */
@Composable
private fun Modifier.breastFill(): Modifier = background(LittleBloomTheme.colors.feeding.accent, BAR_SHAPE)

@Composable
private fun Modifier.bottleFill(): Modifier =
    background(LittleBloomTheme.colors.feeding.container, BAR_SHAPE)
        .border(2.dp, LittleBloomTheme.colors.feeding.accent, BAR_SHAPE)

private val BAR_HEIGHT = 14.dp
private val BAR_SHAPE = RoundedCornerShape(4.dp)
