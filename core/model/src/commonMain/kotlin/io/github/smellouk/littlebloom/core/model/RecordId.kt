package io.github.smellouk.littlebloom.core.model

import kotlin.jvm.JvmInline
import kotlin.uuid.Uuid

/** UUID-based identifier shared by every persisted record (keeps future sync possible). */
@JvmInline
public value class RecordId(public val value: String) {
    override fun toString(): String = value

    public companion object {
        public fun random(): RecordId = RecordId(Uuid.random().toString())
    }
}
