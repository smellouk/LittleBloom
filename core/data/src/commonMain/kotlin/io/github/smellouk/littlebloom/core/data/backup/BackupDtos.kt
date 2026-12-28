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
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.QuietHours
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/*
 * Versioned backup DTOs. They describe the data, not the DB rows: column renames don't change
 * the backup format. Bump DATA_VERSION (and migrate older DTOs forward on restore)
 * whenever a field's meaning changes or a required field is added.
 *
 * Data versions:
 * 1 — one baby; a single `reminderPlan`.
 * 2 — multiple babies (PRD FR-25): every record has a `babyId`, babies have colour, archive time
 *     and position, and `reminderPlans` holds one plan per baby. Version-1 data is migrated on
 *     restore by [BackupData.migrated]: everything goes to its single baby.
 */

internal const val DATA_VERSION: Int = 3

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
    /** Data version 1 only; replaced by [reminderPlans]. */
    val reminderPlan: ReminderPlanDto? = null,
    val reminderPlans: List<ReminderPlanDto> = emptyList(),
) {
    /**
     * This data in the current [DATA_VERSION]. Version 1 had exactly one baby (the newest by
     * update time, like schema 1's "current baby"): all records and the reminder plan go to it.
     * Throws [IllegalArgumentException] for version-1 records without any baby.
     */
    fun migrated(): BackupData {
        if (dataVersion >= DATA_VERSION) return this
        if (dataVersion == 2) return copy(dataVersion = DATA_VERSION)
        val owner = babies.maxWithOrNull(compareBy<BabyDto>({ it.updatedAt }, { it.createdAt }))?.id
        if (owner == null) {
            val hasRecords =
                feedings.isNotEmpty() ||
                    diapers.isNotEmpty() ||
                    sleeps.isNotEmpty() ||
                    measurements.isNotEmpty() ||
                    observations.isNotEmpty()
            require(!hasRecords) { "records without a baby" }
            return copy(dataVersion = DATA_VERSION, reminderPlan = null, reminderPlans = emptyList())
        }
        return copy(
            dataVersion = DATA_VERSION,
            babies = babies.mapIndexed { index, baby -> baby.copy(position = index.toLong()) },
            feedings = feedings.map { it.copy(babyId = owner) },
            diapers = diapers.map { it.copy(babyId = owner) },
            sleeps = sleeps.map { it.copy(babyId = owner) },
            measurements = measurements.map { it.copy(babyId = owner) },
            observations = observations.map { it.copy(babyId = owner) },
            reminderPlan = null,
            reminderPlans = listOfNotNull(reminderPlan?.copy(babyId = owner)),
        )
    }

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
        // Every record must belong to a baby in this backup, so nothing ends up under the wrong one.
        val babyIds = babies.map { it.id }.toSet()

        fun owned(babyId: String) = require(babyId in babyIds) { "record without a known baby" }
        feedings.forEach { owned(it.babyId) }
        diapers.forEach { owned(it.babyId) }
        sleeps.forEach { owned(it.babyId) }
        measurements.forEach { owned(it.babyId) }
        observations.forEach { owned(it.babyId) }
        feedings.forEach {
            unique(it.id)
            if (it.bottleAmount != null) {
                Bottle(
                    it.bottleAmount,
                    BottleUnit.valueOf(requireNotNull(it.bottleUnit)),
                    it.milkType?.let(MilkType::valueOf),
                )
                require(
                    it.endedAt == it.startedAt &&
                        it.activeSide == null &&
                        it.activeSideStartedAt == null &&
                        it.leftSeconds == 0L &&
                        it.rightSeconds == 0L,
                )
            } else {
                require(it.bottleUnit == null && it.milkType == null)
            }
            require(it.leftSeconds >= 0 && it.rightSeconds >= 0)
            it.activeSide?.let { s -> BreastSide.valueOf(s) }
        }
        diapers.forEach {
            unique(it.id)
            DiaperKind.valueOf(it.kind)
        }
        sleeps.forEach { sleep ->
            unique(sleep.id)
            val changes =
                sleep.pauseChanges
                    .split(",")
                    .filter { it.isNotEmpty() }
                    .map { it.toLong() }
            require(changes.zipWithNext().all { (a, b) -> a <= b }) { "sleep pauses out of order" }
        }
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
        require(reminderPlan == null) { "data version 1 plan after migration" }
        require(reminderPlans.map { it.babyId }.distinct().size == reminderPlans.size) { "duplicate plan" }
        reminderPlans.forEach {
            owned(it.babyId)
            IntervalAnchor.valueOf(it.intervalAnchor)
            decodeFixedTimes(it.fixedTimesJson)
            require((it.quietStart == null) == (it.quietEnd == null)) { "incomplete quiet hours" }
            if (it.quietStart != null && it.quietEnd != null) {
                QuietHours(LocalTime.parse(it.quietStart), LocalTime.parse(it.quietEnd))
            }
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
    val color: String? = null,
    val archivedAt: Long? = null,
    val position: Long = 0,
)

@Serializable
internal data class FeedingDto(
    val id: String,
    /** Data version 2+; "" in version-1 data until [BackupData.migrated]. */
    val babyId: String = "",
    val startedAt: Long,
    val endedAt: Long? = null,
    val bottleAmount: Double? = null,
    val bottleUnit: String? = null,
    val milkType: String? = null,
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
    /** Data version 2+; "" in version-1 data until [BackupData.migrated]. */
    val babyId: String = "",
    val at: Long,
    val kind: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
internal data class SleepDto(
    val id: String,
    /** Data version 2+; "" in version-1 data until [BackupData.migrated]. */
    val babyId: String = "",
    val startedAt: Long,
    val endedAt: Long? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val pauseChanges: String = "",
)

@Serializable
internal data class MeasurementDto(
    val id: String,
    /** Data version 2+; "" in version-1 data until [BackupData.migrated]. */
    val babyId: String = "",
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
    /** Data version 2+; "" in version-1 data until [BackupData.migrated]. */
    val babyId: String = "",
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
    /** Data version 2+; "" in version-1 data until [BackupData.migrated]. */
    val babyId: String = "",
    val enabled: Boolean,
    val intervalMinutes: Long? = null,
    val intervalAnchor: String,
    val fixedTimesJson: String,
    val quietStart: String? = null,
    val quietEnd: String? = null,
    val pausedUntil: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

internal fun Baby.toDto() =
    BabyDto(
        id = id,
        name = name,
        birthDate = birth_date,
        birthWeightGrams = birth_weight_g,
        birthLengthMm = birth_length_mm,
        createdAt = created_at,
        updatedAt = updated_at,
        color = color,
        archivedAt = archived_at,
        position = position,
    )

internal fun BabyDto.toRow() =
    Baby(
        id = id,
        name = name,
        birth_date = birthDate,
        birth_weight_g = birthWeightGrams,
        birth_length_mm = birthLengthMm,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = null,
        color = color,
        archived_at = archivedAt,
        position = position,
    )

internal fun Feeding.toDto() =
    FeedingDto(
        id = id,
        babyId = baby_id,
        startedAt = started_at,
        endedAt = ended_at,
        bottleAmount = bottle_amount,
        bottleUnit = bottle_unit,
        milkType = milk_type,
        leftSeconds = left_sec,
        rightSeconds = right_sec,
        activeSide = active_side,
        activeSideStartedAt = side_started_at,
        note = note,
        createdAt = created_at,
        updatedAt = updated_at,
    )

internal fun FeedingDto.toRow() =
    Feeding(
        id = id,
        started_at = startedAt,
        ended_at = endedAt,
        bottle_amount = bottleAmount,
        bottle_unit = bottleUnit,
        milk_type = milkType,
        left_sec = leftSeconds,
        right_sec = rightSeconds,
        active_side = activeSide,
        side_started_at = activeSideStartedAt,
        note = note,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = null,
        baby_id = babyId,
    )

internal fun Diaper.toDto() = DiaperDto(id, baby_id, at, kind, note, created_at, updated_at)

internal fun DiaperDto.toRow() =
    Diaper(
        id = id,
        at = at,
        kind = kind,
        note = note,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = null,
        baby_id = babyId,
    )

internal fun Sleep.toDto() = SleepDto(id, baby_id, started_at, ended_at, note, created_at, updated_at, pause_changes)

internal fun SleepDto.toRow() =
    Sleep(
        pause_changes = pauseChanges,
        id = id,
        started_at = startedAt,
        ended_at = endedAt,
        note = note,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = null,
        baby_id = babyId,
    )

internal fun Measurement.toDto() =
    MeasurementDto(id, baby_id, at, weight_g, length_mm, head_circ_mm, note, created_at, updated_at)

internal fun MeasurementDto.toRow() =
    Measurement(
        id = id,
        at = at,
        weight_g = weightGrams,
        length_mm = lengthMm,
        head_circ_mm = headCircumferenceMm,
        note = note,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = null,
        baby_id = babyId,
    )

internal fun Observation.toDto() =
    ObservationDto(id, baby_id, at, category, description, note, created_at, updated_at)

internal fun ObservationDto.toRow() =
    Observation(
        id = id,
        at = at,
        category = category,
        description = description,
        note = note,
        created_at = createdAt,
        updated_at = updatedAt,
        deleted_at = null,
        baby_id = babyId,
    )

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
    ReminderPlanDto(
        babyId = baby_id,
        enabled = enabled != 0L,
        intervalMinutes = interval_min,
        intervalAnchor = interval_anchor,
        fixedTimesJson = fixed_times,
        quietStart = quiet_start,
        quietEnd = quiet_end,
        pausedUntil = paused_until,
        createdAt = created_at,
        updatedAt = updated_at,
    )

internal fun ReminderPlanDto.toRow() =
    Reminder_plan(
        baby_id = babyId,
        enabled = if (enabled) 1L else 0L,
        interval_min = intervalMinutes,
        interval_anchor = intervalAnchor,
        fixed_times = fixedTimesJson,
        quiet_start = quietStart,
        quiet_end = quietEnd,
        paused_until = pausedUntil,
        created_at = createdAt,
        updated_at = updatedAt,
    )
