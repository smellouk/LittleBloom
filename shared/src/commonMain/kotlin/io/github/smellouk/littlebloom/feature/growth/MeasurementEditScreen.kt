package io.github.smellouk.littlebloom.feature.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbPickerField
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.feature.babies.BabyHeaderMode
import io.github.smellouk.littlebloom.feature.growth.common.DatePickerDialogFor
import io.github.smellouk.littlebloom.feature.growth.common.FeatureTopBar
import io.github.smellouk.littlebloom.feature.growth.common.LbFormats
import io.github.smellouk.littlebloom.feature.growth.common.exposeTestTags
import io.github.smellouk.littlebloom.feature.growth.common.rememberLbFormats
import io.github.smellouk.littlebloom.feature.symptoms.ErrorText
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_cancel
import io.github.smellouk.littlebloom.resources.c_date
import io.github.smellouk.littlebloom.resources.c_decimal_separator
import io.github.smellouk.littlebloom.resources.c_delete
import io.github.smellouk.littlebloom.resources.c_save
import io.github.smellouk.littlebloom.resources.growth_add_title
import io.github.smellouk.littlebloom.resources.growth_delete_text
import io.github.smellouk.littlebloom.resources.growth_delete_title
import io.github.smellouk.littlebloom.resources.growth_edit_title
import io.github.smellouk.littlebloom.resources.growth_error_future
import io.github.smellouk.littlebloom.resources.growth_error_no_value
import io.github.smellouk.littlebloom.resources.growth_error_number
import io.github.smellouk.littlebloom.resources.growth_error_range_head
import io.github.smellouk.littlebloom.resources.growth_error_range_length
import io.github.smellouk.littlebloom.resources.growth_error_range_weight
import io.github.smellouk.littlebloom.resources.growth_field_head
import io.github.smellouk.littlebloom.resources.growth_field_length
import io.github.smellouk.littlebloom.resources.growth_field_note
import io.github.smellouk.littlebloom.resources.growth_field_weight
import io.github.smellouk.littlebloom.resources.growth_hint_one_value
import io.github.smellouk.littlebloom.resources.growth_unit_cm
import io.github.smellouk.littlebloom.resources.growth_unit_g
import io.github.smellouk.littlebloom.resources.growth_unit_kg
import io.github.smellouk.littlebloom.resources.units_check
import io.github.smellouk.littlebloom.resources.units_in
import io.github.smellouk.littlebloom.resources.units_lb
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun MeasurementEditDestination(
    id: RecordId?,
    onClose: () -> Unit,
    onEmergency: () -> Unit,
    viewModel: MeasurementEditViewModel = koinViewModel(key = "measurement-edit-${id?.value}") { parametersOf(id) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val separator = stringResource(Res.string.c_decimal_separator).first()
    LaunchedEffect(viewModel, separator) { viewModel.onAction(MeasurementEditAction.UseDecimalSeparator(separator)) }
    LaunchedEffect(viewModel) { viewModel.events.collect { onClose() } }
    MeasurementEditScreen(state, viewModel::onAction, onClose, onEmergency)
}

@Composable
internal fun MeasurementEditScreen(
    state: MeasurementEditUiState,
    onAction: (MeasurementEditAction) -> Unit,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    formats: LbFormats = rememberLbFormats(),
) {
    var showDate by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.exposeTestTags(),
        topBar = {
            FeatureTopBar(
                stringResource(if (state.isNew) Res.string.growth_add_title else Res.string.growth_edit_title),
                onEmergency,
                onBack = onBack,
                baby = BabyHeaderMode.LABEL,
            )
        },
        bottomBar = {
            LbPinnedBottomBar {
                LbPrimaryButton(
                    stringResource(Res.string.c_save),
                    onClick = { onAction(MeasurementEditAction.Save) },
                    modifier = Modifier.testTag("measurement_save"),
                )
                if (!state.isNew) {
                    LbTextButton(
                        stringResource(Res.string.c_delete),
                        onClick = { onAction(MeasurementEditAction.Delete) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LbSpacing.screenPaddingCompact, vertical = LbSpacing.s3),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            LbPickerField(
                stringResource(Res.string.c_date),
                formats.dateLong(state.date),
                onClick = { showDate = true },
            )
            if (state.dateInFuture) ErrorText(stringResource(Res.string.growth_error_future))
            ErrorOrHint(state)
            val us = state.measurementSystem == MeasurementSystem.US
            if (!us) {
                LbChipSet(
                    options =
                        listOf(
                            LbChipOption(WeightUnit.KG, stringResource(Res.string.growth_unit_kg)),
                            LbChipOption(WeightUnit.G, stringResource(Res.string.growth_unit_g)),
                        ),
                    selected = setOf(state.weightUnit),
                    onToggle = { onAction(MeasurementEditAction.SetWeightUnit(it)) },
                )
            }
            LbTextField(
                value = state.weight,
                onValueChange = { onAction(MeasurementEditAction.SetWeight(it)) },
                label = stringResource(Res.string.growth_field_weight),
                suffix =
                    stringResource(
                        if (us) {
                            Res.string.units_lb
                        } else if (state.weightUnit ==
                            WeightUnit.KG
                        ) {
                            Res.string.growth_unit_kg
                        } else {
                            Res.string.growth_unit_g
                        },
                    ),
                keyboardType =
                    if (us ||
                        state.weightUnit == WeightUnit.KG
                    ) {
                        KeyboardType.Decimal
                    } else {
                        KeyboardType.Number
                    },
                errorMessage = fieldError(state, MeasurementField.WEIGHT),
                modifier = Modifier.testTag("measurement_weight"),
            )
            LbTextField(
                value = state.length,
                onValueChange = { onAction(MeasurementEditAction.SetLength(it)) },
                label = stringResource(Res.string.growth_field_length),
                suffix = stringResource(if (us) Res.string.units_in else Res.string.growth_unit_cm),
                keyboardType = KeyboardType.Decimal,
                errorMessage = fieldError(state, MeasurementField.LENGTH),
                modifier = Modifier.testTag("measurement_length"),
            )
            LbTextField(
                value = state.head,
                onValueChange = { onAction(MeasurementEditAction.SetHead(it)) },
                label = stringResource(Res.string.growth_field_head),
                suffix = stringResource(if (us) Res.string.units_in else Res.string.growth_unit_cm),
                keyboardType = KeyboardType.Decimal,
                errorMessage = fieldError(state, MeasurementField.HEAD),
                modifier = Modifier.testTag("measurement_head"),
            )
            LbTextField(
                value = state.note,
                onValueChange = { onAction(MeasurementEditAction.SetNote(it)) },
                label = stringResource(Res.string.growth_field_note),
                singleLine = false,
            )
        }
    }
    if (showDate) {
        DatePickerDialogFor(state.date, onDismiss = { showDate = false }) {
            showDate = false
            onAction(MeasurementEditAction.SetDate(it))
        }
    }
    if (state.showDeleteDialog) {
        LbConfirmDialog(
            title = stringResource(Res.string.growth_delete_title),
            text = stringResource(Res.string.growth_delete_text),
            confirmLabel = stringResource(Res.string.c_delete),
            dismissLabel = stringResource(Res.string.c_cancel),
            onConfirm = { onAction(MeasurementEditAction.ConfirmDelete) },
            onDismiss = { onAction(MeasurementEditAction.CancelDelete) },
            destructive = true,
        )
    }
}

@Composable
private fun ErrorOrHint(state: MeasurementEditUiState) {
    if (state.noValue) {
        ErrorText(stringResource(Res.string.growth_error_no_value))
    } else {
        androidx.compose.material3.Text(
            stringResource(Res.string.growth_hint_one_value),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun fieldError(
    state: MeasurementEditUiState,
    field: MeasurementField,
): String? =
    when (state.fieldErrors[field]) {
        null -> null
        MeasurementError.NOT_A_NUMBER -> stringResource(Res.string.growth_error_number)
        MeasurementError.OUT_OF_RANGE ->
            stringResource(
                if (state.measurementSystem == MeasurementSystem.US) {
                    Res.string.units_check
                } else {
                    when (field) {
                        MeasurementField.WEIGHT -> Res.string.growth_error_range_weight
                        MeasurementField.LENGTH -> Res.string.growth_error_range_length
                        MeasurementField.HEAD -> Res.string.growth_error_range_head
                    }
                },
            )
    }
