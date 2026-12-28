package io.github.smellouk.littlebloom.core.data.export

import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.ObservationCategory

/**
 * Every label used in CSV/PDF exports. Provided by the UI layer from its EN/DE string resources
 * (no user-facing text is hard-coded in core:data).
 */
public data class ReportStrings(
    /** Header line on every page, e.g. "Little Bloom — not a medical device". */
    val disclaimerLine: String,
    val reportTitle: String,
    /** Label before the date range, e.g. "Period". */
    val periodLabel: String,
    val pageLabel: String,
    val noEntries: String,
    /** Shown instead of an end time while a session is still running. */
    val running: String,
    val sectionFeeding: String,
    val sectionDiapers: String,
    val sectionSleep: String,
    val sectionGrowth: String,
    val sectionSymptoms: String,
    val bottleLabel: String,
    val bottleUnits: Map<BottleUnit, String>,
    val milkTypes: Map<MilkType, String>,
    val columnDate: String,
    val columnTime: String,
    val columnStart: String,
    val columnEnd: String,
    val columnLeft: String,
    val columnRight: String,
    val columnTotal: String,
    val columnDuration: String,
    val columnType: String,
    val columnNote: String,
    val columnWeightGrams: String,
    val columnLengthMm: String,
    val columnHeadCircumferenceMm: String,
    val columnCategory: String,
    val columnDescription: String,
    val columnAttachments: String,
    val diaperKinds: Map<DiaperKind, String>,
    val observationCategories: Map<ObservationCategory, String>,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
)

/** Supplies [ReportStrings] in the current app language. Bound by the UI layer's DI module. */
public fun interface ReportStringsProvider {
    public suspend fun current(): ReportStrings
}
