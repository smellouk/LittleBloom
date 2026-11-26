package io.github.smellouk.littlebloom.core.domain.sleep

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Instant

/** Process-wide lock so two callers can never both start a sleep session for the same baby. */
private val sleepLock = Mutex()

/** Sleep session actions. Each baby has at most one running session; babies are independent. */
public class SleepSessionUseCases(
    private val repository: SleepRepository,
    private val clock: Clock,
    private val newId: () -> RecordId = { RecordId.random() },
) {
    public fun observeRunning(babyId: RecordId): Flow<Sleep?> = repository.observeRunning(babyId)

    /** Running sessions of every baby. */
    public fun observeRunningAllBabies(): Flow<List<Sleep>> = repository.observeRunningAllBabies()

    /** Stops every baby's running session (e.g. before a restore). */
    public suspend fun stopAllBabies(): List<Sleep> =
        repository.observeRunningAllBabies().first().mapNotNull { stop(it.babyId) }

    /** Starts a sleep session for [babyId], or returns the one already running. */
    public suspend fun start(babyId: RecordId): Sleep =
        sleepLock.withLock {
            repository.observeRunning(babyId).first()?.let { return it }
            val sleep = Sleep(id = newId(), babyId = babyId, startedAt = clock.now())
            repository.upsert(sleep)
            sleep
        }

    /** Stops [babyId]'s running session, if any. */
    public suspend fun stop(babyId: RecordId): Sleep? =
        sleepLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            val stopped = running.copy(endedAt = maxOf(clock.now(), running.startedAt))
            repository.upsert(stopped)
            stopped
        }

    public suspend fun addManual(
        babyId: RecordId,
        startedAt: Instant,
        endedAt: Instant,
        note: String? = null,
    ): SaveResult<Sleep> {
        val errors = validate(startedAt, endedAt)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val sleep =
            Sleep(
                id = newId(),
                babyId = babyId,
                startedAt = startedAt,
                endedAt = endedAt,
                note = note?.takeIf { it.isNotBlank() },
            )
        repository.upsert(sleep)
        return SaveResult.Saved(sleep)
    }

    public suspend fun edit(sleep: Sleep): SaveResult<Sleep> = sleepLock.withLock { editLocked(sleep) }

    private suspend fun editLocked(sleep: Sleep): SaveResult<Sleep> {
        val errors = validate(sleep.startedAt, sleep.endedAt).toMutableSet()
        val stored = repository.get(sleep.id)
        if (stored == null || stored.babyId != sleep.babyId) errors += ValidationError.NOT_FOUND
        if (sleep.endedAt == null) {
            val running = repository.observeRunning(sleep.babyId).first()
            if (running != null && running.id != sleep.id) errors += ValidationError.ANOTHER_SESSION_RUNNING
        }
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val normalized = sleep.copy(note = sleep.note?.takeIf { it.isNotBlank() })
        repository.upsert(normalized)
        return SaveResult.Saved(normalized)
    }

    public suspend fun delete(id: RecordId) {
        sleepLock.withLock { repository.delete(id) }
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
