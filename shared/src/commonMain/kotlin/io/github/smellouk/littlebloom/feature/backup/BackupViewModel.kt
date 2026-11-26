package io.github.smellouk.littlebloom.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.BackupService
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Undo support for the last restore. A feature-level port: the DI module adapts core:data's
 * `RestoreRecovery` to it, so the ViewModel stays on core:domain types.
 */
interface RestoreUndo {
    /** When the pre-restore snapshot was taken, or null if none is kept. */
    suspend fun lastSnapshotAt(): Instant?

    suspend fun undoLastRestore(): RestoreResult
}

/** Choices for the backup reminder (null = off). */
val BackupReminderOptions: List<Duration?> = listOf(null, 7.days, 14.days, 30.days)

enum class PasswordStrength { WEAK, FAIR, STRONG }

enum class PasswordProblem { TOO_SHORT, MISMATCH }

/** Why a backup/restore/undo didn't work; mapped to calm, specific messages. */
enum class BackupProblem {
    BACKUP_FAILED,
    SAVE_FAILED,
    WRONG_PASSWORD,
    CORRUPT_FILE,
    NEWER_VERSION,
    RESTORE_FAILED,
    READ_FAILED,
    UNDO_FAILED,
    TIMER_RUNNING,

    /** Something was recorded while the restore was running (e.g. a feeding from a reminder). */
    CHANGED_DURING_RESTORE,
}

enum class BackupBusy { CREATING, RESTORING, UNDOING }

sealed interface BackupOutcome {
    data class Saved(val fileName: String) : BackupOutcome

    data object Restored : BackupOutcome

    data object Undone : BackupOutcome
}

data class BackupUiState(
    val loading: Boolean = true,
    val lastBackupAt: LocalDateTime? = null,
    val reminderInterval: Duration? = 7.days,
    /** A recovery snapshot from the last restore exists (offer "Undo last restore"). */
    val undoAvailableSince: LocalDateTime? = null,
    /** A feeding or sleep timer runs: restore is blocked until it is stopped. */
    val timerRunning: Boolean = false,
    // Backup password sheet
    val showPasswordSheet: Boolean = false,
    val password: String = "",
    val passwordConfirm: String = "",
    val passwordVisible: Boolean = false,
    val strength: PasswordStrength? = null,
    val passwordProblem: PasswordProblem? = null,
    // Restore
    val restoreFileName: String? = null,
    /** The date in the picked file name ("littlebloom-2026-11-18.lbbackup"), if it has one. */
    val restoreFileDate: LocalDate? = null,
    val restorePassword: String = "",
    val restorePasswordVisible: Boolean = false,
    val showRestoreConfirm: Boolean = false,
    val showUndoConfirm: Boolean = false,
    val busy: BackupBusy? = null,
    val problem: BackupProblem? = null,
    val outcome: BackupOutcome? = null,
)

sealed interface BackupAction {
    data object CreateBackup : BackupAction

    data class SetPassword(val text: String) : BackupAction

    data class SetPasswordConfirm(val text: String) : BackupAction

    data object TogglePasswordVisible : BackupAction

    data object ConfirmPassword : BackupAction

    data object CancelPassword : BackupAction

    /** The save dialog finished: [fileName] is null when the user cancelled. */
    data class BackupSaved(val fileName: String?) : BackupAction

    data object BackupSaveFailed : BackupAction

    /** A picked backup was copied to the app-private [path]. */
    data class RestoreFilePicked(
        val path: String,
        val displayName: String,
    ) : BackupAction

    data object RestoreFileUnreadable : BackupAction

    data class SetRestorePassword(val text: String) : BackupAction

    data object ToggleRestorePasswordVisible : BackupAction

    data object RequestRestore : BackupAction

    data object ConfirmRestore : BackupAction

    data object CancelRestore : BackupAction

    /** From the restore confirmation: keep the picked file, create a backup of the current data first. */
    data object BackUpFirst : BackupAction

    data object StopTimers : BackupAction

