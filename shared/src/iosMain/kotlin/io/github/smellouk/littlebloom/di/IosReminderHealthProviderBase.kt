package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.platform.ReminderHealthProvider
import io.github.smellouk.littlebloom.core.model.ReminderIssue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Swift can't build a Kotlin [Flow], so the Swift `IosReminderHealthProvider` subclasses this and
 * only implements [refresh] (query the OS, then call [publish]) and [openSettingsFor].
 */
abstract class IosReminderHealthProviderBase : ReminderHealthProvider {
    private val issues = MutableStateFlow<List<ReminderIssue>>(emptyList())

    override fun observeIssues(): Flow<List<ReminderIssue>> = issues.asStateFlow()

    /** Publishes the current issues; ordered most important first, as the port promises. */
    fun publish(current: List<ReminderIssue>) {
        issues.value = current.distinct().sortedBy { it.ordinal }
    }
}
