package io.github.smellouk.littlebloom.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.github.smellouk.littlebloom.core.data.crypto.MasterKeyStore
import io.github.smellouk.littlebloom.core.data.db.LittleBloomDatabase
import io.github.smellouk.littlebloom.core.data.export.ReportStrings
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.datetime.TimeZone
import java.io.File
import java.security.SecureRandom
import kotlin.io.path.createTempDirectory

class TestDispatchers(
    dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

class InMemoryMasterKeyStore : MasterKeyStore {
    private val keys = mutableMapOf<String, ByteArray>()

    override fun getOrCreateKey(alias: String): ByteArray =
        keys.getOrPut(alias) { ByteArray(32).also { SecureRandom().nextBytes(it) } }.copyOf()
}

fun inMemoryDatabase(): LittleBloomDatabase {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    LittleBloomDatabase.Schema.create(driver)
    return LittleBloomDatabase(driver)
}

val berlin: TimeZoneProvider = TimeZoneProvider { TimeZone.of("Europe/Berlin") }

class TempDirs : AutoCloseable {
    val root: File = createTempDirectory("lb-data-test").toFile()
    val dirs = DataDirectories(filesDir = File(root, "files").path, cacheDir = File(root, "cache").path)

    fun file(
        name: String,
        bytes: ByteArray,
    ): File = File(root, name).apply { writeBytes(bytes) }

    override fun close() {
        root.deleteRecursively()
    }
}

fun randomBytes(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }

val englishReportStrings =
    ReportStrings(
        disclaimerLine = "Little Bloom — not a medical device",
        reportTitle = "Little Bloom report",
        periodLabel = "Period",
        pageLabel = "Page",
        noEntries = "No entries",
        running = "running",
        sectionFeeding = "Feeding",
        sectionDiapers = "Diapers",
        sectionSleep = "Sleep",
        sectionGrowth = "Growth",
        sectionSymptoms = "Symptoms",
        bottleLabel = "Bottle",
        bottleUnits = mapOf(BottleUnit.ML to "mL", BottleUnit.US_FL_OZ to "US fl oz"),
        milkTypes = mapOf(MilkType.FORMULA to "Formula"),
        columnDate = "Date",
        columnTime = "Time",
        columnStart = "Start",
        columnEnd = "End",
        columnLeft = "Left",
        columnRight = "Right",
        columnTotal = "Total",
        columnDuration = "Duration",
        columnType = "Type",
        columnNote = "Note",
        columnWeightGrams = "Weight (g)",
        columnLengthMm = "Length (mm)",
        columnHeadCircumferenceMm = "Head (mm)",
        columnCategory = "Category",
        columnDescription = "Description",
        columnAttachments = "Attachments",
        diaperKinds = mapOf(DiaperKind.WET to "Wet", DiaperKind.DIRTY to "Dirty", DiaperKind.BOTH to "Both"),
        observationCategories = mapOf(ObservationCategory.NOISY_BREATHING to "Noisy breathing"),
    )
