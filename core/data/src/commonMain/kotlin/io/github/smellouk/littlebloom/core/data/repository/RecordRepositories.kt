package io.github.smellouk.littlebloom.core.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.db.toMillis
import io.github.smellouk.littlebloom.core.data.db.toModel
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.DiaperRepository
import io.github.smellouk.littlebloom.core.domain.repository.FeedingRepository
import io.github.smellouk.littlebloom.core.domain.repository.MeasurementRepository
import io.github.smellouk.littlebloom.core.domain.repository.SleepRepository
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlBabyRepository(
    private val db: LittleBloomDatabase,
    private val files: AttachmentFiles,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : BabyRepository {
    private val q get() = db.babyQueries

    override fun observeBabies(): Flow<List<Baby>> =
        q
            .selectAllLive()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: RecordId): Baby? =
        withContext(dispatchers.io) { q.selectById(id.value).executeAsOneOrNull()?.toModel() }

    override suspend fun save(baby: Baby): Unit =
        withContext(dispatchers.io) {
            db.transaction {
                val first = q.countLive().executeAsOne() == 0L
                q.upsert(
                    id = baby.id.value,
                    name = baby.name,
                    birth_date = baby.birthDate.toString(),
                    birth_weight_g = baby.birthWeightGrams?.toLong(),
                    birth_length_mm = baby.birthLengthMm?.toLong(),
                    color = baby.color.name,
                    archived_at = baby.archivedAt?.toMillis(),
                    position = baby.position.toLong(),
                    now = clock.now().toMillis(),
                )
                // Records migrated from a database that had no baby (see 1.sqm) belong to the first one.
                if (first) db.adoptOrphans(baby.id)
            }
        }

    override suspend fun reorder(orderedIds: List<RecordId>): Unit =
        withContext(dispatchers.io) {
            val now = clock.now().toMillis()
            db.transaction {
                orderedIds.forEachIndexed { index, id -> q.setPosition(index.toLong(), now, id.value) }
            }
        }

    override suspend fun deleteWithRecords(id: RecordId): Unit =
        withContext(dispatchers.io) {
            val attachments =
                db.transactionWithResult {
                    val rows = db.attachmentQueries.selectFileNamesForBaby(id.value).executeAsList()
                    db.attachmentQueries.deleteForBaby(id.value)
                    db.observationQueries.deleteForBaby(id.value)
                    db.feedingQueries.deleteForBaby(id.value)
                    db.diaperQueries.deleteForBaby(id.value)
                    db.sleepQueries.deleteForBaby(id.value)
                    db.measurementQueries.deleteForBaby(id.value)
                    db.reminderQueries.deleteForBaby(id.value)
                    q.deleteById(id.value)
                    rows
                }
            // Media is the most sensitive data: remove ciphertext and any decrypted copy now.
            attachments.forEach {
                files.deleteEncrypted(it.file_name)
                files.deleteDecryptedFor(it.id)
            }
        }
}

private fun LittleBloomDatabase.adoptOrphans(babyId: RecordId) {
    feedingQueries.adoptOrphans(babyId.value)
    diaperQueries.adoptOrphans(babyId.value)
    sleepQueries.adoptOrphans(babyId.value)
    measurementQueries.adoptOrphans(babyId.value)
    observationQueries.adoptOrphans(babyId.value)
}

internal class SqlFeedingRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : FeedingRepository {
    private val q get() = db.feedingQueries

    override fun observeRunning(babyId: RecordId): Flow<Feeding?> =
        q
            .selectRunning(babyId.value)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override fun observeRunningAllBabies(): Flow<List<Feeding>> =
        q
            .selectRunningAllBabies()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeLatest(babyId: RecordId): Flow<Feeding?> =
        q
            .selectLatest(babyId.value)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override fun observeBetween(
        babyId: RecordId,
        from: Instant,
        to: Instant,
    ): Flow<List<Feeding>> =
        q
            .selectBetween(babyId.value, from.toMillis(), to.toMillis())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeAll(babyId: RecordId): Flow<List<Feeding>> =
        q
            .selectAll(babyId.value)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: RecordId): Feeding? =
        withContext(dispatchers.io) { q.selectById(id.value).executeAsOneOrNull()?.toModel() }

    override suspend fun upsert(feeding: Feeding): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = feeding.id.value,
                started_at = feeding.startedAt.toMillis(),
                ended_at = feeding.endedAt?.toMillis(),
                left_sec = feeding.leftDuration.inWholeSeconds,
                right_sec = feeding.rightDuration.inWholeSeconds,
                active_side = feeding.activeSide?.name,
                side_started_at = feeding.activeSideStartedAt?.toMillis(),
                note = feeding.note,
                now = clock.now().toMillis(),
                baby_id = feeding.babyId.value,
                bottle_amount = feeding.bottle?.amount,
                bottle_unit = feeding.bottle?.unit?.name,
                milk_type = feeding.bottle?.milk?.name,
            )
        }

    override suspend fun delete(id: RecordId): Unit =
        withContext(dispatchers.io) { q.softDelete(clock.now().toMillis(), id.value) }
}

