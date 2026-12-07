package io.github.smellouk.littlebloom.feature.symptoms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.component.formatTimer
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.growth.common.DateTimeFields
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.FileCopy
import io.github.smellouk.littlebloom.feature.growth.common.FileTooLargeException
import io.github.smellouk.littlebloom.feature.growth.common.InfoNote
import io.github.smellouk.littlebloom.feature.growth.common.InterceptBack
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.feature.symptoms.media.rememberMicPermissionRequest
import io.github.smellouk.littlebloom.feature.symptoms.media.rememberOpenAppSettings
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_date
import io.github.smellouk.littlebloom.resources.c_save
import io.github.smellouk.littlebloom.resources.c_time
import io.github.smellouk.littlebloom.resources.symptoms_add_note
import io.github.smellouk.littlebloom.resources.symptoms_add_title
import io.github.smellouk.littlebloom.resources.symptoms_attachment_audio
import io.github.smellouk.littlebloom.resources.symptoms_attachment_photo
import io.github.smellouk.littlebloom.resources.symptoms_attachment_remove
import io.github.smellouk.littlebloom.resources.symptoms_attachment_video
import io.github.smellouk.littlebloom.resources.symptoms_attachments
import io.github.smellouk.littlebloom.resources.symptoms_attachments_hint
import io.github.smellouk.littlebloom.resources.symptoms_category
import io.github.smellouk.littlebloom.resources.symptoms_category_choose
import io.github.smellouk.littlebloom.resources.symptoms_choose_photo
import io.github.smellouk.littlebloom.resources.symptoms_choose_video
import io.github.smellouk.littlebloom.resources.symptoms_description
import io.github.smellouk.littlebloom.resources.symptoms_discard
import io.github.smellouk.littlebloom.resources.symptoms_discard_text
import io.github.smellouk.littlebloom.resources.symptoms_discard_title
import io.github.smellouk.littlebloom.resources.symptoms_edit_title
import io.github.smellouk.littlebloom.resources.symptoms_encrypting
import io.github.smellouk.littlebloom.resources.symptoms_error_category
import io.github.smellouk.littlebloom.resources.symptoms_error_description
import io.github.smellouk.littlebloom.resources.symptoms_error_future
import io.github.smellouk.littlebloom.resources.symptoms_info
import io.github.smellouk.littlebloom.resources.symptoms_info_dismiss
import io.github.smellouk.littlebloom.resources.symptoms_keep_editing
import io.github.smellouk.littlebloom.resources.symptoms_note
import io.github.smellouk.littlebloom.resources.symptoms_open_settings
import io.github.smellouk.littlebloom.resources.symptoms_problem_audio
import io.github.smellouk.littlebloom.resources.symptoms_problem_dismiss
import io.github.smellouk.littlebloom.resources.symptoms_problem_mic
import io.github.smellouk.littlebloom.resources.symptoms_problem_photo
import io.github.smellouk.littlebloom.resources.symptoms_problem_too_large
import io.github.smellouk.littlebloom.resources.symptoms_problem_video
import io.github.smellouk.littlebloom.resources.symptoms_record_audio
import io.github.smellouk.littlebloom.resources.symptoms_recording
import io.github.smellouk.littlebloom.resources.symptoms_save_recording
import io.github.smellouk.littlebloom.resources.symptoms_save_recording_hint
import io.github.smellouk.littlebloom.resources.symptoms_stop_recording
import io.github.smellouk.littlebloom.resources.symptoms_take_photo
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitCameraType
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.extension
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration

/** Largest photo/video accepted from the picker (encrypted copies live on the phone). */
private const val MAX_PICKED_BYTES = 500L * 1024 * 1024

