package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.data.backup.RestoreRecovery
import io.github.smellouk.littlebloom.core.data.export.ReportStrings
import io.github.smellouk.littlebloom.core.data.export.ReportStringsProvider
import io.github.smellouk.littlebloom.core.data.io.DataDirectories
import io.github.smellouk.littlebloom.core.domain.backup.RestoreResult
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.backup.BackupViewModel
import io.github.smellouk.littlebloom.feature.backup.ExportViewModel
import io.github.smellouk.littlebloom.feature.backup.RestoreUndo
import io.github.smellouk.littlebloom.feature.growth.GrowthViewModel
import io.github.smellouk.littlebloom.feature.growth.MeasurementEditViewModel
import io.github.smellouk.littlebloom.feature.growth.common.TempFiles
import io.github.smellouk.littlebloom.feature.sleep.SleepEditViewModel
import io.github.smellouk.littlebloom.feature.sleep.SleepHistoryViewModel
import io.github.smellouk.littlebloom.feature.sleep.SleepViewModel
import io.github.smellouk.littlebloom.feature.symptoms.ObservationDetailViewModel
import io.github.smellouk.littlebloom.feature.symptoms.ObservationEditViewModel
import io.github.smellouk.littlebloom.feature.symptoms.ObservationInfoNotice
import io.github.smellouk.littlebloom.feature.symptoms.SymptomsListViewModel
import io.github.smellouk.littlebloom.feature.symptoms.label
import io.github.smellouk.littlebloom.feature.symptoms.media.symptomsMediaModule
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.report_col_attachments
import io.github.smellouk.littlebloom.resources.report_col_category
import io.github.smellouk.littlebloom.resources.report_col_date
import io.github.smellouk.littlebloom.resources.report_col_description
import io.github.smellouk.littlebloom.resources.report_col_duration
import io.github.smellouk.littlebloom.resources.report_col_end
import io.github.smellouk.littlebloom.resources.report_col_head
import io.github.smellouk.littlebloom.resources.report_col_left
import io.github.smellouk.littlebloom.resources.report_col_length
import io.github.smellouk.littlebloom.resources.report_col_note
import io.github.smellouk.littlebloom.resources.report_col_right
import io.github.smellouk.littlebloom.resources.report_col_start
import io.github.smellouk.littlebloom.resources.report_col_time
import io.github.smellouk.littlebloom.resources.report_col_total
import io.github.smellouk.littlebloom.resources.report_col_type
import io.github.smellouk.littlebloom.resources.report_col_weight
import io.github.smellouk.littlebloom.resources.report_diaper_both
import io.github.smellouk.littlebloom.resources.report_diaper_dirty
import io.github.smellouk.littlebloom.resources.report_diaper_wet
import io.github.smellouk.littlebloom.resources.report_disclaimer
import io.github.smellouk.littlebloom.resources.report_no_entries
import io.github.smellouk.littlebloom.resources.report_page
import io.github.smellouk.littlebloom.resources.report_period
import io.github.smellouk.littlebloom.resources.report_running
import io.github.smellouk.littlebloom.resources.report_section_diapers
import io.github.smellouk.littlebloom.resources.report_section_feeding
import io.github.smellouk.littlebloom.resources.report_section_growth
import io.github.smellouk.littlebloom.resources.report_section_sleep
import io.github.smellouk.littlebloom.resources.report_section_symptoms
import io.github.smellouk.littlebloom.resources.report_title
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.jetbrains.compose.resources.getString
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Koin bindings (ViewModels, UI-layer providers) owned by feature team C. */
internal val featureCModule: Module =
    module {
        includes(symptomsMediaModule())

        // Adapters from core:data to the feature-level ports (ViewModels only see core:domain + these).
        single<TempFiles> { get<DataDirectories>().let { CacheTempFiles(it.cacheDir, it.importCache) } }
        single<RestoreUndo> { RecoveryRestoreUndo(get()) }
        single<ReportStringsProvider> { ResourceReportStrings }

        single { ObservationInfoNotice() }
        viewModel { SymptomsListViewModel(get(), get(), get(), get(), get()) }
        viewModel { (id: RecordId?) ->
            ObservationEditViewModel(id, get(), get(), get(), get(), get(), get(), get(), get())
        }
        viewModel { (id: RecordId) -> ObservationDetailViewModel(id, get(), get(), get(), get(), get(), get()) }

        viewModel { GrowthViewModel(get(), get(), get()) }
        viewModel { (id: RecordId?) -> MeasurementEditViewModel(id, get(), get(), get(), get()) }

        viewModel { SleepViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { (id: RecordId?) -> SleepEditViewModel(id, get(), get(), get(), get(), get()) }
        viewModel { SleepHistoryViewModel(get(), get(), get(), get()) }

        viewModel { BackupViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
        viewModel { ExportViewModel(get(), get(), get(), get(), get(), get()) }
    }

/**
 * Scratch files under `cache/import/` (camera output, recordings, picked media and backups) until
 * they are encrypted or consumed. Deletes are limited to the app cache directory. "Delete all
 * data" also empties the directory.
 */
private class CacheTempFiles(
    private val cacheDir: String,
    private val dir: Path,
) : TempFiles {
    init {
        // Created eagerly and synchronously by AppStartup, before any screen can ask for a path:
        // nothing can be in flight yet, so drop plaintext leftovers (e.g. camera output or a
        // recording) of a process that died before encrypting them.
        runCatching {
            if (SystemFileSystem.exists(dir)) {
                SystemFileSystem.list(dir).forEach { SystemFileSystem.delete(it, mustExist = false) }
            }
        }
    }

    override fun newTempPath(extension: String): String {
        if (!SystemFileSystem.exists(dir)) SystemFileSystem.createDirectories(dir)
        val safeExtension = extension.filter { it.isLetterOrDigit() }.take(MAX_EXTENSION).ifEmpty { "bin" }
        return Path(dir, "${Uuid.random()}.$safeExtension").toString()
    }

    override fun delete(path: String) {
        val resolved = runCatching { SystemFileSystem.resolve(Path(path)).toString() }.getOrNull() ?: return
        val root = runCatching { SystemFileSystem.resolve(Path(cacheDir)).toString() }.getOrNull() ?: return
        if (resolved.startsWith("$root/")) SystemFileSystem.delete(Path(resolved), mustExist = false)
    }

    private companion object {
        const val MAX_EXTENSION = 8
    }
}

private class RecoveryRestoreUndo(
    private val recovery: RestoreRecovery,
) : RestoreUndo {
    override suspend fun lastSnapshotAt(): Instant? = recovery.lastSnapshotAt()

    override suspend fun undoLastRestore(): RestoreResult = recovery.undoLastRestore()
}

/** Export labels in the current app language, from strings_backup.xml / strings_symptoms.xml. */
private object ResourceReportStrings : ReportStringsProvider {
    override suspend fun current(): ReportStrings =
        ReportStrings(
            disclaimerLine = getString(Res.string.report_disclaimer),
            reportTitle = getString(Res.string.report_title),
            periodLabel = getString(Res.string.report_period),
            pageLabel = getString(Res.string.report_page),
            noEntries = getString(Res.string.report_no_entries),
            running = getString(Res.string.report_running),
            sectionFeeding = getString(Res.string.report_section_feeding),
            sectionDiapers = getString(Res.string.report_section_diapers),
            sectionSleep = getString(Res.string.report_section_sleep),
            sectionGrowth = getString(Res.string.report_section_growth),
            sectionSymptoms = getString(Res.string.report_section_symptoms),
            columnDate = getString(Res.string.report_col_date),
            columnTime = getString(Res.string.report_col_time),
            columnStart = getString(Res.string.report_col_start),
            columnEnd = getString(Res.string.report_col_end),
            columnLeft = getString(Res.string.report_col_left),
            columnRight = getString(Res.string.report_col_right),
            columnTotal = getString(Res.string.report_col_total),
            columnDuration = getString(Res.string.report_col_duration),
            columnType = getString(Res.string.report_col_type),
            columnNote = getString(Res.string.report_col_note),
            columnWeightGrams = getString(Res.string.report_col_weight),
            columnLengthMm = getString(Res.string.report_col_length),
            columnHeadCircumferenceMm = getString(Res.string.report_col_head),
            columnCategory = getString(Res.string.report_col_category),
            columnDescription = getString(Res.string.report_col_description),
            columnAttachments = getString(Res.string.report_col_attachments),
            diaperKinds =
                mapOf(
                    DiaperKind.WET to getString(Res.string.report_diaper_wet),
                    DiaperKind.DIRTY to getString(Res.string.report_diaper_dirty),
                    DiaperKind.BOTH to getString(Res.string.report_diaper_both),
                ),
            observationCategories = ObservationCategory.entries.associateWith { getString(it.label) },
        )
}
