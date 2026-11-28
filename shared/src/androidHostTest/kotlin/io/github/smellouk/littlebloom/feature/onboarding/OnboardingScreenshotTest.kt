package io.github.smellouk.littlebloom.feature.onboarding

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import io.github.smellouk.littlebloom.feature.settings.BabyProfileFormState
import kotlinx.datetime.LocalDate
import org.junit.Test

class OnboardingScreenshotTest : LbScreenshotTest() {
    private val today = LocalDate(2026, 11, 25)

    private fun state(step: OnboardingStep) =
        OnboardingUiState(
            step = step,
            today = today,
            language = ScreenshotFixtures.language,
            isLoading = false,
        )

    private fun capture(
        name: String,
        fontScales: List<Float> = listOf(1f, 2f),
        state: () -> OnboardingUiState,
    ) = captureThemed("onboarding/$name", fontScales = fontScales, padding = 0) {
        OnboardingScreen(state(), onAction = {}, onEmergency = {}, onReadDocument = {}, onLink = {})
    }

    @Test
    fun welcome() = capture("welcome", fontScales = listOf(1f, 2f)) { state(OnboardingStep.WELCOME) }

    @Test
    fun disclaimer() =
        capture("disclaimer", fontScales = listOf(1f, 2f)) {
            state(OnboardingStep.DISCLAIMER).copy(disclaimer = ScreenshotFixtures.legalText(LegalDocument.DISCLAIMER))
        }

    @Test
    fun disclaimer_loadFailed() =
        capture("disclaimer_load_failed") { state(OnboardingStep.DISCLAIMER).copy(disclaimerLoadFailed = true) }

    @Test
    fun terms() = capture("terms", fontScales = listOf(1f, 2f)) { state(OnboardingStep.TERMS_PRIVACY) }

    @Test
    fun profile_empty() = capture("profile_empty", fontScales = listOf(1f, 2f)) { state(OnboardingStep.BABY_PROFILE) }

    @Test
    fun profile_errors() =
        capture("profile_errors") {
            state(OnboardingStep.BABY_PROFILE).copy(
                profile = BabyProfileFormState(weight = "3400", showAllErrors = true),
            )
        }

    @Test
    fun profile_filled() =
        capture("profile_filled") {
            state(OnboardingStep.BABY_PROFILE).copy(
                profile =
                    BabyProfileFormState(
                        name = "Mila",
                        birthDate = LocalDate(2026, 10, 20),
                        weight = "3,4",
                        length = "51",
                    ),
            )
        }
}
