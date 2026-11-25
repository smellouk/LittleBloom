package io.github.smellouk.littlebloom.core.data.backup

import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.crypto.ChunkedAead
import io.github.smellouk.littlebloom.core.data.crypto.Crypto
import io.github.smellouk.littlebloom.core.data.crypto.KeyAliases
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.crypto.encodeUtf8
import io.github.smellouk.littlebloom.core.data.crypto.isAuthenticatedEnd
import io.github.smellouk.littlebloom.core.data.crypto.toHex
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.Files
import io.github.smellouk.littlebloom.core.data.maintenance.deleteAllRows
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.BackupService
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Undo support for the last restore (SCREENS.md §11 "Recovery snapshot"). Not yet a domain port:
 * the UI reaches it through DI until `core:domain` grows an equivalent interface.
 */
public interface RestoreRecovery {
    /** When the snapshot taken before the last restore was written, or null if none is kept. */
    public suspend fun lastSnapshotAt(): Instant?

    /** Puts back the data from before the last restore, then deletes the snapshot. */
    public suspend fun undoLastRestore(): RestoreResult

    /** Deletes the snapshot once it is older than [maxAge]. Call on app start. */
    public suspend fun deleteExpiredSnapshot(maxAge: Duration = 7.days)
}

/**
 * Memory: attachments and the payload are streamed in 64 KiB chunks. `data.json` (all records
 * without media) is built and parsed in memory and limited to [MAX_DATA_JSON_BYTES] on restore —
 * many years of records stay far below that.
 */
