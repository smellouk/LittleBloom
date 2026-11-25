package io.github.smellouk.littlebloom.feature.emergency

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LB_SMALL_DEVICE_QUALIFIERS
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdown
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import kotlinx.datetime.LocalDate
import org.junit.Test

class EmergencyScreenshotTest : LbScreenshotTest() {
    private fun state(withBaby: Boolean) =
        EmergencyUiState(
            guidance = LegalMarkdown.emergencySection(ScreenshotFixtures.legalText(LegalDocument.DISCLAIMER).body),
            language = ScreenshotFixtures.language,
            babyName = if (withBaby) "Mila" else null,
            babyBirthDate = if (withBaby) LocalDate(2026, 10, 20) else null,
        )

    @Test
    fun withBaby() =
        captureThemed("emergency/with_baby", fontScales = listOf(1f, 2f), padding = 0) {
            EmergencyScreen(state(withBaby = true), onAction = {}, onClose = {}, onReadDisclaimer = {})
        }

    @Test
    fun beforeOnboarding() =
        captureThemed("emergency/before_onboarding", padding = 0) {
            EmergencyScreen(state(withBaby = false), onAction = {}, onClose = {}, onReadDisclaimer = {})
        }

    /** Worst case (DESIGN_SYSTEM.md §10): DE at 200 % on 360 × 640 dp — Call 112 stays pinned. */
    @Test
    fun smallDevice() =
        captureThemed(
            "emergency/small_device",
            locales = listOf(LbScreenshotLocale.DE),
            fontScales = listOf(2f),
            padding = 0,
            device = LB_SMALL_DEVICE_QUALIFIERS,
        ) {
            EmergencyScreen(state(withBaby = true), onAction = {}, onClose = {}, onReadDisclaimer = {})
        }
}