    data object RequestUndoRestore : BackupAction

    data object ConfirmUndoRestore : BackupAction

    data object CancelUndoRestore : BackupAction

    data class SetReminder(val interval: Duration?) : BackupAction

    data object DismissMessage : BackupAction
}

sealed interface BackupEvent {
    /** Show the save dialog for the encrypted backup at [path] (app cache). */
    data class SaveBackup(
        val path: String,
        val fileName: String,
    ) : BackupEvent
}

/**
 * Backup and restore (SCREENS.md §11). Passwords live only in this state while the sheet is open
 * and are handed to [BackupService] as a char array that is wiped afterwards.
 */
class BackupViewModel(
    private val backupService: BackupService,
    private val restoreUndo: RestoreUndo,
    private val settings: SettingsRepository,
    private val feeding: FeedingSessionUseCases,
    private val sleep: SleepSessionUseCases,
    private val tempFiles: TempFiles,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val local = MutableStateFlow(BackupUiState())
    private val snapshotAt = MutableStateFlow<Instant?>(null)
    private val _events = Channel<BackupEvent>(Channel.BUFFERED)
    val events: Flow<BackupEvent> = _events.receiveAsFlow()

    private var pendingBackupPath: String? = null
    private var restorePath: String? = null

    val state: StateFlow<BackupUiState> =
        combine(
            local,
            settings.observeSettings(),
            feeding.observeRunningAllBabies().map { it.firstOrNull() },
            sleep.observeRunningAllBabies().map { it.firstOrNull() },
            snapshotAt,
        ) { l, s, runningFeeding, runningSleep, snapshot ->
            val zone = timeZoneProvider.current()
            l.copy(
                loading = false,
                lastBackupAt = s.lastBackupAt?.toLocalDateTime(zone),
                reminderInterval = s.backupReminderInterval,
                undoAvailableSince = snapshot?.toLocalDateTime(zone),
                timerRunning = runningFeeding != null || runningSleep != null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), BackupUiState())

    init {
        refreshSnapshot()
    }

    fun onAction(action: BackupAction) {
        when (action) {
            BackupAction.CreateBackup ->
                local.update {
                    it.copy(
                        showPasswordSheet = true,
                        problem = null,
                        outcome = null,
                    )
                }
            is BackupAction.SetPassword ->
                local.update {
                    it.copy(
                        password = action.text,
                        strength = strengthOf(action.text),
                        passwordProblem = null,
                    )
                }
            is BackupAction.SetPasswordConfirm ->
                local.update {
                    it.copy(
                        passwordConfirm = action.text,
                        passwordProblem = null,
                    )
                }
            BackupAction.TogglePasswordVisible -> local.update { it.copy(passwordVisible = !it.passwordVisible) }
            BackupAction.CancelPassword -> local.update { it.clearedPasswords().copy(showPasswordSheet = false) }
            BackupAction.ConfirmPassword -> createBackup()
            is BackupAction.BackupSaved -> backupSaved(action.fileName)
            BackupAction.BackupSaveFailed -> {
                discardPendingBackup()
                local.update { it.copy(problem = BackupProblem.SAVE_FAILED) }
            }
            is BackupAction.RestoreFilePicked -> {
                restorePath?.let(tempFiles::delete)
                restorePath = action.path
                local.update {
                    it.copy(
                        restoreFileName = action.displayName,
                        restoreFileDate = backupDateFromName(action.displayName),
                        restorePassword = "",
                        problem = null,
                        outcome = null,
                    )
                }
            }
            BackupAction.RestoreFileUnreadable -> local.update { it.copy(problem = BackupProblem.READ_FAILED) }
            is BackupAction.SetRestorePassword ->
                local.update {
                    it.copy(
                        restorePassword = action.text,
                        problem = null,
                    )
                }
            BackupAction.ToggleRestorePasswordVisible ->
                local.update {
                    it.copy(restorePasswordVisible = !it.restorePasswordVisible)
                }
            BackupAction.RequestRestore ->
                if (restorePath != null && local.value.restorePassword.isNotEmpty()) {
                    local.update { it.copy(showRestoreConfirm = true, problem = null) }
                }
            BackupAction.CancelRestore -> cancelRestore()
            BackupAction.BackUpFirst ->
                local.update {
                    it.copy(
                        showRestoreConfirm = false,
                        showPasswordSheet = true,
                        problem = null,
                        outcome = null,
                    )
                }
            BackupAction.ConfirmRestore -> restore()
            BackupAction.StopTimers ->
                viewModelScope.launch {
                    feeding.stopAllBabies()
                    sleep.stopAllBabies()
                }
            BackupAction.RequestUndoRestore -> local.update { it.copy(showUndoConfirm = true) }
            BackupAction.CancelUndoRestore -> local.update { it.copy(showUndoConfirm = false) }
            BackupAction.ConfirmUndoRestore -> undoRestore()
            is BackupAction.SetReminder ->
                viewModelScope.launch { settings.update { it.copy(backupReminderInterval = action.interval) } }
            BackupAction.DismissMessage -> local.update { it.copy(problem = null, outcome = null) }
        }
    }

    private fun createBackup() {
        val s = local.value
        val problem =
            when {
                s.password.length < MIN_PASSWORD_LENGTH -> PasswordProblem.TOO_SHORT
                s.password != s.passwordConfirm -> PasswordProblem.MISMATCH
                else -> null
            }
        if (problem != null) {
            local.update { it.copy(passwordProblem = problem) }
            return
        }
        val password = s.password.toCharArray()
        local.update { it.clearedPasswords().copy(showPasswordSheet = false, busy = BackupBusy.CREATING) }
        viewModelScope.launch {
            val result =
                try {
                    backupService.createBackup(password)
                } finally {
                    password.fill('\u0000')
                }
            when (result) {
                is BackupResult.Success -> {
                    pendingBackupPath = result.path
                    local.update { it.copy(busy = null) }
                    _events.send(BackupEvent.SaveBackup(result.path, result.fileName))
                }
                is BackupResult.Failure -> local.update { it.copy(busy = null, problem = BackupProblem.BACKUP_FAILED) }
            }
        }
    }

    private fun backupSaved(fileName: String?) {
        discardPendingBackup()
        if (fileName == null) return
        viewModelScope.launch {
            settings.update { it.copy(lastBackupAt = clock.now()) }
            local.update { it.copy(outcome = BackupOutcome.Saved(fileName)) }
        }
    }

    /** The encrypted file in the cache is no longer needed once it was saved (or not). */
    private fun discardPendingBackup() {
        pendingBackupPath?.let(tempFiles::delete)
        pendingBackupPath = null
    }

    private fun restore() {
        val path = restorePath ?: return
        val s = local.value
        local.update { it.copy(showRestoreConfirm = false) }
        viewModelScope.launch {
            // Never replace data under a running timer (SCREENS.md §11 "Active work").
            if (anyTimerRunning()) return@launch
            val password = s.restorePassword.toCharArray()
            local.update { it.copy(busy = BackupBusy.RESTORING) }
            val result =
                try {
                    backupService.restore(path, password)
                } finally {
                    password.fill('\u0000')
                }
            when (result) {
                RestoreResult.Success -> {
                    tempFiles.delete(path)
                    restorePath = null
                    local.update {
                        it.copy(
                            busy = null,
                            restoreFileName = null,
                            restoreFileDate = null,
                            restorePassword = "",
                            outcome = BackupOutcome.Restored,
                        )
                    }
                    refreshSnapshot()
                }
                is RestoreResult.Failure ->
                    // Keep the picked file so a mistyped password can be corrected.
                    local.update { it.copy(busy = null, problem = result.reason.toProblem()) }
            }
        }
    }

    /** A feeding or sleep timer of any baby. */
    private suspend fun anyTimerRunning(): Boolean =
        feeding.observeRunningAllBabies().first().isNotEmpty() || sleep.observeRunningAllBabies().first().isNotEmpty()

    private fun cancelRestore() {
        restorePath?.let(tempFiles::delete)
        restorePath = null
        local.update {
            it.copy(showRestoreConfirm = false, restoreFileName = null, restoreFileDate = null, restorePassword = "")
        }
    }

    private fun undoRestore() {
        local.update { it.copy(showUndoConfirm = false, problem = null, outcome = null) }
        viewModelScope.launch {
            // Undo also replaces all data: never under a running feeding or sleep timer.
            if (anyTimerRunning()) {
                local.update { it.copy(problem = BackupProblem.TIMER_RUNNING) }
                return@launch
            }
            local.update { it.copy(busy = BackupBusy.UNDOING) }
            val result = restoreUndo.undoLastRestore()
            local.update {
                when (result) {
                    RestoreResult.Success -> it.copy(busy = null, outcome = BackupOutcome.Undone)
                    is RestoreResult.Failure ->
                        it.copy(
                            busy = null,
                            problem =
                                when (result.reason) {
                                    BackupError.TIMER_RUNNING, BackupError.DATA_CHANGED ->
                                        BackupProblem.CHANGED_DURING_RESTORE
                                    else -> BackupProblem.UNDO_FAILED
                                },
                        )
                }
            }
            refreshSnapshot()
        }
    }

    private fun refreshSnapshot() {
        viewModelScope.launch { snapshotAt.value = restoreUndo.lastSnapshotAt() }
    }

    override fun onCleared() {
        discardPendingBackup()
        restorePath?.let(tempFiles::delete)
        restorePath = null
    }

    private fun BackupUiState.clearedPasswords() =
        copy(password = "", passwordConfirm = "", strength = null, passwordProblem = null, passwordVisible = false)

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
        private const val STOP_TIMEOUT = 5_000L
    }
}

