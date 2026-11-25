package io.github.smellouk.littlebloom.core.data.backup

import io.github.smellouk.littlebloom.core.data.crypto.Crypto
import io.github.smellouk.littlebloom.core.data.crypto.DEFAULT_CHUNK_SIZE
import io.github.smellouk.littlebloom.core.data.crypto.NONCE_PREFIX_SIZE
import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import kotlinx.io.Buffer
import kotlinx.io.RawSource
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.readByteArray

/*
 * `.lbbackup` file (all integers big-endian):
 *
 *   magic "LBBK" (4) | formatVersion u16 | kdf u8 | iterations u32 | saltLen u8 | salt
 *   | noncePrefix (8) | chunkSize u32 | keyCheck (16)
 *   | chunked AES-256-GCM stream (see ChunkedAead; AAD = all header bytes above)
 *
 * kdf 1 = PBKDF2-HMAC-SHA256(password, salt, iterations) -> 32-byte key (user backups).
 * kdf 0 = raw device key from the MasterKeyStore (recovery snapshot; never leaves the device).
 * keyCheck = SHA-256("LBBK-key-check" || key)[0..16): tells a wrong password from a corrupt file.
 *
 * The decrypted payload is a length-prefixed container:
 *
 *   entry*  end
 *   entry = 0x01 | nameLen u16 | name (UTF-8) | frame* | u32 0
 *   frame = len u32 (1..1 MiB) | bytes
 *   end   = 0x00
 *
 * Entries in order: "manifest.json", "data.json", then one "attachments/<id>.bin" per attachment
 * holding the attachment's plaintext (so it is encrypted only by the backup key).
 */

internal const val FORMAT_VERSION: Int = 1
internal const val KDF_RAW_KEY: Int = 0
internal const val KDF_PBKDF2_SHA256: Int = 1
internal const val SALT_SIZE: Int = 16
internal const val MAX_ITERATIONS: Int = 10_000_000
private const val KEY_CHECK_SIZE = 16
private const val MAX_SALT_SIZE = 64
private const val MIN_CHUNK_SIZE = 1024
private const val MAX_CHUNK_SIZE = 1024 * 1024
private val MAGIC = "LBBK".encodeToByteArray()
private val KEY_CHECK_DOMAIN = "LBBK-key-check".encodeToByteArray()

internal class BackupFailure(val error: BackupError) : Exception(error.name)

internal class BackupHeader(
    val formatVersion: Int,
    val kdf: Int,
    val iterations: Int,
    val salt: ByteArray,
    val noncePrefix: ByteArray,
    val chunkSize: Int,
    val keyCheck: ByteArray,
) {
    /** The exact serialized header, used as AAD for every payload chunk. */
    val bytes: ByteArray by lazy {
        Buffer()
            .apply {
                write(MAGIC)
                writeShort(formatVersion.toShort())
                writeByte(kdf.toByte())
                writeInt(iterations)
                writeByte(salt.size.toByte())
                write(salt)
                write(noncePrefix)
                writeInt(chunkSize)
                write(keyCheck)
            }.readByteArray()
    }

    companion object {
        fun create(
            kdf: Int,
            iterations: Int,
            salt: ByteArray,
            key: ByteArray,
        ) = BackupHeader(
            formatVersion = FORMAT_VERSION,
            kdf = kdf,
            iterations = iterations,
            salt = salt,
            noncePrefix = Crypto.randomBytes(NONCE_PREFIX_SIZE),
            chunkSize = DEFAULT_CHUNK_SIZE,
            keyCheck = keyCheck(key),
        )

        fun keyCheck(key: ByteArray): ByteArray = Crypto.sha256(KEY_CHECK_DOMAIN + key).copyOf(KEY_CHECK_SIZE)

        /** Parses and sanity-checks a header; throws [BackupFailure]. */
        fun read(src: Source): BackupHeader {
            val magic = readOrCorrupt { src.readByteArray(MAGIC.size) }
            if (!magic.contentEquals(MAGIC)) throw BackupFailure(BackupError.CORRUPT_FILE)
            val version = readOrCorrupt { src.readShort().toInt() and 0xFFFF }
            if (version == 0) throw BackupFailure(BackupError.CORRUPT_FILE)
            // Checked before anything else: a newer format may lay out the rest differently.
            if (version > FORMAT_VERSION) throw BackupFailure(BackupError.UNSUPPORTED_VERSION)
            return readOrCorrupt {
                val kdf = src.readByte().toInt() and 0xFF
                val iterations = src.readInt()
                val saltSize = src.readByte().toInt() and 0xFF
                check(saltSize <= MAX_SALT_SIZE)
                val salt = src.readByteArray(saltSize)
                val noncePrefix = src.readByteArray(NONCE_PREFIX_SIZE)
                val chunkSize = src.readInt()
                val keyCheck = src.readByteArray(KEY_CHECK_SIZE)
                check(chunkSize in MIN_CHUNK_SIZE..MAX_CHUNK_SIZE)
                when (kdf) {
                    KDF_PBKDF2_SHA256 -> check(iterations in 1..MAX_ITERATIONS && saltSize >= SALT_SIZE)
                    KDF_RAW_KEY -> Unit
                    else -> error("unknown kdf")
                }
                BackupHeader(version, kdf, iterations, salt, noncePrefix, chunkSize, keyCheck)
            }
        }
    }
}

