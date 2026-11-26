package io.github.smellouk.littlebloom.core.data.export

import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.db.toModel
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.data.io.Files
import io.github.smellouk.littlebloom.core.domain.backup.BackupError
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.domain.backup.ExportService
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.model.RecordId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlin.time.Clock

/**
 * Unencrypted CSV/PDF exports into the app cache. CSV: one file, sections one after another
 * (see [CsvWriter]) rather than a zip. Lists are chronological (oldest first) within the
 * inclusive local-date range.
 *
 * Each baby gets its own tables, titled with the baby's name ("Feeding · Mila"), in display order;
 * a table only ever holds one baby's records.
 */
internal class ExportServiceImpl(
    private val db: LittleBloomDatabase,
    private val dirs: DataDirectories,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
    private val dispatchers: DispatcherProvider,
    private val strings: ReportStringsProvider,
) : ExportService {
    override suspend fun export(
        format: ExportFormat,
        sections: Set<ExportSection>,
        from: LocalDate,
        to: LocalDate,
        babyId: RecordId?,
    ): BackupResult = export(format, sections, from, to, strings.current(), babyId)

    suspend fun export(
        format: ExportFormat,
        sections: Set<ExportSection>,
        from: LocalDate,
        to: LocalDate,
        strings: ReportStrings,
        babyId: RecordId? = null,
    ): BackupResult =
        withContext(dispatchers.io) {
            var temp: Path? = null
            try {
                if (sections.isEmpty() || to < from) return@withContext BackupResult.Failure(BackupError.IO_ERROR)
                val tz = timeZone.current()
                val start = from.atStartOfDayIn(tz).toEpochMilliseconds()
                val end = to.plus(DatePeriod(days = 1)).atStartOfDayIn(tz).toEpochMilliseconds()
                val babies =
                    db.babyQueries
                        .selectAllLive()
                        .executeAsList()
                        .filter { babyId == null || it.id == babyId.value }
                if (babies.isEmpty()) return@withContext BackupResult.Failure(BackupError.IO_ERROR)
                val builder = ReportTableBuilder(strings, tz, clock.now())
                val tables =
                    babies.flatMap { baby ->
                        builder
                            .build(sections, load(baby.id, sections, start, end))
                            .map { it.copy(title = "${it.title} · ${baby.name}") }
                    }
                val period = "$from – $to"
                val (bytes, extension) =
                    when (format) {
                        ExportFormat.CSV -> CsvWriter.write(strings, period, tables).encodeToByteArray() to "csv"
                        ExportFormat.PDF -> PdfWriter.write(strings, period, tables) to "pdf"
                    }
                val dir = Files.ensureDir(dirs.exportOut)
                val fileName = "littlebloom-export-${from}_$to.$extension"
                val target = Path(dir, fileName)
                val partial = Path(dir, "$fileName.tmp").also { temp = it }
                Files.sink(partial).buffered().use { it.write(bytes) }
                Files.move(partial, target)
                temp = null
                BackupResult.Success(target.toString(), fileName)
            } catch (e: CancellationException) {
                temp?.let { runCatching { Files.delete(it) } }
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                // Never leave a half-written plaintext report behind.
                temp?.let { runCatching { Files.delete(it) } }
                BackupResult.Failure(BackupError.IO_ERROR)
            }
        }

    private fun load(
        babyId: String,
        sections: Set<ExportSection>,
        from: Long,
        to: Long,
    ): ExportRecords =
        db.transactionWithResult {
            val attachments =
                if (ExportSection.SYMPTOMS in sections) {
                    db.attachmentQueries.selectAllLive().executeAsList().groupBy(
                        { it.observation_id },
                        { it.toModel() },
                    )
                } else {
                    emptyMap()
                }
            ExportRecords(
                feedings =
                    if (ExportSection.FEEDING in sections) {
                        db.feedingQueries
                            .selectBetween(babyId, from, to)
                            .executeAsList()
                            .map { it.toModel() }
                            .reversed()
                    } else {
                        emptyList()
                    },
                diapers =
                    if (ExportSection.DIAPERS in sections) {
                        db.diaperQueries
                            .selectBetween(babyId, from, to)
                            .executeAsList()
                            .map { it.toModel() }
                            .reversed()
                    } else {
                        emptyList()
                    },
                sleeps =
                    if (ExportSection.SLEEP in sections) {
                        db.sleepQueries
                            .selectOverlapping(
                                baby_id = babyId,
                                from = from,
                                to = to,
                            ).executeAsList()
                            .map { it.toModel() }
                            .reversed()
                    } else {
                        emptyList()
                    },
                measurements =
                    if (ExportSection.GROWTH in sections) {
                        db.measurementQueries
                            .selectBetween(babyId, from, to)
                            .executeAsList()
                            .map { it.toModel() }
                            .reversed()
                    } else {
                        emptyList()
                    },
                observations =
                    if (ExportSection.SYMPTOMS in sections) {
                        db.observationQueries
                            .selectBetween(babyId, from, to)
                            .executeAsList()
                            .map { it.toModel(attachments[it.id].orEmpty()) }
                            .reversed()
                    } else {
                        emptyList()
                    },
            )
        }
}
