package io.github.smellouk.littlebloom.core.testing

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** Manually controlled clock for tests. */
class TestClock(
    var current: Instant = Instant.parse("2026-01-15T10:00:00Z"),
) : Clock {
    override fun now(): Instant = current

    fun advanceBy(duration: Duration) {
        current += duration
    }
}
