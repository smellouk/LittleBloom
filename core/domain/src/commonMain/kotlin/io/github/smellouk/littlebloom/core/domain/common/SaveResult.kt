package io.github.smellouk.littlebloom.core.domain.common

/** Result of a use case that validates input before saving it. */
public sealed interface SaveResult<out T> {
    public data class Saved<out T>(
        val value: T,
    ) : SaveResult<T>

    public data class Invalid(
        val errors: Set<ValidationError>,
    ) : SaveResult<Nothing>
}

/**
 * Input problems the UI maps to inline messages. These are input-plausibility checks only; they never
 * express a medical judgement.
 */
public enum class ValidationError {
    INVALID_BOTTLE_AMOUNT,
    START_IN_FUTURE,
    END_IN_FUTURE,
    END_BEFORE_START,
    END_NOT_AFTER_START,
    NEGATIVE_DURATION,
    ANOTHER_SESSION_RUNNING,
    NOT_FOUND,
    TIME_IN_FUTURE,
    NO_MEASUREMENT_VALUE,
    WEIGHT_OUT_OF_RANGE,
    LENGTH_OUT_OF_RANGE,
    HEAD_CIRCUMFERENCE_OUT_OF_RANGE,
    NAME_BLANK,
    BIRTH_DATE_IN_FUTURE,
}
