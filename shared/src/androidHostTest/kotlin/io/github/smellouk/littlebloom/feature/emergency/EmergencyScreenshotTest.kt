package io.github.smellouk.littlebloom.feature.emergency

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LB_SMALL_DEVICE_QUALIFIERS
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTheme
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.CareCountry
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdown
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmergencyScreenshotTest : LbScreenshotTest() {
    private fun state(withBaby: Boolean): EmergencyUiState {
        val section = LegalMarkdown.emergencySection(ScreenshotFixtures.legalText(LegalDocument.DISCLAIMER).body)
        return EmergencyUiState(
            guidance = section,
            signs = section?.let { LegalMarkdown.emergencyGuidance(it) },
            language = ScreenshotFixtures.language,
            babyName = if (withBaby) "Mila" else null,
            babyBirthDate = if (withBaby) LocalDate(2026, 10, 20) else null,
        )
    }

    /** The list layout must be built from the real disclaimer in both languages (no fallback). */
    @Test
    fun bundledDisclaimer_yieldsTheThreeWarningSigns() {
        val expected =
            mapOf(
                AppLanguage.EN to
                    listOf("serious difficulty breathing", "pauses in breathing", "blue or grey lips or skin"),
                AppLanguage.FR to
                    listOf(
                        "de grandes difficultés à respirer",
                        "des pauses respiratoires",
                        "une coloration bleue ou grise des lèvres ou de la peau",
                    ),
                AppLanguage.AR to
                    listOf(
                        "صعوبة شديدة في التنفّس",
                        "توقّف التنفّس لفترات",
                        "ازرقاق الشفتين أو الجلد أو تحوّل لونهما إلى الرمادي",
                    ),
                AppLanguage.DE to listOf("starke Atemnot", "Atempausen", "blaue oder graue Lippen bzw. Haut"),
            )
        expected.forEach { (language, signs) ->
            val body = ScreenshotFixtures.legalText(LegalDocument.DISCLAIMER, language).body
            val guidance = LegalMarkdown.emergencyGuidance(LegalMarkdown.emergencySection(body)!!)!!
            assertEquals(signs, guidance.signs)
            assertTrue(guidance.note!!.isNotBlank())
            assertFalse(guidance.note!!.contains("112"))
        }
    }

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
    fun internationalCountryPicker() =
        captureThemed(
            "emergency/local_service",
            themes = listOf(LbScreenshotTheme.Light),
            locales = listOf(LbScreenshotLocale.FR, LbScreenshotLocale.AR),
            fontScales = listOf(1f),
            padding = 0,
        ) {
            EmergencyScreen(state(true).copy(country = CareCountry.FRANCE), {}, {}, {})
        }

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
