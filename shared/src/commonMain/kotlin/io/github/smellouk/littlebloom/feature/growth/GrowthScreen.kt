package io.github.smellouk.littlebloom.feature.growth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignMasthead
import io.github.smellouk.littlebloom.core.designsystem.component.LbChartPoint
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbExtendedFab
import io.github.smellouk.littlebloom.core.designsystem.component.LbIllustration
import io.github.smellouk.littlebloom.core.designsystem.component.LbLineChart
import io.github.smellouk.littlebloom.core.designsystem.component.LbListRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSectionHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbSegment
import io.github.smellouk.littlebloom.core.designsystem.component.LbSegmentGroup
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.component.keepMastheadAttached
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import io.github.smellouk.littlebloom.feature.growth.common.FAB_CLEARANCE
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.InsetListContent
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.insetItem
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.feature.sleep.SleepAction
import io.github.smellouk.littlebloom.feature.sleep.SleepUiState
import io.github.smellouk.littlebloom.feature.sleep.SleepViewModel
import io.github.smellouk.littlebloom.feature.sleep.sleepContent
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_edit
import io.github.smellouk.littlebloom.resources.c_more_options_for
import io.github.smellouk.littlebloom.resources.c_undo
import io.github.smellouk.littlebloom.resources.growth_add
import io.github.smellouk.littlebloom.resources.growth_birth
import io.github.smellouk.littlebloom.resources.growth_change_since
import io.github.smellouk.littlebloom.resources.growth_chart_hint
import io.github.smellouk.littlebloom.resources.growth_chart_point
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
import io.github.smellouk.littlebloom.resources.growth_table_date
import io.github.smellouk.littlebloom.resources.growth_table_hide
import io.github.smellouk.littlebloom.resources.growth_table_show
import io.github.smellouk.littlebloom.resources.growth_title
import io.github.smellouk.littlebloom.resources.sleep_add
import io.github.smellouk.littlebloom.resources.sleep_deleted
import io.github.smellouk.littlebloom.resources.sleep_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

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
    val openSleep by PendingAppIntent.openSleepTimer.collectAsStateWithLifecycle()
    LaunchedEffect(openSleep) {
        if (openSleep) {
            tab = GrowthTab.SLEEP
            PendingAppIntent.sleepTimerOpened()
        }
    }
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
    val scrollState = rememberLazyListState()
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                null,
                navigation.onEmergency,
                artwork = if (tab == GrowthTab.SLEEP) DesignArt.Sleep else DesignArt.Growth,
                artworkScrollState = scrollState,
            )
        },
        snackbarHost = { LbSnackbarHost(snackbar) },
        floatingActionButton = {
            if (!lbIsLargeFontScale()) {
                if (tab == GrowthTab.GROWTH) {
                    LbExtendedFab(
                        label = stringResource(Res.string.growth_add),
                        icon = Icons.Rounded.Add,
                        onClick = navigation.onAddMeasurement,
                        modifier = Modifier.testTag("growth_add"),
                    )
                } else {
                    LbExtendedFab(
                        label = stringResource(Res.string.sleep_add),
                        icon = Icons.Rounded.Add,
                        onClick = navigation.onAddSleep,
                        modifier = Modifier.testTag("sleep_add"),
                    )
                }
            }
        },
        bottomBar = {
            if (lbIsLargeFontScale()) {
                LbPinnedBottomBar {
                    if (tab == GrowthTab.GROWTH) {
                        LbPrimaryButton(
                            text = stringResource(Res.string.growth_add),
                            icon = Icons.Rounded.Add,
                            onClick = navigation.onAddMeasurement,
                            modifier = Modifier.testTag("growth_add"),
                        )
                    } else {
                        LbPrimaryButton(
                            text = stringResource(Res.string.sleep_add),
                            icon = Icons.Rounded.Add,
                            onClick = navigation.onAddSleep,
                            modifier = Modifier.testTag("sleep_add"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier.fillMaxSize().padding(padding).keepMastheadAttached(),
            contentPadding =
                PaddingValues(
                    bottom = FAB_CLEARANCE,
                ),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            item(key = "masthead") {
                val title =
                    stringResource(
                        if (tab ==
                            GrowthTab.SLEEP
                        ) {
                            Res.string.sleep_title
                        } else {
                            Res.string.growth_title
                        },
                    )
                DesignMasthead(
                    title,
                    if (tab ==
                        GrowthTab.SLEEP
                    ) {
                        DesignArt.Sleep
                    } else {
                        DesignArt.Growth
                    },
                )
            }
            insetItem(key = "segments") { TabSegments(tab, onTab) }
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
    LbSegmentGroup(Modifier.padding(vertical = LbSpacing.s2)) { choiceModifier ->
        GrowthTab.entries.forEach { entry ->
            LbSegment(
                selected = tab == entry,
                onClick = { onTab(entry) },
                label = labels.getValue(entry),
                modifier = choiceModifier.testTag("growth_segment_${entry.name.lowercase()}"),
            )
        }
    }
}

private fun LazyListScope.growthContent(
    state: GrowthUiState,
    onAction: (GrowthAction) -> Unit,
    navigation: GrowthNavigation,
    formats: LbFormats,
) {
    if (state.loading) {
        insetItem { LbLoadingState() }
        return
    }
    if (state.rows.isEmpty() && state.points.isEmpty()) {
        insetItem(key = "growth-empty") {
            LbEmptyState(
                title = stringResource(Res.string.growth_empty_title),
                body = stringResource(Res.string.growth_empty_body),
                illustration = LbIllustration.EmptyGrowth,
            )
        }
        return
    }
    insetItem(key = "metrics") {
        val options =
            listOf(
                LbChipOption(GrowthMetric.WEIGHT, stringResource(GrowthMetric.WEIGHT.label), LbIcons.Weight),
                LbChipOption(GrowthMetric.LENGTH, stringResource(GrowthMetric.LENGTH.label), LbIcons.Length),
                LbChipOption(GrowthMetric.HEAD, stringResource(GrowthMetric.HEAD.label), LbIcons.HeadCircumference),
            )
        LbChipSet(options, setOf(state.metric), onToggle = { onAction(GrowthAction.SelectMetric(it)) })
    }
    insetItem(key = "chart") { GrowthChartCard(state, formats) }
    insetItem(key = "measurements-header") { LbSectionHeader(stringResource(Res.string.growth_measurements)) }
    items(state.rows, key = { it.id.value }) { row ->
        LbListRow {
            InsetListContent {
                MeasurementListRow(
                    row = row,
                    formats = formats,
                    onClick = { navigation.onEditMeasurement(row.id) },
                    onDelete = { onAction(GrowthAction.Delete(row.id)) },
                )
            }
        }
    }
}

@Composable
private fun GrowthChartCard(
    state: GrowthUiState,
    formats: LbFormats,
) {
    val units = rememberGrowthUnits()
    val birth = stringResource(Res.string.growth_birth)
    var showTable by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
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

            fun dateOf(point: GrowthPoint) = if (point.isBirth) birth else formats.dateShort(point.date)
            LbTextButton(
                stringResource(if (showTable) Res.string.growth_table_hide else Res.string.growth_table_show),
                onClick = { showTable = !showTable },
                modifier = Modifier.testTag("growth_table_toggle"),
            )
            if (showTable) {
                MeasurementTable(
                    header = stringResource(state.metric.label),
                    rows = points.reversed().map { dateOf(it) to formats.metricValue(state.metric, it.value, units) },
                )
            }
            // The newest value is shown by default; tapping the chart picks the nearest point.
            var selected by remember(state.metric, points) { mutableStateOf(points.lastIndex) }
            val max = points.maxOf { it.value }
            val min = points.minOf { it.value }
            val axisStyle = MaterialTheme.typography.labelSmall
            val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
            Text(formats.metricValue(state.metric, max, units), style = axisStyle, color = axisColor)
            val chartPoints =
                points.map {
                    LbChartPoint(
                        it.date.toEpochDays().toFloat(),
                        state.metric.display(it.value),
                    )
                }
            Box {
                LbLineChart(points = chartPoints, height = CHART_HEIGHT)
                SelectionOverlay(chartPoints, selected, onSelect = { selected = it }, Modifier.matchParentSize())
            }
            Text(formats.metricValue(state.metric, min, units), style = axisStyle, color = axisColor)
            Row(Modifier.fillMaxWidth()) {
                Text(dateOf(points.first()), style = axisStyle, color = axisColor, modifier = Modifier.weight(1f))
                if (points.size > 1) Text(dateOf(points.last()), style = axisStyle, color = axisColor)
            }
            points.getOrNull(selected)?.let { point ->
                Text(
                    fill(
                        stringResource(Res.string.growth_chart_point),
                        dateOf(point),
                        formats.metricValue(state.metric, point.value, units),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("growth_chart_selected"),
                )
            }
            Text(
                stringResource(
                    if (points.size == 1) Res.string.growth_chart_single else Res.string.growth_chart_hint,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Taps on the chart select the nearest point by date and draw a ring around it. Uses the same
 * mapping as [LbLineChart] (6 dp inner padding, values scaled to the full height).
 */
@Composable
private fun SelectionOverlay(
    points: List<LbChartPoint>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ring = LittleBloomTheme.colors.growth.accent
    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }
    Canvas(
        modifier.pointerInput(points) {
            detectTapGestures { tap ->
                val pad = CHART_PAD.toPx()
                val xs =
                    points.map {
                        pad + (it.x - minX) /
                            (maxX - minX).coerceAtLeast(
                                1e-6f,
                            ) * (size.width - 2 * pad)
                    }
                val nearest = xs.indices.minByOrNull { kotlin.math.abs(xs[it] - tap.x) }
                if (nearest != null) onSelect(nearest)
            }
        },
    ) {
        val point = points.getOrNull(selected) ?: return@Canvas
        val pad = CHART_PAD.toPx()
        val center =
            Offset(
                pad + (point.x - minX) / (maxX - minX).coerceAtLeast(1e-6f) * (size.width - 2 * pad),
                size.height - pad - (point.y - minY) / (maxY - minY).coerceAtLeast(1e-6f) * (size.height - 2 * pad),
            )
        drawCircle(ring, radius = 7.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
    }
}

/** The chart's values as a plain two-column table: readable on its own and by screen readers. */
@Composable
private fun MeasurementTable(
    header: String,
    rows: List<Pair<String, String>>,
) {
    val dateHeader = stringResource(Res.string.growth_table_date)
    Column(Modifier.fillMaxWidth().testTag("growth_table")) {
        TableRow(dateHeader, header, isHeader = true)
        rows.forEach { (date, value) -> TableRow(date, value, isHeader = false) }
    }
}

@Composable
private fun TableRow(
    date: String,
    value: String,
    isHeader: Boolean,
) {
    val style = if (isHeader) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .semantics(mergeDescendants = true) { if (isHeader) heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(date, style = style, modifier = Modifier.weight(1f))
            Text(value, style = style, modifier = Modifier.weight(1f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

internal val GrowthMetric.label: StringResource
    get() =
        when (this) {
            GrowthMetric.WEIGHT -> Res.string.growth_metric_weight
            GrowthMetric.LENGTH -> Res.string.growth_metric_length
            GrowthMetric.HEAD -> Res.string.growth_metric_head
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
    val lines =
        formats.measurementLines(row, units) +
            listOfNotNull(
                row.weightChange?.let {
                    fill(changeTemplate, formats.weightDifference(it.grams, units), formats.dateShort(it.since))
                },
            )
    Box {
        LbTimelineRow(
            headline = formats.dateLong(row.date),
            time = "",
            type = LbRecordType.Growth,
            onClick = onClick,
            supporting = lines.joinToString("\n"),
            onMoreClick = { menu = true },
            moreContentDescription = fill(stringResource(Res.string.c_more_options_for), formats.dateLong(row.date)),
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

private val CHART_HEIGHT = 180.dp

/** Inner padding of [LbLineChart]'s plot area. */
private val CHART_PAD = 6.dp