internal class BackupServiceImpl(
    private val db: LittleBloomDatabase,
    private val cipher: AttachmentCipher,
    private val files: AttachmentFiles,
    private val dirs: DataDirectories,
    private val keyStore: MasterKeyStore,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
    private val dispatchers: DispatcherProvider,
    private val appVersion: String,
    private val iterations: Int = DEFAULT_ITERATIONS,
    /** Test hook: runs after the recovery snapshot is written, before the swap transaction. */
    private val beforeSwap: () -> Unit = {},
) : BackupService,
    RestoreRecovery {
    init {
        require(iterations in 1..MAX_ITERATIONS)
    }

    /** Backup, restore and undo share the attachment and recovery files; never interleave them. */
    private val mutex = Mutex()

    private suspend inline fun <T> exclusive(crossinline block: suspend CoroutineScope.() -> T): T =
        mutex.withLock { withContext(dispatchers.io) { block() } }

    override suspend fun createBackup(password: CharArray): BackupResult =
        exclusive {
            val passwordBytes = password.encodeUtf8()
            try {
                val outDir = Files.ensureDir(dirs.backupOut)
                // Only the latest backup is kept in the cache; older ones were already handed off.
                Files.list(outDir).forEach { Files.deleteRecursively(it) }
                val date = clock.now().toLocalDateTime(timeZone.current()).date
                val fileName = "littlebloom-$date.lbbackup"
                val target = Path(outDir, fileName)
                val salt = Crypto.randomBytes(SALT_SIZE)
                val key = Crypto.pbkdf2Sha256(passwordBytes, salt, iterations)
                writeArchive(target, BackupHeader.create(KDF_PBKDF2_SHA256, iterations, salt, key), key)
                BackupResult.Success(target.toString(), fileName)
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                BackupResult.Failure(BackupError.IO_ERROR)
            } finally {
                passwordBytes.fill(0)
            }
        }

    override suspend fun restore(
        sourcePath: String,
        password: CharArray,
    ): RestoreResult =
        exclusive {
            val passwordBytes = password.encodeUtf8()
            try {
                restoreFrom(Path(sourcePath), takeSnapshot = true) { header ->
                    if (header.kdf != KDF_PBKDF2_SHA256) throw BackupFailure(BackupError.CORRUPT_FILE)
                    Crypto.pbkdf2Sha256(passwordBytes, header.salt, header.iterations)
                }
            } finally {
                passwordBytes.fill(0)
            }
        }

    override suspend fun lastSnapshotAt(): Instant? = withContext(dispatchers.io) { readSnapshotTime() }

    private fun readSnapshotTime(): Instant? {
        if (!Files.exists(snapshotPath)) return null
        return runCatching {
            Files.source(snapshotMetaPath).buffered().use { it.readString().trim().toLong() }
        }.getOrNull()?.let { Instant.fromEpochMilliseconds(it) }
    }

    override suspend fun undoLastRestore(): RestoreResult =
        exclusive {
            if (!Files.exists(snapshotPath)) return@exclusive RestoreResult.Failure(BackupError.IO_ERROR)
            val result =
                restoreFrom(snapshotPath, takeSnapshot = false) { header ->
                    if (header.kdf != KDF_RAW_KEY) throw BackupFailure(BackupError.CORRUPT_FILE)
                    keyStore.getOrCreateKey(KeyAliases.RECOVERY)
                }
            if (result == RestoreResult.Success) deleteSnapshot()
            result
        }

    override suspend fun deleteExpiredSnapshot(maxAge: Duration) {
        exclusive {
            val takenAt = readSnapshotTime()
            if (takenAt == null || clock.now() - takenAt > maxAge) deleteSnapshot()
        }
    }

    private val snapshotPath: Path get() = Path(dirs.recovery, "last-restore.lbsnap")
    private val snapshotMetaPath: Path get() = Path(dirs.recovery, "last-restore.meta")

    /** The snapshot of a restore in progress; it replaces [snapshotPath] only once the swap committed. */
    private val pendingSnapshotPath: Path get() = Path(dirs.recovery, "pending-restore.lbsnap")

    private fun deleteSnapshot() {
        Files.delete(snapshotPath)
        Files.delete(snapshotMetaPath)
    }

    /** Writes the current data to [pendingSnapshotPath] and returns what it contains. */
    private fun writePendingSnapshot(): Snapshot {
        Files.ensureDir(dirs.recovery)
        val key = keyStore.getOrCreateKey(KeyAliases.RECOVERY)
        try {
            return writeArchive(pendingSnapshotPath, BackupHeader.create(KDF_RAW_KEY, 0, ByteArray(0), key), key)
        } finally {
            key.fill(0)
        }
    }

    /**
     * Makes the pending snapshot the undo snapshot. If that fails after the swap committed, any
     * snapshot left would be from an older state, so none is kept rather than a misleading one.
     */
    private fun commitPendingSnapshot() {
        try {
            Files.move(pendingSnapshotPath, snapshotPath)
            Files.sink(snapshotMetaPath).buffered().use { it.writeString(clock.now().toEpochMilliseconds().toString()) }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            // Meta first: without it no snapshot is advertised even if a file can't be removed.
            listOf(snapshotMetaPath, snapshotPath, pendingSnapshotPath).forEach { runCatching { Files.delete(it) } }
        }
    }

    /**
     * Writes the current data to [target] (via a temp file, so [target] is never half-written) and
     * returns the snapshot that was written.
     */
    private fun writeArchive(
        target: Path,
        header: BackupHeader,
        key: ByteArray,
    ): Snapshot {
        val snapshot = readSnapshot()
        val manifest =
            BackupManifest(
                formatVersion = header.formatVersion,
                dataVersion = DATA_VERSION,
                schemaVersion = LittleBloomDatabase.Schema.version,
                appVersion = appVersion,
                createdAt = clock.now().toEpochMilliseconds(),
                counts = snapshot.data.counts(),
            )
        val temp = Path(target.parent!!, "${target.name}.tmp")
        try {
            val fileSink = Files.sink(temp).buffered()
            fileSink.write(header.bytes)
            val aead = ChunkedAead(Crypto.gcmKey(key), header.noncePrefix, header.bytes, header.chunkSize)
            aead.encryptingSink(fileSink).buffered().use { out ->
                Container.writeEntry(out, Container.MANIFEST, json.encodeToString(manifest).encodeToByteArray())
                Container.writeEntry(out, Container.DATA, json.encodeToString(snapshot.data).encodeToByteArray())
                snapshot.data.attachments.forEach { dto ->
                    val hash = Crypto.sha256()
                    var size = 0L
                    val encrypted = Files.source(files.encrypted(snapshot.fileNames.getValue(dto.id))).buffered()
                    cipher.decrypt(encrypted).buffered().use { plain ->
                        Container.writeEntry(out, attachmentEntryName(dto.id), plain) { bytes, n ->
                            hash.update(bytes, 0, n)
                            size += n
                        }
                    }
                    val sha = hash.use { it.hashToByteArray() }.toHex()
                    // Never produce a backup that would fail its own restore validation.
                    check(size == dto.sizeBytes && sha == dto.sha256) { "Attachment content mismatch" }
                }
                Container.writeEnd(out)
            }
            Files.move(temp, target)
            return snapshot
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Throwable,
        ) {
            Files.delete(temp)
            throw e
        }
    }

    private data class Snapshot(
        val data: BackupData,
        val fileNames: Map<String, String>,
    )

    private fun readSnapshot(): Snapshot =
        db.transactionWithResult {
            val attachments = db.attachmentQueries.selectAllLive().executeAsList()
            Snapshot(
                data =
                    BackupData(
                        babies =
                            db.babyQueries
                                .selectAllLive()
                                .executeAsList()
                                .map { it.toDto() },
                        feedings =
                            db.feedingQueries
                                .selectAllBabies()
                                .executeAsList()
                                .map { it.toDto() },
                        diapers =
                            db.diaperQueries
                                .selectAllBabies()
                                .executeAsList()
                                .map { it.toDto() },
                        sleeps =
                            db.sleepQueries
                                .selectAllBabies()
                                .executeAsList()
                                .map { it.toDto() },
                        measurements =
                            db.measurementQueries
                                .selectAllBabies()
                                .executeAsList()
                                .map { it.toDto() },
                        observations =
                            db.observationQueries
                                .selectAllBabies()
                                .executeAsList()
                                .map { it.toDto() },
                        attachments = attachments.map { it.toDto() },
                        reminderPlans =
                            db.reminderQueries
                                .selectAllPlans()
                                .executeAsList()
                                .map { it.toDto() },
                    ),
                fileNames = attachments.associate { it.id to it.file_name },
            )
        }

    private class Staged(
        val data: BackupData,
        /** Attachment id -> newly written encrypted file name. */
        val fileNames: Map<String, String>,
    )

    /**
     * 1. Validate + stage: decrypt and check everything, re-encrypting attachments into new files.
     * 2. Recovery snapshot of the current data. 3. Swap all rows in one transaction.
     * 4. Only after commit, delete the old attachment files.
     * Any failure before step 3 commits leaves the current data untouched.
     */
    private fun restoreFrom(
        path: Path,
        takeSnapshot: Boolean,
        deriveKey: (BackupHeader) -> ByteArray,
    ): RestoreResult {
        val stagedFiles = mutableListOf<Path>()
        val staged =
            try {
                stage(path, deriveKey, stagedFiles)
            } catch (e: CancellationException) {
                stagedFiles.forEach { Files.delete(it) }
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                stagedFiles.forEach { Files.delete(it) }
                return RestoreResult.Failure(stagingError(e))
            }

        val replacedFileNames =
            try {
                val snapshot = if (takeSnapshot) writePendingSnapshot() else null
                beforeSwap()
                swap(staged, expectedCurrent = snapshot).also {
                    if (takeSnapshot) commitPendingSnapshot()
                }
            } catch (e: CancellationException) {
                discardFailedSwap(stagedFiles)
                throw e
            } catch (e: BackupFailure) {
                discardFailedSwap(stagedFiles)
                return RestoreResult.Failure(e.error)
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                discardFailedSwap(stagedFiles)
                return RestoreResult.Failure(BackupError.IO_ERROR)
            }

        // Committed: only files referenced by the replaced rows are now unreferenced (files of
        // attachments being added concurrently are left alone). Failures only leave orphans.
        val keep = staged.fileNames.values.toSet()
        runCatching {
            replacedFileNames.filter { it !in keep }.forEach { files.deleteEncrypted(it) }
            files.clearDecrypted()
        }
        return RestoreResult.Success
    }

    private fun discardFailedSwap(stagedFiles: List<Path>) {
        stagedFiles.forEach { Files.delete(it) }
        Files.delete(pendingSnapshotPath)
    }

    /**
     * Replaces all record rows in one transaction; returns the file names the old rows used.
     *
     * Other writers (e.g. a feeding started from a reminder notification) don't take the backup
     * lock, so the rows are re-checked inside the transaction, where no other write can land:
     * a running feeding/sleep session of any baby aborts with [BackupError.TIMER_RUNNING], and any change
     * since [expectedCurrent] (the recovery snapshot) aborts with [BackupError.DATA_CHANGED].
     * Either way nothing is replaced, so no record is lost or missing from the snapshot.
     */
    private fun swap(
        staged: Staged,
        expectedCurrent: Snapshot?,
    ): List<String> =
        db.transactionWithResult {
            val running =
                db.feedingQueries
                    .selectRunningAllBabies()
                    .executeAsList()
                    .isNotEmpty() ||
                    db.sleepQueries
                        .selectRunningAllBabies()
                        .executeAsList()
                        .isNotEmpty()
            if (running) throw BackupFailure(BackupError.TIMER_RUNNING)
            if (expectedCurrent != null && readSnapshot() != expectedCurrent) {
                throw BackupFailure(BackupError.DATA_CHANGED)
            }
            val oldFileNames = db.attachmentQueries.selectAllFileNames().executeAsList()
            db.deleteAllRows(includeDeviceState = false)
            staged.data.babies.forEach { db.babyQueries.insertRaw(it.toRow()) }
            staged.data.feedings.forEach { db.feedingQueries.insertRaw(it.toRow()) }
            staged.data.diapers.forEach { db.diaperQueries.insertRaw(it.toRow()) }
            staged.data.sleeps.forEach { db.sleepQueries.insertRaw(it.toRow()) }
            staged.data.measurements.forEach { db.measurementQueries.insertRaw(it.toRow()) }
            staged.data.observations.forEach { db.observationQueries.insertRaw(it.toRow()) }
            staged.data.attachments.forEach {
                db.attachmentQueries.insertRaw(it.toRow(staged.fileNames.getValue(it.id)))
            }
            staged.data.reminderPlans.forEach { db.reminderQueries.insertPlanRaw(it.toRow()) }
            oldFileNames
        }

    private fun stagingError(e: Exception): BackupError =
        when (e) {
            is BackupFailure -> e.error
            is IOException -> if (e is kotlinx.io.EOFException) BackupError.CORRUPT_FILE else BackupError.IO_ERROR
            else -> BackupError.CORRUPT_FILE
        }

    private fun stage(
        path: Path,
        deriveKey: (BackupHeader) -> ByteArray,
        stagedFiles: MutableList<Path>,
    ): Staged {
        if (!Files.exists(path)) throw BackupFailure(BackupError.IO_ERROR)
        Files.source(path).buffered().use { src ->
            val header = BackupHeader.read(src)
            val key = deriveKey(header)
            val aead =
                try {
                    if (!BackupHeader.keyCheck(key).contentEquals(header.keyCheck)) {
                        throw BackupFailure(BackupError.WRONG_PASSWORD)
                    }
                    ChunkedAead(Crypto.gcmKey(key), header.noncePrefix, header.bytes, header.chunkSize)
                } finally {
                    key.fill(0)
                }
            val raw = aead.decryptingSource(src)
            val plain = raw.buffered()

            if (Container.readEntryName(plain) != Container.MANIFEST) throw BackupFailure(BackupError.CORRUPT_FILE)
            val manifest =
                readOrCorrupt {
                    json.decodeFromString<BackupManifest>(
                        Container.readEntryBytes(plain, MAX_MANIFEST_BYTES).decodeToString(),
                    )
                }
            if (manifest.formatVersion != header.formatVersion) throw BackupFailure(BackupError.CORRUPT_FILE)
            if (manifest.dataVersion > DATA_VERSION) throw BackupFailure(BackupError.UNSUPPORTED_VERSION)

            if (Container.readEntryName(plain) != Container.DATA) throw BackupFailure(BackupError.CORRUPT_FILE)
            val data =
                readOrCorrupt {
                    json
                        .decodeFromString<BackupData>(
                            Container.readEntryBytes(plain, MAX_DATA_JSON_BYTES).decodeToString(),
                        ).let {
                            check(it.dataVersion == manifest.dataVersion)
                            check(it.counts() == manifest.counts)
                            // Older data versions are brought forward before anything is checked.
                            it.migrated().also { data -> data.validate() }
                        }
                }

            val expected = data.attachments.associateBy { it.id }
            val fileNames = HashMap<String, String>()
            while (true) {
                val name = Container.readEntryName(plain) ?: break
                val id = attachmentIdFrom(name)
                val dto = expected[id]
                if (dto == null || id in fileNames) throw BackupFailure(BackupError.CORRUPT_FILE)
                val fileName = AttachmentFiles.fileNameFor(RecordId.random().value)
                val target = files.encrypted(fileName)
                stagedFiles += target
                val result =
                    cipher.encrypt(
                        // Abort as soon as the entry exceeds its declared size (don't fill the disk).
                        Container.EntrySource(plain, maxBytes = dto.sizeBytes),
                        Files.sink(target).buffered(),
                    )
                if (result.sizeBytes != dto.sizeBytes || result.sha256Hex != dto.sha256) {
                    throw BackupFailure(BackupError.CORRUPT_FILE)
                }
                fileNames[id] = fileName
            }
            if (fileNames.size != expected.size) throw BackupFailure(BackupError.CORRUPT_FILE)
            // Nothing may follow the end marker, and the final chunk must be authenticated.
            if (!readOrCorrupt { plain.exhausted() } || !raw.isAuthenticatedEnd()) {
                throw BackupFailure(BackupError.CORRUPT_FILE)
            }
            return Staged(data, fileNames)
        }
    }

    private fun attachmentEntryName(id: String) = Container.ATTACHMENT_PREFIX + id + Container.ATTACHMENT_SUFFIX

    private fun attachmentIdFrom(entryName: String): String {
        if (!entryName.startsWith(Container.ATTACHMENT_PREFIX) || !entryName.endsWith(Container.ATTACHMENT_SUFFIX)) {
            throw BackupFailure(BackupError.CORRUPT_FILE)
        }
        return entryName.removePrefix(Container.ATTACHMENT_PREFIX).removeSuffix(Container.ATTACHMENT_SUFFIX)
    }

    internal companion object {
        /** OWASP 2023 recommendation for PBKDF2-HMAC-SHA256. */
        const val DEFAULT_ITERATIONS: Int = 600_000
        const val MAX_MANIFEST_BYTES: Int = 64 * 1024
        const val MAX_DATA_JSON_BYTES: Int = 64 * 1024 * 1024

        private val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }
    }
}
