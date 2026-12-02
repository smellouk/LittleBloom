package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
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
import kotlinx.coroutines.flow.StateFlow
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
    private val babyOf: (T) -> RecordId,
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

    /** Visible records of one baby, newest first. */
    protected fun observeVisible(babyId: RecordId): Flow<List<T>> =
        records.map { map -> visible(map).filter { babyOf(it) == babyId } }

    /** Every visible record of [babyId] is removed (baby deleted with records). */
    fun removeBaby(babyId: RecordId) {
        records.update { map -> map.filterValues { babyOf(it.value) != babyId } }
    }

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

/**
 * [babies] holds every live baby (archived included) in display order. [deletedWithRecords] lists
 * the ids passed to [deleteWithRecords]; wire [onDeleteWithRecords] to clear the record fakes.
 */
class FakeBabyRepository(
    initial: List<Baby> = emptyList(),
    private val onDeleteWithRecords: suspend (RecordId) -> Unit = {},
) : BabyRepository {
    constructor(initial: Baby?) : this(listOfNotNull(initial))

    val babies = MutableStateFlow(initial.sortedBy { it.position })
    val deletedWithRecords = mutableListOf<RecordId>()

    /** The first baby, for single-baby tests. */
    val baby: Baby? get() = babies.value.firstOrNull()

    override fun observeBabies(): Flow<List<Baby>> = babies.asStateFlow()

    override suspend fun get(id: RecordId): Baby? = babies.value.firstOrNull { it.id == id }

    override suspend fun save(baby: Baby) {
        babies.update { list ->
            val replaced =
                if (list.any { it.id == baby.id }) {
                    list.map {
                        if (it.id ==
                            baby.id
                        ) {
                            baby
                        } else {
                            it
                        }
                    }
                } else {
                    list + baby
                }
            replaced.sortedBy { it.position }
        }
    }

    override suspend fun reorder(orderedIds: List<RecordId>) {
        babies.update { list ->
            list
                .map { baby ->
                    orderedIds.indexOf(baby.id).takeIf { it >= 0 }?.let { baby.copy(position = it) } ?: baby
                }.sortedBy { it.position }
        }
    }

    override suspend fun deleteWithRecords(id: RecordId) {
        deletedWithRecords += id
        babies.update { list -> list.filterNot { it.id == id } }
        onDeleteWithRecords(id)
    }
}