@Composable
internal fun ObservationEditDestination(
    id: RecordId?,
    onClose: () -> Unit,
    onEmergency: () -> Unit,
    viewModel: ObservationEditViewModel = koinViewModel(key = "observation-edit-${id?.value}") { parametersOf(id) },
    tempFiles: TempFiles = koinInject(),
    dispatchers: DispatcherProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == ObservationEditEvent.Close) onClose() }
    }
    InterceptBack { viewModel.onAction(ObservationEditAction.Back) }

    val scope = rememberCoroutineScope()
    var cameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val camera =
        rememberCameraPickerLauncher { file ->
            val target = cameraTarget
            cameraTarget = null
            when {
                target == null -> Unit
                file == null -> tempFiles.delete(target)
                else ->
                    viewModel.onAction(
                        ObservationEditAction.AttachmentReady(AttachmentKind.PHOTO, "image/jpeg", target),
                    )
            }
        }

    fun importPicked(
        file: PlatformFile?,
        kind: AttachmentKind,
    ) {
        if (file == null) return
        val extension = file.extension.lowercase().ifEmpty { if (kind == AttachmentKind.VIDEO) "mp4" else "jpg" }
        val target = tempFiles.newTempPath(extension)
        scope.launch {
            try {
                FileCopy.importToPath(file, target, dispatchers.io, MAX_PICKED_BYTES)
                viewModel.onAction(ObservationEditAction.AttachmentReady(kind, mimeTypeFor(extension, kind), target))
            } catch (e: CancellationException) {
                tempFiles.delete(target)
                throw e
            } catch (e: FileTooLargeException) {
                viewModel.onAction(ObservationEditAction.AttachmentFailed(kind, tooLarge = true))
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                viewModel.onAction(ObservationEditAction.AttachmentFailed(kind))
            }
        }
    }
    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { importPicked(it, AttachmentKind.PHOTO) }
    val videoPicker = rememberFilePickerLauncher(type = FileKitType.Video) { importPicked(it, AttachmentKind.VIDEO) }
    val requestMic =
        rememberMicPermissionRequest { granted ->
            viewModel.onAction(
                if (granted) ObservationEditAction.StartRecording else ObservationEditAction.MicPermissionDenied,
            )
        }
    val openSettings = rememberOpenAppSettings()

    ObservationEditScreen(
        state = state,
        onAction = viewModel::onAction,
        onTakePhoto = {
            val target = tempFiles.newTempPath("jpg")
            cameraTarget = target
            camera.launch(type = FileKitCameraType.Photo, destinationFile = PlatformFile(target))
        },
        onChoosePhoto = { photoPicker.launch() },
        onChooseVideo = { videoPicker.launch() },
        onRecordAudio = requestMic,
        onOpenSettings = openSettings,
        onEmergency = onEmergency,
    )
}

