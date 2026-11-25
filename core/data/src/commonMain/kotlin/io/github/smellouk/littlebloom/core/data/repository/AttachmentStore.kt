package io.github.smellouk.littlebloom.core.data.repository

import io.github.smellouk.littlebloom.core.data.crypto.AttachmentCipher
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.db.toMillis
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.Files
import io.github.smellouk.littlebloom.core.data.maintenance.deletePlaintextCaches
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.repository.AttachmentStore
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlin.time.Clock
import kotlin.time.Instant

/** File layout of encrypted attachments and their decrypted cache copies. */
internal class AttachmentFiles(
    private val dirs: DataDirectories,
) {
    fun encryptedDir(): Path = Files.ensureDir(dirs.attachments)

    fun encrypted(fileName: String): Path {
        require(isSafeFileName(fileName)) { "Invalid attachment file name" }
        return Path(encryptedDir(), fileName)
    }

    fun exists(fileName: String): Boolean = isSafeFileName(fileName) && Files.exists(Path(dirs.attachments, fileName))

    fun deleteEncrypted(fileName: String) {
        if (isSafeFileName(fileName)) Files.delete(Path(dirs.attachments, fileName))
    }

    fun decryptedDir(): Path = Files.ensureDir(dirs.decryptedCache)

    fun deleteDecryptedFor(attachmentId: String) {
        Files
            .list(dirs.decryptedCache)
            .filter { it.name.substringBefore('.') == attachmentId }
            .forEach { Files.delete(it) }
    }

    fun clearDecrypted() {
        Files.deleteRecursively(dirs.decryptedCache)
    }

    companion object {
        fun fileNameFor(id: String): String = "$id.bin"

        private val SAFE_ID = Regex("[A-Za-z0-9-]{1,64}")

        fun isSafeId(id: String): Boolean = SAFE_ID.matches(id)

        fun isSafeFileName(name: String): Boolean = name.endsWith(".bin") && isSafeId(name.removeSuffix(".bin"))
    }
}

internal class EncryptedAttachmentStore(
    private val db: LittleBloomDatabase,
    private val cipher: AttachmentCipher,
    private val files: AttachmentFiles,
    private val dirs: DataDirectories,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : AttachmentStore {
    override suspend fun add(
        observationId: RecordId,
        kind: AttachmentKind,
        mimeType: String,
        sourcePath: String,
    ): Attachment =
        withContext(dispatchers.io) {
            val id = RecordId.random()
            val fileName = AttachmentFiles.fileNameFor(id.value)
            val target = files.encrypted(fileName)
            val temp = Path(files.encryptedDir(), "$fileName.tmp")
            val source = Path(sourcePath)
            val attachment =
                try {
                    val result = cipher.encrypt(Files.source(source), Files.sink(temp).buffered())
                    Files.move(temp, target)
                    val now = clock.now()
                    db.attachmentQueries.insert(
                        id = id.value,
                        observation_id = observationId.value,
                        kind = kind.name,
                        file_name = fileName,
                        mime = mimeType,
                        size_bytes = result.sizeBytes,
                        sha256 = result.sha256Hex,
                        now = now.toMillis(),
                    )
                    Attachment(
                        id = id,
                        observationId = observationId,
                        kind = kind,
                        mimeType = mimeType,
                        sizeBytes = result.sizeBytes,
                        createdAt = Instant.fromEpochMilliseconds(now.toMillis()),
                    )
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Throwable,
                ) {
                    Files.delete(temp)
                    Files.delete(target)
                    throw e
                }
            // The row is committed and references the ciphertext: failing to clean up the caller's
            // temporary file must not undo that.
            runCatching { Files.delete(source) }
            attachment
        }

    override suspend fun decryptToCache(attachment: Attachment): String =
        withContext(dispatchers.io) {
            val row =
                db.attachmentQueries.selectById(attachment.id.value).executeAsOneOrNull()
                    ?: throw NoSuchElementException("Attachment not found")
            require(AttachmentFiles.isSafeId(row.id)) { "Invalid attachment id" }
            val dir = files.decryptedDir()
            val target = Path(dir, "${row.id}.${extensionFor(row.mime)}")
            val temp = Path(dir, "${row.id}.part")
            try {
                cipher.decrypt(Files.source(files.encrypted(row.file_name)).buffered()).use { plain ->
                    Files.sink(temp).buffered().use { out -> out.transferFrom(plain) }
                }
                Files.move(temp, target)
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Throwable,
            ) {
                Files.delete(temp)
                throw e
            }
            target.toString()
        }

    override suspend fun remove(attachmentId: RecordId): Unit =
        withContext(dispatchers.io) {
            val row = db.attachmentQueries.selectById(attachmentId.value).executeAsOneOrNull() ?: return@withContext
            db.attachmentQueries.softDelete(clock.now().toMillis(), row.id)
            files.deleteEncrypted(row.file_name)
            files.deleteDecryptedFor(row.id)
        }

    override suspend fun clearCache(): Unit =
        withContext(dispatchers.io) {
            dirs.deletePlaintextCaches()
        }

    private fun extensionFor(mime: String): String =
        when (mime.lowercase()) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/webp" -> "webp"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
            "audio/aac" -> "aac"
            "audio/mpeg" -> "mp3"
            "audio/3gpp", "video/3gpp" -> "3gp"
            "audio/ogg" -> "ogg"
            "video/mp4" -> "mp4"
            "video/quicktime" -> "mov"
            "video/webm" -> "webm"
            else -> "bin"
        }
}
