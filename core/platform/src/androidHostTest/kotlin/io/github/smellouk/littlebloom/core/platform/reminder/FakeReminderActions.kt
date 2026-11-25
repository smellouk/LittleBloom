package io.github.smellouk.littlebloom.core.platform.reminder

import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import java.util.concurrent.CountDownLatch
import kotlin.time.Duration

class FakeReminderActions(
    var alarmIsCurrent: Boolean = true,
) : ReminderActions {
    val calls = mutableListOf<String>()
    val firedSlots = mutableListOf<AlarmSlot>()
    val snoozes = mutableListOf<Duration>()
    val startedSides = mutableListOf<BreastSide?>()
    val reconciled = CountDownLatch(1)

    override suspend fun reconcile() {
        calls += "reconcile"
        reconciled.countDown()
    }

    override suspend fun onAlarmFired(slot: AlarmSlot): Boolean {
        calls += "onAlarmFired"
        firedSlots += slot
        return alarmIsCurrent
    }

    override suspend fun snooze(duration: Duration) {
        calls += "snooze"
        snoozes += duration
    }

    override suspend fun startFeedingFromReminder(side: BreastSide?) {
        calls += "startFeedingFromReminder"
        startedSides += side
    }
}
