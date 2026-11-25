package io.github.smellouk.littlebloom.feature.settings

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeDataWiper
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.feature.legal.FakeScreenSecurity
import io.github.smellouk.littlebloom.feature.legal.FixedLanguageProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class SettingsViewModelTest {
    private val babies = FakeBabyRepository(aBaby())
    private val settings = FakeSettingsRepository(AppSettings(onboardingStep = OnboardingStep.DONE))
    private val screenSecurity = FakeScreenSecurity()
    private val wiper =
        FakeDataWiper {
            // Like DataWiperImpl: rows and settings are gone afterwards.
            babies.baby.value = null
            settings.settings.value = AppSettings()
        }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        hasCrashReporting: Boolean = true,
        platform: BuildInfo.Platform = BuildInfo.Platform.ANDROID,
    ) =
        SettingsViewModel(
            babyRepository = babies,
            settingsRepository = settings,
            dataWiper = wiper,
            screenSecurity = screenSecurity,
            buildInfo =
                BuildInfo(
                    "0.1.0",
                    100,
                    "play",
                    hasCrashReporting,
                    isDebug = false,
                    platform = platform,
                ),
            languageProvider = FixedLanguageProvider(),
        )

    @Test
    fun state_reflectsBabySettingsAndBuild() =
        runTest {
            viewModel().state.test {
                val state = expectMostRecentItem()
                assertThat(state.baby?.name).isEqualTo("Mila")
                assertThat(state.hasCrashReporting).isTrue()
                assertThat(state.versionName).isEqualTo("0.1.0")
            }
        }

    @Test
    fun state_secureScreenCopy_onlyAndroidBlocksScreenshots() =
        runTest {
            viewModel(platform = BuildInfo.Platform.ANDROID).state.test {
                assertThat(expectMostRecentItem().secureScreenBlocksScreenshots).isTrue()
            }
            viewModel(platform = BuildInfo.Platform.IOS).state.test {
                assertThat(expectMostRecentItem().secureScreenBlocksScreenshots).isFalse()
            }
        }

    @Test
    fun setThemeMode_persists() =
        runTest {
            viewModel().onAction(SettingsAction.SetThemeMode(ThemeMode.NIGHT))

            assertThat(settings.settings.value.themeMode).isEqualTo(ThemeMode.NIGHT)
        }

    @Test
    fun secureScreen_appliesAndPersists() =
        runTest {
            viewModel().onAction(SettingsAction.SetSecureScreen(true))

            assertThat(screenSecurity.secure).isEqualTo(true)
            assertThat(settings.settings.value.secureScreenEnabled).isTrue()
        }

    @Test
    fun crashReporting_turnOn_requiresExplainerConfirmation() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                vm.onAction(SettingsAction.SetCrashReporting(true))
                assertThat(expectMostRecentItem().dialog).isEqualTo(SettingsDialog.CRASH_REPORTS_EXPLAINER)
                assertThat(settings.settings.value.crashReportingEnabled).isFalse()

                vm.onAction(SettingsAction.ConfirmCrashReporting)
                assertThat(expectMostRecentItem().dialog).isEqualTo(SettingsDialog.NONE)
                assertThat(settings.settings.value.crashReportingEnabled).isTrue()
            }
        }

    @Test
    fun crashReporting_turnOff_isImmediate() =
        runTest {
            settings.settings.value = settings.settings.value.copy(crashReportingEnabled = true)

            viewModel().onAction(SettingsAction.SetCrashReporting(false))

            assertThat(settings.settings.value.crashReportingEnabled).isFalse()
        }

    @Test
    fun deleteAll_dismiss_doesNotWipe() =
        runTest {
            val vm = viewModel()
            vm.onAction(SettingsAction.RequestDeleteAll)
            vm.onAction(SettingsAction.DismissDialog)

            assertThat(wiper.wipeCount).isEqualTo(0)
        }

    @Test
    fun deleteAll_confirm_wipesEverythingAndResetsOnboarding() =
        runTest {
            settings.settings.value = settings.settings.value.copy(secureScreenEnabled = true)
            val vm = viewModel()
            vm.state.test {
                vm.onAction(SettingsAction.RequestDeleteAll)
                assertThat(expectMostRecentItem().dialog).isEqualTo(SettingsDialog.DELETE_ALL)

                vm.onAction(SettingsAction.ConfirmDeleteAll)

                val state = expectMostRecentItem()
                assertThat(wiper.wipeCount).isEqualTo(1)
                assertThat(state.dialog).isEqualTo(SettingsDialog.NONE)
                assertThat(state.baby).isNull()
                assertThat(settings.settings.value.onboardingStep).isEqualTo(OnboardingStep.WELCOME)
                assertThat(screenSecurity.secure).isEqualTo(false)
            }
        }

    @Test
    fun deleteAll_failure_keepsDialogAndShowsError() =
        runTest {
            val failing =
                SettingsViewModel(
                    babies,
                    settings,
                    FakeDataWiper { error("disk full") },
                    screenSecurity,
                    BuildInfo("0.1.0", 100, "foss", false, isDebug = false, platform = BuildInfo.Platform.ANDROID),
                    FixedLanguageProvider(),
                )
            failing.state.test {
                failing.onAction(SettingsAction.RequestDeleteAll)
                failing.onAction(SettingsAction.ConfirmDeleteAll)

                val state = expectMostRecentItem()
                assertThat(state.dialog).isEqualTo(SettingsDialog.DELETE_ALL)
                assertThat(state.deleteFailed).isTrue()
                assertThat(settings.settings.value.onboardingCompleted).isTrue()
            }
        }
}
