package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.Diaper
import io.github.smellouk.littlebloom.core.model.DiaperKind
import io.github.smellouk.littlebloom.core.model.Feeding
import io.github.smellouk.littlebloom.core.model.Measurement
import io.github.smellouk.littlebloom.core.model.Observation
import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.Sleep
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Default instant used by fixtures, matching [TestClock]'s default. */
val FixtureNow: Instant = Instant.parse("2026-01-15T10:00:00Z")

/**
 * A finished feeding by default: [leftDuration] on the left side, ending at `startedAt + left + right`.
 * Pass `endedAt = null` (and optionally an active side) for a running one.
 */
fun aFeeding(
    id: RecordId = RecordId.random(),
    startedAt: Instant = FixtureNow - 30.minutes,
    leftDuration: Duration = 10.minutes,
    rightDuration: Duration = Duration.ZERO,
    endedAt: Instant? = startedAt + leftDuration + rightDuration,
    activeSide: BreastSide? = if (rightDuration > Duration.ZERO) BreastSide.RIGHT else BreastSide.LEFT,
    activeSideStartedAt: Instant? = null,
    note: String? = null,
): Feeding = Feeding(id, startedAt, endedAt, leftDuration, rightDuration, activeSide, activeSideStartedAt, note)

/** A running feeding on [side] started at [startedAt]. */
fun aRunningFeeding(
    id: RecordId = RecordId.random(),
    startedAt: Instant = FixtureNow - 5.minutes,
    side: BreastSide = BreastSide.LEFT,
): Feeding = Feeding(id = id, startedAt = startedAt, activeSide = side, activeSideStartedAt = startedAt)

fun aDiaper(
    id: RecordId = RecordId.random(),
    at: Instant = FixtureNow - 15.minutes,
    kind: DiaperKind = DiaperKind.WET,
    note: String? = null,
): Diaper = Diaper(id, at, kind, note)

fun aSleep(
    id: RecordId = RecordId.random(),
    startedAt: Instant = FixtureNow - 90.minutes,
    endedAt: Instant? = startedAt + 60.minutes,
    note: String? = null,
): Sleep = Sleep(id, startedAt, endedAt, note)

fun aMeasurement(
    id: RecordId = RecordId.random(),
    at: Instant = FixtureNow - 60.minutes,
    weightGrams: Int? = 4_200,
    lengthMm: Int? = 540,
    headCircumferenceMm: Int? = 370,
    note: String? = null,
): Measurement = Measurement(id, at, weightGrams, lengthMm, headCircumferenceMm, note)

fun anObservation(
    id: RecordId = RecordId.random(),
    at: Instant = FixtureNow - 45.minutes,
    category: ObservationCategory = ObservationCategory.NOISY_BREATHING,
    description: String = "Noisy breathing after feeding",
    note: String? = null,
    attachments: List<Attachment> = emptyList(),
): Observation = Observation(id, at, category, description, note, attachments)

fun aBaby(
    id: RecordId = RecordId.random(),
    name: String = "Mila",
    birthDate: LocalDate = LocalDate(2025, 12, 20),
    birthWeightGrams: Int? = 3_400,
    birthLengthMm: Int? = 510,
): Baby = Baby(id, name, birthDate, birthWeightGrams, birthLengthMm)
