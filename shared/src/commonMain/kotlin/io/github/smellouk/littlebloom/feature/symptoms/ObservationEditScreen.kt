package io.github.smellouk.littlebloom.feature.symptoms

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.component.lbPressScale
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
import io.github.smellouk.littlebloom.resources.symptoms_choose_audio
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
import io.github.smellouk.littlebloom.resources.symptoms_problem_audio
import io.github.smellouk.littlebloom.resources.symptoms_problem_dismiss
import io.github.smellouk.littlebloom.resources.symptoms_problem_photo
import io.github.smellouk.littlebloom.resources.symptoms_problem_too_large
import io.github.smellouk.littlebloom.resources.symptoms_problem_video
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.extension
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Largest photo, video or audio file accepted from a picker (encrypted copies live on the phone). */
private const val MAX_PICKED_BYTES = 500L * 1024 * 1024

/**
 * Audio files offered by the audio picker: formats both Android's and iOS's built-in players can
 * play back. Recordings come from other apps (voice recorder, messenger exports); Little Bloom
 * itself never records, so it needs no microphone permission.
 */
private val PICKABLE_AUDIO = setOf("m4a", "mp3", "aac", "wav", "flac")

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

    fun importPicked(
        file: PlatformFile?,
        kind: AttachmentKind,
    ) {
        if (file == null) return
        val extension = file.extension.lowercase().ifEmpty { kind.defaultExtension }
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
    val audioPicker =
        rememberFilePickerLauncher(type = FileKitType.File(PICKABLE_AUDIO)) { importPicked(it, AttachmentKind.AUDIO) }

    ObservationEditScreen(
        state = state,
        onAction = viewModel::onAction,
        onChoosePhoto = { photoPicker.launch() },
        onChooseVideo = { videoPicker.launch() },
        onChooseAudio = { audioPicker.launch() },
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
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "aac" -> "audio/aac"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        else ->
            when (kind) {
                AttachmentKind.PHOTO -> "image/jpeg"
                AttachmentKind.VIDEO -> "video/mp4"
                AttachmentKind.AUDIO -> "audio/mp4"
            }
    }

private val AttachmentKind.defaultExtension: String
    get() =
        when (this) {
            AttachmentKind.PHOTO -> "jpg"
            AttachmentKind.VIDEO -> "mp4"
            AttachmentKind.AUDIO -> "m4a"
        }

@Composable
internal fun ObservationEditScreen(
    state: ObservationEditUiState,
    onAction: (ObservationEditAction) -> Unit,
    onChoosePhoto: () -> Unit,
    onChooseVideo: () -> Unit,
    onChooseAudio: () -> Unit,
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
            // Lifted above the keyboard so Save stays reachable while typing.
            Column(Modifier.imePadding()) {
                LbPinnedBottomBar {
                    LbPrimaryButton(
                        text = stringResource(Res.string.c_save),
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
                ProblemNote(problem) { onAction(ObservationEditAction.DismissAttachmentProblem) }
            }
            // One row of equal tiles: short labels stay on one line even at 200 % font scale.
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            ) {
                val enabled = !state.attachmentBusy
                val tile = Modifier.weight(1f).fillMaxHeight()
                AttachTile(
                    label = stringResource(Res.string.symptoms_attachment_photo),
                    description = stringResource(Res.string.symptoms_choose_photo),
                    icon = LbIcons.Photo,
                    enabled = enabled,
                    onClick = onChoosePhoto,
                    modifier = tile,
                )
                AttachTile(
                    label = stringResource(Res.string.symptoms_attachment_video),
                    description = stringResource(Res.string.symptoms_choose_video),
                    icon = LbIcons.Video,
                    enabled = enabled,
                    onClick = onChooseVideo,
                    modifier = tile,
                )
                AttachTile(
                    label = stringResource(Res.string.symptoms_attachment_audio),
                    description = stringResource(Res.string.symptoms_choose_audio),
                    icon = LbIcons.Audio,
                    enabled = enabled,
                    onClick = onChooseAudio,
                    modifier = tile.testTag("observation_choose_audio"),
                )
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

/** Icon over a short label; screen readers hear the full "Choose photo" [description]. */
@Composable
private fun AttachTile(
    label: String,
    description: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier
                .heightIn(min = LbSizes.quickActionTileMinHeight)
                .lbPressScale(interactions)
                .semantics { contentDescription = description },
        interactionSource = interactions,
        shape = MaterialTheme.shapes.large,
        shadowElevation = LittleBloomTheme.cardElevation,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier
                .padding(horizontal = LbSpacing.s2, vertical = LbSpacing.s3)
                .alpha(if (enabled) 1f else DISABLED_ALPHA),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2, Alignment.CenterVertically),
        ) {
            LbIconBubble(LbRecordType.Symptom, icon = icon)
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

private const val DISABLED_ALPHA = 0.38f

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

@Composable
private fun ProblemNote(
    problem: AttachmentProblem,
    onDismiss: () -> Unit,
) {
    val text =
        when (problem) {
            AttachmentProblem.PHOTO_FAILED -> Res.string.symptoms_problem_photo
            AttachmentProblem.VIDEO_FAILED -> Res.string.symptoms_problem_video
            AttachmentProblem.AUDIO_FAILED -> Res.string.symptoms_problem_audio
            AttachmentProblem.TOO_LARGE -> Res.string.symptoms_problem_too_large
        }
    InfoNote(
        text = stringResource(text),
        icon = LbIcons.Warning,
        warning = true,
        action = { LbTextButton(stringResource(Res.string.symptoms_problem_dismiss), onClick = onDismiss) },
    )
}
