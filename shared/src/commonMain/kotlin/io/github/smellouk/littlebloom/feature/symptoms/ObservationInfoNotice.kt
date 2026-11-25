package io.github.smellouk.littlebloom.feature.symptoms

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the "your own notes, not an assessment" info line was dismissed. Shared by the list and
 * the form so "Got it" hides it on both. Kept for the app session only: there is no persisted
 * per-feature setting for it, and showing it again after a restart is harmless.
 */
class ObservationInfoNotice {
    private val _dismissed = MutableStateFlow(false)
    val dismissed: StateFlow<Boolean> = _dismissed.asStateFlow()

    fun dismiss() {
        _dismissed.value = true
    }
}