internal class SqlDiaperRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : DiaperRepository {
    private val q get() = db.diaperQueries

    override fun observeBetween(
        babyId: RecordId,
        from: Instant,
        to: Instant,
    ): Flow<List<Diaper>> =
        q
            .selectBetween(babyId.value, from.toMillis(), to.toMillis())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeAll(babyId: RecordId): Flow<List<Diaper>> =
        q
            .selectAll(babyId.value)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: RecordId): Diaper? =
        withContext(dispatchers.io) { q.selectById(id.value).executeAsOneOrNull()?.toModel() }

    override suspend fun upsert(diaper: Diaper): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = diaper.id.value,
                at = diaper.at.toMillis(),
                kind = diaper.kind.name,
                note = diaper.note,
                now = clock.now().toMillis(),
                baby_id = diaper.babyId.value,
            )
        }

    override suspend fun delete(id: RecordId): Unit =
        withContext(dispatchers.io) { q.softDelete(clock.now().toMillis(), id.value) }
}

internal class SqlSleepRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : SleepRepository {
    private val q get() = db.sleepQueries

    override fun observeRunning(babyId: RecordId): Flow<Sleep?> =
        q
            .selectRunning(babyId.value)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override fun observeRunningAllBabies(): Flow<List<Sleep>> =
        q
            .selectRunningAllBabies()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeBetween(
        babyId: RecordId,
        from: Instant,
        to: Instant,
    ): Flow<List<Sleep>> =
        q
            .selectOverlapping(baby_id = babyId.value, from = from.toMillis(), to = to.toMillis())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeAll(babyId: RecordId): Flow<List<Sleep>> =
        q
            .selectAll(babyId.value)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: RecordId): Sleep? =
        withContext(dispatchers.io) { q.selectById(id.value).executeAsOneOrNull()?.toModel() }

    override suspend fun upsert(sleep: Sleep): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = sleep.id.value,
                started_at = sleep.startedAt.toMillis(),
                ended_at = sleep.endedAt?.toMillis(),
                note = sleep.note,
                pause_changes = sleep.pauseChanges.joinToString(",") { it.toEpochMilliseconds().toString() },
                now = clock.now().toMillis(),
                baby_id = sleep.babyId.value,
            )
        }

    override suspend fun delete(id: RecordId): Unit =
        withContext(dispatchers.io) { q.softDelete(clock.now().toMillis(), id.value) }
}

internal class SqlMeasurementRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : MeasurementRepository {
    private val q get() = db.measurementQueries

    override fun observeAll(babyId: RecordId): Flow<List<Measurement>> =
        q
            .selectAll(babyId.value)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeLatestWeight(babyId: RecordId): Flow<Measurement?> =
        q
            .selectLatestWeight(babyId.value)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override suspend fun get(id: RecordId): Measurement? =
        withContext(dispatchers.io) { q.selectById(id.value).executeAsOneOrNull()?.toModel() }

    override suspend fun upsert(measurement: Measurement): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = measurement.id.value,
                at = measurement.at.toMillis(),
                weight_g = measurement.weightGrams?.toLong(),
                length_mm = measurement.lengthMm?.toLong(),
                head_circ_mm = measurement.headCircumferenceMm?.toLong(),
                note = measurement.note,
                now = clock.now().toMillis(),
                baby_id = measurement.babyId.value,
            )
        }

    override suspend fun delete(id: RecordId): Unit =
        withContext(dispatchers.io) { q.softDelete(clock.now().toMillis(), id.value) }
}
