package io.github.smellouk.littlebloom.core.model

import kotlin.time.Instant

public enum class DiaperKind {
    WET,
    DIRTY,
    BOTH,
    ;

    public val isWet: Boolean get() = this == WET || this == BOTH
    public val isDirty: Boolean get() = this == DIRTY || this == BOTH
}

public data class Diaper(
    val id: RecordId,
    val babyId: RecordId,
    val at: Instant,
    val kind: DiaperKind,
    val note: String? = null,
)
