package io.github.smellouk.littlebloom.core.domain.validation

import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.Measurement
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Input-plausibility limits to catch typos (e.g. kg typed as g). They are deliberately wide and say
 * nothing about whether a value is healthy.
 */
public object InputLimits {
    public val WeightGrams: IntRange = 300..30_000
    public val LengthMm: IntRange = 200..1_300
    public val HeadCircumferenceMm: IntRange = 200..700
}

public object MeasurementValidator {
    /** Empty set = valid. At least one value is required; [now] rejects future timestamps. */
    public fun validate(
        measurement: Measurement,
        now: Instant,
    ): Set<ValidationError> =
        validate(measurement.weightGrams, measurement.lengthMm, measurement.headCircumferenceMm, measurement.at, now)

    public fun validate(
        weightGrams: Int?,
        lengthMm: Int?,
        headCircumferenceMm: Int?,
        at: Instant,
        now: Instant,
    ): Set<ValidationError> {
        val errors = mutableSetOf<ValidationError>()
        if (weightGrams == null && lengthMm == null && headCircumferenceMm == null) {
            errors += ValidationError.NO_MEASUREMENT_VALUE
        }
        if (weightGrams.isOutside(InputLimits.WeightGrams)) errors += ValidationError.WEIGHT_OUT_OF_RANGE
        if (lengthMm.isOutside(InputLimits.LengthMm)) errors += ValidationError.LENGTH_OUT_OF_RANGE
        if (headCircumferenceMm.isOutside(InputLimits.HeadCircumferenceMm)) {
            errors += ValidationError.HEAD_CIRCUMFERENCE_OUT_OF_RANGE
        }
        if (at > now) errors += ValidationError.TIME_IN_FUTURE
        return errors
    }
}

public object BabyProfileValidator {
    /** Name must not be blank, birth date not after [today]; optional birth values must be plausible. */
    public fun validate(
        baby: Baby,
        today: LocalDate,
    ): Set<ValidationError> = validate(baby.name, baby.birthDate, today, baby.birthWeightGrams, baby.birthLengthMm)

    public fun validate(
        name: String,
        birthDate: LocalDate,
        today: LocalDate,
        birthWeightGrams: Int? = null,
        birthLengthMm: Int? = null,
    ): Set<ValidationError> {
        val errors = mutableSetOf<ValidationError>()
        if (name.isBlank()) errors += ValidationError.NAME_BLANK
        if (birthDate > today) errors += ValidationError.BIRTH_DATE_IN_FUTURE
        if (birthWeightGrams.isOutside(InputLimits.WeightGrams)) errors += ValidationError.WEIGHT_OUT_OF_RANGE
        if (birthLengthMm.isOutside(InputLimits.LengthMm)) errors += ValidationError.LENGTH_OUT_OF_RANGE
        return errors
    }
}

private fun Int?.isOutside(range: IntRange): Boolean = this != null && this !in range
