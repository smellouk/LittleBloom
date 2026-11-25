package io.github.smellouk.littlebloom.core.data.crypto

import dev.whyoleg.cryptography.BinarySize.Companion.bytes
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import dev.whyoleg.cryptography.operations.HashFunction
import dev.whyoleg.cryptography.random.CryptographyRandom

/** Thrown when authenticated decryption fails (tampered, truncated or wrong key). */
internal class IntegrityException(cause: Throwable? = null) : Exception("Integrity check failed", cause)

internal object Crypto {
    const val NONCE_SIZE = 12
    const val TAG_SIZE = 16

    private val provider: CryptographyProvider by lazy { CryptographyProvider.Default }
    private val gcm: AES.GCM by lazy { provider.get(AES.GCM) }

    fun randomBytes(size: Int): ByteArray = CryptographyRandom.nextBytes(size)

    fun gcmKey(raw: ByteArray): AeadKey {
        require(raw.size == MASTER_KEY_SIZE) { "AES-256 key must be 32 bytes" }
        return AeadKey(gcm.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, raw))
    }

    fun sha256(): HashFunction = provider.get(SHA256).hasher().createHashFunction()

    fun sha256(data: ByteArray): ByteArray = provider.get(SHA256).hasher().hashBlocking(data)

    fun pbkdf2Sha256(password: ByteArray, salt: ByteArray, iterations: Int): ByteArray =
        provider
            .get(PBKDF2)
            .secretDerivation(SHA256, iterations, MASTER_KEY_SIZE.bytes, salt)
            .deriveSecretToByteArrayBlocking(password)
}

/** AES-256-GCM key with explicit nonces. Callers guarantee nonce uniqueness per key. */
@OptIn(DelicateCryptographyApi::class)
internal class AeadKey(key: AES.GCM.Key) {
    private val cipher = key.cipher()

    fun seal(nonce: ByteArray, plaintext: ByteArray, aad: ByteArray?): ByteArray =
        cipher.encryptWithIvBlocking(nonce, plaintext, aad)

    fun open(nonce: ByteArray, ciphertext: ByteArray, aad: ByteArray?): ByteArray =
        try {
            cipher.decryptWithIvBlocking(nonce, ciphertext, aad)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            throw IntegrityException(e)
        }

    /** Random-nonce seal for small values: returns `nonce || ciphertext || tag`. */
    fun sealRandom(plaintext: ByteArray, aad: ByteArray?): ByteArray {
        val nonce = Crypto.randomBytes(Crypto.NONCE_SIZE)
        return nonce + seal(nonce, plaintext, aad)
    }

    fun openRandom(sealed: ByteArray, aad: ByteArray?): ByteArray {
        if (sealed.size < Crypto.NONCE_SIZE + Crypto.TAG_SIZE) throw IntegrityException()
        return open(
            sealed.copyOfRange(0, Crypto.NONCE_SIZE),
            sealed.copyOfRange(Crypto.NONCE_SIZE, sealed.size),
            aad,
        )
    }
}

internal fun ByteArray.toHex(): String {
    val digits = "0123456789abcdef"
    val out = CharArray(size * 2)
    forEachIndexed { i, b ->
        val v = b.toInt() and 0xFF
        out[i * 2] = digits[v ushr 4]
        out[i * 2 + 1] = digits[v and 0x0F]
    }
    return out.concatToString()
}

/** UTF-8 encodes without creating an immutable String copy of the password. */
internal fun CharArray.encodeUtf8(): ByteArray {
    val out = ArrayList<Byte>(size)
    var i = 0
    while (i < size) {
        var cp = this[i].code
        if (this[i].isHighSurrogate() && i + 1 < size && this[i + 1].isLowSurrogate()) {
            cp = 0x10000 + ((cp - 0xD800) shl 10) + (this[i + 1].code - 0xDC00)
            i++
        }
        when {
            cp < 0x80 -> out.add(cp.toByte())
            cp < 0x800 -> {
                out.add((0xC0 or (cp shr 6)).toByte())
                out.add((0x80 or (cp and 0x3F)).toByte())
            }
            cp < 0x10000 -> {
                out.add((0xE0 or (cp shr 12)).toByte())
                out.add((0x80 or ((cp shr 6) and 0x3F)).toByte())
                out.add((0x80 or (cp and 0x3F)).toByte())
            }
            else -> {
                out.add((0xF0 or (cp shr 18)).toByte())
                out.add((0x80 or ((cp shr 12) and 0x3F)).toByte())
                out.add((0x80 or ((cp shr 6) and 0x3F)).toByte())
                out.add((0x80 or (cp and 0x3F)).toByte())
            }
        }
        i++
    }
    val bytes = out.toByteArray()
    out.clear()
    return bytes
}
