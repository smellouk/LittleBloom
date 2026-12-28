package io.github.smellouk.littlebloom.core.model

import kotlin.time.Duration
import kotlin.time.Instant

public enum class BottleUnit(public val mlPerUnit: Double) { ML(1.0), US_FL_OZ(29.5735295625) }

public enum class MilkType { FORMULA, EXPRESSED, MIXED }

public data class Bottle(val amount: Double, val unit: BottleUnit, val milk: MilkType? = null) {
    init {
        require(amount.isFinite() && amount > 0 && (amount * unit.mlPerUnit).isFinite())
    }

    public val milliliters: Double get() = amount * unit.mlPerUnit
}

public enum class BreastSide {
    LEFT,
    RIGHT,
    ;

    public val opposite: BreastSide get() = if (this == LEFT) RIGHT else LEFT
}

/** Which breasts were used during a session (derived). */
public enum class FeedingSides { LEFT, RIGHT, BOTH, NONE }

/**
 * A breastfeeding session.
 *
 * Durations already accumulated per side are stored in [leftDuration]/[rightDuration]. While a
 * session is running, the currently active side's time since [activeSideStartedAt] is NOT yet
 * included — use [durationOn] with the current time. This keeps timers correct across process death.
 *
 * States of a running session:
 * - side active: [activeSide] and [activeSideStartedAt] set;
 * - paused: [activeSide] set (the side to resume), [activeSideStartedAt] null — paused time is not
 *   counted;
 * - side not chosen yet (e.g. started from a reminder without a suggestion): both null.
 *
 * Once finished, [activeSide] keeps the last active side ("finishing side", used for the suggested
 * next side) or null if unknown, and [activeSideStartedAt] is null.
 */
public data class Feeding(
    val id: RecordId,
    /** The baby this session belongs to (PRD FR-25). Never changes after creation. */
    val babyId: RecordId,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val leftDuration: Duration = Duration.ZERO,
    val rightDuration: Duration = Duration.ZERO,
    val activeSide: BreastSide? = null,
    val activeSideStartedAt: Instant? = null,
    val note: String? = null,
    val bottle: Bottle? = null,
) {
    public val isRunning: Boolean get() = endedAt == null

    /** Running, a side was chosen, but the timer is paused. */
    public val isPaused: Boolean get() = isRunning && activeSide != null && activeSideStartedAt == null

    /** The last active side of a finished session, or null when unknown or still running. */
    public val finishingSide: BreastSide? get() = if (isRunning) null else activeSide

    public fun durationOn(side: BreastSide, now: Instant): Duration {
        val stored = if (side == BreastSide.LEFT) leftDuration else rightDuration
        val running =
            if (isRunning && activeSide == side && activeSideStartedAt != null) {
                (now - activeSideStartedAt).coerceAtLeast(Duration.ZERO)
            } else {
                Duration.ZERO
            }
        return stored + running
    }

    public fun totalDuration(now: Instant): Duration =
        durationOn(BreastSide.LEFT, now) + durationOn(BreastSide.RIGHT, now)

    public fun sides(now: Instant): FeedingSides {
        val left = durationOn(BreastSide.LEFT, now) > Duration.ZERO || activeSide == BreastSide.LEFT
        val right = durationOn(BreastSide.RIGHT, now) > Duration.ZERO || activeSide == BreastSide.RIGHT
        return when {
            left && right -> FeedingSides.BOTH
            left -> FeedingSides.LEFT
            right -> FeedingSides.RIGHT
            else -> FeedingSides.NONE
        }
    }
}
