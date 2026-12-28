package io.github.smellouk.littlebloom.core.data.db

import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.AttachmentKind
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.IntervalAnchor
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.QuietHours
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ReminderPlan
import io.github.smellouk.littlebloom.core.model.ReminderState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import io.github.smellouk.littlebloom.core.model.Baby as BabyModel
import io.github.smellouk.littlebloom.core.model.Diaper as DiaperModel
import io.github.smellouk.littlebloom.core.model.Feeding as FeedingModel
import io.github.smellouk.littlebloom.core.model.Measurement as MeasurementModel
import io.github.smellouk.littlebloom.core.model.Observation as ObservationModel
import io.github.smellouk.littlebloom.core.model.Sleep as SleepModel

internal fun Long.toInstant(): Instant = Instant.fromEpochMilliseconds(this)

internal fun Instant.toMillis(): Long = toEpochMilliseconds()

internal fun Baby.toModel(): BabyModel =
    BabyModel(
        id = RecordId(id),
        name = name,
        birthDate = LocalDate.parse(birth_date),
        birthWeightGrams = birth_weight_g?.toInt(),
        birthLengthMm = birth_length_mm?.toInt(),
        color = babyColorOf(color),
        archivedAt = archived_at?.toInstant(),
        position = position.toInt(),
    )

/** Unknown or missing (schema-1) colours fall back to the first one. */
internal fun babyColorOf(name: String?): BabyColor =
    BabyColor.entries.firstOrNull { it.name == name } ?: BabyColor.LAVENDER

internal fun Feeding.toModel(): FeedingModel =
    FeedingModel(
        id = RecordId(id),
        babyId = RecordId(baby_id),
        startedAt = started_at.toInstant(),
        endedAt = ended_at?.toInstant(),
        bottle =
            bottle_amount?.let {
                Bottle(it, BottleUnit.valueOf(requireNotNull(bottle_unit)), milk_type?.let(MilkType::valueOf))
            },
        leftDuration = left_sec.seconds,
        rightDuration = right_sec.seconds,
        activeSide = active_side?.let { BreastSide.valueOf(it) },
        activeSideStartedAt = side_started_at?.toInstant(),
        note = note,
    )

internal fun Diaper.toModel(): DiaperModel =
    DiaperModel(
        id = RecordId(id),
        babyId = RecordId(baby_id),
        at = at.toInstant(),
        kind = DiaperKind.valueOf(kind),
        note = note,
    )

internal fun Sleep.toModel(): SleepModel =
    SleepModel(
        pauseChanges = pause_changes.split(",").filter { it.isNotEmpty() }.map { it.toLong().toInstant() },
        id = RecordId(id),
        babyId = RecordId(baby_id),
        startedAt = started_at.toInstant(),
        endedAt = ended_at?.toInstant(),
        note = note,
    )

internal fun Measurement.toModel(): MeasurementModel =
    MeasurementModel(
        id = RecordId(id),
        babyId = RecordId(baby_id),
        at = at.toInstant(),
        weightGrams = weight_g?.toInt(),
        lengthMm = length_mm?.toInt(),
        headCircumferenceMm = head_circ_mm?.toInt(),
        note = note,
    )

internal fun SelectLatestWeight.toModel(): MeasurementModel =
    MeasurementModel(
        id = RecordId(id),
        babyId = RecordId(baby_id),
        at = at.toInstant(),
        weightGrams = weight_g.toInt(),
        lengthMm = length_mm?.toInt(),
        headCircumferenceMm = head_circ_mm?.toInt(),
        note = note,
    )

internal fun Observation.toModel(attachments: List<Attachment>): ObservationModel =
    ObservationModel(
        id = RecordId(id),
        babyId = RecordId(baby_id),
        at = at.toInstant(),
        category = ObservationCategory.valueOf(category),
        description = description,
        note = note,
        attachments = attachments,
    )

internal fun io.github.smellouk.littlebloom.core.data.db.Attachment.toModel(): Attachment =
    Attachment(
        id = RecordId(id),
        observationId = RecordId(observation_id),
        kind = AttachmentKind.valueOf(kind),
        mimeType = mime,
        sizeBytes = size_bytes,
        createdAt = created_at.toInstant(),
    )

internal fun Legal_consent.toModel(): LegalConsent =
    LegalConsent(
        document = LegalDocument.valueOf(document),
        version = version.toInt(),
        acceptedAt = accepted_at.toInstant(),
    )

private val fixedTimesSerializer = ListSerializer(String.serializer())

internal fun encodeFixedTimes(times: List<LocalTime>): String =
    Json.encodeToString(fixedTimesSerializer, times.map { it.toString() })

internal fun decodeFixedTimes(json: String): List<LocalTime> =
    Json.decodeFromString(fixedTimesSerializer, json).map { LocalTime.parse(it) }

internal fun Reminder_plan.toModel(): ReminderPlan =
    ReminderPlan(
        enabled = enabled != 0L,
        interval = interval_min?.minutes,
        intervalAnchor = IntervalAnchor.valueOf(interval_anchor),
        fixedTimes = decodeFixedTimes(fixed_times),
        quietHours =
            if (quiet_start != null &&
                quiet_end != null
            ) {
                QuietHours(LocalTime.parse(quiet_start), LocalTime.parse(quiet_end))
            } else {
                null
            },
        pausedUntil = paused_until?.toInstant(),
    )

internal fun Reminder_state.toModel(): ReminderState =
    ReminderState(
        lastFiredAt = last_fired_anchor?.toInstant(),
        snoozeUntil = snooze_until?.toInstant(),
        lastFixedFiredAt = last_fixed_fired_at?.toInstant(),
    )
