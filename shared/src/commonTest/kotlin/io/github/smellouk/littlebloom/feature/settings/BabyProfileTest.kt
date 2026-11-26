package io.github.smellouk.littlebloom.feature.settings

import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.testing.FakeBabyRepository
import io.github.smellouk.littlebloom.core.testing.TestClock
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.activeBabyOf
import io.github.smellouk.littlebloom.feature.legal.FixedLanguageProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class BabyProfileTest {
    private val today = LocalDate(2026, 1, 15)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun form_untouched_showsNoErrorsUntilContinue() {
        val form = BabyProfileFormState()

        assertThat(form.visibleErrors(today)).isEmpty()
        assertThat(form.copy(showAllErrors = true).visibleErrors(today))
            .containsExactlyInAnyOrder(BabyFormError.NAME_BLANK, BabyFormError.BIRTH_DATE_MISSING)
    }

    @Test
    fun form_futureBirthDate_isInvalid() {
        val form = BabyProfileFormState(name = "Mila", birthDate = LocalDate(2026, 1, 16))

        assertThat(form.errors(today)).containsExactlyInAnyOrder(BabyFormError.BIRTH_DATE_IN_FUTURE)
    }

    @Test
    fun form_weightAcceptsCommaAndDotAndGrams() {
        assertThat(BabyProfileFormState(weight = "3,45").parseWeightGrams()).isEqualTo(3_450)
        assertThat(BabyProfileFormState(weight = "3.45").parseWeightGrams()).isEqualTo(3_450)
        assertThat(BabyProfileFormState(weight = "3450", weightUnit = WeightUnit.G).parseWeightGrams()).isEqualTo(3_450)
        assertThat(BabyProfileFormState(length = "51,5").parseLengthMm()).isEqualTo(515)
    }

    @Test
    fun form_implausibleOrGarbageValues_areFlaggedOnceTyped() {
        val form = BabyProfileFormState(name = "Mila", birthDate = today, weight = "3400", length = "abc")

        // 3400 kg is a typo (grams typed with the kg unit): plausibility check, not a medical one.
        assertThat(form.visibleErrors(today))
            .containsExactlyInAnyOrder(BabyFormError.WEIGHT_INVALID, BabyFormError.LENGTH_INVALID)
    }

    @Test
    fun form_toBaby_trimsNameAndKeepsId() {
        val id = RecordId("id-1")
        val baby = BabyProfileFormState(name = "  Mila ", birthDate = today).toBaby(id, today)!!

        assertThat(baby.id).isEqualTo(id)
        assertThat(baby.name).isEqualTo("Mila")
        assertThat(baby.birthWeightGrams).isNull()
    }

    @Test
    fun viewModel_save_updatesExistingProfileKeepingId() =
        runTest {
            val existing = aBaby(name = "Mila")
            val repo = FakeBabyRepository(existing)
            val vm = profileViewModel(repo)
            assertThat(vm.state.value.form.name).isEqualTo("Mila")

            vm.onAction(
                BabyProfileAction.Update(
                    vm.state.value.form
                        .copy(name = "Mila Rose"),
                ),
            )
            vm.onAction(BabyProfileAction.Save)

            assertThat(repo.baby?.id).isEqualTo(existing.id)
            assertThat(repo.baby?.name).isEqualTo("Mila Rose")
            assertThat(vm.state.value.saved).isTrue()
        }

    @Test
    fun viewModel_saveInvalid_doesNotSave() =
        runTest {
            val existing = aBaby(name = "Mila")
            val repo = FakeBabyRepository(existing)
            val vm = profileViewModel(repo)

            vm.onAction(
                BabyProfileAction.Update(
                    vm.state.value.form
                        .copy(name = " "),
                ),
            )
            vm.onAction(BabyProfileAction.Save)

            assertThat(repo.baby).isEqualTo(existing)
            assertThat(vm.state.value.form.showAllErrors).isTrue()
        }

    private fun profileViewModel(
        repo: FakeBabyRepository,
        target: BabyProfileTarget = BabyProfileTarget(),
    ): BabyProfileViewModel {
        val active = activeBabyOf(repo)
        return BabyProfileViewModel(
            target,
            repo,
            active,
            BabyManager(repo, active, TestClock()),
            TestClock(),
            TestTimeZoneProvider(),
            FixedLanguageProvider(),
        )
    }
}
