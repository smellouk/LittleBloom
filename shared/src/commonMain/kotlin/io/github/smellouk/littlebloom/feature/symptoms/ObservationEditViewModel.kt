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
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import io.github.smellouk.littlebloom.feature.growth.common.keptOrEntered
import io.github.smellouk.littlebloom.feature.growth.common.ticker
import io.github.smellouk.littlebloom.feature.symptoms.media.AudioRecorder
import io.github.smellouk.littlebloom.feature.symptoms.media.RECORDING_EXTENSION
import io.github.smellouk.littlebloom.feature.symptoms.media.RECORDING_MIME
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

enum class ObservationFormError { CATEGORY_MISSING, DESCRIPTION_MISSING, TIME_IN_FUTURE }

/** Problems with one attachment. The rest of the form is always kept. */
enum class AttachmentProblem {
    PHOTO_FAILED,
    VIDEO_FAILED,
    AUDIO_FAILED,
    TOO_LARGE,
    MIC_PERMISSION_DENIED,
}

data class ObservationEditUiState(
    val isNew: Boolean = true,
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val category: ObservationCategory? = null,
    val date: LocalDate = LocalDate(1970, 1, 1),
    val time: LocalTime = LocalTime(0, 0),
    val description: String = "",
    val note: String = "",
    val attachments: List<Attachment> = emptyList(),
    /** Elapsed recording time while the recorder runs, else null. */
    val recording: Duration? = null,
    /** An attachment is being encrypted. */
    val attachmentBusy: Boolean = false,
    val attachmentProblem: AttachmentProblem? = null,
    val errors: Set<ObservationFormError> = emptySet(),
    val showDiscardDialog: Boolean = false,
    val saving: Boolean = false,
    /** The short "your own notes" info line; hidden for the session once dismissed. */
    val infoVisible: Boolean = true,
)

sealed interface ObservationEditAction {
    data class SelectCategory(val category: ObservationCategory) : ObservationEditAction

    data class SetDate(val date: LocalDate) : ObservationEditAction

    data class SetTime(val time: LocalTime) : ObservationEditAction

    data class SetDescription(val text: String) : ObservationEditAction

    data class SetNote(val text: String) : ObservationEditAction

    /** A photo/video/recording was copied to the app-private [tempPath]; it gets encrypted now. */
    data class AttachmentReady(
        val kind: AttachmentKind,
        val mimeType: String,
        val tempPath: String,
    ) : ObservationEditAction

    data class AttachmentFailed(
        val kind: AttachmentKind,
        val tooLarge: Boolean = false,
    ) : ObservationEditAction

    data class RemoveAttachment(val id: RecordId) : ObservationEditAction

    /** Call after the microphone permission was granted. */
    data object StartRecording : ObservationEditAction

    data object StopRecording : ObservationEditAction

    data object MicPermissionDenied : ObservationEditAction

    data object DismissAttachmentProblem : ObservationEditAction

    data object Save : ObservationEditAction

    /** Back / close: asks before throwing away unsaved changes. */
    data object Back : ObservationEditAction

    data object KeepEditing : ObservationEditAction

    data object Discard : ObservationEditAction

    data object DismissInfo : ObservationEditAction
}

sealed interface ObservationEditEvent {
    data object Close : ObservationEditEvent
}

/**
 * Add or edit an observation. Attachments are encrypted as soon as they are picked (the plaintext
 * temp file is deleted by [AttachmentStore.add]); attachments added in this session are removed
 * again on discard, removals of existing ones are applied only on save.
 */
