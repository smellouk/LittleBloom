package io.github.smellouk.littlebloom.core.domain.whatsnew

import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Decides whether the "What's new" card is shown (PRD FR-16, SCREENS.md §14a).
 *
 * [entryVersionCodes] are the versionCodes that have a curated entry in the bundled whatsnew JSON.
 */
public class WhatsNewUseCase(
    private val currentVersionCode: Int,
    private val entryVersionCodes: Set<Int>,
    private val settings: SettingsRepository,
) {
    /** Version codes whose entries should be shown (newest first); empty = don't show. */
    public fun observeVersionsToShow(): Flow<List<Int>> =
        settings
            .observeSettings()
            .map {
                versionsToShow(currentVersionCode, it.lastSeenVersionCode, entryVersionCodes, it.onboardingCompleted)
            }.distinctUntilChanged()

    public fun observeShouldShow(): Flow<Boolean> =
        observeVersionsToShow()
            .map { it.isNotEmpty() }
            .distinctUntilChanged()

    /** Stores the current version as seen. Also called when onboarding completes (fresh install). */
    public suspend fun markSeen() {
        settings.update { current ->
            val alreadySeen = (current.lastSeenVersionCode ?: Int.MIN_VALUE) >= currentVersionCode
            if (alreadySeen) current else current.copy(lastSeenVersionCode = currentVersionCode)
        }
    }

    public companion object {
        /**
         * Entries in `(lastSeen, current]`, newest first. Never shown on a fresh install (no
         * lastSeen) or before onboarding is completed.
         */
        public fun versionsToShow(
            currentVersionCode: Int,
            lastSeenVersionCode: Int?,
            entryVersionCodes: Set<Int>,
            onboardingCompleted: Boolean,
        ): List<Int> {
            if (!onboardingCompleted || lastSeenVersionCode == null) return emptyList()
            if (currentVersionCode <= lastSeenVersionCode) return emptyList()
            return entryVersionCodes.filter { it in (lastSeenVersionCode + 1)..currentVersionCode }.sortedDescending()
        }

        public fun shouldShow(
            currentVersionCode: Int,
            lastSeenVersionCode: Int?,
            entryVersionCodes: Set<Int>,
            onboardingCompleted: Boolean,
        ): Boolean =
            versionsToShow(
                currentVersionCode,
                lastSeenVersionCode,
                entryVersionCodes,
                onboardingCompleted,
            ).isNotEmpty()
    }
}
