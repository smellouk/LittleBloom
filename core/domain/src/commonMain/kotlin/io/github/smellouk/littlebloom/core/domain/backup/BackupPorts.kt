package io.github.smellouk.littlebloom.core.domain.backup

import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.datetime.LocalDate

/*
 * Backup and export work on app-private temporary files. The UI then lets the user save/share the
 * file (or pick a file to restore) through the platform file picker.
 */

public sealed interface BackupResult {
    public data class Success(val path: String, val fileName: String) : BackupResult

    public data class Failure(val reason: BackupError) : BackupResult
}

public sealed interface RestoreResult {
    public data object Success : RestoreResult

    public data class Failure(val reason: BackupError) : RestoreResult
}

public enum class BackupError {
    WRONG_PASSWORD,
    CORRUPT_FILE,
    UNSUPPORTED_VERSION,
    IO_ERROR,

    /** A feeding or sleep session was running when the data was about to be replaced. */
    TIMER_RUNNING,

    /** Records changed while the restore was preparing; nothing was replaced. */
    DATA_CHANGED,
}

public interface BackupService {
    /** Writes an encrypted `.lbbackup` file to the app cache. */
    public suspend fun createBackup(password: CharArray): BackupResult

    /** Replaces ALL current data with the backup at [sourcePath] (atomic). */
    public suspend fun restore(sourcePath: String, password: CharArray): RestoreResult
}

public enum class ExportSection { FEEDING, DIAPERS, SLEEP, GROWTH, SYMPTOMS }

public enum class ExportFormat { PDF, CSV }

public interface ExportService {
    /**
     * Writes an unencrypted export for [from]..[to] (inclusive local dates) to the app cache and
     * returns its path. CSV exports with several sections are written as one file with a header row per
     * section.
     *
     * [babyId] limits the export to one baby; null exports every baby (archived ones included),
     * each under its own name. Every table row belongs to exactly one named baby.
     */
    public suspend fun export(
        format: ExportFormat,
        sections: Set<ExportSection>,
        from: LocalDate,
        to: LocalDate,
        babyId: RecordId? = null,
    ): BackupResult
}
