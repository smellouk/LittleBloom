package io.github.smellouk.littlebloom.feature.babies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.baby.BabyChangeResult
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.time.today
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.home.age
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** A one-shot note under the list. */
sealed interface BabiesMessage {
    /** Archiving or deleting the last shown baby was refused. */
    data object LastActive : BabiesMessage

    data class Archived(
        val name: String,
    ) : BabiesMessage

    data class Deleted(
        val name: String,
    ) : BabiesMessage
}

data class BabiesUiState(
    val loading: Boolean = true,
    /** Shown babies in display order. */
    val shown: List<BabyItemUi> = emptyList(),
    val archived: List<BabyItemUi> = emptyList(),
    /** The baby the main screens show now. */
    val activeId: String? = null,
    /** The delete confirmation is open for this baby. */
    val deleteTarget: BabyItemUi? = null,
    /** What the parent typed to confirm; must match the name. */
    val deleteConfirmation: String = "",
    val deleting: Boolean = false,
    val message: BabiesMessage? = null,
) {
    val deleteEnabled: Boolean
        get() =
            !deleting &&
                deleteTarget != null &&
                deleteConfirmation.trim().equals(deleteTarget.name.trim(), ignoreCase = true)
}

sealed interface BabiesAction {
    data class MoveUp(val id: String) : BabiesAction

    data class MoveDown(val id: String) : BabiesAction

    data class Archive(val id: String) : BabiesAction

    data class Unarchive(val id: String) : BabiesAction

    data class RequestDelete(val id: String) : BabiesAction

    data class DeleteConfirmationChanged(val text: String) : BabiesAction

    data object ConfirmDelete : BabiesAction

    data object CancelDelete : BabiesAction

    data object DismissMessage : BabiesAction

    // Navigation, handled by the route.
    data class Edit(val id: String) : BabiesAction

    data object Add : BabiesAction

    data object Back : BabiesAction

    data object OpenEmergency : BabiesAction
}

/** Settings → Babies (PRD FR-25, SCREENS.md §10a): add, edit, reorder, archive, delete. */
class BabiesViewModel(
    babies: BabyRepository,
    activeBaby: ActiveBabyProvider,
    private val manager: BabyManager,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val local = MutableStateFlow(BabiesUiState())

    val state: StateFlow<BabiesUiState> =
        combine(babies.observeBabies(), activeBaby.observeActiveBabyId(), local) { all, activeId, l ->
            val today = clock.today(timeZoneProvider.current())
            val items = all.map { it.toItem(age = it.age(today)) to it.isArchived }
            l.copy(
                loading = false,
                shown = items.filterNot { it.second }.map { it.first },
                archived = items.filter { it.second }.map { it.first },
                activeId = activeId?.value,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BabiesUiState())

    fun onAction(action: BabiesAction) {
        when (action) {
            is BabiesAction.MoveUp -> viewModelScope.launch { manager.move(RecordId(action.id), -1) }
            is BabiesAction.MoveDown -> viewModelScope.launch { manager.move(RecordId(action.id), 1) }
            is BabiesAction.Archive -> archive(action.id)
            is BabiesAction.Unarchive -> viewModelScope.launch { manager.unarchive(RecordId(action.id)) }
            is BabiesAction.RequestDelete -> {
                val target = (state.value.shown + state.value.archived).firstOrNull { it.id == action.id } ?: return
                if (state.value.shown.size <= 1 && state.value.shown.any { it.id == action.id }) {
                    local.update { it.copy(message = BabiesMessage.LastActive) }
                    return
                }
                local.update { it.copy(deleteTarget = target, deleteConfirmation = "", message = null) }
            }
            is BabiesAction.DeleteConfirmationChanged -> local.update { it.copy(deleteConfirmation = action.text) }
            BabiesAction.ConfirmDelete -> delete()
            BabiesAction.CancelDelete -> local.update { it.copy(deleteTarget = null, deleteConfirmation = "") }
            BabiesAction.DismissMessage -> local.update { it.copy(message = null) }
            is BabiesAction.Edit, BabiesAction.Add, BabiesAction.Back, BabiesAction.OpenEmergency -> Unit
        }
    }

    private fun archive(id: String) {
        val name =
            state.value.shown
                .firstOrNull { it.id == id }
                ?.name ?: return
        viewModelScope.launch {
            val message =
                when (manager.archive(RecordId(id))) {
                    BabyChangeResult.DONE -> BabiesMessage.Archived(name)
                    BabyChangeResult.LAST_ACTIVE_BABY -> BabiesMessage.LastActive
                    BabyChangeResult.NOT_FOUND -> null
                }
            local.update { it.copy(message = message) }
        }
    }

    private fun delete() {
        val current = state.value
        val target = current.deleteTarget ?: return
        if (!current.deleteEnabled) return
        local.update { it.copy(deleting = true) }
        viewModelScope.launch {
            val result = manager.delete(RecordId(target.id))
            local.update {
                it.copy(
                    deleting = false,
                    deleteTarget = null,
                    deleteConfirmation = "",
                    message =
                        when (result) {
                            BabyChangeResult.DONE -> BabiesMessage.Deleted(target.name)
                            BabyChangeResult.LAST_ACTIVE_BABY -> BabiesMessage.LastActive
                            BabyChangeResult.NOT_FOUND -> null
                        },
                )
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
