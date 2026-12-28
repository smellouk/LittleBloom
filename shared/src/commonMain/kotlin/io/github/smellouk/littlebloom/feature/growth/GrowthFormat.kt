package io.github.smellouk.littlebloom.feature.growth

import androidx.compose.runtime.Composable
import io.github.smellouk.littlebloom.LocalMeasurementSystem
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.UsMeasure
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.growth_row_head
import io.github.smellouk.littlebloom.resources.growth_row_length
import io.github.smellouk.littlebloom.resources.growth_row_weight
import io.github.smellouk.littlebloom.resources.growth_unit_cm
import io.github.smellouk.littlebloom.resources.growth_unit_g
import io.github.smellouk.littlebloom.resources.growth_unit_kg
import io.github.smellouk.littlebloom.resources.units_in
import io.github.smellouk.littlebloom.resources.units_lb
import org.jetbrains.compose.resources.stringResource

/** Unit labels for one composition. */
internal data class GrowthUnits(
    val kg: String,
    val g: String,
    val cm: String,
    /** "Weight: %1$s", "Length: %1$s", "Head circumference: %1$s". */
    val weightRow: String,
    val lengthRow: String,
    val headRow: String,
    val us: Boolean = false,
    val lb: String = "",
    val inch: String = "",
)

@Composable
internal fun rememberGrowthUnits(): GrowthUnits =
    GrowthUnits(
        us = LocalMeasurementSystem.current == MeasurementSystem.US,
        lb = stringResource(Res.string.units_lb),
        inch = stringResource(Res.string.units_in),
        kg = stringResource(Res.string.growth_unit_kg),
        g = stringResource(Res.string.growth_unit_g),
        cm = stringResource(Res.string.growth_unit_cm),
        weightRow = stringResource(Res.string.growth_row_weight),
        lengthRow = stringResource(Res.string.growth_row_length),
        headRow = stringResource(Res.string.growth_row_head),
    )

/** "4,21 kg" (2 decimals, DESIGN_SYSTEM.md §9.3). */
internal fun LbFormats.weight(
    grams: Int,
    units: GrowthUnits,
): String =
    if (units.us) {
        "${decimal(
            UsMeasure.POUND.thousandths(grams),
            3,
            2,
        )} ${units.lb}"
    } else {
        "${decimal(grams, 3, 2)} ${units.kg}"
    }

/** "54 cm" or "54,5 cm". */
internal fun LbFormats.length(
    mm: Int,
    units: GrowthUnits,
): String =
    if (units.us) {
        "${decimal(
            UsMeasure.INCH.thousandths(mm),
            3,
            2,
        )} ${units.inch}"
    } else {
        "${decimal(mm, 1, if (mm % 10 == 0) 0 else 1)} ${units.cm}"
    }

/** "+160 g" / "−40 g" — a plain difference, no colour, no judgement. */
internal fun LbFormats.weightDifference(
    grams: Int,
    units: GrowthUnits,
): String {
    val sign =
        when {
            grams > 0 -> "+"
            grams < 0 -> "−"
            else -> "±"
        }
    if (units.us) return sign + weight(kotlin.math.abs(grams), units)
    return "$sign${kotlin.math.abs(grams)} ${units.g}"
}

/** One labelled line per recorded value: "Weight: 4,21 kg", "Length: 54 cm", "Head circumference: 37 cm". */
internal fun LbFormats.measurementLines(
    row: MeasurementRow,
    units: GrowthUnits,
): List<String> =
    listOfNotNull(
        row.weightGrams?.let { fill(units.weightRow, weight(it, units)) },
        row.lengthMm?.let { fill(units.lengthRow, length(it, units)) },
        row.headCircumferenceMm?.let { fill(units.headRow, length(it, units)) },
    )

/** A chart value in display units: kg for weight, cm for lengths. */
internal fun GrowthMetric.display(value: Int): Float =
    when (this) {
        GrowthMetric.WEIGHT -> value / 1000f
        GrowthMetric.LENGTH, GrowthMetric.HEAD -> value / 10f
    }

internal fun LbFormats.metricValue(
    metric: GrowthMetric,
    value: Int,
    units: GrowthUnits,
): String = if (metric == GrowthMetric.WEIGHT) weight(value, units) else length(value, units)
