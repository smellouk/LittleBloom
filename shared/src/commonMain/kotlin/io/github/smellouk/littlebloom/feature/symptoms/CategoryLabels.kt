package io.github.smellouk.littlebloom.feature.symptoms

import io.github.smellouk.littlebloom.core.model.ObservationCategory
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.symptoms_category_behaviour
import io.github.smellouk.littlebloom.resources.symptoms_category_breathing_effort
import io.github.smellouk.littlebloom.resources.symptoms_category_choking
import io.github.smellouk.littlebloom.resources.symptoms_category_coughing
import io.github.smellouk.littlebloom.resources.symptoms_category_feeding
import io.github.smellouk.littlebloom.resources.symptoms_category_noisy_breathing
import io.github.smellouk.littlebloom.resources.symptoms_category_other
import io.github.smellouk.littlebloom.resources.symptoms_category_reflux
import org.jetbrains.compose.resources.StringResource

/** Descriptive category names (PRD FR-06); never a rating. */
internal val ObservationCategory.label: StringResource
    get() =
        when (this) {
            ObservationCategory.NOISY_BREATHING -> Res.string.symptoms_category_noisy_breathing
            ObservationCategory.FEEDING_DIFFICULTIES -> Res.string.symptoms_category_feeding
            ObservationCategory.COUGHING_DURING_FEEDING -> Res.string.symptoms_category_coughing
            ObservationCategory.CHOKING -> Res.string.symptoms_category_choking
            ObservationCategory.REFLUX_VOMITING -> Res.string.symptoms_category_reflux
            ObservationCategory.BREATHING_EFFORT -> Res.string.symptoms_category_breathing_effort
            ObservationCategory.BEHAVIOUR_ALERTNESS -> Res.string.symptoms_category_behaviour
            ObservationCategory.OTHER -> Res.string.symptoms_category_other
        }
