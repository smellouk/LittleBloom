package io.github.smellouk.littlebloom.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSectionHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbSheetHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.FileCopy
import io.github.smellouk.littlebloom.feature.growth.common.InfoNote
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.backup_back_up_first
import io.github.smellouk.littlebloom.resources.backup_busy_creating
import io.github.smellouk.littlebloom.resources.backup_busy_restoring
import io.github.smellouk.littlebloom.resources.backup_busy_undoing
import io.github.smellouk.littlebloom.resources.backup_continue
import io.github.smellouk.littlebloom.resources.backup_create
import io.github.smellouk.littlebloom.resources.backup_create_hint
import io.github.smellouk.littlebloom.resources.backup_dismiss
import io.github.smellouk.littlebloom.resources.backup_export
import io.github.smellouk.littlebloom.resources.backup_export_hint
import io.github.smellouk.littlebloom.resources.backup_export_open
import io.github.smellouk.littlebloom.resources.backup_last
import io.github.smellouk.littlebloom.resources.backup_never
import io.github.smellouk.littlebloom.resources.backup_password
import io.github.smellouk.littlebloom.resources.backup_password_confirm
import io.github.smellouk.littlebloom.resources.backup_password_hide
import io.github.smellouk.littlebloom.resources.backup_password_mismatch
import io.github.smellouk.littlebloom.resources.backup_password_show
import io.github.smellouk.littlebloom.resources.backup_password_title
import io.github.smellouk.littlebloom.resources.backup_password_too_short
import io.github.smellouk.littlebloom.resources.backup_password_warning
import io.github.smellouk.littlebloom.resources.backup_problem_backup
import io.github.smellouk.littlebloom.resources.backup_problem_changed_during_restore
import io.github.smellouk.littlebloom.resources.backup_problem_corrupt
import io.github.smellouk.littlebloom.resources.backup_problem_newer
import io.github.smellouk.littlebloom.resources.backup_problem_read
import io.github.smellouk.littlebloom.resources.backup_problem_restore
import io.github.smellouk.littlebloom.resources.backup_problem_save
import io.github.smellouk.littlebloom.resources.backup_problem_undo
import io.github.smellouk.littlebloom.resources.backup_problem_wrong_password
import io.github.smellouk.littlebloom.resources.backup_reminder
import io.github.smellouk.littlebloom.resources.backup_reminder_2_weeks
import io.github.smellouk.littlebloom.resources.backup_reminder_monthly
import io.github.smellouk.littlebloom.resources.backup_reminder_off
import io.github.smellouk.littlebloom.resources.backup_reminder_weekly
import io.github.smellouk.littlebloom.resources.backup_restore_back_up_first
import io.github.smellouk.littlebloom.resources.backup_restore_cancel
import io.github.smellouk.littlebloom.resources.backup_restore_confirm_text
import io.github.smellouk.littlebloom.resources.backup_restore_confirm_title
import io.github.smellouk.littlebloom.resources.backup_restore_hint
import io.github.smellouk.littlebloom.resources.backup_restore_pick
import io.github.smellouk.littlebloom.resources.backup_restore_replace
import io.github.smellouk.littlebloom.resources.backup_restore_selected
import io.github.smellouk.littlebloom.resources.backup_restore_start
import io.github.smellouk.littlebloom.resources.backup_restore_timer_running
import io.github.smellouk.littlebloom.resources.backup_restore_title
import io.github.smellouk.littlebloom.resources.backup_restored
import io.github.smellouk.littlebloom.resources.backup_saved
import io.github.smellouk.littlebloom.resources.backup_section_backup
import io.github.smellouk.littlebloom.resources.backup_stop_timer
import io.github.smellouk.littlebloom.resources.backup_strength
import io.github.smellouk.littlebloom.resources.backup_strength_fair
import io.github.smellouk.littlebloom.resources.backup_strength_strong
import io.github.smellouk.littlebloom.resources.backup_strength_weak
import io.github.smellouk.littlebloom.resources.backup_title
import io.github.smellouk.littlebloom.resources.backup_undo_confirm_text
import io.github.smellouk.littlebloom.resources.backup_undo_confirm_title
import io.github.smellouk.littlebloom.resources.backup_undo_restore
import io.github.smellouk.littlebloom.resources.backup_undo_since
import io.github.smellouk.littlebloom.resources.backup_undone
import io.github.smellouk.littlebloom.resources.c_cancel
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

