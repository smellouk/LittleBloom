package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbPickerField
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.component.lbDatePickerColors
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_cancel
import io.github.smellouk.littlebloom.resources.common_ok
import io.github.smellouk.littlebloom.resources.profile_birth_date
import io.github.smellouk.littlebloom.resources.profile_birth_date_choose
import io.github.smellouk.littlebloom.resources.profile_birth_length
import io.github.smellouk.littlebloom.resources.profile_birth_weight_g
import io.github.smellouk.littlebloom.resources.profile_birth_weight_kg
import io.github.smellouk.littlebloom.resources.profile_error_birth_date_future
import io.github.smellouk.littlebloom.resources.profile_error_birth_date_missing
import io.github.smellouk.littlebloom.resources.profile_error_length
import io.github.smellouk.littlebloom.resources.profile_error_name
import io.github.smellouk.littlebloom.resources.profile_error_weight
import io.github.smellouk.littlebloom.resources.profile_measurements_add
import io.github.smellouk.littlebloom.resources.profile_measurements_title
import io.github.smellouk.littlebloom.resources.profile_name
import io.github.smellouk.littlebloom.resources.profile_optional
import io.github.smellouk.littlebloom.resources.profile_unit_g
import io.github.smellouk.littlebloom.resources.profile_unit_kg
import io.github.smellouk.littlebloom.resources.units_birth_in
import io.github.smellouk.littlebloom.resources.units_birth_lb
import io.github.smellouk.littlebloom.resources.units_check
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** Test tags of the profile form (Maestro). */
object BabyProfileTags {
    const val COLOR_PREFIX = "profile_color_"
    const val NAME = "onboarding_baby_name"
    const val BIRTH_DATE = "onboarding_baby_birthdate"
    const val DATE_CONFIRM = "date_picker_confirm"
    const val WEIGHT = "onboarding_baby_weight"
    const val LENGTH = "onboarding_baby_length"
    const val MEASUREMENTS_TOGGLE = "onboarding_baby_measurements"
}

/**
 * Name (required), date of birth (required, not in the future), birth weight (optional, kg/g) and
 * birth length (optional, cm). Shared by onboarding step 4 and Settings → Baby. Units are part of
 * the labels so screen readers hear them too.
 *
 * @param collapseMeasurements hides the optional measurements behind "Add birth measurements".
 * @param showColor offers the display colour (only with two or more babies, PRD FR-25).
 */
