package io.github.smellouk.littlebloom.feature.onboarding

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.FakeLegalConsentRepository
import io.github.smellouk.littlebloom.core.testing.FakeSettingsRepository
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.feature.legal.FakeBundledContent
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
    private val content = FakeBundledContent.withLegalTexts()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        OnboardingViewModel(
            settingsRepository = settings,
            babyRepository = babies,
            babyManager = BabyManager(babies, activeBabyOf(babies, settings), TestClock()),
            requiredConsents = requiredConsents,
            whatsNew = WhatsNewUseCase(currentVersionCode = 100, entryVersionCodes = setOf(100), settings = settings),
            legalLoader = LegalTextLoader(content),
            clock = clock,
            timeZoneProvider = TestTimeZoneProvider(),
            languageProvider = FixedLanguageProvider(),
        )

    private val persistedStep get() = settings.settings.value.onboardingStep

    @Test
    fun unitChoice_preservesDraftMeasurements_andResumesInSelectedSystem() {
        val vm = viewModel()
        vm.onAction(
            OnboardingAction.UpdateProfile(
                vm.state.value.profile
                    .copy(weight = "3.421", length = "51.5"),
            ),
        )
        vm.onAction(OnboardingAction.SetUnits(MeasurementSystem.US))
        assertThat(
            vm.state.value.profile
                .parseWeightGrams(),
        ).isEqualTo(3421)
        assertThat(
            vm.state.value.profile
                .parseLengthMm(),
        ).isEqualTo(515)
        assertThat(
            viewModel()
                .state.value.profile.measurementSystem,
        ).isEqualTo(MeasurementSystem.US)
        vm.onAction(OnboardingAction.SetUnits(MeasurementSystem.METRIC))
        assertThat(vm.state.value.profile.weight).isEqualTo("3.421")
    }

    @Test
    fun steps_areWelcomeDisclaimerTermsProfile() =
        runTest {
            assertThat(viewModel().state.value.totalSteps).isEqualTo(4)
            assertThat(OnboardingSteps.visible).containsExactly(
                OnboardingStep.WELCOME,
                OnboardingStep.DISCLAIMER,
                OnboardingStep.TERMS_PRIVACY,
                OnboardingStep.BABY_PROFILE,
            )
        }

    @Test
    fun resume_eachPersistedStep_resumesThere() =
        runTest {
            OnboardingSteps.visible.forEach { step ->
                settings.settings.value = AppSettings(onboardingStep = step)

                assertThat(viewModel().state.value.step).isEqualTo(step)
            }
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
            assertThat(babies.baby).isNull()
        }

    @Test
    fun profile_valid_savesBabyCompletesOnboardingAndMarksWhatsNewSeen() =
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

            val baby = babies.baby!!
            assertThat(baby.name).isEqualTo("Mila")
            assertThat(baby.birthWeightGrams).isEqualTo(3_400)
            assertThat(baby.birthLengthMm).isEqualTo(510)
            assertThat(persistedStep).isEqualTo(OnboardingStep.DONE)
            assertThat(settings.settings.value.onboardingCompleted).isTrue()
            assertThat(settings.settings.value.lastSeenVersionCode).isEqualTo(100)
        }

    @Test
    fun profile_withoutMeasurements_completesOnboarding() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            val vm = viewModel()

            vm.onAction(
                OnboardingAction.UpdateProfile(
                    vm.state.value.profile
                        .copy(name = "Mila", birthDate = LocalDate(2026, 1, 2)),
                ),
            )
            vm.onAction(OnboardingAction.Primary)

            assertThat(babies.baby?.birthWeightGrams).isNull()
            assertThat(persistedStep).isEqualTo(OnboardingStep.DONE)
        }

    @Test
    fun profile_resume_prefillsSavedBaby() =
        runTest {
            babies.babies.value = listOf(aBaby(name = "Mila", birthWeightGrams = 3_450))
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)

            val form = viewModel().state.value.profile

            assertThat(form.name).isEqualTo("Mila")
            assertThat(form.weight).isEqualTo("3.45")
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
    fun fullFlow_fourSteps_endsDoneWithAllConsents() =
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

            assertThat(persistedStep).isEqualTo(OnboardingStep.DONE)
            assertThat(consents.consents.value.map { it.document })
                .containsExactlyInAnyOrder(*LegalDocument.entries.toTypedArray())
        }

    @Test
    fun addAnotherBaby_savesFirstAndStartsBlankFormThenDoneSavesSecond() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            val vm = viewModel()
            vm.onAction(
                OnboardingAction.UpdateProfile(
                    vm.state.value.profile
                        .copy(name = "Mila", birthDate = LocalDate(2026, 1, 2)),
                ),
            )

            vm.onAction(OnboardingAction.SetDesign(VisualDesign.FELT_COVE))
            vm.onAction(OnboardingAction.AddAnotherBaby)

            assertThat(vm.state.value.step).isEqualTo(OnboardingStep.BABY_PROFILE)
            assertThat(vm.state.value.addedBabies).isEqualTo(listOf("Mila"))
            assertThat(vm.state.value.profile.name).isEqualTo("")
            assertThat(babies.babies.value.map { it.name }).isEqualTo(listOf("Mila"))

            vm.onAction(
                OnboardingAction.UpdateProfile(
                    vm.state.value.profile
                        .copy(name = "Leo", birthDate = LocalDate(2026, 1, 2)),
                ),
            )
            vm.onAction(OnboardingAction.SetDesign(VisualDesign.BIRCH_BAY))
            vm.onAction(OnboardingAction.SetThemeMode(ThemeMode.NIGHT))
            vm.onAction(OnboardingAction.Primary)
            val stored = settings.settings.value
            assertThat(stored.themeFor(babies.babies.value[0].id)).isEqualTo(BabyTheme(VisualDesign.FELT_COVE))
            assertThat(
                stored.themeFor(babies.babies.value[1].id),
            ).isEqualTo(BabyTheme(VisualDesign.BIRCH_BAY, ThemeMode.NIGHT))

            assertThat(babies.babies.value.map { it.name }).isEqualTo(listOf("Mila", "Leo"))
            // The second baby gets another colour by default.
            assertThat(babies.babies.value[0].color == babies.babies.value[1].color).isEqualTo(false)
            assertThat(persistedStep).isEqualTo(OnboardingStep.DONE)
        }

    @Test
    fun addAnotherBaby_thenDoneWithBlankForm_finishesWithOneBaby() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            val vm = viewModel()
            vm.onAction(
                OnboardingAction.UpdateProfile(
                    vm.state.value.profile
                        .copy(name = "Mila", birthDate = LocalDate(2026, 1, 2)),
                ),
            )
            vm.onAction(OnboardingAction.AddAnotherBaby)

            vm.onAction(OnboardingAction.Primary)

            assertThat(babies.babies.value.map { it.name }).isEqualTo(listOf("Mila"))
            assertThat(persistedStep).isEqualTo(OnboardingStep.DONE)
        }

    @Test
    fun addAnotherBaby_invalidForm_staysAndSavesNothing() =
        runTest {
            settings.settings.value = AppSettings(onboardingStep = OnboardingStep.BABY_PROFILE)
            val vm = viewModel()

            vm.onAction(OnboardingAction.AddAnotherBaby)

            assertThat(vm.state.value.addedBabies).isEqualTo(emptyList<String>())
            assertThat(babies.baby).isNull()
        }
}