/**
 * The backup date from a file name like "littlebloom-2026-11-18.lbbackup" (how backups are named).
 * The manifest is encrypted, so the name is all that can be shown before the password is checked.
 */
fun backupDateFromName(name: String): LocalDate? {
    val match = BACKUP_NAME_DATE.find(name) ?: return null
    val (y, m, d) = match.destructured
    return runCatching { LocalDate(y.toInt(), m.toInt(), d.toInt()) }.getOrNull()
}

private val BACKUP_NAME_DATE = Regex("""littlebloom-(\d{4})-(\d{2})-(\d{2})""")

internal fun BackupError.toProblem(): BackupProblem =
    when (this) {
        BackupError.WRONG_PASSWORD -> BackupProblem.WRONG_PASSWORD
        BackupError.CORRUPT_FILE -> BackupProblem.CORRUPT_FILE
        BackupError.UNSUPPORTED_VERSION -> BackupProblem.NEWER_VERSION
        BackupError.IO_ERROR -> BackupProblem.RESTORE_FAILED
        BackupError.TIMER_RUNNING, BackupError.DATA_CHANGED -> BackupProblem.CHANGED_DURING_RESTORE
    }

/**
 * A simple, explainable strength hint (shown as text): length counts most; mixing character
 * classes helps. Null for an empty password.
 */
fun strengthOf(password: String): PasswordStrength? {
    if (password.isEmpty()) return null
    val classes =
        listOf(
            password.any { it.isLowerCase() },
            password.any { it.isUpperCase() },
            password.any { it.isDigit() },
            password.any { !it.isLetterOrDigit() },
        ).count { it }
    return when {
        password.length >= STRONG_LENGTH || (password.length >= FAIR_LENGTH && classes >= 3) -> PasswordStrength.STRONG
        password.length >= FAIR_LENGTH || (password.length >= BackupViewModel.MIN_PASSWORD_LENGTH && classes >= 3) ->
            PasswordStrength.FAIR
        else -> PasswordStrength.WEAK
    }
}

private const val FAIR_LENGTH = 12
private const val STRONG_LENGTH = 16
