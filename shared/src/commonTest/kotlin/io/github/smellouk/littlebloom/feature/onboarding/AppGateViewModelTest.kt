package io.github.smellouk.littlebloom.feature.onboarding

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.testing.FakeFeedingRepository
import io.github.smellouk.littlebloom.core.testing.FakeLegalConsentRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.FakeSleepRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.aFeeding
import io.github.smellouk.littlebloom.core.testing.aRunningFeeding
import io.github.smellouk.littlebloom.feature.legal.FakeScreenSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class AppGateViewModelTest {
    private val settings = FakeSettingsRepository()
    private val consents = FakeLegalConsentRepository()
    private val feedings = FakeFeedingRepository()
    private val screenSecurity = FakeScreenSecurity()
    private val bundled = LegalDocument.entries.associateWith { 2 }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        AppGateViewModel(
            settingsRepository = settings,
            requiredConsents = RequiredConsentsUseCase(bundled, consents, TestClock()),
            feedingRepository = feedings,
            sleepRepository = FakeSleepRepository(),
            screenSecurity = screenSecurity,
        )

    private fun onboarded() {
        settings.settings.value = AppSettings(onboardingStep = OnboardingStep.DONE)
    }

    private fun acceptAll(version: Int) {
        consents.consents.value = LegalDocument.entries.map { LegalConsent(it, version, FixtureNow) }
    }

    @Test
    fun gate_onboardingNotDone_showsOnboarding() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)

            assertThat(viewModel().state.value.gate).isEqualTo(AppGate.ONBOARDING)
        }

    @Test
    fun gate_allConsentsCurrent_showsMain() =
        runTest {
            onboarded()
            acceptAll(version = 2)

            assertThat(viewModel().state.value.gate).isEqualTo(AppGate.MAIN)
        }

    @Test
    fun gate_outdatedConsent_showsReacceptance() =
        runTest {
            onboarded()
            acceptAll(version = 1)

            assertThat(viewModel().state.value.gate).isEqualTo(AppGate.REACCEPTANCE)
        }

    @Test
    fun gate_outdatedConsentWhileFeedingRuns_showsMain() =
        runTest {
            onboarded()
            acceptAll(version = 1)
            feedings.setAll(listOf(aRunningFeeding()))

            assertThat(viewModel().state.value.gate).isEqualTo(AppGate.MAIN)
        }

    @Test
    fun gate_acceptingUpdatedTexts_switchesToMain() =
        runTest {
            onboarded()
            acceptAll(version = 1)
            val vm = viewModel()

            acceptAll(version = 2)

            assertThat(vm.state.value.gate).isEqualTo(AppGate.MAIN)
        }

    @Test
    fun recordFeedingFirst_defersUntilFeedingStopped() =
        runTest {
            onboarded()
            acceptAll(version = 1)
            val vm = viewModel()

            vm.onAction(AppAction.RecordFeedingFirst)
            assertThat(vm.state.value.gate).isEqualTo(AppGate.MAIN)
            assertThat(vm.state.value.startOnFeeding).isTrue()

            val running = aRunningFeeding()
            feedings.setAll(listOf(running))
            assertThat(vm.state.value.gate).isEqualTo(AppGate.MAIN)
            assertThat(vm.state.value.feedingRunning).isTrue()

            feedings.setAll(listOf(aFeeding(id = running.id)))
            assertThat(vm.state.value.gate).isEqualTo(AppGate.REACCEPTANCE)
            assertThat(vm.state.value.startOnFeeding).isFalse()
        }

    @Test
    fun theme_followsSettings() =
        runTest {
            settings.settings.value = AppSettings(themeMode = ThemeMode.NIGHT)

            assertThat(viewModel().state.value.themeMode).isEqualTo(ThemeMode.NIGHT)
        }

    @Test
    fun secureScreenSetting_isAppliedOnStartAndOnChange() =
        runTest {
            settings.settings.value = AppSettings(secureScreenEnabled = true)
            viewModel()
            assertThat(screenSecurity.secure).isEqualTo(true)

            settings.update { it.copy(secureScreenEnabled = false) }
            assertThat(screenSecurity.secure).isEqualTo(false)
        }
}
