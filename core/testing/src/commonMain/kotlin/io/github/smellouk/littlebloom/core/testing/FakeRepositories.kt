package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.DataWiper
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.LegalConsentRepository
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.domain.repository.ObservationRepository
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/*
 * In-memory repositories following the port contract: observe* emits immediately and on every
 * change, soft-deleted records are hidden, lists are newest first, ranges are half-open [from, to).
 * Upserting a soft-deleted id restores it (undo).
 */

/** Shared soft-delete store keyed by id. */
open class InMemoryRecords<T : Any>(
    private val idOf: (T) -> RecordId,
    private val sortKey: (T) -> Instant,
    initial: List<T> = emptyList(),
) {
    private val records = MutableStateFlow(initial.associateBy(idOf).mapValues { Stored(it.value, false) })

    /** Visible (not deleted) records, newest first. */
    val current: List<T> get() = visible(records.value)

    /** Ids that were soft-deleted. */
    val deletedIds: Set<RecordId> get() = records.value.filterValues { it.deleted }.keys

    /** Replaces everything with [items]. */
    fun setAll(items: List<T>) {
        records.value = items.associateBy(idOf).mapValues { Stored(it.value, false) }
    }

    fun clear() {
        records.value = emptyMap()
    }

    protected fun observeVisible(): Flow<List<T>> = records.map { visible(it) }

    protected fun find(id: RecordId): T? = records.value[id]?.takeIf { !it.deleted }?.value

    protected fun put(item: T) {
        records.update { it + (idOf(item) to Stored(item, false)) }
    }

    protected fun softDelete(id: RecordId) {
        records.update { map -> map[id]?.let { map + (id to it.copy(deleted = true)) } ?: map }
    }

    protected fun revive(id: RecordId) {
        records.update { map -> map[id]?.let { map + (id to it.copy(deleted = false)) } ?: map }
    }

    private fun visible(map: Map<RecordId, Stored<T>>): List<T> =
        map.values
            .filter { !it.deleted }
            .map { it.value }
            .sortedByDescending(sortKey)

    private data class Stored<T>(
        val value: T,
        val deleted: Boolean,
    )
}

class FakeBabyRepository(
    initial: Baby? = null,
) : BabyRepository {
    val baby = MutableStateFlow(initial)

    override fun observeBaby(): Flow<Baby?> = baby.asStateFlow()

    override suspend fun save(baby: Baby) {
        this.baby.value = baby
    }
}

