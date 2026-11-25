package io.github.smellouk.littlebloom.core.domain.validation

import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aMeasurement
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

class ValidatorsTest {
    private val today = LocalDate(2026, 1, 15)

    @Test
    fun measurement_allValuesPlausible_valid() {
        assertEquals(emptySet(), MeasurementValidator.validate(aMeasurement(), FixtureNow))
    }

    @Test
    fun measurement_singleValue_valid() {
        val m = aMeasurement(weightGrams = null, lengthMm = null, headCircumferenceMm = 360)

        assertEquals(emptySet(), MeasurementValidator.validate(m, FixtureNow))
    }

    @Test
    fun measurement_noValue_invalid() {
        val m = aMeasurement(weightGrams = null, lengthMm = null, headCircumferenceMm = null)

        assertEquals(setOf(ValidationError.NO_MEASUREMENT_VALUE), MeasurementValidator.validate(m, FixtureNow))
    }

    @Test
    fun measurement_implausibleValues_invalid() {
        val m = aMeasurement(weightGrams = 4, lengthMm = 5_400, headCircumferenceMm = 37)

        assertEquals(
            setOf(
                ValidationError.WEIGHT_OUT_OF_RANGE,
                ValidationError.LENGTH_OUT_OF_RANGE,
                ValidationError.HEAD_CIRCUMFERENCE_OUT_OF_RANGE,
            ),
            MeasurementValidator.validate(m, FixtureNow),
        )
    }

    @Test
    fun measurement_rangeBounds_inclusive() {
        val errors = MeasurementValidator.validate(300, 1_300, 200, FixtureNow, FixtureNow)

        assertEquals(emptySet(), errors)
    }

    @Test
    fun measurement_inFuture_invalid() {
        val m = aMeasurement(at = FixtureNow + 5.minutes)

        assertEquals(setOf(ValidationError.TIME_IN_FUTURE), MeasurementValidator.validate(m, FixtureNow))
    }

    @Test
    fun baby_valid() {
        assertEquals(emptySet(), BabyProfileValidator.validate(aBaby(), today))
    }

    @Test
    fun baby_bornToday_valid() {
        assertEquals(emptySet(), BabyProfileValidator.validate(aBaby(birthDate = today), today))
    }

    @Test
    fun baby_blankName_invalid() {
        assertEquals(setOf(ValidationError.NAME_BLANK), BabyProfileValidator.validate(aBaby(name = "  "), today))
    }

    @Test
    fun baby_birthDateInFuture_invalid() {
        val errors = BabyProfileValidator.validate(aBaby(birthDate = LocalDate(2026, 1, 16)), today)

        assertEquals(setOf(ValidationError.BIRTH_DATE_IN_FUTURE), errors)
    }

    @Test
    fun baby_implausibleBirthValues_invalid() {
        val errors = BabyProfileValidator.validate(aBaby(birthWeightGrams = 34, birthLengthMm = 51), today)

        assertEquals(setOf(ValidationError.WEIGHT_OUT_OF_RANGE, ValidationError.LENGTH_OUT_OF_RANGE), errors)
    }
}
