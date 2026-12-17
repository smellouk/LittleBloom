package io.github.smellouk.littlebloom.core.domain.sleep

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.common.careSessionLock
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Instant

/** Sleep session actions. Each baby has at most one running session; babies are independent. */
public class SleepSessionUseCases(
    private val repository: SleepRepository,
    private val clock: Clock,
    private val feedings: FeedingRepository,
    private val newId: () -> RecordId = { RecordId.random() },
) {
    public fun observeRunning(babyId: RecordId): Flow<Sleep?> = repository.observeRunning(babyId)

    public fun observeFeeding(babyId: RecordId): Flow<Boolean> = feedings.observeRunning(babyId).map { it != null }

    /** Running sessions of every baby. */
    public fun observeRunningAllBabies(): Flow<List<Sleep>> = repository.observeRunningAllBabies()

    /** Stops every baby's running session (e.g. before a restore). */
    public suspend fun stopAllBabies(): List<Sleep> =
        repository.observeRunningAllBabies().first().mapNotNull { stop(it.babyId) }

    /** Starts a sleep for [babyId], or returns the one already running. Null while the baby is feeding. */
    public suspend fun start(babyId: RecordId): Sleep? =
        careSessionLock.withLock {
            repository.observeRunning(babyId).first()?.let { return it }
            if (observeFeeding(babyId).first()) return null
            val sleep = Sleep(id = newId(), babyId = babyId, startedAt = clock.now())
            repository.upsert(sleep)
            sleep
        }

    /** Pauses or resumes [sessionId]. Ignores a stale session, and never resumes during a feed. */
    public suspend fun setPaused(babyId: RecordId, sessionId: RecordId, paused: Boolean) {
        careSessionLock.withLock {
            val sleep = repository.observeRunning(babyId).first() ?: return
            if (sleep.id != sessionId || sleep.isPaused == paused) return
            if (!paused && observeFeeding(babyId).first()) return
            val change = maxOf(clock.now(), sleep.pauseChanges.lastOrNull() ?: sleep.startedAt)
            repository.upsert(sleep.copy(pauseChanges = sleep.pauseChanges + change))
        }
    }

    /** Stops [babyId]'s running session, if any. With [sessionId], only that session stops. */
    public suspend fun stop(babyId: RecordId, sessionId: RecordId? = null): Sleep? =
        careSessionLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            if (sessionId != null && running.id != sessionId) return null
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

    public suspend fun edit(sleep: Sleep): SaveResult<Sleep> = careSessionLock.withLock { editLocked(sleep) }

    private suspend fun editLocked(sleep: Sleep): SaveResult<Sleep> {
        val errors = validate(sleep.startedAt, sleep.endedAt).toMutableSet()
        val stored = repository.get(sleep.id)
        if (stored == null || stored.babyId != sleep.babyId) errors += ValidationError.NOT_FOUND
        if (sleep.endedAt == null) {
            val running = repository.observeRunning(sleep.babyId).first()
            if ((stored?.endedAt != null && observeFeeding(sleep.babyId).first()) ||
                (running != null && running.id != sleep.id)
            ) {
                errors += ValidationError.ANOTHER_SESSION_RUNNING
            }
        }
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val normalized = sleep.copy(note = sleep.note?.takeIf { it.isNotBlank() })
        repository.upsert(normalized)
        return SaveResult.Saved(normalized)
    }

    public suspend fun delete(id: RecordId) {
        careSessionLock.withLock { repository.delete(id) }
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