private fun mimeTypeFor(
    extension: String,
    kind: AttachmentKind,
): String =
    when (extension) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "heic" -> "image/heic"
        "heif" -> "image/heif"
        "webp" -> "image/webp"
        "mp4", "m4v" -> "video/mp4"
        "mov" -> "video/quicktime"
        "3gp" -> "video/3gpp"
        "webm" -> "video/webm"
        else -> if (kind == AttachmentKind.VIDEO) "video/mp4" else "image/jpeg"
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ObservationEditScreen(
    state: ObservationEditUiState,
    onAction: (ObservationEditAction) -> Unit,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onChooseVideo: () -> Unit,
    onRecordAudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
) {
    val scroll = rememberScrollState()
    val descriptionRequester = remember { BringIntoViewRequester() }
    val categoryRequester = remember { BringIntoViewRequester() }
    var pickingCategory by rememberSaveable { mutableStateOf(false) }
    var noteOpen by rememberSaveable { mutableStateOf(false) }
    // After a failed save, bring the first problem into view (description first, then category).
    LaunchedEffect(state.errors) {
        when {
            ObservationFormError.DESCRIPTION_MISSING in state.errors -> descriptionRequester.bringIntoView()
            ObservationFormError.CATEGORY_MISSING in state.errors -> categoryRequester.bringIntoView()
        }
    }
    val recording = state.recording
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                title =
                    stringResource(
                        if (state.isNew) Res.string.symptoms_add_title else Res.string.symptoms_edit_title,
                    ),
                onEmergency = onEmergency,
                onBack = { onAction(ObservationEditAction.Back) },
                baby = BabyHeaderMode.LABEL,
            )
        },
        bottomBar = {
            // Pinned above Save and lifted above the keyboard: recording status is never hidden.
            Column(Modifier.imePadding()) {
                if (recording != null) {
                    RecordingStrip(recording) { onAction(ObservationEditAction.StopRecording) }
                }
                LbPinnedBottomBar {
                    if (recording != null) {
                        Text(
                            stringResource(Res.string.symptoms_save_recording_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LbPrimaryButton(
                        text =
                            stringResource(
                                if (recording != null) Res.string.symptoms_save_recording else Res.string.c_save,
                            ),
                        onClick = { onAction(ObservationEditAction.Save) },
                        enabled = !state.attachmentBusy && !state.saving,
                        modifier = Modifier.testTag("observation_save"),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            if (state.infoVisible) {
                CompactInfoRow(
                    text = stringResource(Res.string.symptoms_info),
                    dismissLabel = stringResource(Res.string.symptoms_info_dismiss),
                    onDismiss = { onAction(ObservationEditAction.DismissInfo) },
                )
            }
            LbTextField(
                value = state.description,
                onValueChange = { onAction(ObservationEditAction.SetDescription(it)) },
                label = stringResource(Res.string.symptoms_description),
                errorMessage =
                    if (ObservationFormError.DESCRIPTION_MISSING in state.errors) {
                        stringResource(Res.string.symptoms_error_description)
                    } else {
                        null
                    },
                singleLine = false,
                modifier =
                    Modifier
                        .heightIn(min = 120.dp)
                        .bringIntoViewRequester(descriptionRequester)
                        .testTag("observation_description"),
            )
            Column(
                Modifier.bringIntoViewRequester(categoryRequester),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
            ) {
                val category = state.category
                val categoryError = ObservationFormError.CATEGORY_MISSING in state.errors
                PickerField(
                    label = stringResource(Res.string.symptoms_category),
                    value = stringResource(category?.label ?: Res.string.symptoms_category_choose),
                    valueIsPlaceholder = category == null,
                    isError = categoryError,
                    onClick = { pickingCategory = true },
                    modifier = Modifier.testTag("observation_category"),
                )
                category?.hint?.let { HintText(stringResource(it)) }
                if (categoryError) ErrorText(stringResource(Res.string.symptoms_error_category))
            }
            DateTimeFields(
                dateLabel = stringResource(Res.string.c_date),
                timeLabel = stringResource(Res.string.c_time),
                date = state.date,
                time = state.time,
                onDate = { onAction(ObservationEditAction.SetDate(it)) },
                onTime = { onAction(ObservationEditAction.SetTime(it)) },
                formats = formats,
            )
            if (ObservationFormError.TIME_IN_FUTURE in state.errors) {
                ErrorText(stringResource(Res.string.symptoms_error_future))
            }
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                SectionTitle(stringResource(Res.string.symptoms_attachments))
                HintText(stringResource(Res.string.symptoms_attachments_hint))
            }
            state.attachments.forEach { attachment ->
                AttachmentRow(attachment, formats) { onAction(ObservationEditAction.RemoveAttachment(attachment.id)) }
            }
            if (state.attachmentBusy) {
                Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                    Text(stringResource(Res.string.symptoms_encrypting), style = MaterialTheme.typography.bodyMedium)
                    if (!LittleBloomTheme.reducedMotion) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            state.attachmentProblem?.let { problem ->
                ProblemNote(problem, onOpenSettings) { onAction(ObservationEditAction.DismissAttachmentProblem) }
            }
            if (recording == null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                    verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                ) {
                    val enabled = !state.attachmentBusy
                    AttachButton(stringResource(Res.string.symptoms_take_photo), LbIcons.Photo, enabled, onTakePhoto)
                    AttachButton(
                        stringResource(Res.string.symptoms_choose_photo),
                        LbIcons.Attachment,
                        enabled,
                        onChoosePhoto,
                    )
                    AttachButton(
                        stringResource(Res.string.symptoms_choose_video),
                        LbIcons.Video,
                        enabled,
                        onChooseVideo,
                    )
                    AttachButton(
                        stringResource(Res.string.symptoms_record_audio),
                        LbIcons.Audio,
                        enabled,
                        onRecordAudio,
                        Modifier.testTag("observation_record_audio"),
                    )
                }
            }
            // The model keeps a separate optional note; it stays out of the way until asked for.
            if (noteOpen || state.note.isNotEmpty()) {
                LbTextField(
                    value = state.note,
                    onValueChange = { onAction(ObservationEditAction.SetNote(it)) },
                    label = stringResource(Res.string.symptoms_note),
                    singleLine = false,
                    modifier = Modifier.heightIn(min = 96.dp).testTag("observation_note"),
                )
            } else {
                LbTextButton(
                    stringResource(Res.string.symptoms_add_note),
                    onClick = { noteOpen = true },
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.testTag("observation_add_note"),
                )
            }
        }
    }
    if (pickingCategory) {
        CategorySheet(
            title = stringResource(Res.string.symptoms_category),
            choices = categoryChoices(),
            selected = state.category,
            onSelect = {
                pickingCategory = false
                if (it != null) onAction(ObservationEditAction.SelectCategory(it))
            },
            onDismiss = { pickingCategory = false },
            tagPrefix = "observation_category",
        )
    }
    if (state.showDiscardDialog) {
        LbConfirmDialog(
            title = stringResource(Res.string.symptoms_discard_title),
            text = stringResource(Res.string.symptoms_discard_text),
            confirmLabel = stringResource(Res.string.symptoms_discard),
            dismissLabel = stringResource(Res.string.symptoms_keep_editing),
            onConfirm = { onAction(ObservationEditAction.Discard) },
            onDismiss = { onAction(ObservationEditAction.KeepEditing) },
            destructive = true,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable
private fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun AttachButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = LbSizes.minTouchTarget),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label, modifier = Modifier.padding(start = LbSpacing.s2))
    }
}

internal val AttachmentKind.labelRes: StringResource
    get() =
        when (this) {
            AttachmentKind.PHOTO -> Res.string.symptoms_attachment_photo
            AttachmentKind.AUDIO -> Res.string.symptoms_attachment_audio
            AttachmentKind.VIDEO -> Res.string.symptoms_attachment_video
        }

internal val AttachmentKind.icon: ImageVector
    get() =
        when (this) {
            AttachmentKind.PHOTO -> LbIcons.Photo
            AttachmentKind.AUDIO -> LbIcons.Audio
            AttachmentKind.VIDEO -> LbIcons.Video
        }

/** "1.2 MB" / "1,2 MB". */
internal fun LbFormats.size(bytes: Long): String {
    val kb = bytes / 1024
    return if (kb < 1024) "$kb KB" else decimal((bytes * 10 / (1024 * 1024)).toInt(), 1, 1) + " MB"
}

@Composable
private fun AttachmentRow(
    attachment: Attachment,
    formats: LbFormats,
    onRemove: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = LbSpacing.s4, end = LbSpacing.s1, top = LbSpacing.s2, bottom = LbSpacing.s2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            LbIconBubble(LbRecordType.Symptom, icon = attachment.kind.icon, size = 36.dp)
            Text(
                "${stringResource(attachment.kind.labelRes)} · ${formats.size(attachment.sizeBytes)}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(LbSizes.minTouchTarget)) {
                Icon(LbIcons.Close, contentDescription = stringResource(Res.string.symptoms_attachment_remove))
            }
        }
    }
}