@Composable
fun BabyProfileFields(
    form: BabyProfileFormState,
    today: LocalDate,
    language: AppLanguage,
    onChange: (BabyProfileFormState) -> Unit,
    modifier: Modifier = Modifier,
    collapseMeasurements: Boolean = false,
    showColor: Boolean = false,
) {
    val errors = form.visibleErrors(today)
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
        LbTextField(
            value = form.name,
            onValueChange = { onChange(form.copy(name = it, nameTouched = true)) },
            label = stringResource(Res.string.profile_name),
            errorMessage =
                if (BabyFormError.NAME_BLANK in
                    errors
                ) {
                    stringResource(Res.string.profile_error_name)
                } else {
                    null
                },
            modifier = Modifier.testTag(BabyProfileTags.NAME),
        )
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
            LbPickerField(
                label = stringResource(Res.string.profile_birth_date),
                value =
                    form.birthDate?.let { formatDate(it, language) }
                        ?: stringResource(Res.string.profile_birth_date_choose),
                onClick = { pickerOpen = true },
                modifier = Modifier.testTag(BabyProfileTags.BIRTH_DATE),
            )
            val dateError =
                when {
                    BabyFormError.BIRTH_DATE_IN_FUTURE in errors -> Res.string.profile_error_birth_date_future
                    BabyFormError.BIRTH_DATE_MISSING in errors -> Res.string.profile_error_birth_date_missing
                    else -> null
                }
            if (dateError != null) FieldError(stringResource(dateError))
        }
        if (showColor) {
            BabyColorPicker(
                form.initialOrBlank(),
                form.color,
                onSelect = { onChange(form.copy(color = it)) },
            )
        }
        // Optional measurements stay out of the way until asked for (UX review 2026-11-25). Opening
        // is one-way (no "hide" that would leave typed values out of sight); already filled-in
        // values open them from the start.
        val hasMeasurements = form.weight.isNotBlank() || form.length.isNotBlank()
        var expanded by rememberSaveable { mutableStateOf(hasMeasurements) }
        if (collapseMeasurements) {
            if (!expanded && !hasMeasurements) {
                // Left-aligned row, not a centred text button: stays scannable when it wraps at 200 %.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = LbSizes.minTouchTarget)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { expanded = true }
                        .padding(vertical = LbSpacing.s2)
                        .testTag(BabyProfileTags.MEASUREMENTS_TOGGLE),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(Res.string.profile_measurements_add),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                return@Column
            }
            Text(
                stringResource(Res.string.profile_measurements_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = LbSpacing.s2).semantics { heading() },
            )
        }
        LbTextField(
            value = form.weight,
            onValueChange = { onChange(form.copy(weight = it)) },
            label =
                stringResource(
                    if (form.measurementSystem == MeasurementSystem.US) {
                        Res.string.units_birth_lb
                    } else if (form.weightUnit == WeightUnit.KG) {
                        Res.string.profile_birth_weight_kg
                    } else {
                        Res.string.profile_birth_weight_g
                    },
                ),
            supportingText = if (collapseMeasurements) null else stringResource(Res.string.profile_optional),
            keyboardType = KeyboardType.Decimal,
            errorMessage =
                if (BabyFormError.WEIGHT_INVALID in
                    errors
                ) {
                    stringResource(
                        if (form.measurementSystem ==
                            MeasurementSystem.US
                        ) {
                            Res.string.units_check
                        } else {
                            Res.string.profile_error_weight
                        },
                    )
                } else {
                    null
                },
            modifier = Modifier.testTag(BabyProfileTags.WEIGHT),
        )
        if (form.measurementSystem == MeasurementSystem.METRIC) {
            LbChipSet(
                options =
                    listOf(
                        LbChipOption(WeightUnit.KG, stringResource(Res.string.profile_unit_kg)),
                        LbChipOption(WeightUnit.G, stringResource(Res.string.profile_unit_g)),
                    ),
                selected = setOf(form.weightUnit),
                onToggle = { onChange(form.copy(weightUnit = it)) },
            )
        }
        LbTextField(
            value = form.length,
            onValueChange = { onChange(form.copy(length = it)) },
            label =
                stringResource(
                    if (form.measurementSystem ==
                        MeasurementSystem.US
                    ) {
                        Res.string.units_birth_in
                    } else {
                        Res.string.profile_birth_length
                    },
                ),
            supportingText = if (collapseMeasurements) null else stringResource(Res.string.profile_optional),
            keyboardType = KeyboardType.Decimal,
            errorMessage =
                if (BabyFormError.LENGTH_INVALID in
                    errors
                ) {
                    stringResource(Res.string.profile_error_length)
                } else {
                    null
                },
            modifier = Modifier.testTag(BabyProfileTags.LENGTH),
        )
    }
    if (pickerOpen) {
        BirthDatePickerDialog(
            initial = form.birthDate ?: today,
            today = today,
            onPick = {
                pickerOpen = false
                onChange(form.copy(birthDate = it))
            },
            onDismiss = { pickerOpen = false },
        )
    }
}

@Composable
private fun FieldError(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s1),
    ) {
        Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDatePickerDialog(
    initial: LocalDate,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val todayMillis = today.toUtcMillis()
    val selectable =
        remember(todayMillis) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        }
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = initial.toUtcMillis(),
            selectableDates = selectable,
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { pickerState.selectedDateMillis?.let { onPick(it.toUtcDate()) } ?: onDismiss() },
                // Dialogs are separate windows: expose the tag there too.
                modifier = Modifier.testTagsAsResourceIds().testTag(BabyProfileTags.DATE_CONFIRM),
            ) { Text(stringResource(Res.string.common_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_cancel)) } },
    ) {
        DatePicker(state = pickerState, colors = lbDatePickerColors())
    }
}

// DatePicker works in UTC midnight millis.
private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
