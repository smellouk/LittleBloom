package io.github.smellouk.littlebloom.core.data.backup

import io.github.smellouk.littlebloom.core.data.db.Attachment
import io.github.smellouk.littlebloom.core.data.db.Baby
import io.github.smellouk.littlebloom.core.data.db.Diaper
import io.github.smellouk.littlebloom.core.data.db.Feeding
import io.github.smellouk.littlebloom.core.data.db.Measurement
import io.github.smellouk.littlebloom.core.data.db.Observation
import io.github.smellouk.littlebloom.core.data.db.Reminder_plan
import io.github.smellouk.littlebloom.core.data.db.Sleep
import io.github.smellouk.littlebloom.core.data.db.decodeFixedTimes
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * Versioned backup DTOs. They describe the data, not the DB rows: column renames don't change
 * the backup format. Bump DATA_VERSION (and migrate older DTOs forward on restore)
 * whenever a field's meaning changes or a required field is added.
 */

internal const val DATA_VERSION: Int = 1

@Serializable
internal data class BackupManifest(
    val formatVersion: Int,
    val dataVersion: Int,
    val schemaVersion: Long,
    val appVersion: String,
    val createdAt: Long,
    val counts: Map<String, Int>,
)

@Serializable
internal data class BackupData(
    val dataVersion: Int = DATA_VERSION,
    val babies: List<BabyDto> = emptyList(),
    val feedings: List<FeedingDto> = emptyList(),
    val diapers: List<DiaperDto> = emptyList(),
    val sleeps: List<SleepDto> = emptyList(),
    val measurements: List<MeasurementDto> = emptyList(),
    val observations: List<ObservationDto> = emptyList(),
    val attachments: List<AttachmentDto> = emptyList(),
    val reminderPlan: ReminderPlanDto? = null,
) {
    fun counts(): Map<String, Int> =
        mapOf(
            "babies" to babies.size,
            "feedings" to feedings.size,
            "diapers" to diapers.size,
            "sleeps" to sleeps.size,
            "measurements" to measurements.size,
            "observations" to observations.size,
            "attachments" to attachments.size,
        )

    /** Throws [IllegalArgumentException] if values can't be mapped back to the model. */
    fun validate() {
        val ids = HashSet<String>()

        fun unique(id: String) = require(SAFE_ID.matches(id) && ids.add(id)) { "invalid or duplicate id" }
        babies.forEach {
            unique(it.id)
            LocalDate.parse(it.birthDate)
        }
        feedings.forEach {
            unique(it.id)
            require(it.leftSeconds >= 0 && it.rightSeconds >= 0)
            it.activeSide?.let { s -> BreastSide.valueOf(s) }
        }
        diapers.forEach {
            unique(it.id)
            DiaperKind.valueOf(it.kind)
        }
        sleeps.forEach { unique(it.id) }
        measurements.forEach { unique(it.id) }
        val observationIds = observations.map { it.id }.toSet()
        observations.forEach {
            unique(it.id)
            ObservationCategory.valueOf(it.category)
        }
        attachments.forEach {
            unique(it.id)
            AttachmentKind.valueOf(it.kind)
            require(it.observationId in observationIds) { "orphan attachment" }
            require(it.sizeBytes >= 0)
            require(SHA256_HEX.matches(it.sha256))
        }
        reminderPlan?.let {
            IntervalAnchor.valueOf(it.intervalAnchor)
            decodeFixedTimes(it.fixedTimesJson)
        }
    }
}

private val SHA256_HEX = Regex("[0-9a-f]{64}")

// Ids end up in file names (attachments, cache copies): never allow path separators or dots.
private val SAFE_ID = Regex("[A-Za-z0-9-]{1,64}")

@Serializable
internal data class BabyDto(
    val id: String,
    val name: String,
    val birthDate: String,
    val birthWeightGrams: Long? = null,
    val birthLengthMm: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class FeedingDto(
    val id: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val leftSeconds: Long,
    val rightSeconds: Long,
    val activeSide: String? = null,
    val activeSideStartedAt: Long? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class DiaperDto(
    val id: String,
    val at: Long,
    val kind: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class SleepDto(
    val id: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class MeasurementDto(
    val id: String,
    val at: Long,
    val weightGrams: Long? = null,
    val lengthMm: Long? = null,
    val headCircumferenceMm: Long? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class ObservationDto(
    val id: String,
    val at: Long,
    val category: String,
    val description: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class AttachmentDto(
    val id: String,
    val observationId: String,
    val kind: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class ReminderPlanDto(
    val enabled: Boolean,
    val intervalMinutes: Long? = null,
    val intervalAnchor: String,
    val fixedTimesJson: String,
    val pausedUntil: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

internal fun Baby.toDto() = BabyDto(id, name, birth_date, birth_weight_g, birth_length_mm, created_at, updated_at)

internal fun BabyDto.toRow() = Baby(id, name, birthDate, birthWeightGrams, birthLengthMm, createdAt, updatedAt, null)

internal fun Feeding.toDto() =
    FeedingDto(
        id,
        started_at,
        ended_at,
        left_sec,
        right_sec,
        active_side,
        side_started_at,
        note,
        created_at,
        updated_at,
    )

internal fun FeedingDto.toRow() =
    Feeding(
        id,
        startedAt,
        endedAt,
        leftSeconds,
        rightSeconds,
        activeSide,
        activeSideStartedAt,
        note,
        createdAt,
        updatedAt,
        null,
    )

internal fun Diaper.toDto() = DiaperDto(id, at, kind, note, created_at, updated_at)

internal fun DiaperDto.toRow() = Diaper(id, at, kind, note, createdAt, updatedAt, null)

internal fun Sleep.toDto() = SleepDto(id, started_at, ended_at, note, created_at, updated_at)

internal fun SleepDto.toRow() = Sleep(id, startedAt, endedAt, note, createdAt, updatedAt, null)

internal fun Measurement.toDto() =
    MeasurementDto(id, at, weight_g, length_mm, head_circ_mm, note, created_at, updated_at)

internal fun MeasurementDto.toRow() =
    Measurement(id, at, weightGrams, lengthMm, headCircumferenceMm, note, createdAt, updatedAt, null)

internal fun Observation.toDto() = ObservationDto(id, at, category, description, note, created_at, updated_at)

internal fun ObservationDto.toRow() = Observation(id, at, category, description, note, createdAt, updatedAt, null)

internal fun Attachment.toDto() =
    AttachmentDto(
        id,
        observation_id,
        kind,
        mime,
        size_bytes,
        sha256,
        created_at,
        updated_at,
    )

internal fun AttachmentDto.toRow(fileName: String) =
    Attachment(id, observationId, kind, fileName, mimeType, sizeBytes, sha256, createdAt, updatedAt, null)

internal fun Reminder_plan.toDto() =
    ReminderPlanDto(enabled != 0L, interval_min, interval_anchor, fixed_times, paused_until, created_at, updated_at)

internal fun ReminderPlanDto.toRow() =
    Reminder_plan(
        1L,
        if (enabled) 1L else 0L,
        intervalMinutes,
        intervalAnchor,
        fixedTimesJson,
        pausedUntil,
        createdAt,
        updatedAt,
    )
