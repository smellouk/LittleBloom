package io.github.smellouk.littlebloom.feature.symptoms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignMasthead
import io.github.smellouk.littlebloom.core.designsystem.component.LbDayHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbExtendedFab
import io.github.smellouk.littlebloom.core.designsystem.component.LbIllustration
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.component.keepMastheadAttached
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.babies.babyAwareTitle
import io.github.smellouk.littlebloom.feature.growth.common.FAB_CLEARANCE
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.InsetListContent
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.insetItem
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_edit
import io.github.smellouk.littlebloom.resources.c_more_options_for
import io.github.smellouk.littlebloom.resources.c_undo
import io.github.smellouk.littlebloom.resources.learn_title
import io.github.smellouk.littlebloom.resources.symptoms_add
import io.github.smellouk.littlebloom.resources.symptoms_attachments_audio
import io.github.smellouk.littlebloom.resources.symptoms_attachments_photo
import io.github.smellouk.littlebloom.resources.symptoms_attachments_video
import io.github.smellouk.littlebloom.resources.symptoms_deleted
import io.github.smellouk.littlebloom.resources.symptoms_empty_body
import io.github.smellouk.littlebloom.resources.symptoms_empty_title
import io.github.smellouk.littlebloom.resources.symptoms_filter_all
import io.github.smellouk.littlebloom.resources.symptoms_filter_label
import io.github.smellouk.littlebloom.resources.symptoms_filter_title
import io.github.smellouk.littlebloom.resources.symptoms_filtered_empty
import io.github.smellouk.littlebloom.resources.symptoms_info
import io.github.smellouk.littlebloom.resources.symptoms_info_dismiss
import io.github.smellouk.littlebloom.resources.symptoms_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Key under which the detail screen hands a deleted observation id back to the list. */
internal const val DELETED_OBSERVATION_KEY = "deleted_observation"

@Composable
internal fun SymptomsListRoute(
    savedStateHandle: SavedStateHandle,
    onAdd: () -> Unit,
    onOpen: (RecordId) -> Unit,
    onEdit: (RecordId) -> Unit,
    onEmergency: () -> Unit,
    onLearn: () -> Unit = {},
    viewModel: SymptomsListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val deleted by savedStateHandle.getStateFlow<String?>(DELETED_OBSERVATION_KEY, null).collectAsStateWithLifecycle()
    LaunchedEffect(deleted) {
        deleted?.let {
            viewModel.onAction(SymptomsListAction.Delete(RecordId(it)))
            savedStateHandle[DELETED_OBSERVATION_KEY] = null
        }
    }
    SymptomsListScreen(state, viewModel::onAction, onAdd, onOpen, onEdit, onEmergency, onLearn = onLearn)
}

