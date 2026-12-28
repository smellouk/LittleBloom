package io.github.smellouk.littlebloom.core.model

import kotlin.math.roundToInt

public enum class MeasurementSystem {
    METRIC,
    US,
    ;

    public val bottleUnit: BottleUnit get() = if (this == US) BottleUnit.US_FL_OZ else BottleUnit.ML
}

/** Scaled to three decimal places so an edited input round-trips to the original gram or millimetre. */
public enum class UsMeasure(public val baseUnits: Double) {
    POUND(453.59237),
    INCH(25.4),
    ;

    public fun thousandths(value: Int): Int = (value * 1000.0 / baseUnits).roundToInt()

    public fun toBase(thousandths: Int): Int = (thousandths * baseUnits / 1000.0).roundToInt()
}
