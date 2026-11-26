package io.github.smellouk.littlebloom.core.platform.reminder

import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.model.AlarmSlot
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.RecordId
import java.util.concurrent.CountDownLatch
import kotlin.time.Duration

class FakeReminderActions(
    var alarmIsCurrent: Boolean = true,
    private val names: Map<RecordId, String> = emptyMap(),
) : ReminderActions {
    val calls = mutableListOf<String>()
    val firedSlots = mutableListOf<AlarmSlot>()
    val firedBabies = mutableListOf<RecordId>()
    val snoozes = mutableListOf<Duration>()
    val snoozedBabies = mutableListOf<RecordId>()
    val startedSides = mutableListOf<BreastSide?>()
    val startedBabies = mutableListOf<RecordId>()
    val reconciled = CountDownLatch(1)

    override suspend fun reconcile() {
        calls += "reconcile"
        reconciled.countDown()
    }

    override suspend fun onAlarmFired(
        babyId: RecordId,
        slot: AlarmSlot,
    ): Boolean {
        calls += "onAlarmFired"
        firedSlots += slot
        firedBabies += babyId
        return alarmIsCurrent
    }

    override suspend fun snooze(
        babyId: RecordId,
        duration: Duration,
    ) {
        calls += "snooze"
        snoozes += duration
        snoozedBabies += babyId
    }

    override suspend fun startFeedingFromReminder(
        babyId: RecordId,
        side: BreastSide?,
    ) {
        calls += "startFeedingFromReminder"
        startedSides += side
        startedBabies += babyId
    }

    override suspend fun babyName(babyId: RecordId): String? = names[babyId]
}