class ObservationEditViewModel(
    private val observationId: RecordId?,
    private val activeBaby: ActiveBabyProvider,
    private val repository: ObservationRepository,
    private val attachmentStore: AttachmentStore,
    private val recorder: AudioRecorder,
    private val tempFiles: TempFiles,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val infoNotice: ObservationInfoNotice = ObservationInfoNotice(),
) : ViewModel() {
    private val id: RecordId = observationId ?: RecordId.random()
    private val _state = MutableStateFlow(ObservationEditUiState(isNew = observationId == null))
    val state: StateFlow<ObservationEditUiState> = _state.asStateFlow()

    private val _events = Channel<ObservationEditEvent>(Channel.BUFFERED)
    val events: Flow<ObservationEditEvent> = _events.receiveAsFlow()

    private var initial: ObservationEditUiState? = null

    /** The saved time of an existing observation, kept on save unless date/time were changed. */
    private var originalAt: Instant? = null

    /** The baby the observation belongs to: kept on edit, the active baby for a new one. */
    private var babyId: RecordId? = null
    private val addedThisSession = mutableListOf<RecordId>()
    private val removedExisting = mutableListOf<RecordId>()
    private var recordingPath: String? = null
    private var recordingJob: Job? = null
    private val pendingAdds = mutableListOf<Job>()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val zone = timeZoneProvider.current()
        val existing = observationId?.let { repository.get(it) }
        babyId = existing?.babyId ?: activeBaby.activeBabyId()
        val loaded =
            if (existing != null) {
                originalAt = existing.at
                val at = existing.at.toLocalDateTime(zone)
                ObservationEditUiState(
                    isNew = false,
                    loading = false,
                    category = existing.category,
                    date = at.date,
                    time = LocalTime(at.hour, at.minute),
                    description = existing.description,
                    note = existing.note.orEmpty(),
                    attachments = existing.attachments,
                )
            } else {
                val now = clock.now().toLocalDateTime(zone)
                ObservationEditUiState(
                    isNew = true,
                    loading = false,
                    notFound = observationId != null,
                    date = now.date,
                    time = LocalTime(now.hour, now.minute),
                )
            }
        initial = loaded
        _state.value = loaded.copy(infoVisible = !infoNotice.dismissed.value)
    }

    fun onAction(action: ObservationEditAction) {
        when (action) {
            is ObservationEditAction.SelectCategory ->
                _state.update {
                    it.copy(
                        category = action.category,
                        errors =
                            it.errors - ObservationFormError.CATEGORY_MISSING,
                    )
                }
            is ObservationEditAction.SetDate ->
                _state.update { it.copy(date = action.date, errors = it.errors - ObservationFormError.TIME_IN_FUTURE) }
            is ObservationEditAction.SetTime ->
                _state.update { it.copy(time = action.time, errors = it.errors - ObservationFormError.TIME_IN_FUTURE) }
            is ObservationEditAction.SetDescription ->
                _state.update {
                    it.copy(description = action.text, errors = it.errors - ObservationFormError.DESCRIPTION_MISSING)
                }
            is ObservationEditAction.SetNote -> _state.update { it.copy(note = action.text) }
            is ObservationEditAction.AttachmentReady -> addAttachment(action.kind, action.mimeType, action.tempPath)
            is ObservationEditAction.AttachmentFailed ->
                _state.update { it.copy(attachmentProblem = problemFor(action.kind, action.tooLarge)) }
            is ObservationEditAction.RemoveAttachment -> removeAttachment(action.id)
            ObservationEditAction.StartRecording -> startRecording()
            ObservationEditAction.StopRecording -> stopRecording()
            ObservationEditAction.MicPermissionDenied ->
                _state.update { it.copy(attachmentProblem = AttachmentProblem.MIC_PERMISSION_DENIED) }
            ObservationEditAction.DismissAttachmentProblem -> _state.update { it.copy(attachmentProblem = null) }
            ObservationEditAction.Save -> save()
            ObservationEditAction.Back ->
                if (isDirty()) _state.update { it.copy(showDiscardDialog = true) } else discard()
            ObservationEditAction.KeepEditing -> _state.update { it.copy(showDiscardDialog = false) }
            ObservationEditAction.Discard -> discard()
            ObservationEditAction.DismissInfo -> {
                infoNotice.dismiss()
                _state.update { it.copy(infoVisible = false) }
            }
        }
    }

    private fun isDirty(): Boolean {
        val s = _state.value
        val i = initial ?: return false
        return s.recording != null ||
            addedThisSession.isNotEmpty() ||
            removedExisting.isNotEmpty() ||
            s.category != i.category ||
            s.date != i.date ||
            s.time != i.time ||
            s.description != i.description ||
            s.note != i.note
    }

    private fun addAttachment(
        kind: AttachmentKind,
        mimeType: String,
        tempPath: String,
    ) {
        _state.update { it.copy(attachmentBusy = true, attachmentProblem = null) }
        pendingAdds +=
            viewModelScope.launch {
                try {
                    val attachment = attachmentStore.add(id, kind, mimeType, tempPath)
                    addedThisSession += attachment.id
                    _state.update { it.copy(attachments = it.attachments + attachment, attachmentBusy = false) }
                } catch (e: CancellationException) {
                    tempFiles.delete(tempPath)
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    Logger.w { "Attachment encryption failed: ${e::class.simpleName}" }
                    tempFiles.delete(tempPath)
                    _state.update {
                        it.copy(
                            attachmentBusy = false,
                            attachmentProblem = problemFor(kind, tooLarge = false),
                        )
                    }
                }
            }
    }

    private fun removeAttachment(attachmentId: RecordId) {
        _state.update { s -> s.copy(attachments = s.attachments.filterNot { it.id == attachmentId }) }
        if (addedThisSession.remove(attachmentId)) {
            viewModelScope.launch { attachmentStore.remove(attachmentId) }
        } else {
            removedExisting += attachmentId
        }
    }

    private fun startRecording() {
        if (recordingPath != null) return
        val path = tempFiles.newTempPath(RECORDING_EXTENSION)
        try {
            recorder.start(path)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Logger.w { "Recorder failed to start: ${e::class.simpleName}" }
            tempFiles.delete(path)
            _state.update { it.copy(attachmentProblem = AttachmentProblem.AUDIO_FAILED) }
            return
        }
        recordingPath = path
        val startedAt = clock.now()
        _state.update { it.copy(recording = Duration.ZERO, attachmentProblem = null) }
        recordingJob =
            viewModelScope.launch {
                ticker(RECORDING_TICK_MILLIS).collect {
                    _state.update { it.copy(recording = clock.now() - startedAt) }
                }
            }
    }

    private fun stopRecording() {
        val path = recordingPath ?: return
        recordingPath = null
        recordingJob?.cancel()
        recordingJob = null
        _state.update { it.copy(recording = null) }
        if (recorder.stop()) {
            addAttachment(AttachmentKind.AUDIO, RECORDING_MIME, path)
        } else {
            tempFiles.delete(path)
            _state.update { it.copy(attachmentProblem = AttachmentProblem.AUDIO_FAILED) }
        }
    }

    private fun cancelRecording() {
        val path = recordingPath ?: return
        recordingPath = null
        recordingJob?.cancel()
        recorder.cancel()
        tempFiles.delete(path)
    }

    private fun save() {
        val s = _state.value
        // Wait for a running encryption: closing now would cancel it and drop the attachment.
        if (s.saving || s.loading || s.attachmentBusy) return
        val at: Instant = keptOrEntered(originalAt, s.date, s.time, timeZoneProvider.current())
        val errors = mutableSetOf<ObservationFormError>()
        if (s.category == null) errors += ObservationFormError.CATEGORY_MISSING
        if (s.description.isBlank()) errors += ObservationFormError.DESCRIPTION_MISSING
        if (at > clock.now()) errors += ObservationFormError.TIME_IN_FUTURE
        if (errors.isNotEmpty() || s.category == null) {
            _state.update { it.copy(errors = errors) }
            return
        }
        if (s.recording != null) {
            stopRecording()
            // The recording couldn't be kept: stay on the form and show why. Save again keeps the
            // observation without audio.
            if (_state.value.attachmentProblem == AttachmentProblem.AUDIO_FAILED) return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            // Closing cancels this scope: finish encrypting the just-stopped recording first.
            pendingAdds.toList().joinAll()
            if (s.recording != null && _state.value.attachmentProblem == AttachmentProblem.AUDIO_FAILED) {
                _state.update { it.copy(saving = false) }
                return@launch
            }
            val owner = babyId ?: activeBaby.activeBabyId()
            if (owner == null) {
                _state.update { it.copy(saving = false) }
                return@launch
            }
            repository.upsert(
                Observation(
                    id = id,
                    babyId = owner,
                    at = at,
                    category = s.category,
                    description = s.description.trim(),
                    note = s.note.trim().ifEmpty { null },
                ),
            )
            removedExisting.forEach { attachmentStore.remove(it) }
            removedExisting.clear()
            addedThisSession.clear()
            _events.send(ObservationEditEvent.Close)
        }
    }

    private fun discard() {
        cancelRecording()
        removedExisting.clear()
        _state.update { it.copy(showDiscardDialog = false) }
        viewModelScope.launch {
            // Let a running encryption finish so its attachment can be removed too.
            pendingAdds.toList().joinAll()
            addedThisSession.toList().forEach { attachmentStore.remove(it) }
            addedThisSession.clear()
            _events.send(ObservationEditEvent.Close)
        }
    }

    override fun onCleared() {
        // Leaving without Save/Discard (e.g. system back after process restore): never keep a
        // half-finished recording file around.
        cancelRecording()
    }

    private fun problemFor(
        kind: AttachmentKind,
        tooLarge: Boolean,
    ): AttachmentProblem =
        when {
            tooLarge -> AttachmentProblem.TOO_LARGE
            kind == AttachmentKind.PHOTO -> AttachmentProblem.PHOTO_FAILED
            kind == AttachmentKind.VIDEO -> AttachmentProblem.VIDEO_FAILED
            else -> AttachmentProblem.AUDIO_FAILED
        }

    private companion object {
        const val RECORDING_TICK_MILLIS = 500L
    }
}
