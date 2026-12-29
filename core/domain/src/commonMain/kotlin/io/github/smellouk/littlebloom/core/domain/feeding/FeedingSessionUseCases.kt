package io.github.smellouk.littlebloom.core.domain.feeding

import io.github.smellouk.littlebloom.core.domain.common.SaveResult
import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.common.careSessionLock
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.FeedingSides
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Breastfeeding session actions (timer and manual entries). All elapsed time is derived from stored
 * timestamps (see [Feeding]), so a session survives process death.
 *
 * Sessions are per baby: each baby has at most one running session, and babies can be fed at the
 * same time (tandem). Every timer action names the baby it acts on.
 */
public class FeedingSessionUseCases(
    private val repository: FeedingRepository,
    private val clock: Clock,
    private val sleeps: SleepRepository,
    private val newId: () -> RecordId = { RecordId.random() },
) {
    public fun observeRunning(babyId: RecordId): Flow<Feeding?> = repository.observeRunning(babyId)

    public suspend fun get(id: RecordId): Feeding? = repository.get(id)

    /** Running sessions of every baby (Home strip, ongoing notifications, backup checks). */
    public fun observeRunningAllBabies(): Flow<List<Feeding>> = repository.observeRunningAllBabies()

    /** Stops and saves every baby's running session (e.g. before a restore). */
    public suspend fun stopAllBabies(): List<Feeding> =
        repository.observeRunningAllBabies().first().mapNotNull { stop(it.babyId) }

    /** The newest finished feeding. */
    public fun observeLatest(babyId: RecordId): Flow<Feeding?> =
        repository.observeAll(babyId).map { it.latestFinished() }

    /** The most recent bottle, offered as a one-tap repeat. */
    public fun observeLatestBottle(babyId: RecordId): Flow<Bottle?> =
        repository.observeAll(babyId).map { all ->
            all.filter { it.bottle != null }.maxByOrNull { it.startedAt }?.bottle
        }

    /** Suggested next side, informational only (see [suggestedNextSide]). */
    public fun observeSuggestedNextSide(babyId: RecordId): Flow<BreastSide?> =
        repository.observeAll(babyId).map { suggestedNextSide(it.latestBreastfeed()) }

    public suspend fun suggestedNextSide(babyId: RecordId): BreastSide? =
        suggestedNextSide(
            repository.observeAll(babyId).first().latestBreastfeed(),
        )

    /**
     * Starts a session on [side] (null = side not chosen yet; the first chosen side then counts from
     * the session start). If a session of [babyId] is already running it is returned unchanged —
     * a baby never has a second running session. Other babies' sessions are not touched.
     *
     * A baby who starts feeding is no longer asleep: a running sleep of [babyId] ends at this moment,
     * so a parent needs one action only, also from a widget or a reminder.
     */
    public suspend fun start(
        babyId: RecordId,
        side: BreastSide?,
    ): Feeding =
        careSessionLock.withLock {
            repository.observeRunning(babyId).first()?.let { return it }
            val now = clock.now()
            sleeps.observeRunning(babyId).first()?.let { sleep ->
                sleeps.upsert(sleep.copy(endedAt = maxOf(now, sleep.startedAt)))
            }
            val feeding =
                Feeding(
                    id = newId(),
                    babyId = babyId,
                    startedAt = now,
                    activeSide = side,
                    activeSideStartedAt = side?.let { now },
                )
            repository.upsert(feeding)
            feeding
        }

    /** Makes the other side active. No-op (returns the session) if no side was chosen yet. */
    public suspend fun switchSide(babyId: RecordId): Feeding? =
        careSessionLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            val current = running.activeSide ?: return running
            activate(running, current.opposite)
        }

    /** Makes [side] the active side, resuming if paused. */
    public suspend fun selectSide(
        babyId: RecordId,
        side: BreastSide,
    ): Feeding? =
        careSessionLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            activate(running, side)
        }

    /** Pauses the active side; paused time is not counted. */
    public suspend fun pauseSide(babyId: RecordId, sessionId: RecordId? = null): Feeding? =
        careSessionLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            if (sessionId != null && running.id != sessionId) return null
            if (running.activeSide == null || running.activeSideStartedAt == null) return running
            val paused = running.accumulate(clock.now())
            repository.upsert(paused)
            paused
        }

    /** Resumes on [side], or on the side that was active before the pause when null. */
    public suspend fun resumeSide(
        babyId: RecordId,
        side: BreastSide? = null,
        sessionId: RecordId? = null,
    ): Feeding? =
        careSessionLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            if (sessionId != null && running.id != sessionId) return null
            val target = side ?: running.activeSide ?: return running
            if (!running.isPaused && running.activeSide == target) return running
            activate(running, target)
        }

    /**
     * Stops and saves the running session — every session is saved, there is no minimum duration.
     * The last active side is kept as the finishing side. With [sessionId], only that session stops.
     */
    public suspend fun stop(babyId: RecordId, sessionId: RecordId? = null): Feeding? =
        careSessionLock.withLock {
            val running = repository.observeRunning(babyId).first() ?: return null
            if (sessionId != null && running.id != sessionId) return null
            val now = clock.now()
            val stopped = running.accumulate(now).copy(endedAt = maxOf(now, running.startedAt))
            repository.upsert(stopped)
            stopped
        }

    /**
     * Adds a past feeding. The session ends at `startedAt + leftDuration + rightDuration`.
     * [finishingSide] defaults to the only side with a duration, if exactly one has one.
     */
    public suspend fun addManual(
        babyId: RecordId,
        startedAt: Instant,
        leftDuration: Duration,
        rightDuration: Duration,
        note: String? = null,
        finishingSide: BreastSide? = defaultFinishingSide(leftDuration, rightDuration),
    ): SaveResult<Feeding> {
        val now = clock.now()
        val errors = mutableSetOf<ValidationError>()
        if (leftDuration.isNegative() || rightDuration.isNegative()) errors += ValidationError.NEGATIVE_DURATION
        if (startedAt > now) errors += ValidationError.START_IN_FUTURE
        val endedAt = startedAt + leftDuration.coerceAtLeast(Duration.ZERO) + rightDuration.coerceAtLeast(Duration.ZERO)
        if (endedAt > now && startedAt <= now) errors += ValidationError.END_IN_FUTURE
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val feeding =
            Feeding(
                id = newId(),
                babyId = babyId,
                startedAt = startedAt,
                endedAt = endedAt,
                leftDuration = leftDuration,
                rightDuration = rightDuration,
                activeSide = finishingSide,
                activeSideStartedAt = null,
                note = note?.takeIf { it.isNotBlank() },
            )
        repository.upsert(feeding)
        return SaveResult.Saved(feeding)
    }

    public suspend fun addBottle(
        babyId: RecordId,
        startedAt: Instant,
        bottle: Bottle,
        note: String?,
    ): SaveResult<Feeding> {
        if (startedAt > clock.now()) return SaveResult.Invalid(setOf(ValidationError.START_IN_FUTURE))
        val feeding =
            Feeding(
                newId(),
                babyId,
                startedAt,
                endedAt = startedAt,
                bottle = bottle,
                note = note?.takeIf { it.isNotBlank() },
            )
        repository.upsert(feeding)
        return SaveResult.Saved(feeding)
    }

    /** Saves a corrected feeding (times, durations, finishing side, note). Its baby never changes. */
    public suspend fun edit(feeding: Feeding): SaveResult<Feeding> = careSessionLock.withLock { editLocked(feeding) }

    private suspend fun editLocked(feeding: Feeding): SaveResult<Feeding> {
        val now = clock.now()
        val errors = mutableSetOf<ValidationError>()
        val stored = repository.get(feeding.id)
        if (stored == null || stored.babyId != feeding.babyId) errors += ValidationError.NOT_FOUND
        if (feeding.leftDuration.isNegative() || feeding.rightDuration.isNegative()) {
            errors += ValidationError.NEGATIVE_DURATION
        }
        if (feeding.startedAt > now) errors += ValidationError.START_IN_FUTURE
        val endedAt = feeding.endedAt
        if (endedAt != null) {
            if (endedAt < feeding.startedAt) errors += ValidationError.END_BEFORE_START
            if (endedAt > now) errors += ValidationError.END_IN_FUTURE
        } else {
            val running = repository.observeRunning(feeding.babyId).first()
            val reopensDuringSleep =
                stored?.endedAt != null && sleeps.observeRunning(feeding.babyId).first() != null
            if (reopensDuringSleep || (running != null && running.id != feeding.id)) {
                errors += ValidationError.ANOTHER_SESSION_RUNNING
            }
        }
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        val normalized =
            if (feeding.isRunning) {
                feeding
            } else {
                feeding.copy(activeSideStartedAt = null, note = feeding.note?.takeIf { it.isNotBlank() })
            }
        repository.upsert(normalized)
        return SaveResult.Saved(normalized)
    }

    /** Soft-deletes the feeding. */
    public suspend fun delete(id: RecordId) {
        careSessionLock.withLock { repository.delete(id) }
    }

    private suspend fun activate(
        running: Feeding,
        side: BreastSide,
    ): Feeding {
        val now = clock.now()
        val nothingRecordedYet =
            running.activeSide == null &&
                running.activeSideStartedAt == null &&
                running.leftDuration == Duration.ZERO &&
                running.rightDuration == Duration.ZERO
        val sideStart = if (nothingRecordedYet) running.startedAt else now
        val updated = running.accumulate(now).copy(activeSide = side, activeSideStartedAt = sideStart)
        repository.upsert(updated)
        return updated
    }

    private fun defaultFinishingSide(
        left: Duration,
        right: Duration,
    ): BreastSide? =
        when {
            left > Duration.ZERO && right <= Duration.ZERO -> BreastSide.LEFT
            right > Duration.ZERO && left <= Duration.ZERO -> BreastSide.RIGHT
            else -> null
        }
}

