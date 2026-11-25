package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_common_cancel
import io.github.smellouk.littlebloom.resources.feeding_common_date
import io.github.smellouk.littlebloom.resources.feeding_common_ok
import io.github.smellouk.littlebloom.resources.feeding_common_time
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.jetbrains.compose.resources.stringResource

/** 24 h time picker in a dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimePickerDialog(
    initial: LocalTime,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val pickerState = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, modifier = Modifier.semantics { heading() }) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            LbTextButton(
                stringResource(Res.string.feeding_common_ok),
                onClick = { onConfirm(LocalTime(pickerState.hour, pickerState.minute)) },
            )
        },
        dismissButton = { LbTextButton(stringResource(Res.string.feeding_common_cancel), onClick = onDismiss) },
    )
}

/** Date picker in a dialog; dates after [maxDate] can't be chosen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DatePickerDialogFor(
    initial: LocalDate,
    maxDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val maxMillis = maxDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxMillis
                },
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            LbTextButton(
                stringResource(Res.string.feeding_common_ok),
                onClick = { pickerState.selectedDateMillis?.let { onConfirm(it.toUtcDate()) } ?: onDismiss() },
            )
        },
        dismissButton = { LbTextButton(stringResource(Res.string.feeding_common_cancel), onClick = onDismiss) },
    ) {
        DatePicker(state = pickerState)
    }
}

/** Two outlined buttons showing a date and a time; each opens its picker. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DateTimeFields(
    label: String,
    date: LocalDate,
    time: LocalTime,
    today: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var pickTime by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            OutlinedButton(
                onClick = { pickDate = true },
                enabled = enabled,
                modifier = Modifier.heightIn(min = LbSizes.minTouchTarget),
            ) {
                Text(
                    "${stringResource(Res.string.feeding_common_date)}: ${dayText(date, today)}",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            OutlinedButton(
                onClick = { pickTime = true },
                enabled = enabled,
                modifier = Modifier.heightIn(min = LbSizes.minTouchTarget),
            ) {
                Text(
                    "${stringResource(Res.string.feeding_common_time)}: ${timeText(time)}",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
    if (pickDate) {
        DatePickerDialogFor(
            initial = date,
            maxDate = today,
            onDismiss = { pickDate = false },
            onConfirm = {
                pickDate = false
                onDateChange(it)
            },
        )
    }
    if (pickTime) {
        TimePickerDialog(
            initial = time,
            title = label,
            onDismiss = { pickTime = false },
            onConfirm = {
                pickTime = false
                onTimeChange(it)
            },
        )
    }
}
