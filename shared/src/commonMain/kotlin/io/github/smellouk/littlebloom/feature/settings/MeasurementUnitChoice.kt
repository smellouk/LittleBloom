package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.runtime.Composable
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.units_metric
import io.github.smellouk.littlebloom.resources.units_metric_hint
import io.github.smellouk.littlebloom.resources.units_title
import io.github.smellouk.littlebloom.resources.units_us
import io.github.smellouk.littlebloom.resources.units_us_hint
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val MeasurementSystem.label: StringResource
    get() = if (this == MeasurementSystem.US) Res.string.units_us else Res.string.units_metric

@Composable
internal fun MeasurementUnitDialog(
    selected: MeasurementSystem,
    onSelect: (MeasurementSystem) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceDialog(onDismiss) { MeasurementUnitDialogContent(selected, onSelect, onDismiss) }
}

@Composable
internal fun MeasurementUnitDialogContent(
    selected: MeasurementSystem,
    onSelect: (MeasurementSystem) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceDialogContent(
        title = stringResource(Res.string.units_title),
        options = MeasurementSystem.entries,
        selected = selected,
        label = { stringResource(it.label) },
        supporting = {
            stringResource(
                if (it ==
                    MeasurementSystem.US
                ) {
                    Res.string.units_us_hint
                } else {
                    Res.string.units_metric_hint
                },
            )
        },
        tag = { "measurement_units_${it.name.lowercase()}" },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}