/** Moves the active side's elapsed time into the stored durations; the side stays selected (paused). */
internal fun Feeding.accumulate(now: Instant): Feeding {
    val side = activeSide ?: return copy(activeSideStartedAt = null)
    val since = activeSideStartedAt ?: return this
    val elapsed = (now - since).coerceAtLeast(Duration.ZERO)
    return when (side) {
        BreastSide.LEFT -> copy(leftDuration = leftDuration + elapsed, activeSideStartedAt = null)
        BreastSide.RIGHT -> copy(rightDuration = rightDuration + elapsed, activeSideStartedAt = null)
    }
}

/**
 * Duration to show and sum up for a session: the per-side total, or — for a session where no side was
 * ever chosen (e.g. started from a reminder without a suggestion and stopped before picking one) —
 * the elapsed time from start to end (or [now] while running), so that time isn't lost.
 */
public fun Feeding.recordedDuration(now: Instant): Duration {
    val perSide = totalDuration(now)
    if (perSide > Duration.ZERO || activeSide != null) return perSide
    return ((endedAt ?: now) - startedAt).coerceAtLeast(Duration.ZERO)
}

public fun List<Feeding>.latestBreastfeed(): Feeding? = filter { it.bottle == null }.latestFinished()

/** The newest finished feeding by start time. */
public fun List<Feeding>.latestFinished(): Feeding? = filter { !it.isRunning }.maxByOrNull { it.startedAt }

/**
 * Suggested next side ("the side not finished last", informational only): the opposite of the last
 * feeding's finishing side. If the finishing side is unknown, a single-side feeding suggests the other
 * side; a both-sides (or no-side) feeding without a known finishing side gives null.
 */
public fun suggestedNextSide(lastFeeding: Feeding?): BreastSide? {
    val feeding = lastFeeding ?: return null
    val finishing =
        feeding.activeSide ?: when (feeding.sides(feeding.endedAt ?: feeding.startedAt)) {
            FeedingSides.LEFT -> BreastSide.LEFT
            FeedingSides.RIGHT -> BreastSide.RIGHT
            FeedingSides.BOTH, FeedingSides.NONE -> null
        }
    return finishing?.opposite
}
