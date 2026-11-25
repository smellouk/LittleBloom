package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.domain.platform.UpcomingAlarmScheduler
import kotlin.time.Instant

/** [scheduled] holds what the OS would currently have; [calls] counts every call. */
class FakeUpcomingAlarmScheduler : UpcomingAlarmScheduler {
    var scheduled: List<Instant> = emptyList()
        private set
    var calls: Int = 0
        private set
    var cancelCount: Int = 0
        private set

    override suspend fun scheduleUpcoming(at: List<Instant>) {
        calls++
        scheduled = at
    }

    override suspend fun cancelUpcoming() {
        calls++
        cancelCount++
        scheduled = emptyList()
    }
}
