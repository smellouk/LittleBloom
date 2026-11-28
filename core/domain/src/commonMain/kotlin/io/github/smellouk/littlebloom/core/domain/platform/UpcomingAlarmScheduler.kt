package io.github.smellouk.littlebloom.core.domain.platform

import io.github.smellouk.littlebloom.core.model.RecordId
import kotlin.time.Instant

/**
 * Optional port for platforms whose alarms can't wake the app when they fire (iOS: AlarmKit and
 * local notifications), so the next fixed-time reminder would otherwise only be scheduled the next
 * time the app runs. The coordinator hands over the upcoming fixed-time occurrences in advance
 * (docs/REMINDERS.md §4 iOS). Android doesn't bind it: its alarm receiver reschedules on fire.
 *
 * Upcoming alarms are kept per baby. An upcoming alarm behaves like that baby's PLANNED alarm when
 * it fires; its delivery is reported as `ReminderActions.onAlarmFired(babyId, AlarmSlot.PLANNED)`.
 */
public interface UpcomingAlarmScheduler {
    /**
     * Replaces the whole set of upcoming alarms of [babyId] with [at] (sorted, distinct, never
     * containing the instant of that baby's PLANNED slot). An empty list behaves like
     * [cancelUpcoming]. Other babies' upcoming alarms are untouched. An empty [babyName] omits
     * the name from alert copy; replacing this set also refreshes changed names/privacy.
     */
    public suspend fun scheduleUpcoming(babyId: RecordId, babyName: String, at: List<Instant>)

    public suspend fun cancelUpcoming(babyId: RecordId)
}
