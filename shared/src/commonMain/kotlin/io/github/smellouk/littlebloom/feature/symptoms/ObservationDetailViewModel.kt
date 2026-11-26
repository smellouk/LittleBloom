package io.github.smellouk.littlebloom.feature.symptoms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.domain.repository.ObservationRepository
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import io.github.smellouk.littlebloom.feature.symptoms.media.AudioPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime

data class ObservationDetail(
    val id: RecordId,
    val category: ObservationCategory,
    val at: LocalDateTime,
    val description: String,
    val note: String?,
    val attachments: List<Attachment>,
)

data class ObservationDetailUiState(
    val loading: Boolean = true,
    val observation: ObservationDetail? = null,
    /** Decrypted, app-cache paths of photos, by attachment id (missing while decrypting). */
    val photoPaths: Map<RecordId, String> = emptyMap(),
    val playingAudio: RecordId? = null,
    val showDeleteDialog: Boolean = false,
    val mediaFailed: Boolean = false,
)

sealed interface ObservationDetailAction {
    data class PlayAudio(val id: RecordId) : ObservationDetailAction

    data object StopAudio : ObservationDetailAction

    data class OpenMedia(val id: RecordId) : ObservationDetailAction

    data object Delete : ObservationDetailAction

    data object ConfirmDelete : ObservationDetailAction

    data object CancelDelete : ObservationDetailAction

    data object DismissMediaError : ObservationDetailAction
}

sealed interface ObservationDetailEvent {
    data class OpenExternally(
        val path: String,
        val mimeType: String,
    ) : ObservationDetailEvent

    /** Pop back to the list, which deletes [id] with an Undo window. */
    data class Deleted(val id: RecordId) : ObservationDetailEvent
}

/**
 * Read view of one observation. Media is decrypted into the app cache only for viewing; every
 * decrypted copy made here is deleted again when the screen goes away.
 */
class ObservationDetailViewModel(
    private val observationId: RecordId,
    private val activeBaby: ActiveBabyProvider,
    private val repository: ObservationRepository,
    private val attachmentStore: AttachmentStore,
    private val player: AudioPlayer,
    private val tempFiles: TempFiles,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(ObservationDetailUiState())
    val state: StateFlow<ObservationDetailUiState> = _state.asStateFlow()

    private val _events = Channel<ObservationDetailEvent>(Channel.BUFFERED)
    val events: Flow<ObservationDetailEvent> = _events.receiveAsFlow()

    private val decrypted = mutableMapOf<RecordId, String>()
    private var playingPath: String? = null

    init {
        viewModelScope.launch {
            activeBaby
                .flatMapActive(emptyList()) { repository.observeAll(it) }
                .map { list -> list.firstOrNull { it.id == observationId } }
                .collect { observation ->
                    val zone = timeZoneProvider.current()
                    _state.update {
                        it.copy(
                            loading = false,
                            observation =
                                observation?.let { o ->
                                    ObservationDetail(
                                        o.id,
                                        o.category,
                                        o.at.toLocalDateTime(zone),
                                        o.description,
                                        o.note,
                                        o.attachments,
                                    )
                                },
                        )
                    }
                    observation?.attachments?.filter { it.kind == AttachmentKind.PHOTO }?.forEach { decryptPhoto(it) }
                }
        }
        viewModelScope.launch {
            player.playing.collect { path ->
                if (path == null) _state.update { it.copy(playingAudio = null) }
            }
        }
    }

    fun onAction(action: ObservationDetailAction) {
        when (action) {
            is ObservationDetailAction.PlayAudio -> playAudio(action.id)
            ObservationDetailAction.StopAudio -> {
                player.stop()
                _state.update { it.copy(playingAudio = null) }
            }
            is ObservationDetailAction.OpenMedia -> openMedia(action.id)
            ObservationDetailAction.Delete -> _state.update { it.copy(showDeleteDialog = true) }
            ObservationDetailAction.CancelDelete -> _state.update { it.copy(showDeleteDialog = false) }
            ObservationDetailAction.ConfirmDelete -> {
                _state.update { it.copy(showDeleteDialog = false) }
                player.stop()
                viewModelScope.launch { _events.send(ObservationDetailEvent.Deleted(observationId)) }
            }
            ObservationDetailAction.DismissMediaError -> _state.update { it.copy(mediaFailed = false) }
        }
    }

    private fun attachment(id: RecordId): Attachment? =
        _state.value.observation
            ?.attachments
            ?.firstOrNull { it.id == id }

    private suspend fun decrypt(attachment: Attachment): String? {
        decrypted[attachment.id]?.let { return it }
        return try {
            attachmentStore.decryptToCache(attachment).also { decrypted[attachment.id] = it }
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Logger.w { "Attachment decryption failed: ${e::class.simpleName}" }
            _state.update { it.copy(mediaFailed = true) }
            null
        }
    }

    private suspend fun decryptPhoto(attachment: Attachment) {
        if (attachment.id in _state.value.photoPaths) return
        val path = decrypt(attachment) ?: return
        _state.update { it.copy(photoPaths = it.photoPaths + (attachment.id to path)) }
    }

    private fun playAudio(id: RecordId) {
        val attachment = attachment(id) ?: return
        viewModelScope.launch {
            val path = decrypt(attachment) ?: return@launch
            playingPath = path
            player.play(path)
            _state.update { it.copy(playingAudio = if (player.playing.value == path) id else null) }
        }
    }

    private fun openMedia(id: RecordId) {
        val attachment = attachment(id) ?: return
        viewModelScope.launch {
            val path = decrypt(attachment) ?: return@launch
            _events.send(ObservationDetailEvent.OpenExternally(path, attachment.mimeType))
        }
    }

    override fun onCleared() {
        player.stop()
        decrypted.values.forEach { tempFiles.delete(it) }
        decrypted.clear()
    }
}
