package io.github.smellouk.littlebloom.core.model

import kotlin.time.Duration
import kotlin.time.Instant

public data class Sleep(
    val id: RecordId,
    val babyId: RecordId,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val note: String? = null,
    /** Alternating pause and resume instants. An unmatched pause freezes a live timer. */
    val pauseChanges: List<Instant> = emptyList(),
) {
    public val isRunning: Boolean get() = endedAt == null

    public val isPaused: Boolean get() = isRunning && pauseChanges.size % 2 == 1

    public fun recordedIntervals(now: Instant): List<Pair<Instant, Instant>> {
        val end = maxOf(startedAt, endedAt ?: now)
        val boundaries = listOf(startedAt) + pauseChanges.map { it.coerceIn(startedAt, end) } + end
        return boundaries.zipWithNext().filterIndexed { index, _ -> index % 2 == 0 }
    }

    public fun duration(now: Instant): Duration =
        recordedIntervals(now).fold(Duration.ZERO) { total, (start, end) -> total + (end - start) }
}
