package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.BackupService
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.backup.ExportService
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Records every call; [scheduledByBaby] holds what the OS would currently have per baby and slot.
 * The single-baby helpers ([scheduled], [scheduledAt] with a slot only) read [FixtureBabyId].
 */
class FakeAlarmScheduler : AlarmScheduler {
    sealed interface Call {
        val slot: AlarmSlot
        val babyId: RecordId

        data class Schedule(
            override val slot: AlarmSlot,
            val at: Instant,
            override val babyId: RecordId = FixtureBabyId,
        ) : Call

        data class Cancel(
            override val slot: AlarmSlot,
            override val babyId: RecordId = FixtureBabyId,
        ) : Call
    }

    private val _calls = mutableListOf<Call>()
    val calls: List<Call> get() = _calls.toList()

    private val _scheduled = mutableMapOf<Pair<RecordId, AlarmSlot>, Instant>()

    /** Every scheduled alarm by (baby, slot). */
    val scheduledByBaby: Map<Pair<RecordId, AlarmSlot>, Instant> get() = _scheduled.toMap()

    /** The alarms of [FixtureBabyId]. */
    val scheduled: Map<AlarmSlot, Instant>
        get() = _scheduled.filterKeys { it.first == FixtureBabyId }.mapKeys { it.key.second }

    /** The baby name passed with the last schedule call of a baby. */
    val names = mutableMapOf<RecordId, String>()

    fun scheduledAt(slot: AlarmSlot): Instant? = scheduledAt(FixtureBabyId, slot)

    fun scheduledAt(
        babyId: RecordId,
        slot: AlarmSlot,
    ): Instant? = _scheduled[babyId to slot]

    fun clearCalls() {
        _calls.clear()
    }

    /** Single-baby shortcut for test setup. */
    suspend fun schedule(
        slot: AlarmSlot,
        at: Instant,
    ) = schedule(FixtureBabyId, "Mila", slot, at)

    override suspend fun schedule(
        babyId: RecordId,
        babyName: String,
        slot: AlarmSlot,
        at: Instant,
    ) {
        _calls += Call.Schedule(slot, at, babyId)
        _scheduled[babyId to slot] = at
        names[babyId] = babyName
    }

    override suspend fun cancel(
        babyId: RecordId,
        slot: AlarmSlot,
    ) {
        _calls += Call.Cancel(slot, babyId)
        _scheduled.remove(babyId to slot)
    }
}

class FakeReminderHealthProvider(
    initial: List<ReminderIssue> = emptyList(),
) : ReminderHealthProvider {
    val issues = MutableStateFlow(initial)
    var refreshCount: Int = 0
        private set
    val openedSettings = mutableListOf<ReminderIssue>()

    override fun observeIssues(): Flow<List<ReminderIssue>> = issues.asStateFlow()

    override fun refresh() {
        refreshCount++
    }

    override fun openSettingsFor(issue: ReminderIssue) {
        openedSettings += issue
    }
}

class FakeCrashReporter : CrashReporter {
    var enabled: Boolean = false
        private set
    val recorded = mutableListOf<Throwable>()

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun recordNonFatal(throwable: Throwable) {
        recorded += throwable
    }
}

class FakeExternalActions : ExternalActions {
    val dialed = mutableListOf<String>()
    val openedUrls = mutableListOf<String>()

    override fun dial(number: String) {
        dialed += number
    }

    override fun openUrl(url: String) {
        openedUrls += url
    }
}

/** Keeps attachment metadata in memory; no files are touched. */
class FakeAttachmentStore(
    private val clock: Clock = TestClock(),
    private val sizeBytes: Long = 1_024,
) : AttachmentStore {
    val attachments = MutableStateFlow<List<Attachment>>(emptyList())
    val decryptedPaths = mutableListOf<String>()
    var clearCacheCount: Int = 0
        private set

    fun put(attachment: Attachment) {
        attachments.update { list -> list.filterNot { it.id == attachment.id } + attachment }
    }

    override suspend fun add(
        observationId: RecordId,
        kind: AttachmentKind,
        mimeType: String,
        sourcePath: String,
    ): Attachment {
        val attachment =
            Attachment(
                id = RecordId.random(),
                observationId = observationId,
                kind = kind,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                createdAt = clock.now(),
            )
        put(attachment)
        return attachment
    }

    override suspend fun decryptToCache(attachment: Attachment): String {
        val path = "cache/${attachment.id}"
        decryptedPaths += path
        return path
    }

    override suspend fun remove(attachmentId: RecordId) {
        attachments.update { list -> list.filterNot { it.id == attachmentId } }
    }

    override suspend fun clearCache() {
        clearCacheCount++
        decryptedPaths.clear()
    }
}

class FakeBackupService(
    var backupResult: BackupResult = BackupResult.Success("cache/littlebloom.lbbackup", "littlebloom.lbbackup"),
    var restoreResult: RestoreResult = RestoreResult.Success,
) : BackupService {
    var backupCount: Int = 0
        private set
    val restoredPaths = mutableListOf<String>()

    /** If set, only this password succeeds; others fail with WRONG_PASSWORD. */
    var expectedPassword: String? = null

    override suspend fun createBackup(password: CharArray): BackupResult {
        backupCount++
        return backupResult
    }

    override suspend fun restore(
        sourcePath: String,
        password: CharArray,
    ): RestoreResult {
        restoredPaths += sourcePath
        val expected = expectedPassword
        if (expected != null && password.concatToString() != expected) {
            return RestoreResult.Failure(BackupError.WRONG_PASSWORD)
        }
        return restoreResult
    }
}

class FakeExportService(
    var result: BackupResult = BackupResult.Success("cache/littlebloom-export.pdf", "littlebloom-export.pdf"),
) : ExportService {
    data class Request(
        val format: ExportFormat,
        val sections: Set<ExportSection>,
        val from: LocalDate,
        val to: LocalDate,
        val babyId: RecordId? = null,
    )

    val requests = mutableListOf<Request>()

    override suspend fun export(
        format: ExportFormat,
        sections: Set<ExportSection>,
        from: LocalDate,
        to: LocalDate,
        babyId: RecordId?,
    ): BackupResult {
        requests += Request(format, sections, from, to, babyId)
        return result
    }
}
