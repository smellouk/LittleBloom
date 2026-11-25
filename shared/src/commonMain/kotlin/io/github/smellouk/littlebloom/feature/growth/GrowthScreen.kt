package io.github.smellouk.littlebloom.feature.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbChartPoint
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbExtendedFab
import io.github.smellouk.littlebloom.core.designsystem.component.LbLineChart
import io.github.smellouk.littlebloom.core.designsystem.component.LbSectionHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_empty_growth
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.feature.sleep.SleepAction
import io.github.smellouk.littlebloom.feature.sleep.SleepUiState
import io.github.smellouk.littlebloom.feature.sleep.SleepViewModel
import io.github.smellouk.littlebloom.feature.sleep.sleepContent
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_edit
import io.github.smellouk.littlebloom.resources.c_more_options
import io.github.smellouk.littlebloom.resources.c_undo
import io.github.smellouk.littlebloom.resources.growth_add
import io.github.smellouk.littlebloom.resources.growth_birth
import io.github.smellouk.littlebloom.resources.growth_change_since
import io.github.smellouk.littlebloom.resources.growth_chart_single
import io.github.smellouk.littlebloom.resources.growth_deleted
import io.github.smellouk.littlebloom.resources.growth_empty_body
import io.github.smellouk.littlebloom.resources.growth_empty_title
import io.github.smellouk.littlebloom.resources.growth_measurements
import io.github.smellouk.littlebloom.resources.growth_metric_head
import io.github.smellouk.littlebloom.resources.growth_metric_length
import io.github.smellouk.littlebloom.resources.growth_metric_weight
import io.github.smellouk.littlebloom.resources.growth_no_metric_values
import io.github.smellouk.littlebloom.resources.growth_segment_growth
import io.github.smellouk.littlebloom.resources.growth_segment_sleep
import io.github.smellouk.littlebloom.resources.growth_title
import io.github.smellouk.littlebloom.resources.sleep_add
import io.github.smellouk.littlebloom.resources.sleep_deleted
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import io.github.smellouk.littlebloom.core.designsystem.resources.Res as DsRes

enum class GrowthTab { GROWTH, SLEEP }

/** Navigation callbacks of the Growth tab. */
internal class GrowthNavigation(
    val onAddMeasurement: () -> Unit,
    val onEditMeasurement: (RecordId) -> Unit,
    val onAddSleep: () -> Unit,
    val onEditSleep: (RecordId) -> Unit,
    val onSleepHistory: () -> Unit,
    val onEmergency: () -> Unit,
)

@Composable
internal fun GrowthTabRoute(
    navigation: GrowthNavigation,
    growthViewModel: GrowthViewModel = koinViewModel(),
    sleepViewModel: SleepViewModel = koinViewModel(),
) {
    var tab by rememberSaveable { mutableStateOf(GrowthTab.GROWTH) }
    val growth by growthViewModel.state.collectAsStateWithLifecycle()
    val sleep by sleepViewModel.state.collectAsStateWithLifecycle()
    GrowthTabScreen(
        tab = tab,
        onTab = { tab = it },
        growth = growth,
        onGrowthAction = growthViewModel::onAction,
        sleep = sleep,
        onSleepAction = sleepViewModel::onAction,
        navigation = navigation,
    )
}

@Composable
internal fun GrowthTabScreen(
    tab: GrowthTab,
    onTab: (GrowthTab) -> Unit,
    growth: GrowthUiState,
    onGrowthAction: (GrowthAction) -> Unit,
    sleep: SleepUiState,
    onSleepAction: (SleepAction) -> Unit,
    navigation: GrowthNavigation,
    formats: LbFormats = rememberLbFormats(),
) {
    val snackbar = remember { SnackbarHostState() }
    val undo = stringResource(Res.string.c_undo)
    val growthDeleted = stringResource(Res.string.growth_deleted)
    val sleepDeleted = stringResource(Res.string.sleep_deleted)
    LaunchedEffect(growth.undoAvailable) {
        if (growth.undoAvailable) {
            val result = snackbar.showSnackbar(growthDeleted, undo, duration = SnackbarDuration.Long)
            onGrowthAction(
                if (result ==
                    SnackbarResult.ActionPerformed
                ) {
                    GrowthAction.UndoDelete
                } else {
                    GrowthAction.UndoExpired
                },
            )
        }
    }
    LaunchedEffect(sleep.undoAvailable) {
        if (sleep.undoAvailable) {
            val result = snackbar.showSnackbar(sleepDeleted, undo, duration = SnackbarDuration.Long)
            onSleepAction(
                if (result ==
                    SnackbarResult.ActionPerformed
                ) {
                    SleepAction.UndoDelete
                } else {
                    SleepAction.UndoExpired
                },
            )
        }
    }
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = { FeatureTopBar(stringResource(Res.string.growth_title), navigation.onEmergency) },
        snackbarHost = { LbSnackbarHost(snackbar) },
        floatingActionButton = {
            if (tab == GrowthTab.GROWTH) {
                LbExtendedFab(
                    label = stringResource(Res.string.growth_add),
                    icon = LbIcons.Weight,
                    onClick = navigation.onAddMeasurement,
                    modifier = Modifier.testTag("growth_add"),
                )
            } else {
                LbExtendedFab(
                    label = stringResource(Res.string.sleep_add),
                    icon = LbIcons.Sleep,
                    onClick = navigation.onAddSleep,
                    modifier = Modifier.testTag("sleep_add"),
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding =
                PaddingValues(
                    start = LbSpacing.screenPaddingCompact,
                    end = LbSpacing.screenPaddingCompact,
                    bottom = LbSpacing.fabListBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            item(key = "segments") { TabSegments(tab, onTab) }
            when (tab) {
                GrowthTab.GROWTH -> growthContent(growth, onGrowthAction, navigation, formats)
                GrowthTab.SLEEP ->
                    sleepContent(sleep, onSleepAction, formats, navigation.onEditSleep, navigation.onSleepHistory)
            }
        }
    }
}

@Composable
private fun TabSegments(
    tab: GrowthTab,
    onTab: (GrowthTab) -> Unit,
) {
    val labels =
        mapOf(
            GrowthTab.GROWTH to stringResource(Res.string.growth_segment_growth),
            GrowthTab.SLEEP to stringResource(Res.string.growth_segment_sleep),
        )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = LbSpacing.s2)) {
        GrowthTab.entries.forEachIndexed { index, entry ->
            SegmentedButton(
                selected = tab == entry,
                onClick = { onTab(entry) },
                shape = SegmentedButtonDefaults.itemShape(index, GrowthTab.entries.size),
                modifier = Modifier.testTag("growth_segment_${entry.name.lowercase()}"),
            ) { Text(labels.getValue(entry)) }
        }
    }
}

