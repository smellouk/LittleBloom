package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.model.Attachment
import io.github.smellouk.littlebloom.core.model.Baby
import io.github.smellouk.littlebloom.core.model.BabyColor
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

/** The baby every fixture record belongs to unless a test passes another one. */
val FixtureBabyId: RecordId = RecordId("baby-1")

/** A second baby (twins tests). */
val SecondBabyId: RecordId = RecordId("baby-2")

/**
 * A finished feeding by default: [leftDuration] on the left side, ending at `startedAt + left + right`.
 * Pass `endedAt = null` (and optionally an active side) for a running one.
 */
fun aFeeding(
    id: RecordId = RecordId.random(),
    babyId: RecordId = FixtureBabyId,
    startedAt: Instant = FixtureNow - 30.minutes,
    leftDuration: Duration = 10.minutes,
    rightDuration: Duration = Duration.ZERO,
    endedAt: Instant? = startedAt + leftDuration + rightDuration,
    activeSide: BreastSide? = if (rightDuration > Duration.ZERO) BreastSide.RIGHT else BreastSide.LEFT,
    activeSideStartedAt: Instant? = null,
    note: String? = null,
): Feeding = Feeding(id, babyId, startedAt, endedAt, leftDuration, rightDuration, activeSide, activeSideStartedAt, note)

/** A running feeding on [side] started at [startedAt]. */
fun aRunningFeeding(
    id: RecordId = RecordId.random(),
    babyId: RecordId = FixtureBabyId,
    startedAt: Instant = FixtureNow - 5.minutes,
    side: BreastSide = BreastSide.LEFT,
): Feeding =
    Feeding(
        id = id,
        babyId = babyId,
        startedAt = startedAt,
        activeSide = side,
        activeSideStartedAt = startedAt,
    )

fun aDiaper(
    id: RecordId = RecordId.random(),
    babyId: RecordId = FixtureBabyId,
    at: Instant = FixtureNow - 15.minutes,
    kind: DiaperKind = DiaperKind.WET,
    note: String? = null,
): Diaper = Diaper(id, babyId, at, kind, note)

fun aSleep(
    id: RecordId = RecordId.random(),
    babyId: RecordId = FixtureBabyId,
    startedAt: Instant = FixtureNow - 90.minutes,
    endedAt: Instant? = startedAt + 60.minutes,
    note: String? = null,
): Sleep = Sleep(id, babyId, startedAt, endedAt, note)

fun aMeasurement(
    id: RecordId = RecordId.random(),
    babyId: RecordId = FixtureBabyId,
    at: Instant = FixtureNow - 60.minutes,
    weightGrams: Int? = 4_200,
    lengthMm: Int? = 540,
    headCircumferenceMm: Int? = 370,
    note: String? = null,
): Measurement = Measurement(id, babyId, at, weightGrams, lengthMm, headCircumferenceMm, note)

fun anObservation(
    id: RecordId = RecordId.random(),
    babyId: RecordId = FixtureBabyId,
    at: Instant = FixtureNow - 45.minutes,
    category: ObservationCategory = ObservationCategory.NOISY_BREATHING,
    description: String = "Noisy breathing after feeding",
    note: String? = null,
    attachments: List<Attachment> = emptyList(),
): Observation = Observation(id, babyId, at, category, description, note, attachments)

fun aBaby(
    id: RecordId = FixtureBabyId,
    name: String = "Mila",
    birthDate: LocalDate = LocalDate(2025, 12, 20),
    birthWeightGrams: Int? = 3_400,
    birthLengthMm: Int? = 510,
    color: BabyColor = BabyColor.LAVENDER,
    archivedAt: Instant? = null,
    position: Int = 0,
): Baby = Baby(id, name, birthDate, birthWeightGrams, birthLengthMm, color, archivedAt, position)

/** The second twin, after [aBaby] in display order. */
fun aSecondBaby(
    id: RecordId = SecondBabyId,
    name: String = "Leo",
    color: BabyColor = BabyColor.PEACH,
    position: Int = 1,
): Baby = aBaby(id = id, name = name, color = color, position = position)
