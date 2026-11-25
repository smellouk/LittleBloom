package io.github.smellouk.littlebloom.core.domain.sleep

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Instant

/** Sleep session actions. At most one session runs at a time. */
public class SleepSessionUseCases(
    private val repository: SleepRepository,
    private val clock: Clock,
    private val newId: () -> RecordId = { RecordId.random() },
) {
    public fun observeRunning(): Flow<Sleep?> = repository.observeRunning()

    /** Starts a sleep session, or returns the one already running. */
    public suspend fun start(): Sleep {
        repository.observeRunning().first()?.let { return it }
        val sleep = Sleep(id = newId(), startedAt = clock.now())
        repository.upsert(sleep)
        return sleep
    }

    /** Stops the running session, if any. */
    public suspend fun stop(): Sleep? {
        val running = repository.observeRunning().first() ?: return null
        val stopped = running.copy(endedAt = maxOf(clock.now(), running.startedAt))
        repository.upsert(stopped)
        return stopped
    }

    public suspend fun addManual(
        startedAt: Instant,
        endedAt: Instant,
        note: String? = null,
    ): SaveResult<Sleep> {
        val errors = validate(startedAt, endedAt)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val sleep =
            Sleep(id = newId(), startedAt = startedAt, endedAt = endedAt, note = note?.takeIf { it.isNotBlank() })
        repository.upsert(sleep)
        return SaveResult.Saved(sleep)
    }

    public suspend fun edit(sleep: Sleep): SaveResult<Sleep> {
        val errors = validate(sleep.startedAt, sleep.endedAt).toMutableSet()
        if (repository.get(sleep.id) == null) errors += ValidationError.NOT_FOUND
        if (sleep.endedAt == null) {
            val running = repository.observeRunning().first()
            if (running != null && running.id != sleep.id) errors += ValidationError.ANOTHER_SESSION_RUNNING
        }
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val normalized = sleep.copy(note = sleep.note?.takeIf { it.isNotBlank() })
        repository.upsert(normalized)
        return SaveResult.Saved(normalized)
    }

    public suspend fun delete(id: RecordId) {
        repository.delete(id)
    }

    private fun validate(
        startedAt: Instant,
        endedAt: Instant?,
    ): Set<ValidationError> {
        val now = clock.now()
        val errors = mutableSetOf<ValidationError>()
        if (startedAt > now) errors += ValidationError.START_IN_FUTURE
        if (endedAt != null) {
            if (endedAt <= startedAt) errors += ValidationError.END_NOT_AFTER_START
            if (endedAt > now) errors += ValidationError.END_IN_FUTURE
        }
        return errors
    }
}
