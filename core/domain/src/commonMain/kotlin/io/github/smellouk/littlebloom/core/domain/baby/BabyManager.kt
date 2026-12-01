package io.github.smellouk.littlebloom.core.domain.baby

import io.github.smellouk.littlebloom.core.domain.repository.BabyRepository
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/** Why a baby action was refused. */
public enum class BabyChangeResult { DONE, NOT_FOUND, LAST_ACTIVE_BABY }

/**
 * Settings → Babies (PRD FR-25): add, edit, reorder, archive and delete. There is always at least
 * one non-archived baby once onboarding is done, so archiving or deleting the last one is refused.
 * Reminders follow on their own: the reminder coordinator observes the baby list.
 */
public class BabyManager(
    private val babies: BabyRepository,
    private val activeBaby: ActiveBabyProvider,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    /**
     * Saves a new or edited baby. Profile fields and the colour come from [baby]; an existing baby
     * keeps its position and archive state. A new baby goes to the end of the list. With
     * [makeActive] the saved baby becomes the active one (e.g. added from the switcher).
     */
    public suspend fun save(
        baby: Baby,
        makeActive: Boolean = false,
    ): Baby {
        val saved =
            mutex.withLock {
                val all = babies.observeBabies().first()
                val existing = all.firstOrNull { it.id == baby.id } ?: babies.get(baby.id)
                val toSave =
                    if (existing != null) {
                        baby.copy(archivedAt = existing.archivedAt, position = existing.position)
                    } else {
                        baby.copy(archivedAt = null, position = (all.maxOfOrNull { it.position } ?: -1) + 1)
                    }
                babies.save(toSave)
                toSave
            }
        if (makeActive) activeBaby.select(saved.id)
        return saved
    }

    /** A colour no other baby uses yet (in [BabyColor] order), or the least used one. */
    public suspend fun suggestedColor(excluding: RecordId? = null): BabyColor {
        val used =
            babies
                .observeBabies()
                .first()
                .filter { it.id != excluding }
                .map { it.color }
        return BabyColor.entries.minBy { color -> used.count { it == color } }
    }

    public suspend fun archive(id: RecordId): BabyChangeResult =
        mutex.withLock {
            val all = babies.observeBabies().first()
            val baby = all.firstOrNull { it.id == id } ?: return@withLock BabyChangeResult.NOT_FOUND
            if (baby.isArchived) return@withLock BabyChangeResult.DONE
            if (all.count { !it.isArchived } <= 1) return@withLock BabyChangeResult.LAST_ACTIVE_BABY
            babies.save(baby.copy(archivedAt = clock.now()))
            BabyChangeResult.DONE
        }

    public suspend fun unarchive(id: RecordId): BabyChangeResult =
        mutex.withLock {
            val baby = babies.get(id) ?: return@withLock BabyChangeResult.NOT_FOUND
            if (baby.isArchived) babies.save(baby.copy(archivedAt = null))
            BabyChangeResult.DONE
        }

    /**
     * Moves the baby [offset] places (negative = up) among the babies shown with it (archived ones
     * move among archived ones), so every step is visible in Settings → Babies.
     */
    public suspend fun move(
        id: RecordId,
        offset: Int,
    ) {
        mutex.withLock {
            val all = babies.observeBabies().first()
            val baby = all.firstOrNull { it.id == id } ?: return@withLock
            val group = all.filter { it.isArchived == baby.isArchived }
            val from = group.indexOf(baby)
            val to = (from + offset).coerceIn(0, group.lastIndex)
            if (to == from) return@withLock
            val target = group[to]
            val ids = all.map { it.id }.toMutableList()
            ids.remove(id)
            val targetIndex = ids.indexOf(target.id)
            ids.add(if (offset < 0) targetIndex else targetIndex + 1, id)
            babies.reorder(ids)
        }
    }

    /**
     * Permanently deletes the baby and all of its records. Refused while it is the only
     * non-archived baby (use "Delete all data" for that).
     */
    public suspend fun delete(id: RecordId): BabyChangeResult =
        mutex.withLock {
            val all = babies.observeBabies().first()
            val baby = all.firstOrNull { it.id == id } ?: return@withLock BabyChangeResult.NOT_FOUND
            if (!baby.isArchived && all.count { !it.isArchived } <= 1) {
                return@withLock BabyChangeResult.LAST_ACTIVE_BABY
            }
            babies.deleteWithRecords(id)
            activeBaby.forget(id)
            BabyChangeResult.DONE
        }
}
