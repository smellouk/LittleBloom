package io.github.smellouk.littlebloom.feature.symptoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.InfoNote
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.feature.symptoms.media.rememberMediaOpener
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_cancel
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_edit
import io.github.smellouk.littlebloom.resources.symptoms_attachments
import io.github.smellouk.littlebloom.resources.symptoms_delete_text
import io.github.smellouk.littlebloom.resources.symptoms_delete_title
import io.github.smellouk.littlebloom.resources.symptoms_description
import io.github.smellouk.littlebloom.resources.symptoms_detail_title
import io.github.smellouk.littlebloom.resources.symptoms_media_failed
import io.github.smellouk.littlebloom.resources.symptoms_not_found
import io.github.smellouk.littlebloom.resources.symptoms_note
import io.github.smellouk.littlebloom.resources.symptoms_open_video
import io.github.smellouk.littlebloom.resources.symptoms_photo_description
import io.github.smellouk.littlebloom.resources.symptoms_play
import io.github.smellouk.littlebloom.resources.symptoms_problem_dismiss
import io.github.smellouk.littlebloom.resources.symptoms_stop_playing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun ObservationDetailDestination(
    id: RecordId,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: (RecordId) -> Unit,
    onEmergency: () -> Unit,
    viewModel: ObservationDetailViewModel = koinViewModel(key = "observation-detail-${id.value}") { parametersOf(id) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val opener = rememberMediaOpener()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ObservationDetailEvent.OpenExternally -> opener.open(event.path, event.mimeType)
                is ObservationDetailEvent.Deleted -> onDeleted(event.id)
            }
        }
    }
    ObservationDetailScreen(state, viewModel::onAction, onBack, onEdit, onEmergency)
}

@Composable
internal fun ObservationDetailScreen(
    state: ObservationDetailUiState,
    onAction: (ObservationDetailAction) -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
    photoContent: @Composable (path: String?) -> Unit = { DecryptedPhoto(it) },
) {
    val observation = state.observation
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                stringResource(Res.string.symptoms_detail_title),
                onEmergency,
                onBack = onBack,
                baby = BabyHeaderMode.LABEL,
            )
        },
        bottomBar = {
            if (observation != null) {
                LbPinnedBottomBar {
                    Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                        LbSecondaryButton(
                            stringResource(Res.string.c_delete),
                            onClick = { onAction(ObservationDetailAction.Delete) },
                            modifier = Modifier.weight(1f),
                        )
                        LbSecondaryButton(
                            stringResource(Res.string.c_edit),
                            onClick = onEdit,
                            modifier = Modifier.weight(1f),
                        )
                    }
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
            if (observation == null) {
                if (state.loading) LbLoadingState()
                if (!state.loading) {
                    Text(
                        stringResource(Res.string.symptoms_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                return@Column
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                LbIconBubble(LbRecordType.Symptom)
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(observation.category.label),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "${formats.dateLong(observation.at.date)} · ${formats.time(observation.at.time)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LabeledText(stringResource(Res.string.symptoms_description), observation.description)
            observation.note?.let { LabeledText(stringResource(Res.string.symptoms_note), it) }
            if (state.mediaFailed) {
                InfoNote(
                    text = stringResource(Res.string.symptoms_media_failed),
                    icon = LbIcons.Warning,
                    warning = true,
                    action = {
                        LbTextButton(
                            stringResource(Res.string.symptoms_problem_dismiss),
                            onClick = { onAction(ObservationDetailAction.DismissMediaError) },
                        )
                    },
                )
            }
            if (observation.attachments.isNotEmpty()) {
                Text(
                    stringResource(Res.string.symptoms_attachments),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                observation.attachments.forEach { attachment ->
                    when (attachment.kind) {
                        AttachmentKind.PHOTO -> photoContent(state.photoPaths[attachment.id])
                        AttachmentKind.AUDIO ->
                            MediaRow(
                                attachment,
                                formats,
                                actionLabel =
                                    stringResource(
                                        if (state.playingAudio ==
                                            attachment.id
                                        ) {
                                            Res.string.symptoms_stop_playing
                                        } else {
                                            Res.string.symptoms_play
                                        },
                                    ),
                                onAction = {
                                    onAction(
                                        if (state.playingAudio == attachment.id) {
                                            ObservationDetailAction.StopAudio
                                        } else {
                                            ObservationDetailAction.PlayAudio(attachment.id)
                                        },
                                    )
                                },
                            )
                        AttachmentKind.VIDEO ->
                            MediaRow(
                                attachment,
                                formats,
                                actionLabel = stringResource(Res.string.symptoms_open_video),
                                onAction = { onAction(ObservationDetailAction.OpenMedia(attachment.id)) },
                            )
                    }
                }
            }
        }
    }
    if (state.showDeleteDialog) {
        LbConfirmDialog(
            title = stringResource(Res.string.symptoms_delete_title),
            text = stringResource(Res.string.symptoms_delete_text),
            confirmLabel = stringResource(Res.string.c_delete),
            dismissLabel = stringResource(Res.string.c_cancel),
            onConfirm = { onAction(ObservationDetailAction.ConfirmDelete) },
            onDismiss = { onAction(ObservationDetailAction.CancelDelete) },
            destructive = true,
        )
    }
}

@Composable
private fun LabeledText(
    label: String,
    text: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun MediaRow(
    attachment: Attachment,
    formats: LbFormats,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            Modifier.fillMaxWidth().padding(
                start = LbSpacing.s4,
                end = LbSpacing.s2,
                top = LbSpacing.s2,
                bottom = LbSpacing.s2,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
        ) {
            LbIconBubble(LbRecordType.Symptom, icon = attachment.kind.icon, size = 36.dp)
            Text(
                "${stringResource(attachment.kind.labelRes)} · ${formats.size(attachment.sizeBytes)}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            LbTextButton(actionLabel, onClick = onAction)
        }
    }
}

/**
 * A decrypted photo from the app cache. Coil's disk and memory caches are off so no extra copy
 * outlives the screen; Night adds a dark scrim so a bright photo doesn't glare.
 */
@Composable
private fun DecryptedPhoto(path: String?) {
    val night = LittleBloomTheme.colors.isNight
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .aspectRatio(4f / 3f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (path != null) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(path)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .build(),
                contentDescription = stringResource(Res.string.symptoms_photo_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (night) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = NIGHT_SCRIM)))
        }
    }
}

private const val NIGHT_SCRIM = 0.35f
