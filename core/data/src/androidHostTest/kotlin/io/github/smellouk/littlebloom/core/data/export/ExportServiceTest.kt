package io.github.smellouk.littlebloom.core.data.export

import io.github.smellouk.littlebloom.core.data.TempDirs
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.data.berlin
import io.github.smellouk.littlebloom.core.data.englishReportStrings
import io.github.smellouk.littlebloom.core.data.inMemoryDatabase
import io.github.smellouk.littlebloom.core.data.repository.AttachmentFiles
import io.github.smellouk.littlebloom.core.data.repository.SqlDiaperRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlFeedingRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlMeasurementRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlObservationRepository
import io.github.smellouk.littlebloom.core.data.repository.SqlSleepRepository
import io.github.smellouk.littlebloom.core.domain.backup.BackupResult
import io.github.smellouk.littlebloom.core.domain.backup.ExportFormat
import io.github.smellouk.littlebloom.core.domain.backup.ExportSection
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ExportServiceTest {
    private val temp = TempDirs()
    private val db = inMemoryDatabase()
    private val clock = TestClock(Instant.parse("2026-02-01T12:00:00Z"))

    init {
        // Every table belongs to a named baby; these tests export the single baby "Mila".
        db.babyQueries.upsert(
            id = FixtureBabyId.value,
            name = "Mila",
            birth_date = "2026-01-01",
            birth_weight_g = null,
            birth_length_mm = null,
            color = null,
            archived_at = null,
            position = 0,
            now = 0,
        )
    }

    @AfterTest
    fun tearDown() = temp.close()

    private fun TestScope.dispatchers() = TestDispatchers(UnconfinedTestDispatcher(testScheduler))

    private fun TestScope.service() =
        ExportServiceImpl(db, temp.dirs, clock, berlin, dispatchers()) { englishReportStrings }

    private suspend fun TestScope.seed() {
        val d = dispatchers()
        val feedings = SqlFeedingRepository(db, clock, d)
        // 23:50 UTC on Jan 14 is 00:50 local (Berlin, UTC+1) on Jan 15: inside the range.
        feedings.upsert(
            Feeding(
                RecordId("f1"),
                FixtureBabyId,
                Instant.parse("2026-01-14T23:50:00Z"),
                Instant.parse("2026-01-15T00:15:00Z"),
                12.minutes + 5.seconds,
                8.minutes,
                note = "spit up, then \"calm\"",
            ),
        )
        // 22:59 UTC on Jan 14 is 23:59 local on Jan 14: outside the range.
        feedings.upsert(
            Feeding(
                RecordId("f0"),
                FixtureBabyId,
                Instant.parse("2026-01-14T22:59:00Z"),
                Instant.parse("2026-01-14T23:10:00Z"),
            ),
        )
        feedings.upsert(Feeding(RecordId("f2"), FixtureBabyId, Instant.parse("2026-01-15T10:00:00Z"), note = "=cmd()"))
        SqlDiaperRepository(
            db,
            clock,
            d,
        ).upsert(Diaper(RecordId("d1"), FixtureBabyId, Instant.parse("2026-01-15T07:00:00Z"), DiaperKind.BOTH))
        SqlSleepRepository(db, clock, d).upsert(
            Sleep(
                RecordId("s1"),
                FixtureBabyId,
                Instant.parse("2026-01-15T22:30:00Z"),
                Instant.parse("2026-01-16T01:00:00Z"),
            ),
        )
        SqlMeasurementRepository(db, clock, d).upsert(
            Measurement(
                RecordId("m1"),
                FixtureBabyId,
                Instant.parse("2026-01-15T09:00:00Z"),
                weightGrams = 3650,
                lengthMm = 520,
            ),
        )
        SqlObservationRepository(db, AttachmentFiles(temp.dirs), clock, d).upsert(
            Observation(
                RecordId("o1"),
                FixtureBabyId,
                Instant.parse("2026-01-15T09:30:00Z"),
                ObservationCategory.NOISY_BREATHING,
                "Stridor, laut; Grüße",
            ),
        )
    }

    @Test
    fun csv_allSections_writesBomSectionsLocalTimesAndEscapes() =
        runTest {
            seed()
            val result =
                service().export(
                    ExportFormat.CSV,
                    ExportSection.entries.toSet(),
                    LocalDate(2026, 1, 15),
                    LocalDate(2026, 1, 15),
                )

            assertIs<BackupResult.Success>(result)
            assertEquals("littlebloom-export-2026-01-15_2026-01-15.csv", result.fileName)
            val bytes = File(result.path).readBytes()
            assertEquals(listOf(0xEF, 0xBB, 0xBF), bytes.take(3).map { it.toInt() and 0xFF })
            val expected =
                listOf(
                    "Little Bloom — not a medical device",
                    "Period,2026-01-15 – 2026-01-15",
                    "",
                    "Feeding · Mila",
                    "Date,Start,End,Left,Right,Total,Note",
                    "2026-01-15,00:50,01:15,0:12:05,0:08:00,0:20:05,\"spit up, then \"\"calm\"\"\"",
                    // No side chosen yet: the total is the elapsed time, as in the summaries.
                    "2026-01-15,11:00,running,0:00:00,0:00:00,410:00:00,'=cmd()",
                    "",
                    "Diapers · Mila",
                    "Date,Time,Type,Note",
                    "2026-01-15,08:00,Both,",
                    "",
                    "Sleep · Mila",
                    "Date,Start,End,Duration,Note",
                    "2026-01-15,23:30,2026-01-16 02:00,2:30:00,",
                    "",
                    "Growth · Mila",
                    "Date,Time,Weight (g),Length (mm),Head (mm),Note",
                    "2026-01-15,10:00,3650,520,,",
                    "",
                    "Symptoms · Mila",
                    "Date,Time,Category,Description,Note,Attachments",
                    "2026-01-15,10:30,Noisy breathing,\"Stridor, laut; Grüße\",,0",
                    "",
                ).joinToString("\r\n")
            assertEquals(expected, bytes.decodeToString().removePrefix("\uFEFF"))
        }

    @Test
    fun csv_feedingWithoutChosenSide_totalIsTheRecordedDuration() =
        runTest {
            SqlFeedingRepository(db, clock, dispatchers()).upsert(
                Feeding(
                    RecordId("f"),
                    FixtureBabyId,
                    Instant.parse("2026-01-15T08:00:00Z"),
                    Instant.parse("2026-01-15T08:25:30Z"),
                ),
            )
            val result =
                service().export(
                    ExportFormat.CSV,
                    setOf(ExportSection.FEEDING),
                    LocalDate(2026, 1, 15),
                    LocalDate(2026, 1, 15),
                )

            assertIs<BackupResult.Success>(result)
            assertTrue(File(result.path).readText().contains("\r\n2026-01-15,09:00,09:25,0:00:00,0:00:00,0:25:30,\r\n"))
        }

    @Test
    fun csv_singleSection_onlyContainsThatSection() =
        runTest {
            seed()
            val result =
                service().export(
                    ExportFormat.CSV,
                    setOf(ExportSection.DIAPERS),
                    LocalDate(2026, 1, 1),
                    LocalDate(2026, 1, 31),
                )
            assertIs<BackupResult.Success>(result)
            val text = File(result.path).readText()
            assertTrue(text.contains("\r\nDiapers · Mila\r\n"))
            assertFalse(text.contains("Feeding"))
        }

    @Test
    fun csv_twoBabies_allBabiesHaveOwnSectionsAndOneBabyOnlyItsOwn() =
        runTest {
            seed()
            db.babyQueries.upsert(
                id = SecondBabyId.value,
                name = "Leo",
                birth_date = "2026-01-01",
                birth_weight_g = null,
                birth_length_mm = null,
                color = null,
                archived_at = null,
                position = 1,
                now = 0,
            )
            SqlDiaperRepository(db, clock, dispatchers())
                .upsert(
                    Diaper(RecordId("d-leo"), SecondBabyId, Instant.parse("2026-01-15T09:15:00Z"), DiaperKind.DIRTY),
                )
            val all =
                File(
                    (
                        service().export(
                            ExportFormat.CSV,
                            setOf(ExportSection.DIAPERS),
                            LocalDate(2026, 1, 1),
                            LocalDate(2026, 1, 31),
                        ) as BackupResult.Success
                    ).path,
                ).readText()
            assertTrue(all.contains("\r\nDiapers · Mila\r\nDate,Time,Type,Note\r\n2026-01-15,08:00,Both,\r\n"))
            assertTrue(all.contains("\r\nDiapers · Leo\r\nDate,Time,Type,Note\r\n2026-01-15,10:15,Dirty,\r\n"))

            val leoOnly =
                File(
                    (
                        service().export(
                            ExportFormat.CSV,
                            setOf(ExportSection.DIAPERS),
                            LocalDate(2026, 1, 1),
                            LocalDate(2026, 1, 31),
                            englishReportStrings,
                            SecondBabyId,
                        ) as BackupResult.Success
                    ).path,
                ).readText()
            assertTrue(leoOnly.contains("Diapers · Leo"))
            assertFalse(leoOnly.contains("Mila"))
            assertFalse(leoOnly.contains("Both"))
        }

    @Test
    fun pdf_writesValidLookingDocumentWithHeaderLine() =
        runTest {
            seed()
            val result =
                service().export(
                    ExportFormat.PDF,
                    ExportSection.entries.toSet(),
                    LocalDate(2026, 1, 1),
                    LocalDate(2026, 1, 31),
                )

            assertIs<BackupResult.Success>(result)
            val text = String(File(result.path).readBytes(), Charsets.ISO_8859_1)
            assertTrue(text.startsWith("%PDF-1.4"))
            assertTrue(text.trimEnd().endsWith("%%EOF"))
            // "—" is WinAnsi 0x97, written as an octal escape.
            assertTrue(text.contains("(Little Bloom \\227 not a medical device) Tj"))
            assertTrue(text.contains("(Feeding \\267 Mila) Tj"))
            assertTrue(text.contains("Gr\\374\\337e"))
            val xref = text.substringAfter("startxref\n").substringBefore("\n").toInt()
            assertTrue(text.substring(xref).startsWith("xref"))
        }

    @Test
    fun pdf_manyRows_spillsOntoSeveralPages() =
        runTest {
            val d = dispatchers()
            val diapers = SqlDiaperRepository(db, clock, d)
            repeat(200) {
                diapers.upsert(
                    Diaper(
                        RecordId("d$it"),
                        FixtureBabyId,
                        Instant.parse("2026-01-15T00:00:00Z") + (it * 5).minutes,
                        DiaperKind.WET,
                    ),
                )
            }
            val result =
                service().export(
                    ExportFormat.PDF,
                    setOf(ExportSection.DIAPERS),
                    LocalDate(2026, 1, 15),
                    LocalDate(2026, 1, 16),
                )
            assertIs<BackupResult.Success>(result)
            val text = String(File(result.path).readBytes(), Charsets.ISO_8859_1)
            val pages = Regex("/Count (\\d+)").find(text)!!.groupValues[1].toInt()
            assertTrue(pages >= 4, "pages=$pages")
            assertTrue(text.contains("(Page 4) Tj"))
        }

    @Test
    fun wrap_longWordsAreSplitAndWordsKeptTogether() {
        assertEquals(listOf("hello", "world"), PdfWriter.wrap("hello world", 8))
        assertEquals(listOf("abcd", "efgh", "ij"), PdfWriter.wrap("abcdefghij", 4))
        assertEquals(listOf(""), PdfWriter.wrap("", 4))
    }

    @Test
    fun pdf_rowTallerThanAPage_isSplitAcrossPagesWithoutLosingText() =
        runTest {
            val description = (1..3000).joinToString(" ") { "w$it" } + " LASTWORD"
            SqlObservationRepository(db, AttachmentFiles(temp.dirs), clock, dispatchers()).upsert(
                Observation(
                    RecordId("o1"),
                    FixtureBabyId,
                    Instant.parse("2026-01-15T09:30:00Z"),
                    ObservationCategory.CHOKING,
                    description,
                ),
            )
            val result =
                service().export(
                    ExportFormat.PDF,
                    setOf(ExportSection.SYMPTOMS),
                    LocalDate(2026, 1, 15),
                    LocalDate(2026, 1, 15),
                )

            assertIs<BackupResult.Success>(result)
            val text = String(File(result.path).readBytes(), Charsets.ISO_8859_1)
            assertTrue(Regex("/Count (\\d+)").find(text)!!.groupValues[1].toInt() >= 2)
            assertTrue(text.contains("LASTWORD"))
            val ys = Regex(" (-?[0-9.]+) Td ").findAll(text).map { it.groupValues[1].toDouble() }.toList()
            assertTrue(ys.all { it >= 36.0 }, "text below bottom margin: ${ys.filter { it < 36.0 }}")
        }
}
