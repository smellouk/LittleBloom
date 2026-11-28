package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.domain.platform.UpcomingAlarmScheduler
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlin.time.Instant

/**
 * [scheduledByBaby] holds what the OS would currently have per baby; [scheduled] is that of
 * [FixtureBabyId]. [calls] counts every call.
 */
class FakeUpcomingAlarmScheduler : UpcomingAlarmScheduler {
    val names = mutableMapOf<RecordId, String>()
    private val _scheduled = mutableMapOf<RecordId, List<Instant>>()
    val scheduledByBaby: Map<RecordId, List<Instant>> get() = _scheduled.toMap()
    val scheduled: List<Instant> get() = _scheduled[FixtureBabyId].orEmpty()
    var calls: Int = 0
        private set
    var cancelCount: Int = 0
        private set

    override suspend fun scheduleUpcoming(
        babyId: RecordId,
        babyName: String,
        at: List<Instant>,
    ) {
        calls++
        names[babyId] = babyName
        _scheduled[babyId] = at
    }

    override suspend fun cancelUpcoming(babyId: RecordId) {
        calls++
        cancelCount++
        _scheduled.remove(babyId)
    }
}
