package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_cancel
import io.github.smellouk.littlebloom.resources.common_ok
import io.github.smellouk.littlebloom.resources.profile_birth_date
import io.github.smellouk.littlebloom.resources.profile_birth_date_choose
import io.github.smellouk.littlebloom.resources.profile_birth_length
import io.github.smellouk.littlebloom.resources.profile_birth_weight
import io.github.smellouk.littlebloom.resources.profile_error_birth_date_future
import io.github.smellouk.littlebloom.resources.profile_error_birth_date_missing
import io.github.smellouk.littlebloom.resources.profile_error_length
import io.github.smellouk.littlebloom.resources.profile_error_name
import io.github.smellouk.littlebloom.resources.profile_error_weight
import io.github.smellouk.littlebloom.resources.profile_name
import io.github.smellouk.littlebloom.resources.profile_optional
import io.github.smellouk.littlebloom.resources.profile_unit_cm
import io.github.smellouk.littlebloom.resources.profile_unit_g
import io.github.smellouk.littlebloom.resources.profile_unit_kg
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** Test tags of the profile form (Maestro). */
object BabyProfileTags {
    const val NAME = "onboarding_baby_name"
    const val BIRTH_DATE = "onboarding_baby_birthdate"
    const val DATE_CONFIRM = "date_picker_confirm"
    const val WEIGHT = "onboarding_baby_weight"
    const val LENGTH = "onboarding_baby_length"
}

/**
 * Name (required), date of birth (required, not in the future), birth weight (optional, kg/g) and
 * birth length (optional, cm). Shared by onboarding step 4 and Settings → Baby.
 */
@Composable
fun BabyProfileFields(
    form: BabyProfileFormState,
    today: LocalDate,
    language: AppLanguage,
    onChange: (BabyProfileFormState) -> Unit,
    modifier: Modifier = Modifier,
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
            Text(
                stringResource(Res.string.profile_birth_date),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LbSecondaryButton(
                text =
                    form.birthDate?.let { formatDate(it, language) }
                        ?: stringResource(Res.string.profile_birth_date_choose),
                onClick = { pickerOpen = true },
                icon = Icons.Rounded.CalendarMonth,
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
        val optional = stringResource(Res.string.profile_optional)
        LbTextField(
            value = form.weight,
            onValueChange = { onChange(form.copy(weight = it)) },
            label = stringResource(Res.string.profile_birth_weight),
            supportingText = optional,
            suffix =
                stringResource(
                    if (form.weightUnit ==
                        WeightUnit.KG
                    ) {
                        Res.string.profile_unit_kg
                    } else {
                        Res.string.profile_unit_g
                    },
                ),
            keyboardType = KeyboardType.Decimal,
            errorMessage =
                if (BabyFormError.WEIGHT_INVALID in
                    errors
                ) {
                    stringResource(Res.string.profile_error_weight)
                } else {
                    null
                },
            modifier = Modifier.testTag(BabyProfileTags.WEIGHT),
        )
        LbChipSet(
            options =
                listOf(
                    LbChipOption(WeightUnit.KG, stringResource(Res.string.profile_unit_kg)),
                    LbChipOption(WeightUnit.G, stringResource(Res.string.profile_unit_g)),
                ),
            selected = setOf(form.weightUnit),
            onToggle = { onChange(form.copy(weightUnit = it)) },
        )
        LbTextField(
            value = form.length,
            onValueChange = { onChange(form.copy(length = it)) },
            label = stringResource(Res.string.profile_birth_length),
            supportingText = optional,
            suffix = stringResource(Res.string.profile_unit_cm),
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
        DatePicker(state = pickerState)
    }
}

// DatePicker works in UTC midnight millis.
private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
