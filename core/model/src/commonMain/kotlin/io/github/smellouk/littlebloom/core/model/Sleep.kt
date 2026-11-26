package io.github.smellouk.littlebloom.core.model

import kotlin.time.Duration
import kotlin.time.Instant

public data class Sleep(
    val id: RecordId,
    val babyId: RecordId,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val note: String? = null,
) {
    public val isRunning: Boolean get() = endedAt == null

    public fun duration(now: Instant): Duration = ((endedAt ?: now) - startedAt).coerceAtLeast(Duration.ZERO)
}
