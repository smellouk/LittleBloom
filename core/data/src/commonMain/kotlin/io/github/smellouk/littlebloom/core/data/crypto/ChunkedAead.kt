package io.github.smellouk.littlebloom.core.data.crypto

import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlinx.io.RawSource
import kotlinx.io.Sink
import kotlinx.io.Source

/*
 * Streaming AES-256-GCM in fixed-size chunks (the "STREAM" construction):
 *
 *   ciphertext = chunk_0 || chunk_1 || ... || chunk_n      each chunk = GCM(plaintext) || tag
 *   nonce_i    = noncePrefix (8 bytes) || i (u32 big-endian)
 *   aad_i      = headerAad || i (u32 BE) || last (u8: 1 for the final chunk, else 0)
 *
 * Every plaintext chunk except the last is exactly [chunkSize] bytes; the last one may be empty.
 * Binding the index and the "last" flag into the AAD detects reordering, truncation at a chunk
 * boundary and appended data. Memory use is one chunk regardless of the stream size.
 */

internal const val DEFAULT_CHUNK_SIZE: Int = 64 * 1024
internal const val NONCE_PREFIX_SIZE: Int = 8

internal class ChunkedAead(
    private val key: AeadKey,
    private val noncePrefix: ByteArray,
    private val headerAad: ByteArray,
    val chunkSize: Int = DEFAULT_CHUNK_SIZE,
) {
    init {
        require(noncePrefix.size == NONCE_PREFIX_SIZE)
        require(chunkSize > 0)
    }

    private fun nonce(index: Long): ByteArray {
        require(index in 0..0xFFFF_FFFFL) { "Stream too long" }
        val n = noncePrefix.copyOf(Crypto.NONCE_SIZE)
        n[8] = (index ushr 24).toByte()
        n[9] = (index ushr 16).toByte()
        n[10] = (index ushr 8).toByte()
        n[11] = index.toByte()
        return n
    }

    private fun aad(index: Long, last: Boolean): ByteArray {
        val a = headerAad.copyOf(headerAad.size + 5)
        val o = headerAad.size
        a[o] = (index ushr 24).toByte()
        a[o + 1] = (index ushr 16).toByte()
        a[o + 2] = (index ushr 8).toByte()
        a[o + 3] = index.toByte()
        a[o + 4] = if (last) 1 else 0
        return a
    }

    fun seal(index: Long, last: Boolean, plaintext: ByteArray): ByteArray =
        key.seal(nonce(index), plaintext, aad(index, last))

    fun open(index: Long, last: Boolean, ciphertext: ByteArray): ByteArray =
        key.open(nonce(index), ciphertext, aad(index, last))

    /** Encrypts everything written to the returned sink into [out]. Closing it writes the final chunk. */
    fun encryptingSink(out: Sink): RawSink = EncryptingSink(this, out)

    /** Decrypts [input]; reading past the authenticated end throws [IntegrityException]. */
    fun decryptingSource(input: Source): RawSource = DecryptingSource(this, input)
}

private class EncryptingSink(
    private val aead: ChunkedAead,
    private val out: Sink,
) : RawSink {
    private val pending = ByteArray(aead.chunkSize)
    private var pendingSize = 0
    private var index = 0L
    private var closed = false

    override fun write(source: Buffer, byteCount: Long) {
        check(!closed) { "closed" }
        var remaining = byteCount
        while (remaining > 0) {
            if (pendingSize == pending.size) {
                // More data follows, so the buffered chunk is not the last one.
                emit(last = false)
            }
            val toRead = minOf(remaining, (pending.size - pendingSize).toLong()).toInt()
            val read = source.readAtMostTo(pending, pendingSize, pendingSize + toRead)
            check(read > 0) { "source exhausted" }
            pendingSize += read
            remaining -= read
        }
    }

    private fun emit(last: Boolean) {
        out.write(aead.seal(index, last, pending.copyOf(pendingSize)))
        index++
        pendingSize = 0
    }

    override fun flush() {
        out.flush()
    }

    override fun close() {
        if (closed) return
        closed = true
        emit(last = true)
        pending.fill(0)
        out.close()
    }
}

private class DecryptingSource(
    private val aead: ChunkedAead,
    private val input: Source,
) : RawSource {
    private val cipherChunk = ByteArray(aead.chunkSize + Crypto.TAG_SIZE)
    private var plain = ByteArray(0)
    private var plainPos = 0
    private var index = 0L
    private var finished = false

    override fun readAtMostTo(sink: Buffer, byteCount: Long): Long {
        if (byteCount == 0L) return 0L
        while (plainPos == plain.size) {
            if (finished) return -1L
            readChunk()
        }
        val n = minOf(byteCount, (plain.size - plainPos).toLong()).toInt()
        sink.write(plain, plainPos, plainPos + n)
        plainPos += n
        return n.toLong()
    }

    private fun readChunk() {
        var filled = 0
        while (filled < cipherChunk.size) {
            val r = input.readAtMostTo(cipherChunk, filled, cipherChunk.size)
            if (r <= 0) break
            filled += r
        }
        // Missing final chunk (truncated) or a chunk shorter than its tag.
        if (filled < Crypto.TAG_SIZE) throw IntegrityException()
        val last = filled < cipherChunk.size || input.exhausted()
        plain = aead.open(index, last, cipherChunk.copyOf(filled))
        plainPos = 0
        index++
        finished = last
    }

    /** True once the authenticated final chunk was read and fully consumed. */
    val isComplete: Boolean get() = finished && plainPos == plain.size

    override fun close() {
        plain.fill(0)
        input.close()
    }
}

/** Whether the decrypting source reached the authenticated end of the stream. */
internal fun RawSource.isAuthenticatedEnd(): Boolean = (this as? DecryptingSource)?.isComplete == true