@Composable
internal fun BackupDestination(
    onBack: () -> Unit,
    onExport: () -> Unit,
    onEmergency: () -> Unit,
    viewModel: BackupViewModel = koinViewModel(),
    tempFiles: TempFiles = koinInject(),
    dispatchers: DispatcherProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var pendingSave by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    val saver =
        rememberFileSaverLauncher(
            dialogSettings = FileKitDialogSettings.createDefault(),
        ) { destination: PlatformFile? ->
            val source = pendingSave
            val name = pendingName
            pendingSave = null
            pendingName = null
            if (source == null || destination == null) {
                viewModel.onAction(BackupAction.BackupSaved(null))
                return@rememberFileSaverLauncher
            }
            scope.launch {
                try {
                    FileCopy.exportPath(source, destination, dispatchers.io)
                    viewModel.onAction(BackupAction.BackupSaved(destination.name.ifEmpty { name }))
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    viewModel.onAction(BackupAction.BackupSaveFailed)
                }
            }
        }
    val picker =
        rememberFilePickerLauncher(type = FileKitType.File()) { file: PlatformFile? ->
            if (file == null) return@rememberFilePickerLauncher
            val target = tempFiles.newTempPath("lbbackup")
            scope.launch {
                try {
                    FileCopy.importToPath(file, target, dispatchers.io)
                    viewModel.onAction(BackupAction.RestoreFilePicked(target, file.name))
                } catch (e: CancellationException) {
                    tempFiles.delete(target)
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    viewModel.onAction(BackupAction.RestoreFileUnreadable)
                }
            }
        }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is BackupEvent.SaveBackup -> {
                    pendingSave = event.path
                    pendingName = event.fileName
                    saver.launch(event.fileName.removeSuffix(".lbbackup"), "lbbackup")
                }
            }
        }
    }
    BackupScreen(
        state = state,
        onAction = viewModel::onAction,
        onPickRestoreFile = { picker.launch() },
        onBack = onBack,
        onExport = onExport,
        onEmergency = onEmergency,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BackupScreen(
    state: BackupUiState,
    onAction: (BackupAction) -> Unit,
    onPickRestoreFile: () -> Unit,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
) {
    val scroll = rememberScrollState()
    // Results and problems are shown at the top: bring them into view.
    val passwordRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(state.outcome, state.problem, state.busy) {
        when {
            // A wrong password is shown at the field itself: keep the field and its error in view.
            state.problem == BackupProblem.WRONG_PASSWORD -> passwordRequester.bringIntoView()
            state.outcome != null || state.problem != null || state.busy != null -> scroll.animateScrollTo(0)
        }
    }
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = { FeatureTopBar(stringResource(Res.string.backup_title), onEmergency, onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            val busy = state.busy
            if (busy != null) BusyCard(busy)
            state.problem?.takeIf { it != BackupProblem.WRONG_PASSWORD }?.let { problem ->
                InfoNote(
                    text = stringResource(problem.message),
                    icon = LbIcons.Warning,
                    warning = true,
                    action = {
                        LbTextButton(
                            stringResource(Res.string.backup_dismiss),
                            onClick = { onAction(BackupAction.DismissMessage) },
                        )
                    },
                )
            }
            state.outcome?.let { outcome ->
                InfoNote(
                    text =
                        when (outcome) {
                            is BackupOutcome.Saved -> fill(stringResource(Res.string.backup_saved), outcome.fileName)
                            BackupOutcome.Restored -> stringResource(Res.string.backup_restored)
                            BackupOutcome.Undone -> stringResource(Res.string.backup_undone)
                        },
                    icon = LbIcons.Info,
                    action = {
                        LbTextButton(
                            stringResource(Res.string.backup_dismiss),
                            onClick = { onAction(BackupAction.DismissMessage) },
                        )
                    },
                )
            }

            // 1. Backup: the main, everyday action.
            LbSectionHeader(stringResource(Res.string.backup_section_backup))
            Text(stringResource(Res.string.backup_create_hint), style = MaterialTheme.typography.bodyLarge)
            val last = state.lastBackupAt
            if (last == null) {
                InfoNote(stringResource(Res.string.backup_never), icon = LbIcons.Backup, warning = true)
            } else {
                Text(
                    fill(stringResource(Res.string.backup_last), formats.dateLong(last.date), formats.time(last.time)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LbPrimaryButton(
                stringResource(Res.string.backup_create),
                onClick = { onAction(BackupAction.CreateBackup) },
                icon = LbIcons.Encrypted,
                enabled = busy == null,
                modifier = Modifier.testTag("backup_create"),
            )
            Text(stringResource(Res.string.backup_reminder), style = MaterialTheme.typography.titleSmall)
            LbChipSet(
                options = BackupReminderOptions.map { LbChipOption(it, stringResource(reminderLabel(it))) },
                selected = setOf(state.reminderInterval),
                onToggle = { onAction(BackupAction.SetReminder(it)) },
            )

            // 2. Export: the one entry to the report screen.
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LbSectionHeader(stringResource(Res.string.backup_export))
            Text(
                stringResource(Res.string.backup_export_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LbSecondaryButton(
                stringResource(Res.string.backup_export_open),
                onClick = onExport,
                modifier = Modifier.testTag("export_open"),
            )

            // 3. Restore: rare and replaces data, so it comes last and is never the primary button.
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LbSectionHeader(stringResource(Res.string.backup_restore_title))
            Text(
                stringResource(Res.string.backup_restore_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val fileName = state.restoreFileName
            if (fileName == null) {
                LbSecondaryButton(
                    stringResource(Res.string.backup_restore_pick),
                    onClick = onPickRestoreFile,
                    icon = LbIcons.Restore,
                    enabled = busy == null,
                    modifier = Modifier.testTag("restore_pick"),
                )
            } else {
                SelectedBackup(fileName, state.restoreFileDate, formats)
                PasswordField(
                    value = state.restorePassword,
                    onValueChange = { onAction(BackupAction.SetRestorePassword(it)) },
                    label = stringResource(Res.string.backup_password),
                    visible = state.restorePasswordVisible,
                    onToggleVisible = { onAction(BackupAction.ToggleRestorePasswordVisible) },
                    error =
                        if (state.problem == BackupProblem.WRONG_PASSWORD) {
                            stringResource(Res.string.backup_problem_wrong_password)
                        } else {
                            null
                        },
                    modifier = Modifier.bringIntoViewRequester(passwordRequester).testTag("restore_password"),
                )
                LbSecondaryButton(
                    stringResource(Res.string.backup_restore_start),
                    onClick = { onAction(BackupAction.RequestRestore) },
                    enabled = state.restorePassword.isNotEmpty() && busy == null,
                    modifier = Modifier.testTag("restore_continue"),
                )
                LbTextButton(
                    stringResource(Res.string.backup_restore_cancel),
                    onClick = { onAction(BackupAction.CancelRestore) },
                )
            }
            val undoSince = state.undoAvailableSince
            if (undoSince != null) {
                Text(
                    fill(
                        stringResource(Res.string.backup_undo_since),
                        formats.dateLong(undoSince.date),
                        formats.time(undoSince.time),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LbSecondaryButton(
                    stringResource(Res.string.backup_undo_restore),
                    onClick = { onAction(BackupAction.RequestUndoRestore) },
                    enabled = busy == null,
                    modifier = Modifier.testTag("restore_undo"),
                )
            }
        }
    }

    if (state.showPasswordSheet) {
        ModalBottomSheet(
            onDismissRequest = { onAction(BackupAction.CancelPassword) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            BackupPasswordContent(state, onAction)
        }
    }
    if (state.showRestoreConfirm) {
        BasicAlertDialog(onDismissRequest = { onAction(BackupAction.CancelRestore) }) {
            RestoreConfirmContent(state.timerRunning, onAction, state.restoreFileName, state.restoreFileDate, formats)
        }
    }
    if (state.showUndoConfirm) {
        LbConfirmDialog(
            title = stringResource(Res.string.backup_undo_confirm_title),
            text = stringResource(Res.string.backup_undo_confirm_text),
            confirmLabel = stringResource(Res.string.backup_undo_restore),
            dismissLabel = stringResource(Res.string.c_cancel),
            onConfirm = { onAction(BackupAction.ConfirmUndoRestore) },
            onDismiss = { onAction(BackupAction.CancelUndoRestore) },
            destructive = true,
        )
    }
}

@Composable
private fun BusyCard(busy: BackupBusy) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            Modifier.fillMaxWidth().padding(LbSpacing.s4),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            Text(
                stringResource(
                    when (busy) {
                        BackupBusy.CREATING -> Res.string.backup_busy_creating
                        BackupBusy.RESTORING -> Res.string.backup_busy_restoring
                        BackupBusy.UNDOING -> Res.string.backup_busy_undoing
                    },
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!LittleBloomTheme.reducedMotion) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

/** Content of the backup password sheet (also screenshot-tested on its own). */
@Composable
internal fun BackupPasswordContent(
    state: BackupUiState,
    onAction: (BackupAction) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .exposeTestTags()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = LbSpacing.s4),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            LbSheetHeader(
                title = stringResource(Res.string.backup_password_title),
                closeContentDescription = stringResource(Res.string.c_cancel),
                onClose = { onAction(BackupAction.CancelPassword) },
            )
        }
        Column(Modifier.padding(horizontal = LbSpacing.s4), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
            PasswordField(
                value = state.password,
                onValueChange = { onAction(BackupAction.SetPassword(it)) },
                label = stringResource(Res.string.backup_password),
                visible = state.passwordVisible,
                onToggleVisible = { onAction(BackupAction.TogglePasswordVisible) },
                error =
                    if (state.passwordProblem ==
                        PasswordProblem.TOO_SHORT
                    ) {
                        stringResource(Res.string.backup_password_too_short)
                    } else {
                        null
                    },
                supporting =
                    state.strength?.let {
                        fill(
                            stringResource(Res.string.backup_strength),
                            stringResource(it.label),
                        )
                    },
                modifier = Modifier.testTag("backup_password"),
            )
            PasswordField(
                value = state.passwordConfirm,
                onValueChange = { onAction(BackupAction.SetPasswordConfirm(it)) },
                label = stringResource(Res.string.backup_password_confirm),
                visible = state.passwordVisible,
                onToggleVisible = { onAction(BackupAction.TogglePasswordVisible) },
                error =
                    if (state.passwordProblem ==
                        PasswordProblem.MISMATCH
                    ) {
                        stringResource(Res.string.backup_password_mismatch)
                    } else {
                        null
                    },
                modifier = Modifier.testTag("backup_password_confirm"),
            )
            InfoNote(stringResource(Res.string.backup_password_warning), icon = LbIcons.Warning, warning = true)
            LbPrimaryButton(
                stringResource(Res.string.backup_continue),
                onClick = { onAction(BackupAction.ConfirmPassword) },
                modifier = Modifier.testTag("backup_continue"),
            )
        }
    }
}

/** "Backup from 18 Nov 2026" plus the file name, so the parent knows which file is used. */
@Composable
private fun SelectedBackup(
    fileName: String,
    date: LocalDate?,
    formats: LbFormats,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().testTag("restore_selected"),
    ) {
        Column(Modifier.padding(LbSpacing.s3), verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
            if (date != null) {
                Text(
                    fill(stringResource(Res.string.backup_restore_selected), formats.dateLong(date)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                fileName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The strong confirmation before a restore (also screenshot-tested on its own): which backup, the
 * consequence, the 7-day undo, then Cancel / Replace data. While a timer runs the restore is
 * blocked and the parent can stop the timer here.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RestoreConfirmContent(
    timerRunning: Boolean,
    onAction: (BackupAction) -> Unit,
    fileName: String? = null,
    fileDate: LocalDate? = null,
    formats: LbFormats = rememberLbFormats(),
) {
    Surface(
        modifier = Modifier.widthIn(min = 280.dp, max = 560.dp).exposeTestTags(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(LbSpacing.s6), verticalArrangement = Arrangement.spacedBy(LbSpacing.s4)) {
            // The text scrolls at large font scales; the buttons always stay visible.
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                Text(
                    stringResource(Res.string.backup_restore_confirm_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(Res.string.backup_restore_confirm_text),
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (fileName != null) SelectedBackup(fileName, fileDate, formats)
                Text(
                    stringResource(Res.string.backup_restore_back_up_first),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (timerRunning) {
                    InfoNote(
                        stringResource(Res.string.backup_restore_timer_running),
                        icon = LbIcons.Timer,
                        warning = true,
                    )
                }
                LbTextButton(
                    stringResource(Res.string.backup_back_up_first),
                    onClick = { onAction(BackupAction.BackUpFirst) },
                    modifier = Modifier.testTag("restore_backup_first"),
                )
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2, androidx.compose.ui.Alignment.End),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
            ) {
                TextButton(
                    onClick = { onAction(BackupAction.CancelRestore) },
                    modifier = Modifier.testTag("restore_cancel"),
                ) {
                    Text(stringResource(Res.string.c_cancel), style = MaterialTheme.typography.labelLarge)
                }
                if (timerRunning) {
                    TextButton(
                        onClick = { onAction(BackupAction.StopTimers) },
                        modifier = Modifier.testTag("restore_stop_timer"),
                    ) {
                        Text(stringResource(Res.string.backup_stop_timer), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    TextButton(
                        onClick = { onAction(BackupAction.ConfirmRestore) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("restore_confirm"),
                    ) {
                        Text(
                            stringResource(Res.string.backup_restore_replace),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    supporting: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        shape = MaterialTheme.shapes.small,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        trailingIcon = {
            IconButton(onClick = onToggleVisible, modifier = Modifier.padding(0.dp)) {
                Icon(
                    if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription =
                        stringResource(
                            if (visible) Res.string.backup_password_hide else Res.string.backup_password_show,
                        ),
                )
            }
        },
        supportingText = (error ?: supporting)?.let { { Text(it) } },
    )
}

private val PasswordStrength.label: StringResource
    get() =
        when (this) {
            PasswordStrength.WEAK -> Res.string.backup_strength_weak
            PasswordStrength.FAIR -> Res.string.backup_strength_fair
            PasswordStrength.STRONG -> Res.string.backup_strength_strong
        }

private val BackupProblem.message: StringResource
    get() =
        when (this) {
            BackupProblem.BACKUP_FAILED -> Res.string.backup_problem_backup
            BackupProblem.SAVE_FAILED -> Res.string.backup_problem_save
            BackupProblem.WRONG_PASSWORD -> Res.string.backup_problem_wrong_password
            BackupProblem.CORRUPT_FILE -> Res.string.backup_problem_corrupt
            BackupProblem.NEWER_VERSION -> Res.string.backup_problem_newer
            BackupProblem.RESTORE_FAILED -> Res.string.backup_problem_restore
            BackupProblem.READ_FAILED -> Res.string.backup_problem_read
            BackupProblem.UNDO_FAILED -> Res.string.backup_problem_undo
            BackupProblem.TIMER_RUNNING -> Res.string.backup_restore_timer_running
            BackupProblem.CHANGED_DURING_RESTORE -> Res.string.backup_problem_changed_during_restore
        }

private fun reminderLabel(interval: Duration?): StringResource =
    when (interval) {
        null -> Res.string.backup_reminder_off
        7.days -> Res.string.backup_reminder_weekly
        14.days -> Res.string.backup_reminder_2_weeks
        else -> Res.string.backup_reminder_monthly
    }
