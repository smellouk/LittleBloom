package io.github.smellouk.littlebloom.feature.onboarding

import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.doesNotContain
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeLegalConsentRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.feature.legal.FakeBundledContent
import io.github.smellouk.littlebloom.feature.legal.FakeNotificationPermissionRequester
import io.github.smellouk.littlebloom.feature.legal.FixedLanguageProvider
import io.github.smellouk.littlebloom.feature.legal.LegalTextLoader
import io.github.smellouk.littlebloom.feature.settings.BabyFormError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class OnboardingViewModelTest {
    private val settings = FakeSettingsRepository()
    private val babies = FakeBabyRepository()
    private val consents = FakeLegalConsentRepository()
    private val clock = TestClock()
    private val bundledVersions = LegalDocument.entries.associateWith { 1 }
    private val requiredConsents = RequiredConsentsUseCase(bundledVersions, consents, clock)
    private val permission = FakeNotificationPermissionRequester()
    private val content = FakeBundledContent.withLegalTexts()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(hasCrashReporting: Boolean = false) =
        OnboardingViewModel(
            settingsRepository = settings,
            babyRepository = babies,
            requiredConsents = requiredConsents,
            whatsNew = WhatsNewUseCase(currentVersionCode = 100, entryVersionCodes = setOf(100), settings = settings),
            permissionRequester = permission,
            legalLoader = LegalTextLoader(content),
            clock = clock,
            timeZoneProvider = TestTimeZoneProvider(),
            buildInfo =
                BuildInfo(
                    "0.1.0",
                    100,
                    "foss",
                    hasCrashReporting,
                    isDebug = true,
                    platform = BuildInfo.Platform.ANDROID,
                ),
            languageProvider = FixedLanguageProvider(),
        )

    private val persistedStep get() = settings.settings.value.onboardingStep

    @Test
    fun steps_withoutCrashReporting_hasSixStepsWithoutCrashStep() =
        runTest {
            val vm = viewModel(hasCrashReporting = false)

            assertThat(vm.state.value.totalSteps).isEqualTo(6)
            assertThat(vm.state.value.steps).doesNotContain(OnboardingStep.CRASH_REPORTING)
        }

    @Test
    fun steps_withCrashReporting_hasSevenSteps() =
        runTest {
            assertThat(viewModel(hasCrashReporting = true).state.value.totalSteps).isEqualTo(7)
        }

    @Test
    fun welcome_primary_movesToDisclaimerAndPersistsStep() =
        runTest {
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.DISCLAIMER)
            assertThat(persistedStep).isEqualTo(OnboardingStep.DISCLAIMER)
            assertThat(vm.state.value.stepNumber).isEqualTo(2)
        }

    @Test
    fun disclaimer_loadsBundledTextWithoutFrontMatter() =
        runTest {
            val text = viewModel().state.value.disclaimer

            assertThat(text).isNotNull()
            assertThat(text!!.version).isEqualTo(1)
            assertThat(text.body.contains("version:")).isFalse()
        }

    @Test
    fun disclaimer_accept_recordsBundledVersionAndMovesOn() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.DISCLAIMER)
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            assertThat(consents.consents.value.map { it.document to it.version })
                .containsExactlyInAnyOrder(LegalDocument.DISCLAIMER to 1)
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.TERMS_PRIVACY)
        }

    @Test
    fun disclaimer_textMissing_blocksAcceptance() =
        runTest {
            content.files.clear()
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.DISCLAIMER)
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            assertThat(vm.state.value.disclaimerLoadFailed).isTrue()
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.DISCLAIMER)
            assertThat(consents.consents.value).isEmpty()
        }

    @Test
    fun terms_accept_recordsTermsAndPrivacy() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.TERMS_PRIVACY)
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            assertThat(consents.consents.value.map { it.document })
                .containsExactlyInAnyOrder(LegalDocument.TERMS, LegalDocument.PRIVACY)
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.BABY_PROFILE)
        }

    @Test
    fun back_fromTerms_returnsToDisclaimerWithoutRecordingConsent() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.TERMS_PRIVACY)
            val vm = viewModel()

            vm.onAction(OnboardingAction.Back)

            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.DISCLAIMER)
            assertThat(persistedStep).isEqualTo(OnboardingStep.DISCLAIMER)
            assertThat(consents.consents.value).isEmpty()
        }

    @Test
    fun back_onWelcome_isIgnored() =
        runTest {
            val vm = viewModel()

            vm.onAction(OnboardingAction.Back)

            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.WELCOME)
            assertThat(vm.state.value.canGoBack).isFalse()
        }

    @Test
    fun profile_invalid_staysOnStepAndShowsErrors() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            val state = vm.state.value
            assertThat(state.step).isEqualTo(OnboardingStep.BABY_PROFILE)
            assertThat(state.profile.visibleErrors(state.today))
                .containsExactlyInAnyOrder(BabyFormError.NAME_BLANK, BabyFormError.BIRTH_DATE_MISSING)
            assertThat(babies.baby.value).isNull()
        }

    @Test
    fun profile_valid_savesBabyAndMovesToNotifications() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            val vm = viewModel()
            val form =
                vm.state.value.profile.copy(
                    name = " Mila ",
                    birthDate = LocalDate(2026, 1, 2),
                    weight = "3,4",
                    length = "51",
                )

            vm.onAction(OnboardingAction.UpdateProfile(form))
            vm.onAction(OnboardingAction.Primary)

            val baby = babies.baby.value!!
            assertThat(baby.name).isEqualTo("Mila")
            assertThat(baby.birthWeightGrams).isEqualTo(3_400)
            assertThat(baby.birthLengthMm).isEqualTo(510)
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.NOTIFICATIONS)
        }

    @Test
    fun profile_resume_prefillsSavedBaby() =
        runTest {
            babies.baby.value = aBaby(name = "Mila", birthWeightGrams = 3_450)
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)

            val form = viewModel().state.value.profile

            assertThat(form.name).isEqualTo("Mila")
            assertThat(form.weight).isEqualTo("3.45")
        }

    @Test
    fun notifications_firstPrimary_requestsPermissionThenContinueAdvances() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.NOTIFICATIONS)
            permission.answer = false
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            assertThat(permission.requestCount).isEqualTo(1)
            assertThat(vm.state.value.notificationsRequested).isTrue()
            assertThat(vm.state.value.notificationsGranted).isFalse()
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.NOTIFICATIONS)

            vm.onAction(OnboardingAction.Primary)

            assertThat(permission.requestCount).isEqualTo(1)
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.BACKUP_TIP)
        }

    @Test
    fun notifications_later_skipsWithoutRequesting() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.NOTIFICATIONS)
            val vm = viewModel(hasCrashReporting = true)

            vm.onAction(OnboardingAction.Later)

            assertThat(permission.requestCount).isEqualTo(0)
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.CRASH_REPORTING)
        }

    @Test
    fun crashStep_offByDefault_continuePersistsChoice() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.CRASH_REPORTING)
            val vm = viewModel(hasCrashReporting = true)
            assertThat(vm.state.value.crashReportingEnabled).isFalse()

            vm.onAction(OnboardingAction.SetCrashReporting(true))
            vm.onAction(OnboardingAction.Primary)

            assertThat(settings.settings.value.crashReportingEnabled).isTrue()
            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.BACKUP_TIP)
        }

    @Test
    fun resume_persistedCrashStepInFoss_resumesAtBackupTip() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.CRASH_REPORTING)

            assertThat(viewModel(hasCrashReporting = false).state.value.step).isEqualTo(OnboardingStep.BACKUP_TIP)
        }

    @Test
    fun backupTip_done_completesOnboardingAndMarksWhatsNewSeen() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BACKUP_TIP)
            val vm = viewModel()

            vm.onAction(OnboardingAction.Primary)

            assertThat(settings.settings.value.onboardingCompleted).isTrue()
            assertThat(settings.settings.value.lastSeenVersionCode).isEqualTo(100)
        }

    @Test
    fun toggleNight_switchesThemeBetweenNightAndSystem() =
        runTest {
            val vm = viewModel()

            vm.onAction(OnboardingAction.ToggleNight)
            assertThat(settings.settings.value.themeMode).isEqualTo(ThemeMode.NIGHT)
            assertThat(vm.state.value.isNight).isTrue()

            vm.onAction(OnboardingAction.ToggleNight)
            assertThat(settings.settings.value.themeMode).isEqualTo(ThemeMode.SYSTEM)
        }

    @Test
    fun fullFlow_foss_endsDoneWithAllConsents() =
        runTest {
            val vm = viewModel()
            vm.onAction(OnboardingAction.Primary) // welcome
            vm.onAction(OnboardingAction.Primary) // disclaimer
            vm.onAction(OnboardingAction.Primary) // terms
            vm.onAction(
                OnboardingAction.UpdateProfile(
                    vm.state.value.profile
                        .copy(name = "Mila", birthDate = LocalDate(2026, 1, 1)),
                ),
            )
            vm.onAction(OnboardingAction.Primary) // profile
            vm.onAction(OnboardingAction.Later) // notifications
            vm.onAction(OnboardingAction.Primary) // backup tip

            assertThat(persistedStep).isEqualTo(OnboardingStep.DONE)
            assertThat(consents.consents.value.map { it.document })
                .containsExactlyInAnyOrder(*LegalDocument.entries.toTypedArray())
        }
}
