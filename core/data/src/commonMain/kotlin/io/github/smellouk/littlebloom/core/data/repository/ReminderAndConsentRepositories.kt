package io.github.smellouk.littlebloom.core.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.db.encodeFixedTimes
import io.github.smellouk.littlebloom.core.data.db.toMillis
import io.github.smellouk.littlebloom.core.data.db.toModel
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.repository.LegalConsentRepository
import io.github.smellouk.littlebloom.core.domain.repository.ReminderRepository
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

internal class SqlReminderRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : ReminderRepository {
    private val q get() = db.reminderQueries

    override fun observePlan(babyId: RecordId): Flow<ReminderPlan> =
        q
            .selectPlan(babyId.value)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() ?: ReminderPlan.Initial }

    override suspend fun savePlan(
        babyId: RecordId,
        plan: ReminderPlan,
    ): Unit = withContext(dispatchers.io) { db.upsertPlan(babyId, plan, clock.now().toMillis()) }

    override fun observeState(babyId: RecordId): Flow<ReminderState> =
        q
            .selectState(babyId.value)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toModel() ?: ReminderState() }

    override suspend fun saveState(
        babyId: RecordId,
        state: ReminderState,
    ): Unit =
        withContext(dispatchers.io) {
            q.upsertState(
                baby_id = babyId.value,
                last_fired_anchor = state.lastFiredAt?.toMillis(),
                snooze_until = state.snoozeUntil?.toMillis(),
                last_fixed_fired_at = state.lastFixedFiredAt?.toMillis(),
                now = clock.now().toMillis(),
            )
        }
}

internal fun LittleBloomDatabase.upsertPlan(
    babyId: RecordId,
    plan: ReminderPlan,
    now: Long,
) {
    reminderQueries.upsertPlan(
        baby_id = babyId.value,
        enabled = if (plan.enabled) 1L else 0L,
        interval_min = plan.interval?.inWholeMinutes,
        interval_anchor = plan.intervalAnchor.name,
        fixed_times = encodeFixedTimes(plan.fixedTimes),
        quiet_start = plan.quietHours?.start?.toString(),
        quiet_end = plan.quietHours?.end?.toString(),
        paused_until = plan.pausedUntil?.toMillis(),
        now = now,
    )
}

internal class SqlLegalConsentRepository(
    private val db: LittleBloomDatabase,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : LegalConsentRepository {
    private val q get() = db.legalConsentQueries

    override fun observeConsents(): Flow<List<LegalConsent>> =
        q
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun accept(consent: LegalConsent): Unit =
        withContext(dispatchers.io) {
            q.upsert(
                id = RecordId.random().value,
                document = consent.document.name,
                version = consent.version.toLong(),
                accepted_at = consent.acceptedAt.toMillis(),
                now = clock.now().toMillis(),
            )
        }
}