/**
 * "Recording audio · 0:23" with Stop, pinned above Save while the recorder runs. Only the status
 * text is a live region, so screen readers hear the start once, not every second.
 */
@Composable
private fun RecordingStrip(
    elapsed: Duration,
    onStop: () -> Unit,
) {
    val role = LittleBloomTheme.colors.symptom
    Surface(
        color = role.container,
        contentColor = role.onContainer,
        modifier = Modifier.fillMaxWidth().testTag("observation_recording"),
    ) {
        // Status and Stop sit side by side; at large font sizes the button wraps below the status.
        FlowRow(
            Modifier.fillMaxWidth().padding(
                start = LbSpacing.s4,
                end = LbSpacing.s3,
                top = LbSpacing.s2,
                bottom = LbSpacing.s2,
            ),
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
        ) {
            val status = stringResource(Res.string.symptoms_recording)
            Row(
                Modifier.weight(1f).heightIn(min = LbSizes.minTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                Icon(LbIcons.Audio, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    "$status · ${formatTimer(elapsed)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    modifier =
                        Modifier.clearAndSetSemantics {
                            // Stable text in a live region: announced once when recording starts.
                            contentDescription = status
                            liveRegion = LiveRegionMode.Polite
                        },
                )
            }
            Button(
                onClick = onStop,
                modifier = Modifier.heightIn(min = LbSizes.minTouchTarget).testTag("observation_stop_recording"),
            ) {
                Icon(LbIcons.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    stringResource(Res.string.symptoms_stop_recording),
                    modifier = Modifier.padding(start = LbSpacing.s2),
                )
            }
        }
    }
}

@Composable
private fun ProblemNote(
    problem: AttachmentProblem,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val text =
        when (problem) {
            AttachmentProblem.PHOTO_FAILED -> Res.string.symptoms_problem_photo
            AttachmentProblem.VIDEO_FAILED -> Res.string.symptoms_problem_video
            AttachmentProblem.AUDIO_FAILED -> Res.string.symptoms_problem_audio
            AttachmentProblem.TOO_LARGE -> Res.string.symptoms_problem_too_large
            AttachmentProblem.MIC_PERMISSION_DENIED -> Res.string.symptoms_problem_mic
        }
    InfoNote(
        text = stringResource(text),
        icon = LbIcons.Warning,
        warning = true,
        action = {
            Row {
                if (problem == AttachmentProblem.MIC_PERMISSION_DENIED) {
                    LbTextButton(stringResource(Res.string.symptoms_open_settings), onClick = onOpenSettings)
                }
                LbTextButton(stringResource(Res.string.symptoms_problem_dismiss), onClick = onDismiss)
            }
        },
    )
}
