package io.github.smellouk.littlebloom.core.data.export

import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.feeding.recordedDuration
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.model.UsMeasure
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

internal data class ReportTable(
    val title: String,
    val columns: List<String>,
    val rows: List<List<String>>,
)

internal class ExportRecords(
    val feedings: List<Feeding> = emptyList(),
    val diapers: List<Diaper> = emptyList(),
    val sleeps: List<Sleep> = emptyList(),
    val measurements: List<Measurement> = emptyList(),
    val observations: List<Observation> = emptyList(),
)

/** Turns records into plain tables: local time in [timeZone], ISO dates, no interpretation. */
internal class ReportTableBuilder(
    private val strings: ReportStrings,
    private val timeZone: TimeZone,
    private val now: Instant,
) {
    fun build(
        sections: Set<ExportSection>,
        records: ExportRecords,
    ): List<ReportTable> =
        ExportSection.entries.filter { it in sections }.map { section ->
            when (section) {
                ExportSection.FEEDING -> feedings(records.feedings)
                ExportSection.DIAPERS -> diapers(records.diapers)
                ExportSection.SLEEP -> sleeps(records.sleeps)
                ExportSection.GROWTH -> growth(records.measurements)
                ExportSection.SYMPTOMS -> symptoms(records.observations)
            }
        }

    private fun feedings(items: List<Feeding>) =
        with(strings) {
            val hasBottles = items.any { it.bottle != null }
            ReportTable(
                sectionFeeding,
                listOf(columnDate, columnStart, columnEnd, columnLeft, columnRight, columnTotal, columnNote) +
                    listOfNotNull(bottleLabel.takeIf { hasBottles }),
                items.map {
                    val start = local(it.startedAt)
                    val bottle = it.bottle
                    listOf(
                        date(start),
                        time(start),
                        if (bottle == null) endLabel(start, it.endedAt) else "",
                        if (bottle == null) duration(it.durationOn(BreastSide.LEFT, now)) else "",
                        if (bottle == null) duration(it.durationOn(BreastSide.RIGHT, now)) else "",
                        if (bottle == null) duration(it.recordedDuration(now)) else "",
                        it.note.orEmpty(),
                    ) +
                        if (hasBottles) {
                            listOf(
                                bottle
                                    ?.let { b ->
                                        listOfNotNull(
                                            "${b.amount.toString().removeSuffix(".0")} ${bottleUnits.getValue(b.unit)}",
                                            milkTypes[b.milk],
                                        ).joinToString(" · ")
                                    }.orEmpty(),
                            )
                        } else {
                            emptyList()
                        }
                },
            )
        }

    private fun diapers(items: List<Diaper>) =
        with(strings) {
            ReportTable(
                sectionDiapers,
                listOf(columnDate, columnTime, columnType, columnNote),
                items.map {
                    val at = local(it.at)
                    listOf(date(at), time(at), diaperKinds[it.kind] ?: it.kind.name, it.note.orEmpty())
                },
            )
        }

    private fun sleeps(items: List<Sleep>) =
        with(strings) {
            ReportTable(
                sectionSleep,
                listOf(columnDate, columnStart, columnEnd, columnDuration, columnNote),
                items.map {
                    val start = local(it.startedAt)
                    listOf(
                        date(start),
                        time(start),
                        endLabel(start, it.endedAt),
                        duration(it.duration(now)),
                        it.note.orEmpty(),
                    )
                },
            )
        }

    private fun exportValue(value: Int?, unit: UsMeasure): String =
        value
            ?.let {
                if (strings.measurementSystem == MeasurementSystem.US) {
                    (unit.thousandths(it) / 1000.0).toString().removeSuffix(".0")
                } else {
                    it.toString()
                }
            }.orEmpty()

    private fun growth(items: List<Measurement>) =
        with(strings) {
            ReportTable(
                sectionGrowth,
                listOf(
                    columnDate,
                    columnTime,
                    columnWeightGrams,
                    columnLengthMm,
                    columnHeadCircumferenceMm,
                    columnNote,
                ),
                items.map {
                    val at = local(it.at)
                    listOf(
                        date(at),
                        time(at),
                        exportValue(it.weightGrams, UsMeasure.POUND),
                        exportValue(it.lengthMm, UsMeasure.INCH),
                        exportValue(it.headCircumferenceMm, UsMeasure.INCH),
                        it.note.orEmpty(),
                    )
                },
            )
        }

    private fun symptoms(items: List<Observation>) =
        with(strings) {
            ReportTable(
                sectionSymptoms,
                listOf(columnDate, columnTime, columnCategory, columnDescription, columnNote, columnAttachments),
                items.map {
                    val at = local(it.at)
                    listOf(
                        date(at),
                        time(at),
                        observationCategories[it.category] ?: it.category.name,
                        it.description,
                        it.note.orEmpty(),
                        it.attachments.size.toString(),
                    )
                },
            )
        }

    private fun local(instant: Instant): LocalDateTime = instant.toLocalDateTime(timeZone)

    private fun endLabel(
        start: LocalDateTime,
        endedAt: Instant?,
    ): String {
        val end = endedAt?.let(::local) ?: return strings.running
        return if (end.date == start.date) time(end) else "${date(end)} ${time(end)}"
    }

    companion object {
        fun date(value: LocalDateTime): String = value.date.toString()

        fun time(value: LocalDateTime): String = "${pad(value.hour)}:${pad(value.minute)}"

        /** `h:mm:ss`, e.g. `0:12:05`. */
        fun duration(value: Duration): String {
            val total = value.inWholeSeconds.coerceAtLeast(0)
            return "${total / 3600}:${pad((total % 3600 / 60).toInt())}:${pad((total % 60).toInt())}"
        }

        private fun pad(n: Int) = n.toString().padStart(2, '0')
    }
}
