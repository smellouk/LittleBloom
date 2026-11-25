package io.github.smellouk.littlebloom.core.model

import kotlin.time.Instant

/** Laryngomalacia journal categories (PRD FR-06). Order = display order. */
public enum class ObservationCategory {
    NOISY_BREATHING,
    FEEDING_DIFFICULTIES,
    COUGHING_DURING_FEEDING,
    CHOKING,
    REFLUX_VOMITING,
    BREATHING_EFFORT,
    BEHAVIOUR_ALERTNESS,
    OTHER,
}

public enum class AttachmentKind { PHOTO, AUDIO, VIDEO }

public data class Attachment(
    val id: RecordId,
    val observationId: RecordId,
    val kind: AttachmentKind,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Instant,
)

public data class Observation(
    val id: RecordId,
    val babyId: RecordId,
    val at: Instant,
    val category: ObservationCategory,
    val description: String,
    val note: String? = null,
    val attachments: List<Attachment> = emptyList(),
)
