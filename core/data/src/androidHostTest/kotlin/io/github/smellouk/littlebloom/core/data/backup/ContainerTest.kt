package io.github.smellouk.littlebloom.core.data.backup

import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import kotlinx.io.Buffer
import kotlinx.io.buffered
import kotlinx.io.readByteArray
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ContainerTest {
    private fun entry(content: ByteArray): Buffer =
        Buffer().apply {
            Container.writeEntry(this, "attachments/a.bin", content)
            Container.writeEnd(this)
        }

    @Test
    fun entrySource_withinDeclaredSize_readsContent() {
        val content = ByteArray(200_000) { it.toByte() }
        val src = entry(content)
        assertEquals("attachments/a.bin", Container.readEntryName(src))
        val read = Container.EntrySource(src, maxBytes = content.size.toLong()).buffered().readByteArray()
        assertContentEquals(content, read)
        assertEquals(null, Container.readEntryName(src))
    }

    @Test
    fun entrySource_largerThanDeclaredSize_failsBeforeReadingIt() {
        val src = entry(ByteArray(200_000))
        Container.readEntryName(src)
        val failure =
            assertFailsWith<BackupFailure> {
                Container.EntrySource(src, maxBytes = 10).buffered().readByteArray()
            }
        assertEquals(BackupError.CORRUPT_FILE, failure.error)
    }
}
