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
import kotlin.time.Instant

/*
 * Ports implemented by core:data. All observe* functions emit the current value immediately and
 * then on every change. Soft-deleted records are never emitted. Lists are sorted newest first.
 * Time ranges are half-open: [from, to).
 */

public interface BabyRepository {
    public fun observeBaby(): Flow<Baby?>

    public suspend fun save(baby: Baby)
}

public interface FeedingRepository {
    public fun observeRunning(): Flow<Feeding?>

    /** Most recent feeding (running or finished), by start time. */
    public fun observeLatest(): Flow<Feeding?>

    public fun observeBetween(from: Instant, to: Instant): Flow<List<Feeding>>

    public fun observeAll(): Flow<List<Feeding>>

    public suspend fun get(id: RecordId): Feeding?

    public suspend fun upsert(feeding: Feeding)

    public suspend fun delete(id: RecordId)
}

public interface DiaperRepository {
    public fun observeBetween(from: Instant, to: Instant): Flow<List<Diaper>>

    public fun observeAll(): Flow<List<Diaper>>

    public suspend fun get(id: RecordId): Diaper?

    public suspend fun upsert(diaper: Diaper)

    public suspend fun delete(id: RecordId)
}

public interface SleepRepository {
    public fun observeRunning(): Flow<Sleep?>

    /** Sessions overlapping [from, to). */
    public fun observeBetween(from: Instant, to: Instant): Flow<List<Sleep>>

    public fun observeAll(): Flow<List<Sleep>>

    public suspend fun get(id: RecordId): Sleep?

    public suspend fun upsert(sleep: Sleep)

    public suspend fun delete(id: RecordId)
}

public interface MeasurementRepository {
    public fun observeAll(): Flow<List<Measurement>>

    public fun observeLatestWeight(): Flow<Measurement?>

    public suspend fun get(id: RecordId): Measurement?

    public suspend fun upsert(measurement: Measurement)

    public suspend fun delete(id: RecordId)
}

public interface ObservationRepository {
    /** Observations with their attachments populated. */
    public fun observeAll(): Flow<List<Observation>>

    public fun observeRecent(limit: Int): Flow<List<Observation>>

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

    /**
     * Deletes all plaintext temporary files: decrypted attachments, exports and unencrypted
     * imports (camera output, recordings, picked files). Call on app start only, when nothing
     * is in flight.
     */
    public suspend fun clearCache()
}

public interface ReminderRepository {
    public fun observePlan(): Flow<ReminderPlan>

    public suspend fun savePlan(plan: ReminderPlan)

    public fun observeState(): Flow<ReminderState>

    public suspend fun saveState(state: ReminderState)
}

public interface SettingsRepository {
    public fun observeSettings(): Flow<AppSettings>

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
