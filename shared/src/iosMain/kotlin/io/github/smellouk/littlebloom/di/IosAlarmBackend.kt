package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.platform.AlarmScheduler
import io.github.smellouk.littlebloom.core.domain.platform.UpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlin.time.Instant

/**
 * The alarm ports as Swift implements them (AlarmKit + notifications, iosApp/Reminders). Baby ids
 * cross as plain strings: Kotlin value classes like [RecordId] reach Swift only as untyped
 * objects. Same contract as [AlarmScheduler] and [UpcomingAlarmScheduler]: an alarm is the baby id
 * plus the slot, and nothing of another baby is ever touched.
 */
interface IosAlarmBackend {
    suspend fun schedule(
        babyId: String,
        babyName: String,
        slot: AlarmSlot,
        at: Instant,
    )

    suspend fun cancel(
        babyId: String,
        slot: AlarmSlot,
    )

    suspend fun scheduleUpcoming(
        babyId: String,
        babyName: String,
        at: List<Instant>,
    )

    suspend fun cancelUpcoming(babyId: String)
}

/** Binds [IosAlarmBackend] to the domain ports. */
internal class IosAlarmSchedulers(
    private val backend: IosAlarmBackend,
) : AlarmScheduler,
    UpcomingAlarmScheduler {
    override suspend fun schedule(
        babyId: RecordId,
        babyName: String,
        slot: AlarmSlot,
        at: Instant,
    ) = backend.schedule(babyId.value, babyName, slot, at)

    override suspend fun cancel(
        babyId: RecordId,
        slot: AlarmSlot,
    ) = backend.cancel(babyId.value, slot)

    override suspend fun scheduleUpcoming(
        babyId: RecordId,
        babyName: String,
        at: List<Instant>,
    ) = backend.scheduleUpcoming(babyId.value, babyName, at)

    override suspend fun cancelUpcoming(babyId: RecordId) = backend.cancelUpcoming(babyId.value)
}
