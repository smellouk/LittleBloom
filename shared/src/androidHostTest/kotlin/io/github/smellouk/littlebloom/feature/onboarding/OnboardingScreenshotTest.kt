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

    private fun state(
        step: OnboardingStep,
        hasCrashReporting: Boolean = true,
    ) = OnboardingUiState(
        step = step,
        steps = OnboardingSteps.visible(hasCrashReporting),
        today = today,
        language = ScreenshotFixtures.language,
        isLoading = false,
    )

    private fun capture(
        name: String,
        fontScales: List<Float> = listOf(1f),
        state: () -> OnboardingUiState,
    ) = captureThemed("onboarding/$name", fontScales = fontScales, padding = 0) {
        OnboardingScreen(state(), onAction = {}, onEmergency = {}, onReadDocument = {}, onLink = {})
    }

    @Test
    fun welcome() = capture("welcome") { state(OnboardingStep.WELCOME) }

    @Test
    fun disclaimer() =
        capture("disclaimer", fontScales = listOf(1f, 2f)) {
            state(OnboardingStep.DISCLAIMER).copy(disclaimer = ScreenshotFixtures.legalText(LegalDocument.DISCLAIMER))
        }

    @Test
    fun disclaimer_loadFailed() =
        capture("disclaimer_load_failed") { state(OnboardingStep.DISCLAIMER).copy(disclaimerLoadFailed = true) }

    @Test
    fun terms() = capture("terms") { state(OnboardingStep.TERMS_PRIVACY) }

    @Test
    fun profile_empty() = capture("profile_empty") { state(OnboardingStep.BABY_PROFILE) }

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

    @Test
    fun notifications() = capture("notifications") { state(OnboardingStep.NOTIFICATIONS) }

    @Test
    fun notifications_denied() =
        capture("notifications_denied") {
            state(OnboardingStep.NOTIFICATIONS).copy(notificationsRequested = true, notificationsGranted = false)
        }

    @Test
    fun crashReports() = capture("crash_reports") { state(OnboardingStep.CRASH_REPORTING) }

    @Test
    fun backupTip_foss() = capture("backup_tip_foss") { state(OnboardingStep.BACKUP_TIP, hasCrashReporting = false) }
}
