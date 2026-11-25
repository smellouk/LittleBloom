package io.github.smellouk.littlebloom.core.data.maintenance

import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.Files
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
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : DataPurger {
    override suspend fun purgeDeleted(retention: Duration): Long =
        withContext(dispatchers.io) {
            val cutoff = (clock.now() - retention).toEpochMilliseconds()
            db.transactionWithResult {
                // Attachment files are deleted together with the soft delete, so only rows remain.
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
        }
        settings.clear()
    }
}

/**
 * Deletes every plaintext copy of health data in the app cache (CLAUDE.md rule 4): decrypted
 * attachments, PDF/CSV exports, and imports not yet encrypted or consumed (camera output,
 * recordings, picked media, picked backups). Only safe when nothing is in flight: on app start
 * and when all data is wiped.
 */
internal fun DataDirectories.deletePlaintextCaches() {
    Files.deleteRecursively(decryptedCache)
    Files.deleteRecursively(exportOut)
    Files.deleteRecursively(importCache)
}

/**
 * Hard-deletes all record rows. [includeDeviceState] also clears rows that describe this device
 * rather than the baby (reminder firing state, legal consents) — kept on restore, wiped on delete.
 * Must run inside a transaction.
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