@Composable
internal fun SymptomsListScreen(
    state: SymptomsListUiState,
    onAction: (SymptomsListAction) -> Unit,
    onAdd: () -> Unit,
    onOpen: (RecordId) -> Unit,
    onEdit: (RecordId) -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
    onLearn: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val deletedMessage = stringResource(Res.string.symptoms_deleted)
    val undoLabel = stringResource(Res.string.c_undo)
    LaunchedEffect(state.pendingDelete) {
        if (state.pendingDelete != null) {
            val result = snackbar.showSnackbar(deletedMessage, undoLabel, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) onAction(SymptomsListAction.UndoDelete)
        } else {
            snackbar.currentSnackbarData?.dismiss()
        }
    }
    val scrollState = rememberLazyListState()
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                null,
                onEmergency,
                artwork = DesignArt.Note,
                artworkScrollState = scrollState,
            )
        },
        snackbarHost = { LbSnackbarHost(snackbar) },
        floatingActionButton = {
            if (!lbIsLargeFontScale()) {
                LbExtendedFab(
                    label = stringResource(Res.string.symptoms_add),
                    icon = Icons.Rounded.Add,
                    onClick = onAdd,
                    modifier = Modifier.testTag("symptoms_add"),
                )
            }
        },
        bottomBar = {
            if (lbIsLargeFontScale()) {
                LbPinnedBottomBar {
                    LbPrimaryButton(
                        text = stringResource(Res.string.symptoms_add),
                        icon = Icons.Rounded.Add,
                        onClick = onAdd,
                        modifier = Modifier.testTag("symptoms_add"),
                    )
                }
            }
        },
    ) { padding ->
        LazyColumn(
            state = scrollState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .keepMastheadAttached()
                    .testTag("observation_list"),
            contentPadding =
                PaddingValues(
                    bottom = FAB_CLEARANCE,
                ),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            item(key = "masthead") {
                val title = stringResource(Res.string.symptoms_title)
                DesignMasthead(title, DesignArt.Note, titleContent = babyAwareTitle(title, BabyHeaderMode.SWITCH))
            }
            if (state.infoVisible) {
                insetItem(key = "info") {
                    CompactInfoRow(
                        text = stringResource(Res.string.symptoms_info),
                        dismissLabel = stringResource(Res.string.symptoms_info_dismiss),
                        onDismiss = { onAction(SymptomsListAction.DismissInfo) },
                        modifier = Modifier.padding(top = LbSpacing.s2),
                    )
                }
            }
            insetItem(key = "learn") {
                LbNavigationRow(
                    label = stringResource(Res.string.learn_title),
                    icon = LbIcons.Library,
                    onClick = onLearn,
                    modifier = Modifier.testTag("journal_learn"),
                )
            }
            if (state.hasAny) {
                insetItem(
                    key = "filters",
                ) { CategoryFilter(state.filter) { onAction(SymptomsListAction.SelectFilter(it)) } }
            }
            when {
                state.loading -> insetItem { LbLoadingState() }
                !state.hasAny ->
                    insetItem(key = "empty") {
                        LbEmptyState(
                            title = stringResource(Res.string.symptoms_empty_title),
                            body = stringResource(Res.string.symptoms_empty_body),
                            illustration = LbIllustration.EmptySymptoms,
                            // The FAB is the single "Add observation" action (no duplicate button).
                        )
                    }
                state.days.isEmpty() ->
                    insetItem(key = "filtered-empty") {
                        Text(
                            stringResource(Res.string.symptoms_filtered_empty),
                            modifier = Modifier.padding(vertical = LbSpacing.s6),
                        )
                    }
                else ->
                    state.days.forEach { day ->
                        insetItem(key = "day-${day.date}") {
                            LbDayHeader(formats.dayHeader(day.date, state.today))
                        }
                        items(day.items, key = { it.id.value }) { item ->
                            InsetListContent {
                                ObservationRow(
                                    item,
                                    formats,
                                    onOpen = { onOpen(item.id) },
                                    onEdit = { onEdit(item.id) },
                                ) {
                                    onAction(SymptomsListAction.Delete(item.id))
                                }
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun CategoryFilter(
    selected: ObservationCategory?,
    onSelect: (ObservationCategory?) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = stringResource(selected?.label ?: Res.string.symptoms_filter_all)
    OutlinedButton(
        onClick = { open = true },
        modifier = Modifier.heightIn(min = LbSizes.minTouchTarget).testTag("symptoms_filter"),
    ) {
        Text(
            fill(stringResource(Res.string.symptoms_filter_label), current),
            style = MaterialTheme.typography.labelLarge,
        )
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
    }
    if (open) {
        CategorySheet(
            title = stringResource(Res.string.symptoms_filter_title),
            choices = listOf(CategoryChoice(null, stringResource(Res.string.symptoms_filter_all))) + categoryChoices(),
            selected = selected,
            onSelect = {
                open = false
                onSelect(it)
            },
            onDismiss = { open = false },
            tagPrefix = "symptoms_filter",
        )
    }
}

@Composable
private fun ObservationRow(
    item: ObservationListItem,
    formats: LbFormats,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val counts =
        listOfNotNull(
            item.photos.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.symptoms_attachments_photo, it, it) },
            item.audios.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.symptoms_attachments_audio, it, it) },
            item.videos.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.symptoms_attachments_video, it, it) },
        )
    val description =
        item.description.let {
            if (it.length >
                PREVIEW_CHARS
            ) {
                it.take(PREVIEW_CHARS).trimEnd() + "…"
            } else {
                it
            }
        }
    val supporting = listOf(description, counts.joinToString(" · ")).filter { it.isNotBlank() }.joinToString("\n")
    Box {
        LbTimelineRow(
            headline = stringResource(item.category.label),
            time = formats.time(item.at.time),
            type = LbRecordType.Symptom,
            onClick = onOpen,
            supporting = supporting,
            onMoreClick = { menu = true },
            moreContentDescription =
                fill(
                    stringResource(Res.string.c_more_options_for),
                    "${stringResource(item.category.label)}, ${formats.time(item.at.time)}",
                ),
        )
        Box(Modifier.align(Alignment.TopEnd)) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(Res.string.c_edit)) }, onClick = {
                    menu = false
                    onEdit()
                })
                DropdownMenuItem(text = { Text(stringResource(Res.string.c_delete)) }, onClick = {
                    menu = false
                    onDelete()
                })
            }
        }
    }
}

private const val PREVIEW_CHARS = 140
