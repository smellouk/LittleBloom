package io.github.smellouk.littlebloom.core.model

import kotlin.time.Instant

/** Growth measurement. Each value is optional; at least one must be present. */
public data class Measurement(
    val id: RecordId,
    val babyId: RecordId,
    val at: Instant,
    val weightGrams: Int? = null,
    val lengthMm: Int? = null,
    val headCircumferenceMm: Int? = null,
    val note: String? = null,
)
