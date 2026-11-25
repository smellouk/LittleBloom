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
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : BabyRepository {
    private val q get() = db.babyQueries

    override fun observeBaby(): Flow<Baby?> =
        q
            .selectCurrent()
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override suspend fun save(baby: Baby): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = baby.id.value,
                name = baby.name,
                birth_date = baby.birthDate.toString(),
                birth_weight_g = baby.birthWeightGrams?.toLong(),
                birth_length_mm = baby.birthLengthMm?.toLong(),
                now = clock.now().toMillis(),
            )
        }
}

internal class SqlFeedingRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : FeedingRepository {
    private val q get() = db.feedingQueries

    override fun observeRunning(): Flow<Feeding?> =
        q
            .selectRunning()
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override fun observeLatest(): Flow<Feeding?> =
        q
            .selectLatest()
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override fun observeBetween(from: Instant, to: Instant): Flow<List<Feeding>> =
        q
            .selectBetween(from.toMillis(), to.toMillis())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeAll(): Flow<List<Feeding>> =
        q
            .selectAll()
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

    override fun observeBetween(from: Instant, to: Instant): Flow<List<Diaper>> =
        q
            .selectBetween(from.toMillis(), to.toMillis())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeAll(): Flow<List<Diaper>> =
        q
            .selectAll()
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

    override fun observeRunning(): Flow<Sleep?> =
        q
            .selectRunning()
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() }

    override fun observeBetween(from: Instant, to: Instant): Flow<List<Sleep>> =
        q
            .selectOverlapping(from = from.toMillis(), to = to.toMillis())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeAll(): Flow<List<Sleep>> =
        q
            .selectAll()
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
                now = clock.now().toMillis(),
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

    override fun observeAll(): Flow<List<Measurement>> =
        q
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeLatestWeight(): Flow<Measurement?> =
        q
            .selectLatestWeight()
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
            )
        }

    override suspend fun delete(id: RecordId): Unit =
        withContext(dispatchers.io) { q.softDelete(clock.now().toMillis(), id.value) }
}
