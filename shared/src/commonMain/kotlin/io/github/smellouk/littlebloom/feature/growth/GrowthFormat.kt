package io.github.smellouk.littlebloom.feature.growth

import androidx.compose.runtime.Composable
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.fill
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.growth_head_value
import io.github.smellouk.littlebloom.resources.growth_unit_cm
import io.github.smellouk.littlebloom.resources.growth_unit_g
import io.github.smellouk.littlebloom.resources.growth_unit_kg
import org.jetbrains.compose.resources.stringResource

/** Unit labels for one composition. */
internal data class GrowthUnits(
    val kg: String,
    val g: String,
    val cm: String,
    /** e.g. "head %1$s". */
    val headTemplate: String,
)

@Composable
internal fun rememberGrowthUnits(): GrowthUnits =
    GrowthUnits(
        kg = stringResource(Res.string.growth_unit_kg),
        g = stringResource(Res.string.growth_unit_g),
        cm = stringResource(Res.string.growth_unit_cm),
        headTemplate = stringResource(Res.string.growth_head_value),
    )

/** "4,21 kg" (2 decimals, DESIGN_SYSTEM.md §9.3). */
internal fun LbFormats.weight(
    grams: Int,
    units: GrowthUnits,
): String = "${decimal(grams, 3, 2)} ${units.kg}"

/** "54 cm" or "54,5 cm". */
internal fun LbFormats.length(
    mm: Int,
    units: GrowthUnits,
): String = "${decimal(mm, 1, if (mm % 10 == 0) 0 else 1)} ${units.cm}"

/** "+160 g" / "−40 g" — a plain difference, no colour, no judgement. */
internal fun weightDifference(
    grams: Int,
    units: GrowthUnits,
): String {
    val sign =
        when {
            grams > 0 -> "+"
            grams < 0 -> "−"
            else -> "±"
        }
    return "$sign${kotlin.math.abs(grams)} ${units.g}"
}

/** "4,21 kg · 54 cm · 37 cm". */
internal fun LbFormats.measurementSummary(
    row: MeasurementRow,
    units: GrowthUnits,
): String =
    listOfNotNull(
        row.weightGrams?.let { weight(it, units) },
        row.lengthMm?.let { length(it, units) },
        row.headCircumferenceMm?.let { fill(units.headTemplate, length(it, units)) },
    ).joinToString(" · ")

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
