package io.github.smellouk.littlebloom.core.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.db.toMillis
import io.github.smellouk.littlebloom.core.data.db.toModel
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.repository.ObservationRepository
import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import io.github.smellouk.littlebloom.core.data.db.Observation as ObservationRow

internal class SqlObservationRepository(
    private val db: LittleBloomDatabase,
    private val files: AttachmentFiles,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : ObservationRepository {
    private val q get() = db.observationQueries

    private val liveAttachments: Flow<Map<String, List<Attachment>>>
        get() =
            db.attachmentQueries
                .selectAllLive()
                .asFlow()
                .mapToList(dispatchers.io)
                .map { rows -> rows.groupBy({ it.observation_id }, { it.toModel() }) }

    override fun observeAll(babyId: RecordId): Flow<List<Observation>> =
        withAttachments(
            q.selectAll(babyId.value).asFlow().mapToList(dispatchers.io),
        )

    override fun observeRecent(
        babyId: RecordId,
        limit: Int,
    ): Flow<List<Observation>> =
        withAttachments(
            q.selectRecent(babyId.value, limit.coerceAtLeast(0).toLong()).asFlow().mapToList(dispatchers.io),
        )

    private fun withAttachments(observations: Flow<List<ObservationRow>>): Flow<List<Observation>> =
        combine(observations, liveAttachments) { rows, attachments ->
            rows.map { it.toModel(attachments[it.id].orEmpty()) }
        }

    override suspend fun get(id: RecordId): Observation? =
        withContext(dispatchers.io) {
            db.transactionWithResult {
                val row = q.selectById(id.value).executeAsOneOrNull() ?: return@transactionWithResult null
                val attachments =
                    db.attachmentQueries
                        .selectLiveForObservation(id.value)
                        .executeAsList()
                        .map { it.toModel() }
                row.toModel(attachments)
            }
        }

    override suspend fun upsert(observation: Observation): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = observation.id.value,
                at = observation.at.toMillis(),
                category = observation.category.name,
                description = observation.description,
                note = observation.note,
                now = clock.now().toMillis(),
                baby_id = observation.babyId.value,
            )
        }

    override suspend fun delete(id: RecordId): Unit =
        withContext(dispatchers.io) {
            val now = clock.now().toMillis()
            val attachments =
                db.transactionWithResult {
                    val rows = db.attachmentQueries.selectLiveForObservation(id.value).executeAsList()
                    q.softDelete(now, id.value)
                    db.attachmentQueries.softDeleteForObservation(now, id.value)
                    rows
                }
            // Media is the most sensitive data: remove ciphertext and any decrypted copy now.
            attachments.forEach {
                files.deleteEncrypted(it.file_name)
                files.deleteDecryptedFor(it.id)
            }
        }

    override suspend fun deleteWithUndo(id: RecordId): Unit =
        withContext(dispatchers.io) {
            val now = clock.now().toMillis()
            val attachments =
                db.transactionWithResult {
                    val rows = db.attachmentQueries.selectLiveForObservation(id.value).executeAsList()
                    // One timestamp for both, so undo knows which attachments went with this delete.
                    q.softDelete(now, id.value)
                    db.attachmentQueries.softDeleteForObservation(now, id.value)
                    rows
                }
            // The encrypted files stay for undo; plaintext copies never outlive viewing.
            attachments.forEach { files.deleteDecryptedFor(it.id) }
        }

    override suspend fun undoDelete(id: RecordId): Unit =
        withContext(dispatchers.io) {
            val now = clock.now().toMillis()
            db.transaction {
                val deletedAt = q.selectDeletedAt(id.value).executeAsOneOrNull() ?: return@transaction
                db.attachmentQueries
                    .selectDeletedWithObservation(id.value, deletedAt)
                    .executeAsList()
                    // Never bring back a row whose file is already gone.
                    .filter { files.exists(it.file_name) }
                    .forEach { db.attachmentQueries.undoSoftDelete(now, it.id) }
                q.undoSoftDelete(now, id.value)
            }
        }

    override suspend fun finishDelete(id: RecordId): Unit =
        withContext(dispatchers.io) {
            val attachments =
                db.transactionWithResult {
                    if (q.selectDeletedAt(id.value).executeAsOneOrNull() ==
                        null
                    ) {
                        return@transactionWithResult emptyList()
                    }
                    db.attachmentQueries.selectDeletedForObservation(id.value).executeAsList()
                }
            attachments.forEach {
                files.deleteEncrypted(it.file_name)
                files.deleteDecryptedFor(it.id)
            }
        }
}