/** Runs [block], mapping malformed input (EOF, failed checks) to [BackupError.CORRUPT_FILE]. */
internal inline fun <T> readOrCorrupt(block: () -> T): T =
    try {
        block()
    } catch (e: BackupFailure) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") e: Exception,
    ) {
        if (e is kotlin.coroutines.cancellation.CancellationException) throw e
        throw BackupFailure(BackupError.CORRUPT_FILE)
    }

internal object Container {
    const val MANIFEST = "manifest.json"
    const val DATA = "data.json"
    const val ATTACHMENT_PREFIX = "attachments/"
    const val ATTACHMENT_SUFFIX = ".bin"
    private const val TYPE_END = 0
    private const val TYPE_ENTRY = 1
    private const val MAX_FRAME = 1024 * 1024
    private const val MAX_NAME = 256

    fun writeEntry(
        out: Sink,
        name: String,
        content: ByteArray,
    ) {
        startEntry(out, name)
        var offset = 0
        while (offset < content.size) {
            val n = minOf(DEFAULT_CHUNK_SIZE, content.size - offset)
            out.writeInt(n)
            out.write(content, offset, offset + n)
            offset += n
        }
        out.writeInt(0)
    }

    /** Streams [content] into an entry; [onBytes] sees every chunk (for hashing). */
    fun writeEntry(
        out: Sink,
        name: String,
        content: Source,
        onBytes: (ByteArray, Int) -> Unit,
    ) {
        startEntry(out, name)
        val buffer = ByteArray(DEFAULT_CHUNK_SIZE)
        while (true) {
            val n = content.readAtMostTo(buffer, 0, buffer.size)
            if (n <= 0) break
            onBytes(buffer, n)
            out.writeInt(n)
            out.write(buffer, 0, n)
        }
        buffer.fill(0)
        out.writeInt(0)
    }

    fun writeEnd(out: Sink) {
        out.writeByte(TYPE_END.toByte())
    }

    private fun startEntry(
        out: Sink,
        name: String,
    ) {
        val nameBytes = name.encodeToByteArray()
        require(nameBytes.size in 1..MAX_NAME)
        out.writeByte(TYPE_ENTRY.toByte())
        out.writeShort(nameBytes.size.toShort())
        out.write(nameBytes)
    }

    /** Returns the next entry name, or null at the end marker. */
    fun readEntryName(src: Source): String? =
        readOrCorrupt {
            when (src.readByte().toInt()) {
                TYPE_END -> null
                TYPE_ENTRY -> {
                    val size = src.readShort().toInt() and 0xFFFF
                    check(size in 1..MAX_NAME)
                    src.readByteArray(size).decodeToString()
                }
                else -> error("bad entry type")
            }
        }

    fun readEntryBytes(
        src: Source,
        maxSize: Int,
    ): ByteArray {
        val out = Buffer()
        EntrySource(src).use { entry ->
            while (true) {
                val n = entry.readAtMostTo(out, DEFAULT_CHUNK_SIZE.toLong())
                if (n < 0) break
                if (out.size > maxSize) throw BackupFailure(BackupError.CORRUPT_FILE)
            }
        }
        return out.readByteArray()
    }

    /** The content of the current entry as a stream; ends at the entry's terminating frame. */
    class EntrySource(
        private val src: Source,
        /** Content longer than this is rejected as corrupt before it is passed on. */
        private val maxBytes: Long = Long.MAX_VALUE,
    ) : RawSource {
        private var remainingInFrame = 0
        private var total = 0L
        private var done = false

        override fun readAtMostTo(
            sink: Buffer,
            byteCount: Long,
        ): Long {
            if (done) return -1L
            if (remainingInFrame == 0) {
                val len = readOrCorrupt { src.readInt() }
                if (len == 0) {
                    done = true
                    return -1L
                }
                if (len !in 1..MAX_FRAME) throw BackupFailure(BackupError.CORRUPT_FILE)
                total += len
                if (total > maxBytes) throw BackupFailure(BackupError.CORRUPT_FILE)
                remainingInFrame = len
            }
            val n = minOf(byteCount, remainingInFrame.toLong())
            readOrCorrupt { src.readTo(sink, n) }
            remainingInFrame -= n.toInt()
            return n
        }

        /** Does not close the container stream. */
        override fun close() = Unit
    }
}