private fun LazyListScope.growthContent(
    state: GrowthUiState,
    onAction: (GrowthAction) -> Unit,
    navigation: GrowthNavigation,
    formats: LbFormats,
) {
    if (state.loading) return
    if (state.rows.isEmpty() && state.points.isEmpty()) {
        item(key = "growth-empty") {
            LbEmptyState(
                title = stringResource(Res.string.growth_empty_title),
                body = stringResource(Res.string.growth_empty_body),
                illustration = vectorResource(DsRes.drawable.illus_empty_growth),
                actionLabel = stringResource(Res.string.growth_add),
                onAction = navigation.onAddMeasurement,
            )
        }
        return
    }
    item(key = "metrics") {
        val options =
            listOf(
                LbChipOption(GrowthMetric.WEIGHT, stringResource(Res.string.growth_metric_weight), LbIcons.Weight),
                LbChipOption(GrowthMetric.LENGTH, stringResource(Res.string.growth_metric_length), LbIcons.Length),
                LbChipOption(
                    GrowthMetric.HEAD,
                    stringResource(Res.string.growth_metric_head),
                    LbIcons.HeadCircumference,
                ),
            )
        LbChipSet(options, setOf(state.metric), onToggle = { onAction(GrowthAction.SelectMetric(it)) })
    }
    item(key = "chart") { GrowthChartCard(state, formats) }
    item(key = "measurements-header") { LbSectionHeader(stringResource(Res.string.growth_measurements)) }
    items(state.rows, key = { it.id.value }) { row ->
        MeasurementListRow(
            row = row,
            formats = formats,
            onClick = { navigation.onEditMeasurement(row.id) },
            onDelete = { onAction(GrowthAction.Delete(row.id)) },
        )
    }
}

@Composable
private fun GrowthChartCard(
    state: GrowthUiState,
    formats: LbFormats,
) {
    val units = rememberGrowthUnits()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(LbSpacing.s4), verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
            val points = state.points
            if (points.isEmpty()) {
                Text(
                    stringResource(Res.string.growth_no_metric_values),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            val max = points.maxOf { it.value }
            val min = points.minOf { it.value }
            val axisStyle = MaterialTheme.typography.labelSmall
            val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
            Text(formats.metricValue(state.metric, max, units), style = axisStyle, color = axisColor)
            LbLineChart(
                points = points.map { LbChartPoint(it.date.toEpochDays().toFloat(), state.metric.display(it.value)) },
                height = CHART_HEIGHT,
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formats.metricValue(state.metric, min, units),
                    style = axisStyle,
                    color = axisColor,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth()) {
                val first = points.first()
                val birth = stringResource(Res.string.growth_birth)
                Text(
                    if (first.isBirth) birth else formats.dateShort(first.date),
                    style = axisStyle,
                    color = axisColor,
                    modifier = Modifier.weight(1f),
                )
                if (points.size > 1) Text(formats.dateShort(points.last().date), style = axisStyle, color = axisColor)
            }
            if (points.size == 1) {
                Text(
                    stringResource(Res.string.growth_chart_single),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MeasurementListRow(
    row: MeasurementRow,
    formats: LbFormats,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val units = rememberGrowthUnits()
    var menu by remember { mutableStateOf(false) }
    val changeTemplate = stringResource(Res.string.growth_change_since)
    Box {
        LbTimelineRow(
            headline = formats.measurementSummary(row, units),
            time = formats.dateShort(row.date),
            type = LbRecordType.Growth,
            onClick = onClick,
            supporting =
                row.weightChange?.let {
                    fill(changeTemplate, weightDifference(it.grams, units), formats.dateShort(it.since))
                },
            onMoreClick = { menu = true },
            moreContentDescription = stringResource(Res.string.c_more_options),
        )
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

private val CHART_HEIGHT =
    androidx.compose.ui.unit
        .Dp(180f)
