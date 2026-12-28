package io.github.smellouk.littlebloom.feature.settings

import io.github.smellouk.littlebloom.core.domain.common.ValidationError
import io.github.smellouk.littlebloom.core.domain.validation.BabyProfileValidator
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.UsMeasure
import io.github.smellouk.littlebloom.feature.growth.common.normalizedDecimal
import io.github.smellouk.littlebloom.feature.growth.formatInput
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

enum class WeightUnit { KG, G }

/** Problems shown inline under the profile fields. Input plausibility only, never medical. */
enum class BabyFormError {
    NAME_BLANK,
    BIRTH_DATE_MISSING,
    BIRTH_DATE_IN_FUTURE,
    WEIGHT_INVALID,
    LENGTH_INVALID,
}

/**
 * Baby profile form (onboarding step 4 and Settings → Baby). Raw text as typed; parsed on validate.
 *
 * @param showAllErrors set when the user pressed Continue/Save: errors of untouched fields show too.
 */
data class BabyProfileFormState(
    val name: String = "",
    val birthDate: LocalDate? = null,
    val weight: String = "",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val length: String = "",
    /** Display colour (only offered with two or more babies, PRD FR-25). */
    val color: BabyColor = BabyColor.LAVENDER,
    val nameTouched: Boolean = false,
    val showAllErrors: Boolean = false,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
) {
    /** Nothing typed or picked yet. */
    fun isBlank(): Boolean = name.isBlank() && birthDate == null && weight.isBlank() && length.isBlank()

    /** Errors to display now (SCREENS.md §1: only after the field was touched or Continue pressed). */
    fun visibleErrors(today: LocalDate): Set<BabyFormError> {
        val errors = errors(today)
        if (showAllErrors) return errors
        return errors.filterTo(mutableSetOf()) { error ->
            when (error) {
                BabyFormError.NAME_BLANK -> nameTouched
                BabyFormError.BIRTH_DATE_MISSING -> false
                BabyFormError.BIRTH_DATE_IN_FUTURE -> true
                BabyFormError.WEIGHT_INVALID -> weight.isNotBlank()
                BabyFormError.LENGTH_INVALID -> length.isNotBlank()
            }
        }
    }

    fun errors(today: LocalDate): Set<BabyFormError> {
        val errors = mutableSetOf<BabyFormError>()
        val weightGrams = parseWeightGrams()
        val lengthMm = parseLengthMm()
        if (weight.isNotBlank() && weightGrams == null) errors += BabyFormError.WEIGHT_INVALID
        if (length.isNotBlank() && lengthMm == null) errors += BabyFormError.LENGTH_INVALID
        if (birthDate == null) errors += BabyFormError.BIRTH_DATE_MISSING
        val domainErrors =
            BabyProfileValidator.validate(
                name = name,
                birthDate = birthDate ?: today,
                today = today,
                birthWeightGrams = weightGrams,
                birthLengthMm = lengthMm,
            )
        domainErrors.forEach { error ->
            when (error) {
                ValidationError.NAME_BLANK -> errors += BabyFormError.NAME_BLANK
                ValidationError.BIRTH_DATE_IN_FUTURE -> errors += BabyFormError.BIRTH_DATE_IN_FUTURE
                ValidationError.WEIGHT_OUT_OF_RANGE -> errors += BabyFormError.WEIGHT_INVALID
                ValidationError.LENGTH_OUT_OF_RANGE -> errors += BabyFormError.LENGTH_INVALID
                else -> Unit
            }
        }
        return errors
    }

    /** The profile to save, or `null` while invalid. Keeps [id] when editing. */
    fun toBaby(
        id: RecordId,
        today: LocalDate,
    ): Baby? {
        if (errors(today).isNotEmpty()) return null
        return Baby(
            id = id,
            name = name.trim(),
            birthDate = birthDate ?: return null,
            birthWeightGrams = parseWeightGrams(),
            birthLengthMm = parseLengthMm(),
            color = color,
        )
    }

    fun parseWeightGrams(): Int? {
        val value = weight.toDecimalOrNull() ?: return null
        if (measurementSystem == MeasurementSystem.US) return (value * UsMeasure.POUND.baseUnits).roundToInt()
        return when (weightUnit) {
            WeightUnit.KG -> (value * GRAMS_PER_KG).roundToInt()
            WeightUnit.G -> value.roundToInt()
        }
    }

    fun parseLengthMm(): Int? =
        length.toDecimalOrNull()?.let {
            (
                it *
                    (
                        if (measurementSystem ==
                            MeasurementSystem.US
                        ) {
                            UsMeasure.INCH.baseUnits
                        } else {
                            MM_PER_CM.toDouble()
                        }
                    )
            ).roundToInt()
        }

    fun inSystem(system: MeasurementSystem, separator: Char): BabyProfileFormState {
        if (system == measurementSystem) return this

        fun converted(value: Int, us: UsMeasure, scale: Int): String =
            if (system == MeasurementSystem.US) {
                formatInput(us.thousandths(value), 3).replace('.', separator)
            } else {
                formatInput(value, scale).replace('.', separator)
            }
        return copy(
            measurementSystem = system,
            weightUnit = WeightUnit.KG,
            weight = parseWeightGrams()?.let { converted(it, UsMeasure.POUND, 3) } ?: weight,
            length = parseLengthMm()?.let { converted(it, UsMeasure.INCH, 1) } ?: length,
        )
    }

    companion object {
        private const val GRAMS_PER_KG = 1000
        private const val MM_PER_CM = 10

        /** Prefills the form from a saved profile (kg with up to 3 decimals, cm with 1). */
        fun from(
            baby: Baby?,
            decimalSeparator: Char,
            system: MeasurementSystem = MeasurementSystem.METRIC,
        ): BabyProfileFormState =
            if (baby == null) {
                BabyProfileFormState(measurementSystem = system)
            } else {
                BabyProfileFormState(
                    name = baby.name,
                    birthDate = baby.birthDate,
                    weight = baby.birthWeightGrams?.let { formatDecimal(it, GRAMS_PER_KG, decimalSeparator) }.orEmpty(),
                    weightUnit = WeightUnit.KG,
                    length = baby.birthLengthMm?.let { formatDecimal(it, MM_PER_CM, decimalSeparator) }.orEmpty(),
                    color = baby.color,
                ).inSystem(system, decimalSeparator)
            }

        private fun formatDecimal(
            value: Int,
            divisor: Int,
            separator: Char,
        ): String {
            val whole = value / divisor
            val fraction = value % divisor
            if (fraction == 0) return whole.toString()
            val digits = (divisor - 1).toString().length
            return "$whole$separator${fraction.toString().padStart(digits, '0').trimEnd('0')}"
        }
    }
}

/** Accepts both `,` and `.` as decimal separator (DESIGN_SYSTEM.md §8.14). */
private fun String.toDecimalOrNull(): Double? =
    normalizedDecimal()
        .takeIf { it.isNotEmpty() && it.count { c -> c == '.' } <= 1 && it.all { c -> c.isDigit() || c == '.' } }
        ?.toDoubleOrNull()
