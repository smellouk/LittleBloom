package io.github.smellouk.littlebloom.core.data.maintenance

import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.Files
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.settings.SettingsRepositoryImpl
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.repository.DataWiper
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/** Hard-deletes soft-deleted rows once they are older than [retention]. Run on app start. */
public interface DataPurger {
    /** Returns the number of purged rows. */
    public suspend fun purgeDeleted(retention: Duration = DEFAULT_RETENTION): Long

    public companion object {
        public val DEFAULT_RETENTION: Duration = 30.days
    }
}

internal class SqlDataPurger(
    private val db: LittleBloomDatabase,
    private val files: AttachmentFiles,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : DataPurger {
    override suspend fun purgeDeleted(retention: Duration): Long =
        withContext(dispatchers.io) {
            // Files of attachments deleted with undo (e.g. a symptom deleted from the list) are kept
            // during the undo window; on app start no undo is possible anymore, so remove them all.
            db.attachmentQueries
                .selectAllDeleted()
                .executeAsList()
                .forEach { files.deleteEncrypted(it.file_name) }
            val cutoff = (clock.now() - retention).toEpochMilliseconds()
            db.transactionWithResult {
                listOf(
                    db.attachmentQueries.purgeDeletedBefore(cutoff),
                    db.observationQueries.purgeDeletedBefore(cutoff),
                    db.feedingQueries.purgeDeletedBefore(cutoff),
                    db.diaperQueries.purgeDeletedBefore(cutoff),
                    db.sleepQueries.purgeDeletedBefore(cutoff),
                    db.measurementQueries.purgeDeletedBefore(cutoff),
                    db.babyQueries.purgeDeletedBefore(cutoff),
                    db.legalConsentQueries.purgeDeletedBefore(cutoff),
                ).sumOf { it.value }
            }
        }
}

internal class DataWiperImpl(
    private val db: LittleBloomDatabase,
    private val settings: SettingsRepositoryImpl,
    private val dirs: DataDirectories,
    private val dispatchers: DispatcherProvider,
) : DataWiper {
    override suspend fun wipeAll() {
        withContext(dispatchers.io) {
            db.transaction { db.deleteAllRows(includeDeviceState = true) }
            Files.deleteRecursively(dirs.attachments)
            Files.deleteRecursively(dirs.recovery)
            Files.deleteRecursively(dirs.backupOut)
            dirs.deletePlaintextCaches()
            Files.deleteRecursively(dirs.importCache)
        }
        settings.clear()
    }
}

/**
 * Deletes plaintext copies of health data in the app cache (CLAUDE.md rule 4): decrypted
 * attachments and PDF/CSV exports. [DataDirectories.importCache] (camera output, recordings,
 * picked files) is not included: on app start it is emptied synchronously by the `TempFiles`
 * adapter before it hands out any path, since this cleanup runs asynchronously and could
 * otherwise delete a recording that was just started.
 */
internal fun DataDirectories.deletePlaintextCaches() {
    Files.deleteRecursively(decryptedCache)
    Files.deleteRecursively(exportOut)
}

/**
 * Hard-deletes all record rows of every baby. [includeDeviceState] also clears rows that describe
 * this device rather than the babies (reminder firing state, legal consents) — kept on restore,
 * wiped on delete. Must run inside a transaction.
 */
internal fun LittleBloomDatabase.deleteAllRows(includeDeviceState: Boolean) {
    attachmentQueries.deleteAll()
    observationQueries.deleteAll()
    feedingQueries.deleteAll()
    diaperQueries.deleteAll()
    sleepQueries.deleteAll()
    measurementQueries.deleteAll()
    babyQueries.deleteAll()
    reminderQueries.deletePlan()
    if (includeDeviceState) {
        reminderQueries.deleteState()
        legalConsentQueries.deleteAll()
    }
}
