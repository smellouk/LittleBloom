package io.github.smellouk.littlebloom.core.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Display colour of a baby (PRD FR-25). Stored by name; the design system maps each one to a
 * light and a dark tone. Only a recognition aid next to the name, never the only cue.
 */
public enum class BabyColor { LAVENDER, PEACH, MINT, SKY, ROSE, SUN }

public data class Baby(
    val id: RecordId,
    val name: String,
    val birthDate: LocalDate,
    val birthWeightGrams: Int? = null,
    val birthLengthMm: Int? = null,
    val color: BabyColor = BabyColor.LAVENDER,
    /** Archived babies are hidden from the switcher and get no reminders; their data is kept. */
    val archivedAt: Instant? = null,
    /** Display order in the switcher and Settings → Babies (ascending). */
    val position: Int = 0,
) {
    public val isArchived: Boolean get() = archivedAt != null

    /** Avatar initial: the first letter of the name, upper-cased. */
    public val initial: String
        get() =
            name
                .trim()
                .firstOrNull()
                ?.uppercase()
                .orEmpty()
}
