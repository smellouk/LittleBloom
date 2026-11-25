package io.github.smellouk.littlebloom.core.data.crypto

import kotlinx.io.RawSource
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.readByteArray

/*
 * Encrypted attachment file (`attachments/<uuid>.bin`):
 *
 *   magic "LBA1" (4) | version u8 = 1 | wrappedFileKey (60) | noncePrefix (8) | chunked AES-GCM
 *
 * wrappedFileKey = nonce (12) || AES-GCM(masterKey, fileKey, aad = "LBA1-file-key") (32 + 16).
 * The chunk stream (see ChunkedAead) uses the random per-file key and the whole header as AAD.
 */

internal class EncryptResult(val sizeBytes: Long, val sha256Hex: String)

internal class AttachmentCipher(
    private val keyStore: MasterKeyStore,
) {
    private val masterKey: AeadKey by lazy {
        val raw = keyStore.getOrCreateKey(KeyAliases.ATTACHMENTS)
        try {
            Crypto.gcmKey(raw)
        } finally {
            raw.fill(0)
        }
    }

    /** Streams [plaintext] into [out] as an encrypted attachment file. Closes both. */
    fun encrypt(plaintext: RawSource, out: Sink): EncryptResult {
        val fileKey = Crypto.randomBytes(MASTER_KEY_SIZE)
        val noncePrefix = Crypto.randomBytes(NONCE_PREFIX_SIZE)
        val wrapped = masterKey.sealRandom(fileKey, KEY_AAD)
        val header = MAGIC + byteArrayOf(VERSION) + wrapped + noncePrefix
        out.write(header)
        val aead = ChunkedAead(Crypto.gcmKey(fileKey), noncePrefix, header)
        fileKey.fill(0)
        val hash = Crypto.sha256()
        var size = 0L
        val buffer = ByteArray(DEFAULT_CHUNK_SIZE)
        plaintext.buffered().use { src ->
            aead.encryptingSink(out).buffered().use { sink ->
                while (true) {
                    val n = src.readAtMostTo(buffer, 0, buffer.size)
                    if (n <= 0) break
                    hash.update(buffer, 0, n)
                    sink.write(buffer, 0, n)
                    size += n
                }
            }
        }
        buffer.fill(0)
        val digest = hash.use { it.hashToByteArray() }
        return EncryptResult(size, digest.toHex())
    }

    /** Returns a source of the decrypted content of an attachment file. */
    fun decrypt(encrypted: Source): RawSource =
        try {
            openDecrypting(encrypted)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Throwable,
        ) {
            // The returned source owns [encrypted]; on failure nobody else would close it.
            encrypted.close()
            throw e
        }

    private fun openDecrypting(encrypted: Source): RawSource {
        val header = encrypted.readByteArray(HEADER_SIZE)
        if (!header.copyOfRange(0, MAGIC.size).contentEquals(MAGIC) || header[MAGIC.size] != VERSION) {
            throw IntegrityException()
        }
        val wrapped = header.copyOfRange(MAGIC.size + 1, MAGIC.size + 1 + WRAPPED_KEY_SIZE)
        val noncePrefix = header.copyOfRange(HEADER_SIZE - NONCE_PREFIX_SIZE, HEADER_SIZE)
        val fileKey = masterKey.openRandom(wrapped, KEY_AAD)
        val aead = ChunkedAead(Crypto.gcmKey(fileKey), noncePrefix, header)
        fileKey.fill(0)
        return aead.decryptingSource(encrypted)
    }

    private companion object {
        val MAGIC = "LBA1".encodeToByteArray()
        const val VERSION: Byte = 1
        val KEY_AAD = "LBA1-file-key".encodeToByteArray()
        const val WRAPPED_KEY_SIZE = Crypto.NONCE_SIZE + MASTER_KEY_SIZE + Crypto.TAG_SIZE
        val HEADER_SIZE = MAGIC.size + 1 + WRAPPED_KEY_SIZE + NONCE_PREFIX_SIZE
    }
}