class FakeFeedingRepository(
    initial: List<Feeding> = emptyList(),
) : InMemoryRecords<Feeding>({ it.id }, { it.startedAt }, initial, { it.babyId }),
    FeedingRepository {
    override fun observeRunning(babyId: RecordId): Flow<Feeding?> =
        observeVisible(babyId).map { list -> list.firstOrNull { it.isRunning } }

    override fun observeRunningAllBabies(): Flow<List<Feeding>> =
        observeVisible().map { list -> list.filter { it.isRunning } }

    override fun observeLatest(babyId: RecordId): Flow<Feeding?> = observeVisible(babyId).map { it.firstOrNull() }

    override fun observeBetween(
        babyId: RecordId,
        from: Instant,
        to: Instant,
    ): Flow<List<Feeding>> =
        observeVisible(babyId).map { list -> list.filter { it.startedAt >= from && it.startedAt < to } }

    override fun observeAll(babyId: RecordId): Flow<List<Feeding>> = observeVisible(babyId)

    override suspend fun get(id: RecordId): Feeding? = find(id)

    override suspend fun upsert(feeding: Feeding) = put(feeding)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

class FakeDiaperRepository(
    initial: List<Diaper> = emptyList(),
) : InMemoryRecords<Diaper>({ it.id }, { it.at }, initial, { it.babyId }),
    DiaperRepository {
    override fun observeBetween(
        babyId: RecordId,
        from: Instant,
        to: Instant,
    ): Flow<List<Diaper>> = observeVisible(babyId).map { list -> list.filter { it.at >= from && it.at < to } }

    override fun observeAll(babyId: RecordId): Flow<List<Diaper>> = observeVisible(babyId)

    override suspend fun get(id: RecordId): Diaper? = find(id)

    override suspend fun upsert(diaper: Diaper) = put(diaper)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

class FakeSleepRepository(
    initial: List<Sleep> = emptyList(),
) : InMemoryRecords<Sleep>({ it.id }, { it.startedAt }, initial, { it.babyId }),
    SleepRepository {
    override fun observeRunning(babyId: RecordId): Flow<Sleep?> =
        observeVisible(babyId).map { list -> list.firstOrNull { it.isRunning } }

    override fun observeRunningAllBabies(): Flow<List<Sleep>> =
        observeVisible().map { list -> list.filter { it.isRunning } }

    /** Sessions overlapping [from, to); a running session extends indefinitely. */
    override fun observeBetween(
        babyId: RecordId,
        from: Instant,
        to: Instant,
    ): Flow<List<Sleep>> =
        observeVisible(babyId).map { list ->
            list.filter { sleep -> sleep.startedAt < to && (sleep.endedAt?.let { it > from } ?: true) }
        }

    override fun observeAll(babyId: RecordId): Flow<List<Sleep>> = observeVisible(babyId)

    override suspend fun get(id: RecordId): Sleep? = find(id)

    override suspend fun upsert(sleep: Sleep) = put(sleep)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

class FakeMeasurementRepository(
    initial: List<Measurement> = emptyList(),
) : InMemoryRecords<Measurement>({ it.id }, { it.at }, initial, { it.babyId }),
    MeasurementRepository {
    override fun observeAll(babyId: RecordId): Flow<List<Measurement>> = observeVisible(babyId)

    override fun observeLatestWeight(babyId: RecordId): Flow<Measurement?> =
        observeVisible(babyId).map { list -> list.firstOrNull { it.weightGrams != null } }

    override suspend fun get(id: RecordId): Measurement? = find(id)

    override suspend fun upsert(measurement: Measurement) = put(measurement)

    override suspend fun delete(id: RecordId) = softDelete(id)
}

/** Attachments come from [attachmentStore], like the real repository joins them in. */
class FakeObservationRepository(
    initial: List<Observation> = emptyList(),
    val attachmentStore: FakeAttachmentStore = FakeAttachmentStore(),
) : InMemoryRecords<Observation>(
        { it.id },
        { it.at },
        initial.map { it.copy(attachments = emptyList()) },
        { it.babyId },
    ),
    ObservationRepository {
    init {
        initial.flatMap { it.attachments }.forEach { attachmentStore.put(it) }
    }

    override fun observeAll(babyId: RecordId): Flow<List<Observation>> =
        combine(observeVisible(babyId), attachmentStore.attachments) { observations, attachments ->
            observations.map { observation ->
                observation.copy(attachments = attachments.filter { it.observationId == observation.id })
            }
        }

    override fun observeRecent(
        babyId: RecordId,
        limit: Int,
    ): Flow<List<Observation>> = observeAll(babyId).map { it.take(limit) }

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

/** One plan and one state per baby; [plan] and [state] are those of [FixtureBabyId]. */
class FakeReminderRepository(
    initialPlan: ReminderPlan = ReminderPlan.Initial,
    initialState: ReminderState = ReminderState(),
) : ReminderRepository {
    private val plans = mutableMapOf(FixtureBabyId to MutableStateFlow(initialPlan))
    private val states = mutableMapOf(FixtureBabyId to MutableStateFlow(initialState))

    val plan: MutableStateFlow<ReminderPlan> get() = planOf(FixtureBabyId)
    val state: MutableStateFlow<ReminderState> get() = stateOf(FixtureBabyId)

    fun planOf(babyId: RecordId): MutableStateFlow<ReminderPlan> =
        plans.getOrPut(babyId) { MutableStateFlow(ReminderPlan.Initial) }

    fun stateOf(babyId: RecordId): MutableStateFlow<ReminderState> =
        states.getOrPut(babyId) { MutableStateFlow(ReminderState()) }

    override fun observePlan(babyId: RecordId): Flow<ReminderPlan> = planOf(babyId).asStateFlow()

    override suspend fun savePlan(
        babyId: RecordId,
        plan: ReminderPlan,
    ) {
        planOf(babyId).value = plan
    }

    override fun observeState(babyId: RecordId): Flow<ReminderState> = stateOf(babyId).asStateFlow()

    override suspend fun saveState(
        babyId: RecordId,
        state: ReminderState,
    ) {
        stateOf(babyId).value = state
    }
}

class FakeSettingsRepository(
    initial: AppSettings = AppSettings(),
) : SettingsRepository {
    val settings = MutableStateFlow(initial)

    override val currentSettings: AppSettings get() = settings.value

    override fun observeSettings(): StateFlow<AppSettings> = settings.asStateFlow()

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

/** An [ActiveBabyProvider] over [babies] (a single baby, [aBaby], by default). */
fun activeBabyOf(
    babies: BabyRepository = FakeBabyRepository(aBaby()),
    settings: SettingsRepository = FakeSettingsRepository(),
): ActiveBabyProvider = ActiveBabyProvider(babies, settings)
