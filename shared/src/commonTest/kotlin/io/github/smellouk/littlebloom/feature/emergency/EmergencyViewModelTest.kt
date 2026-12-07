package io.github.smellouk.littlebloom.feature.emergency

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.CareCountry
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeExternalActions
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.feature.legal.FakeBundledContent
import io.github.smellouk.littlebloom.feature.legal.FixedLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.LegalTextLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class EmergencyViewModelTest {
    private val actions = FakeExternalActions()
    private val settings = FakeSettingsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(content: FakeBundledContent = FakeBundledContent.withLegalTexts()) =
        EmergencyViewModel(
            activeBaby = activeBabyOf(FakeBabyRepository(aBaby(name = "Mila"))),
            settingsRepository = settings,
            loader = LegalTextLoader(content),
            languageProvider = FixedLanguageProvider(),
            externalActions = actions,
        )

    @Test
    fun call_opensDialerWith112() {
        viewModel().onAction(EmergencyAction.Call)

        assertThat(actions.dialed).containsExactly("112")
    }

    @Test
    fun onlyConfirmedCountryProvidesNationalNumber() =
        runTest {
            val vm = viewModel()
            vm.onAction(EmergencyAction.CallLocalService(CareCountry.GERMANY))
            for (country in listOf(CareCountry.GERMANY, CareCountry.FRANCE)) {
                vm.onAction(EmergencyAction.SetCountry(country))
                assertThat(settings.currentSettings.careCountry).isEqualTo(country)
                vm.onAction(EmergencyAction.CallLocalService(country))
            }
            vm.onAction(EmergencyAction.Call)
            assertThat(actions.dialed).containsExactly("116117", "15", "112")
        }

    @Test
    fun guidance_comesFromDisclaimerEmergencySection() =
        runTest {
            viewModel().state.test {
                assertThat(expectMostRecentItem().guidance?.heading).isEqualTo("In an emergency")
            }
        }

    @Test
    fun guidance_missingDisclaimer_stillCallable() =
        runTest {
            val vm = viewModel(FakeBundledContent())
            vm.state.test { assertThat(expectMostRecentItem().guidance).isNull() }
            vm.onAction(EmergencyAction.Call)
            assertThat(actions.dialed).containsExactly("112")
        }

    @Test
    fun baby_hiddenBeforeOnboardingCompleted() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            viewModel().state.test { assertThat(expectMostRecentItem().babyName).isNull() }
        }

    @Test
    fun baby_shownAfterOnboarding() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.DONE)
            viewModel().state.test { assertThat(expectMostRecentItem().babyName).isEqualTo("Mila") }
        }
}
