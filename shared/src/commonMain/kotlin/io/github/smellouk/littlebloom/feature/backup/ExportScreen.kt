package io.github.smellouk.littlebloom.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.feature.growth.common.DatePickerDialogFor
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.FileCopy
import io.github.smellouk.littlebloom.feature.growth.common.InfoNote
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.PickerButton
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.backup_dismiss
import io.github.smellouk.littlebloom.resources.export_busy
import io.github.smellouk.littlebloom.resources.export_done
import io.github.smellouk.littlebloom.resources.export_format
import io.github.smellouk.littlebloom.resources.export_format_csv
import io.github.smellouk.littlebloom.resources.export_format_pdf
import io.github.smellouk.littlebloom.resources.export_from
import io.github.smellouk.littlebloom.resources.export_problem_failed
import io.github.smellouk.littlebloom.resources.export_problem_range
import io.github.smellouk.littlebloom.resources.export_problem_sections
import io.github.smellouk.littlebloom.resources.export_save
import io.github.smellouk.littlebloom.resources.export_section_diapers
import io.github.smellouk.littlebloom.resources.export_section_feeding
import io.github.smellouk.littlebloom.resources.export_section_growth
import io.github.smellouk.littlebloom.resources.export_section_sleep
import io.github.smellouk.littlebloom.resources.export_section_symptoms
import io.github.smellouk.littlebloom.resources.export_sections
import io.github.smellouk.littlebloom.resources.export_share
import io.github.smellouk.littlebloom.resources.export_title
import io.github.smellouk.littlebloom.resources.export_to
import io.github.smellouk.littlebloom.resources.export_warning
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberShareFileLauncher
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ExportDestination(
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    viewModel: ExportViewModel = koinViewModel(),
    dispatchers: DispatcherProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var pendingSave by rememberSaveable { mutableStateOf<String?>(null) }
    val saver =
        rememberFileSaverLauncher(
            dialogSettings = FileKitDialogSettings.createDefault(),
        ) { destination: PlatformFile? ->
            val source = pendingSave
            pendingSave = null
            if (source == null || destination == null) {
                viewModel.onAction(ExportAction.Handled(null))
                return@rememberFileSaverLauncher
            }
            scope.launch {
                try {
                    FileCopy.exportPath(source, destination, dispatchers.io)
                    viewModel.onAction(ExportAction.Handled(destination.name))
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    viewModel.onAction(ExportAction.HandOffFailed)
                }
            }
        }
    val share = rememberShareFileLauncher()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ExportEvent.Deliver ->
                    if (event.share) {
                        // The share sheet reports no result and the target may still read the
                        // file, so the ViewModel keeps it until the screen closes (or the next
                        // app start clears cache/export/ after a crash).
                        share.launch(PlatformFile(event.path))
                        viewModel.onAction(ExportAction.Handled(event.fileName))
                    } else {
                        pendingSave = event.path
                        val extension = if (event.format == ExportFormat.PDF) "pdf" else "csv"
                        saver.launch(event.fileName.removeSuffix(".$extension"), extension)
                    }
            }
        }
    }
    ExportScreen(state, viewModel::onAction, onBack, onEmergency)
}

@Composable
internal fun ExportScreen(
    state: ExportUiState,
    onAction: (ExportAction) -> Unit,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
) {
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = { FeatureTopBar(stringResource(Res.string.export_title), onEmergency, onBack = onBack) },
        bottomBar = {
            LbPinnedBottomBar {
                Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                    LbSecondaryButton(
                        stringResource(Res.string.export_share),
                        onClick = { onAction(ExportAction.Create(share = true)) },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f).testTag("export_share"),
                    )
                    LbPrimaryButton(
                        stringResource(Res.string.export_save),
                        onClick = { onAction(ExportAction.Create(share = false)) },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f).testTag("export_create"),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            // T8: the export leaves the app's encryption; say so before anything is created.
            InfoNote(stringResource(Res.string.export_warning), icon = LbIcons.Warning, warning = true)
            Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                PickerButton(
                    stringResource(Res.string.export_from),
                    formats.dateLong(state.from),
                    onClick = { picking = "from" },
                    modifier = Modifier.weight(1f),
                )
                PickerButton(
                    stringResource(Res.string.export_to),
                    formats.dateLong(state.to),
                    onClick = { picking = "to" },
                    modifier = Modifier.weight(1f),
                )
            }
            Text(stringResource(Res.string.export_sections), style = MaterialTheme.typography.titleMedium)
            Column {
                ExportSection.entries.forEach { section ->
                    val checked = section in state.sections
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .toggleable(checked, role = Role.Checkbox) { onAction(ExportAction.ToggleSection(section)) }
                            .testTag("export_section_${section.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(stringResource(section.label), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text(stringResource(Res.string.export_format), style = MaterialTheme.typography.titleMedium)
            LbChipSet(
                options =
                    listOf(
                        LbChipOption(ExportFormat.PDF, stringResource(Res.string.export_format_pdf)),
                        LbChipOption(ExportFormat.CSV, stringResource(Res.string.export_format_csv)),
                    ),
                selected = setOf(state.format),
                onToggle = { onAction(ExportAction.SetFormat(it)) },
            )
            if (state.busy) {
                Text(stringResource(Res.string.export_busy), style = MaterialTheme.typography.bodyLarge)
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            state.problem?.let { problem ->
                InfoNote(
                    text =
                        stringResource(
                            when (problem) {
                                ExportProblem.NO_SECTION -> Res.string.export_problem_sections
                                ExportProblem.RANGE_INVALID -> Res.string.export_problem_range
                                ExportProblem.FAILED -> Res.string.export_problem_failed
                            },
                        ),
                    icon = LbIcons.Warning,
                    warning = true,
                    action = {
                        LbTextButton(
                            stringResource(Res.string.backup_dismiss),
                            onClick = { onAction(ExportAction.DismissMessage) },
                        )
                    },
                )
            }
            state.done?.let {
                InfoNote(
                    text = fill(stringResource(Res.string.export_done), it),
                    action = {
                        LbTextButton(
                            stringResource(Res.string.backup_dismiss),
                            onClick = { onAction(ExportAction.DismissMessage) },
                        )
                    },
                )
            }
        }
    }
    when (picking) {
        "from" ->
            DatePickerDialogFor(state.from, onDismiss = { picking = null }) {
                picking = null
                onAction(ExportAction.SetFrom(it))
            }
        "to" ->
            DatePickerDialogFor(state.to, onDismiss = { picking = null }) {
                picking = null
                onAction(ExportAction.SetTo(it))
            }
    }
}

private val ExportSection.label: StringResource
    get() =
        when (this) {
            ExportSection.FEEDING -> Res.string.export_section_feeding
            ExportSection.DIAPERS -> Res.string.export_section_diapers
            ExportSection.SLEEP -> Res.string.export_section_sleep
            ExportSection.GROWTH -> Res.string.export_section_growth
            ExportSection.SYMPTOMS -> Res.string.export_section_symptoms
        }
