package io.github.smellouk.littlebloom.feature.settings

import io.github.smellouk.littlebloom.feature.reminders.ReminderLine
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatusProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Short reminder state next to "Feeding reminders" in Settings. */
enum class ReminderSummary { NOT_SET_UP, OFF, ON, PAUSED }

/** Where Settings reads the reminder state from; a seam so the view model stays testable. */
fun interface ReminderSummarySource {
    fun observe(): Flow<ReminderSummary?>

    companion object {
        /** No status line (e.g. in partial graphs). */
        val None: ReminderSummarySource = ReminderSummarySource { flowOf(null) }
    }
}

/** Reads the same status the reminder card shows (Home, Feeding), reduced to on/off/paused. */
class ReminderStatusSummarySource(
    private val provider: ReminderStatusProvider,
) : ReminderSummarySource {
    override fun observe(): Flow<ReminderSummary?> =
        provider
            .observe(flowOf(Unit))
            .map { it.line.toSummary() }
            .distinctUntilChanged()
}

internal fun ReminderLine.toSummary(): ReminderSummary =
    when (this) {
        ReminderLine.NotSetUp -> ReminderSummary.NOT_SET_UP
        ReminderLine.Off -> ReminderSummary.OFF
        is ReminderLine.Paused -> ReminderSummary.PAUSED
        is ReminderLine.Scheduled, is ReminderLine.NoneScheduled -> ReminderSummary.ON
    }
