package io.github.smellouk.littlebloom.core.domain.repository

import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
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
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

/*
 * Ports implemented by core:data. All observe* functions emit the current value immediately and
 * then on every change. Soft-deleted records are never emitted. Lists are sorted newest first.
 * Time ranges are half-open: [from, to).
 *
 * Every health record belongs to one baby (PRD FR-25). Queries are scoped by an explicit `babyId`
 * so one baby's data can never show up on another baby's screen; the few cross-baby queries say
 * so in their name. `get(id)` looks a record up by its globally unique id; `upsert` stores the
 * record's own `babyId` and never moves an existing record to another baby.
 */

public interface BabyRepository {
    /** All live babies, archived ones included, in display order (`position`, then creation). */
    public fun observeBabies(): Flow<List<Baby>>

    public suspend fun get(id: RecordId): Baby?

    /** Inserts or updates [baby]. The first baby ever saved also adopts records without a baby. */
    public suspend fun save(baby: Baby)

    /** Sets `position` to the index in [orderedIds]; ids not in the list keep their position. */
    public suspend fun reorder(orderedIds: List<RecordId>)

    /**
     * Permanently deletes the baby with all of its records, attachments (rows and files) and
     * reminder plan/state. Not undoable.
     */
    public suspend fun deleteWithRecords(id: RecordId)
}

public interface FeedingRepository {
    public fun observeRunning(babyId: RecordId): Flow<Feeding?>

    /** Running feedings of every baby (tandem feeding), newest first. */
    public fun observeRunningAllBabies(): Flow<List<Feeding>>

    /** Most recent feeding (running or finished), by start time. */
    public fun observeLatest(babyId: RecordId): Flow<Feeding?>

    public fun observeBetween(babyId: RecordId, from: Instant, to: Instant): Flow<List<Feeding>>

    public fun observeAll(babyId: RecordId): Flow<List<Feeding>>

    public suspend fun get(id: RecordId): Feeding?

    public suspend fun upsert(feeding: Feeding)

    public suspend fun delete(id: RecordId)
}

public interface DiaperRepository {
    public fun observeBetween(babyId: RecordId, from: Instant, to: Instant): Flow<List<Diaper>>

    public fun observeAll(babyId: RecordId): Flow<List<Diaper>>

    public suspend fun get(id: RecordId): Diaper?

    public suspend fun upsert(diaper: Diaper)

    public suspend fun delete(id: RecordId)
}

public interface SleepRepository {
    public fun observeRunning(babyId: RecordId): Flow<Sleep?>

    /** Running sleep sessions of every baby, newest first. */
    public fun observeRunningAllBabies(): Flow<List<Sleep>>

    /** Sessions overlapping [from, to). */
    public fun observeBetween(babyId: RecordId, from: Instant, to: Instant): Flow<List<Sleep>>

    public fun observeAll(babyId: RecordId): Flow<List<Sleep>>

    public suspend fun get(id: RecordId): Sleep?

    public suspend fun upsert(sleep: Sleep)

    public suspend fun delete(id: RecordId)
}

public interface MeasurementRepository {
    public fun observeAll(babyId: RecordId): Flow<List<Measurement>>

    public fun observeLatestWeight(babyId: RecordId): Flow<Measurement?>

    public suspend fun get(id: RecordId): Measurement?

    public suspend fun upsert(measurement: Measurement)

    public suspend fun delete(id: RecordId)
}

public interface ObservationRepository {
    /** Observations with their attachments populated. */
    public fun observeAll(babyId: RecordId): Flow<List<Observation>>

    public fun observeRecent(babyId: RecordId, limit: Int): Flow<List<Observation>>

    public suspend fun get(id: RecordId): Observation?

    /** Saves the observation fields only; attachments are managed via [AttachmentStore]. */
    public suspend fun upsert(observation: Observation)

    /** Soft-deletes the observation and deletes its attachment files. */
    public suspend fun delete(id: RecordId)

    /**
     * Soft-deletes the observation and its attachments right away (so the delete survives process
     * death) but keeps the encrypted attachment files, so [undoDelete] can bring everything back.
     * Decrypted copies are deleted immediately. The files are removed by [finishDelete] when the
     * undo window ends, or by the next purge on app start.
     */
    public suspend fun deleteWithUndo(id: RecordId)

    /** Reverts [deleteWithUndo]: the observation and the attachments deleted with it come back. */
    public suspend fun undoDelete(id: RecordId)

    /** Deletes the kept attachment files of an observation that is still deleted (no-op otherwise). */
    public suspend fun finishDelete(id: RecordId)
}

/**
 * Encrypted storage for observation media. Content is passed as a platform file path (a temporary,
 * app-private file produced by the camera/recorder/picker); the store encrypts it and deletes the
 * temporary source.
 */
public interface AttachmentStore {
    public suspend fun add(
        observationId: RecordId,
        kind: AttachmentKind,
        mimeType: String,
        sourcePath: String,
    ): Attachment

    /** Decrypts into the app cache and returns the path of the temporary plaintext file. */
    public suspend fun decryptToCache(attachment: Attachment): String

    public suspend fun remove(attachmentId: RecordId)

    /** Deletes plaintext temporary files (decrypted attachments, exports). Called on app start. */
    public suspend fun clearCache()
}

/** Reminder plan and firing state, one of each per baby (docs/REMINDERS.md §1). */
public interface ReminderRepository {
    /** [ReminderPlan.Initial] until a plan was saved for the baby. */
    public fun observePlan(babyId: RecordId): Flow<ReminderPlan>

    public suspend fun savePlan(babyId: RecordId, plan: ReminderPlan)

    public fun observeState(babyId: RecordId): Flow<ReminderState>

    public suspend fun saveState(babyId: RecordId, state: ReminderState)
}

public interface SettingsRepository {
    /** Latest local settings, including before any UI/observer starts. */
    public val currentSettings: AppSettings

    public fun observeSettings(): StateFlow<AppSettings>

    public suspend fun update(transform: (AppSettings) -> AppSettings)
}

public interface LegalConsentRepository {
    public fun observeConsents(): Flow<List<LegalConsent>>

    public suspend fun accept(consent: LegalConsent)
}

/** Deletes every record, attachment and setting (Settings → Privacy → Delete all data). */
public interface DataWiper {
    public suspend fun wipeAll()
}
