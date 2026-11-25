package io.github.smellouk.littlebloom.core.domain.whatsnew

import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WhatsNewUseCaseTest {
    private val entries = setOf(100, 110, 120)

    @Test
    fun shouldShow_freshInstall_false() {
        assertFalse(WhatsNewUseCase.shouldShow(120, lastSeenVersionCode = null, entries, onboardingCompleted = true))
    }

    @Test
    fun shouldShow_onboardingNotCompleted_false() {
        assertFalse(WhatsNewUseCase.shouldShow(120, lastSeenVersionCode = 100, entries, onboardingCompleted = false))
    }

    @Test
    fun shouldShow_updateWithEntry_true() {
        assertTrue(WhatsNewUseCase.shouldShow(120, lastSeenVersionCode = 110, entries, onboardingCompleted = true))
    }

    @Test
    fun shouldShow_updateWithoutEntryInRange_false() {
        assertFalse(WhatsNewUseCase.shouldShow(115, lastSeenVersionCode = 110, entries, onboardingCompleted = true))
    }

    @Test
    fun shouldShow_sameVersion_false() {
        assertFalse(WhatsNewUseCase.shouldShow(120, lastSeenVersionCode = 120, entries, onboardingCompleted = true))
    }

    @Test
    fun shouldShow_downgrade_false() {
        assertFalse(WhatsNewUseCase.shouldShow(110, lastSeenVersionCode = 120, entries, onboardingCompleted = true))
    }

    @Test
    fun versionsToShow_skippedVersions_allInRangeNewestFirst() {
        assertEquals(listOf(120, 110), WhatsNewUseCase.versionsToShow(120, 100, entries, onboardingCompleted = true))
    }

    @Test
    fun markSeen_hidesCardAfterwards() =
        runTest {
            val settings =
                FakeSettingsRepository(AppSettings(onboardingStep = OnboardingStep.DONE, lastSeenVersionCode = 110))
            val useCase = WhatsNewUseCase(120, entries, settings)
            assertTrue(useCase.observeShouldShow().first())

            useCase.markSeen()

            assertEquals(120, settings.settings.value.lastSeenVersionCode)
            assertFalse(useCase.observeShouldShow().first())
        }

    @Test
    fun markSeen_freshInstall_setsCurrentSoNextUpdateShows() =
        runTest {
            val settings = FakeSettingsRepository(AppSettings())
            WhatsNewUseCase(110, entries, settings).markSeen()
            settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }

            assertEquals(listOf(120), WhatsNewUseCase(120, entries, settings).observeVersionsToShow().first())
        }

    @Test
    fun markSeen_neverLowersLastSeen() =
        runTest {
            val settings = FakeSettingsRepository(AppSettings(lastSeenVersionCode = 130))

            WhatsNewUseCase(120, entries, settings).markSeen()

            assertEquals(130, settings.settings.value.lastSeenVersionCode)
        }
}
