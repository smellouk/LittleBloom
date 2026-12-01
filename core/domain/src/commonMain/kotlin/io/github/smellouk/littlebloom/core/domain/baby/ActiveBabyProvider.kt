package io.github.smellouk.littlebloom.core.domain.baby

import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Which baby the main screens show (PRD FR-25). The active baby is `AppSettings.activeBabyId` if
 * that baby exists and isn't archived, otherwise the first non-archived baby in display order, so
 * there is always an active baby as long as one exists.
 *
 * View models scope their data with [flatMapActive]; writes take the baby id explicitly.
 */
public class ActiveBabyProvider(
    private val babies: BabyRepository,
    private val settings: SettingsRepository,
) {
    /** Non-archived babies in display order. */
    public fun observeBabies(): Flow<List<Baby>> =
        babies.observeBabies().map { list -> list.filter { !it.isArchived } }.distinctUntilChanged()

    public fun observeActiveBaby(): Flow<Baby?> =
        combine(
            observeBabies(),
            settings.observeSettings().map { it.activeBabyId }.distinctUntilChanged(),
        ) { list, id -> list.firstOrNull { it.id == id } ?: list.firstOrNull() }
            .distinctUntilChanged()

    public fun observeActiveBabyId(): Flow<RecordId?> = observeActiveBaby().map { it?.id }.distinctUntilChanged()

    /** The active baby right now, or null before the first baby was created. */
    public suspend fun activeBaby(): Baby? = observeActiveBaby().first()

    public suspend fun activeBabyId(): RecordId? = activeBaby()?.id

    internal suspend fun forget(id: RecordId) {
        settings.update {
            it.copy(
                activeBabyId = it.activeBabyId?.takeUnless { active -> active == id },
                babyThemes =
                    it.babyThemes - id,
            )
        }
    }

    /** Makes [id] the active baby. One tap in the switcher. */
    public suspend fun select(id: RecordId) {
        settings.update { if (it.activeBabyId == id) it else it.copy(activeBabyId = id) }
    }

    /**
     * Switches [block] to the active baby's data whenever the active baby changes; emits [empty]
     * while there is no baby.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    public fun <T> flatMapActive(
        empty: T,
        block: (RecordId) -> Flow<T>,
    ): Flow<T> = observeActiveBabyId().flatMapLatest { id -> if (id == null) flowOf(empty) else block(id) }
}