class FakeFeedingRepository(
    initial: List<Feeding> = emptyList(),
) : InMemoryRecords<Feeding>({ it.id }, { it.startedAt }, initial),
    FeedingRepository {
    override fun observeRunning(): Flow<Feeding?> = observeVisible().map { list -> list.firstOrNull { it.isRunning } }

    override fun observeLatest(): Flow<Feeding?> = observeVisible().map { it.firstOrNull() }

    override fun observeBetween(
        from: Instant,
        to: Instant,
    ): Flow<List<Feeding>> = observeVisible().map { list -> list.filter { it.startedAt >= from && it.startedAt < to } }

    override fun observeAll(): Flow<List<Feeding>> = observeVisible()

    override suspend fun get(id: RecordId): Feeding? = find(id)

    override suspend fun upsert(feeding: Feeding) = put(feeding)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

class FakeDiaperRepository(
    initial: List<Diaper> = emptyList(),
) : InMemoryRecords<Diaper>({ it.id }, { it.at }, initial),
    DiaperRepository {
    override fun observeBetween(
        from: Instant,
        to: Instant,
    ): Flow<List<Diaper>> = observeVisible().map { list -> list.filter { it.at >= from && it.at < to } }

    override fun observeAll(): Flow<List<Diaper>> = observeVisible()

    override suspend fun get(id: RecordId): Diaper? = find(id)

    override suspend fun upsert(diaper: Diaper) = put(diaper)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

class FakeSleepRepository(
    initial: List<Sleep> = emptyList(),
) : InMemoryRecords<Sleep>({ it.id }, { it.startedAt }, initial),
    SleepRepository {
    override fun observeRunning(): Flow<Sleep?> = observeVisible().map { list -> list.firstOrNull { it.isRunning } }

    /** Sessions overlapping [from, to); a running session extends indefinitely. */
    override fun observeBetween(
        from: Instant,
        to: Instant,
    ): Flow<List<Sleep>> =
        observeVisible().map { list ->
            list.filter { sleep -> sleep.startedAt < to && (sleep.endedAt?.let { it > from } ?: true) }
        }

    override fun observeAll(): Flow<List<Sleep>> = observeVisible()

    override suspend fun get(id: RecordId): Sleep? = find(id)

    override suspend fun upsert(sleep: Sleep) = put(sleep)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

class FakeMeasurementRepository(
    initial: List<Measurement> = emptyList(),
) : InMemoryRecords<Measurement>({ it.id }, { it.at }, initial),
    MeasurementRepository {
    override fun observeAll(): Flow<List<Measurement>> = observeVisible()

    override fun observeLatestWeight(): Flow<Measurement?> =
        observeVisible().map { list -> list.firstOrNull { it.weightGrams != null } }

    override suspend fun get(id: RecordId): Measurement? = find(id)

    override suspend fun upsert(measurement: Measurement) = put(measurement)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

/** Attachments come from [attachmentStore], like the real repository joins them in. */
class FakeObservationRepository(
    initial: List<Observation> = emptyList(),
    val attachmentStore: FakeAttachmentStore = FakeAttachmentStore(),
) : InMemoryRecords<Observation>({ it.id }, { it.at }, initial.map { it.copy(attachments = emptyList()) }),
    ObservationRepository {
    init {
        initial.flatMap { it.attachments }.forEach { attachmentStore.put(it) }
    }

    override fun observeAll(): Flow<List<Observation>> =
        combine(observeVisible(), attachmentStore.attachments) { observations, attachments ->
            observations.map { observation ->
                observation.copy(attachments = attachments.filter { it.observationId == observation.id })
            }
        }

    override fun observeRecent(limit: Int): Flow<List<Observation>> = observeAll().map { it.take(limit) }

    override suspend fun get(id: RecordId): Observation? =
        find(id)?.let { observation ->
            observation.copy(attachments = attachmentStore.attachments.value.filter { it.observationId == id })
        }

    override suspend fun upsert(observation: Observation) = put(observation.copy(attachments = emptyList()))

    override suspend fun delete(id: RecordId) {
        softDelete(id)
        attachmentStore.attachments.value
            .filter { it.observationId == id }
            .forEach { attachmentStore.remove(it.id) }
    }

    /** Ids whose kept attachment files were removed by [finishDelete]. */
    val finishedDeletes: MutableList<RecordId> = mutableListOf()

    /** Attachments stay in [attachmentStore] (their files are kept) until [finishDelete]. */
    override suspend fun deleteWithUndo(id: RecordId) = softDelete(id)

    override suspend fun undoDelete(id: RecordId) = revive(id)

    override suspend fun finishDelete(id: RecordId) {
        if (id !in deletedIds) return
        finishedDeletes += id
        attachmentStore.attachments.value
            .filter { it.observationId == id }
            .forEach { attachmentStore.remove(it.id) }
    }
}

class FakeReminderRepository(
    initialPlan: ReminderPlan = ReminderPlan.Initial,
    initialState: ReminderState = ReminderState(),
) : ReminderRepository {
    val plan = MutableStateFlow(initialPlan)
    val state = MutableStateFlow(initialState)

    override fun observePlan(): Flow<ReminderPlan> = plan.asStateFlow()

    override suspend fun savePlan(plan: ReminderPlan) {
        this.plan.value = plan
    }

    override fun observeState(): Flow<ReminderState> = state.asStateFlow()

    override suspend fun saveState(state: ReminderState) {
        this.state.value = state
    }
}

class FakeSettingsRepository(
    initial: AppSettings = AppSettings(),
) : SettingsRepository {
    val settings = MutableStateFlow(initial)

    override fun observeSettings(): Flow<AppSettings> = settings.asStateFlow()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        settings.update(transform)
    }
}

class FakeLegalConsentRepository(
    initial: List<LegalConsent> = emptyList(),
) : LegalConsentRepository {
    val consents = MutableStateFlow(initial)

    override fun observeConsents(): Flow<List<LegalConsent>> = consents.asStateFlow()

    override suspend fun accept(consent: LegalConsent) {
        consents.update { list -> list.filterNot { it.document == consent.document } + consent }
    }
}

/** Records wipes and optionally clears the given fakes. */
class FakeDataWiper(
    private val onWipe: suspend () -> Unit = {},
) : DataWiper {
    var wipeCount: Int = 0
        private set

    override suspend fun wipeAll() {
        wipeCount++
        onWipe()
    }
}
